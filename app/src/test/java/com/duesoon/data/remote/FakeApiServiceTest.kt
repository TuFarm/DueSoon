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

class FakeApiServiceTest {
    private val api = FakeApiService { Instant.parse("2026-12-21T04:00:00Z") }
    private val item = AssignmentUpsertRequest(
        title = "Lab", dueAt = "2026-12-23T08:00:00Z", updatedAt = "2026-12-21T01:00:00Z",
    )
    private val owner = RegisterRequest("owner@example.com", "abcdef", "Owner")
    private val member = RegisterRequest("member@example.com", "ghijkl", "Member")

    @Test
    fun `incremental sync includes status changes and soft deletions`() = runTest {
        api.upsertAssignment("id", item)
        assertTrue(api.getAssignments(item.updatedAt).isEmpty())
        val change = StatusRequest(true, "2026-12-21T02:00:00Z")
        api.updateStatus("id", change)
        assertTrue(api.getAssignments(item.updatedAt).single().completed)
        api.deleteAssignment("id")
        assertTrue(api.getAssignments(change.updatedAt).single().deleted)
    }

    @Test
    fun `joining exposes only class assignments and owner can inspect individual progress`() = runTest {
        api.register(owner)
        val course = api.createCourse(CreateCourseRequest("Mobile", "IT133IU"))
        assertTrue(course.joinCode.matches(Regex("[A-Z0-9]{6}")))
        api.upsertAssignment("private", item)
        val shared = item.copy(courseId = course.id)
        api.upsertAssignment("shared", shared)

        api.register(member)
        assertTrue(api.getAssignments(null).isEmpty())
        val join = JoinCourseRequest(course.joinCode)
        assertFalse(api.joinCourse(join).isOwner)
        assertEquals("shared", api.getAssignments(null).single().id)
        assertHttp(409) { api.joinCourse(join) }
        assertHttp(403) { api.upsertAssignment("forbidden", shared) }
        assertHttp(403) { api.getMembers(course.id) }
        api.updateStatus("shared", StatusRequest(true, "2026-12-21T02:00:00Z"))

        api.login(LoginRequest(owner.email, owner.password))
        assertFalse(api.getAssignments(null).first { it.id == "shared" }.completed)
        val members = api.getMembers(course.id)
        assertEquals(1, members.single { it.email == member.email }.completedCount)
        assertEquals(0, members.single { it.email == owner.email }.completedCount)
    }

    @Test
    fun `failed credentials and duplicate registration use API status codes`() = runTest {
        api.register(owner)
        assertHttp(409) { api.register(owner) }
        assertHttp(401) { api.login(LoginRequest(owner.email, "invalid")) }
        assertHttp(404) { api.joinCourse(JoinCourseRequest("XXXXXX")) }
    }

    private suspend fun assertHttp(code: Int, call: suspend () -> Unit) {
        val error = safeApiCall(call) as NetworkResult.HttpError
        assertEquals(code, error.code)
    }
}
