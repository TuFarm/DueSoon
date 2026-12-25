package com.duesoon.data.remote

import com.duesoon.data.remote.dto.AssignmentUpsertRequest
import com.duesoon.data.remote.dto.CreateCourseRequest
import com.duesoon.data.remote.dto.JoinCourseRequest
import com.duesoon.data.remote.dto.LoginRequest
import com.duesoon.data.remote.dto.RegisterRequest
import com.duesoon.data.remote.dto.StatusRequest
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.util.UUID

class FakeApiServiceTest {
    private var clock = Instant.parse("2026-12-21T04:00:00Z")
    private val api = FakeApiService { clock }
    private val id = UUID.randomUUID().toString()
    private val item = AssignmentUpsertRequest(
        title = "Lab", dueAt = "2026-12-23T08:00:00Z", updatedAt = "2026-12-21T01:00:00Z",
    )
    private val owner = RegisterRequest("owner@example.com", "abcdef", "Owner")
    private val member = RegisterRequest("member@example.com", "ghijkl", "Member")

    @Test
    fun `incremental sync includes status changes and soft deletions`() = runTest {
        api.register(owner)
        val created = api.upsertAssignment(id, item)
        assertEquals(clock.toString(), created.updatedAt)
        assertTrue(api.getAssignments(created.updatedAt).isEmpty())
        clock = clock.plusSeconds(1)
        val change = StatusRequest(true, "2026-12-21T02:00:00Z")
        api.updateStatus(id, change)
        val updated = api.getAssignments(created.updatedAt).single()
        assertTrue(updated.completed)
        assertEquals(clock.toString(), updated.updatedAt)
        clock = clock.plusSeconds(1)
        api.deleteAssignment(id)
        assertTrue(api.getAssignments(updated.updatedAt).single().deleted)
    }

    @Test
    fun `joining exposes only class assignments and owner can inspect individual progress`() = runTest {
        api.register(owner)
        val course = api.createCourse(CreateCourseRequest("Mobile", "IT133IU"))
        assertTrue(course.joinCode.matches(Regex("[A-Z0-9]{6}")))
        api.upsertAssignment(UUID.randomUUID().toString(), item)
        val shared = item.copy(courseId = course.id)
        val posted = api.upsertAssignment(id, shared)

        api.register(member)
        assertTrue(api.getAssignments(null).isEmpty())
        clock = clock.plusSeconds(1)
        val join = JoinCourseRequest(course.joinCode.lowercase())
        assertFalse(api.joinCourse(join).isOwner)
        val received = api.getAssignments(posted.updatedAt).single()
        assertEquals(id, received.id)
        assertEquals(clock.toString(), received.updatedAt)
        assertHttp(409) { api.joinCourse(join) }
        assertHttp(403) { api.upsertAssignment(UUID.randomUUID().toString(), shared) }
        assertHttp(403) { api.upsertAssignment(id, item) }
        assertHttp(403) { api.deleteAssignment(id) }
        assertHttp(403) { api.getMembers(course.id) }
        clock = clock.plusSeconds(1)
        api.updateStatus(id, StatusRequest(true, "2026-12-21T02:00:00Z"))
        assertTrue(api.getAssignments(received.updatedAt).single().completed)

        api.login(LoginRequest(owner.email, owner.password))
        assertTrue(api.getAssignments(posted.updatedAt).isEmpty())
        assertFalse(api.getAssignments(null).first { it.id == id }.completed)
        val members = api.getMembers(course.id)
        assertEquals(1, members.single { it.email == member.email }.completedCount)
        assertEquals(0, members.single { it.email == owner.email }.completedCount)
        assertEquals(listOf("OWNER", "MEMBER"), members.map { it.role })
        api.deleteAssignment(id)
        assertTrue(api.getMembers(course.id).all { it.totalCount == 0 && it.completedCount == 0 })
        clock = clock.plusSeconds(1)
        api.upsertAssignment(id, shared.copy(updatedAt = clock.toString()))
        assertEquals(1, api.getMembers(course.id).single { it.email == member.email }.completedCount)
    }

    @Test
    fun `failed credentials and duplicate registration use API status codes`() = runTest {
        api.register(owner)
        assertHttp(409) { api.register(owner) }
        assertHttp(401) { api.login(LoginRequest(owner.email, "invalid")) }
        assertHttp(404) { api.joinCourse(JoinCourseRequest("XXXXXX")) }
    }

    @Test
    fun `offline edits use client time for conflicts and server time for sync`() = runTest {
        api.register(owner)
        val course = api.createCourse(CreateCourseRequest("Mobile", "IT133IU"))
        val saved = api.upsertAssignment(id, item.copy(courseId = course.id))
        clock = clock.plusSeconds(60)
        val edit = item.copy(title = "Edited", updatedAt = "2026-12-21T09:00:00+07:00")
        val result = api.upsertAssignment(id, edit)
        assertEquals(course.id, result.courseId)
        assertEquals(clock.toString(), result.updatedAt)
        assertEquals(result, api.getAssignments(saved.updatedAt).single())

        clock = clock.plusSeconds(60)
        assertEquals(result, api.upsertAssignment(id, item))
        assertEquals(result, api.upsertAssignment(id, item.copy(updatedAt = "2026-12-21T02:00:00Z")))
        assertTrue(api.getAssignments(result.updatedAt).isEmpty())
    }

    @Test
    fun `deleting twice is safe and only a later edit restores the assignment`() = runTest {
        api.register(owner)
        api.deleteAssignment(id)
        api.upsertAssignment(id, item)
        clock = clock.plusSeconds(1)
        api.deleteAssignment(id)
        val deletedAt = clock
        clock = clock.plusSeconds(1)
        api.deleteAssignment(id)
        api.updateStatus(id, StatusRequest(true, clock.toString()))
        assertTrue(api.getAssignments(deletedAt.toString()).isEmpty())
        assertTrue(api.upsertAssignment(id, item).deleted)
        assertTrue(api.upsertAssignment(id, item.copy(updatedAt = deletedAt.toString())).deleted)
        val restored = api.upsertAssignment(id, item.copy(updatedAt = clock.toString()))
        assertFalse(restored.deleted)
        assertFalse(restored.completed)
        assertEquals(restored, api.getAssignments(deletedAt.toString()).single())
    }

    @Test
    fun `status rejects stale writes independently of assignment edits`() = runTest {
        api.register(owner)
        api.upsertAssignment(id, item)
        clock = clock.plusSeconds(1)
        val done = StatusRequest(true, "2026-12-21T02:00:00Z")
        api.updateStatus(id, done)
        val cursor = clock.toString()
        clock = clock.plusSeconds(1)
        api.updateStatus(id, done.copy(completed = false))
        api.updateStatus(id, StatusRequest(false, item.updatedAt))
        assertTrue(api.getAssignments(cursor).isEmpty())
        assertTrue(api.getAssignments(null).single().completed)
        val edit = item.copy(title = "Changed", updatedAt = "2026-12-21T01:30:00")
        assertTrue(api.upsertAssignment(id, edit).completed)
        assertEquals("Changed", api.getAssignments(cursor).single().title)
        clock = clock.plusSeconds(1)
        api.updateStatus(id, StatusRequest(false, "2026-12-21T03:00:00Z"))
        assertFalse(api.getAssignments(null).single().completed)
    }

    @Test
    fun `course and assignment validation returns HTTP errors instead of exceptions`() = runTest {
        assertHttp(401) { api.me() }
        assertHttp(401) { api.getCourses() }
        assertHttp(401) { api.getAssignments(null) }
        assertHttp(422) { api.register(owner.copy(email = "invalid")) }
        assertHttp(422) { api.register(owner.copy(password = "12345")) }
        api.register(owner)
        assertHttp(422) { api.createCourse(CreateCourseRequest(" ", "CS")) }
        assertHttp(422) { api.createCourse(CreateCourseRequest("Mobile", " ")) }
        val course = api.createCourse(CreateCourseRequest(" Mobile ", " IT133IU "))
        assertEquals("Mobile", course.name)
        assertEquals("IT133IU", course.code)
        assertHttp(409) { api.joinCourse(JoinCourseRequest(course.joinCode)) }
        assertHttp(422) { api.joinCourse(JoinCourseRequest("ABC")) }
        assertHttp(422) { api.getAssignments("bad-time") }
        assertHttp(422) { api.upsertAssignment("wrong-id", item) }
        assertHttp(422) { api.upsertAssignment(id, item.copy(dueAt = "yesterday")) }
        assertHttp(404) { api.upsertAssignment(id, item.copy(courseId = UUID.randomUUID().toString())) }
    }

    @Test
    fun `private assignments stay private and cannot move to a class`() = runTest {
        api.register(owner)
        val course = api.createCourse(CreateCourseRequest("Mobile", "IT133IU"))
        api.upsertAssignment(id, item)
        val move = item.copy(courseId = course.id, updatedAt = clock.toString())
        assertEquals(null, api.upsertAssignment(id, move).courseId)
        api.register(member)
        api.joinCourse(JoinCourseRequest(course.joinCode))
        assertTrue(api.getAssignments(null).isEmpty())
        assertHttp(403) { api.upsertAssignment(id, item) }
        assertHttp(403) { api.deleteAssignment(id) }
        assertHttp(404) { api.updateStatus(id, StatusRequest(true, clock.toString())) }
    }

    private suspend fun assertHttp(code: Int, call: suspend () -> Unit) {
        val error = safeApiCall(call) as NetworkResult.HttpError
        assertEquals(code, error.code)
    }
}
