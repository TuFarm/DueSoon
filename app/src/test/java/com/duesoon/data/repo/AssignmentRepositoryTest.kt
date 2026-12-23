package com.duesoon.data.repo

import com.duesoon.data.local.SyncState
import com.duesoon.data.model.Assignment
import com.duesoon.data.remote.ApiService
import com.duesoon.data.remote.FakeApiService
import com.duesoon.data.remote.dto.AssignmentUpsertRequest
import com.duesoon.data.remote.dto.CourseDto
import com.duesoon.data.remote.dto.CreateCourseRequest
import com.duesoon.data.remote.dto.JoinCourseRequest
import com.duesoon.data.remote.dto.LoginRequest
import com.duesoon.data.remote.dto.RegisterRequest
import com.duesoon.sync.SyncEngine
import com.duesoon.sync.SyncOutcome
import com.duesoon.sync.SyncScheduler
import com.duesoon.sync.SyncStatusHolder
import com.duesoon.testutil.FakeAssignmentDao
import com.duesoon.testutil.FakeCourseDao
import com.duesoon.testutil.FakeLastSyncStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.Instant

class AssignmentRepositoryTest {
    private val dao = FakeAssignmentDao()
    private val courses = FakeCourseDao()
    private val server = FakeApiService()
    private val lastSync = FakeLastSyncStore()
    private val notified = mutableListOf<String>()
    private val scheduler = object : SyncScheduler {
        override fun syncNow() = Unit
        override fun schedulePeriodic() = Unit
    }
    private val repository = AssignmentRepositoryImpl(dao, courses, scheduler)
    private val item = Assignment(id = "x1", title = "Lab", dueAt = Instant.parse("2027-01-01T00:00:00Z"))

    @Before
    fun signIn(): Unit = runBlocking {
        server.register(RegisterRequest("tri@example.com", "secret123", "Tri"))
        server.login(LoginRequest("tri@example.com", "secret123"))
    }

    private fun engine(api: ApiService = server) = SyncEngine(
        dao,
        courses,
        api,
        lastSync,
        { notified += it.title },
        SyncStatusHolder(),
    )

    @Test
    fun pendingItemIsPushedAndBecomesSynced() = runBlocking {
        repository.save(item)

        assertEquals(SyncOutcome.SUCCESS, engine().sync())

        assertEquals(SyncState.SYNCED, dao.getById("x1")?.syncState)
        assertEquals("Lab", server.getAssignments(null).single().title)
    }

    @Test
    fun newerServerVersionOverwritesOlderLocal() = runBlocking {
        repository.save(item)
        engine().sync()
        val later = Instant.now().plusSeconds(60).toString()
        server.upsertAssignment(
            "x1",
            AssignmentUpsertRequest(title = "Lab v2", dueAt = item.dueAt.toString(), updatedAt = later),
        )

        engine().sync()

        assertEquals("Lab v2", dao.getById("x1")?.title)
    }

    @Test
    fun failedPushStaysPending() = runBlocking {
        repository.save(item)
        val offline = object : ApiService by server {
            override suspend fun upsertAssignment(id: String, body: AssignmentUpsertRequest) =
                throw IOException()
        }

        assertEquals(SyncOutcome.RETRY, engine(offline).sync())

        assertEquals(SyncState.PENDING, dao.getById("x1")?.syncState)
    }

    @Test
    fun anotherAccountDoesNotSeeOrUploadPreviousData() = runBlocking {
        engine().sync()
        repository.save(item)
        server.register(RegisterRequest("other@example.com", "secret123", "Other"))

        engine().sync()

        assertEquals(null, dao.getById("x1"))
        assertEquals(0, server.getAssignments(null).size)
    }

    @Test
    fun rowsAddedAfterSignOutSurviveAnAccountSwitch() = runBlocking {
        engine().sync()
        repository.save(item)
        engine().onSignedOut()
        repository.save(item.copy(id = "x2", title = "New user's task"))
        server.register(RegisterRequest("other@example.com", "secret123", "Other"))

        engine().sync()

        assertEquals(null, dao.getById("x1"))
        assertEquals("New user's task", server.getAssignments(null).single().title)
    }

    @Test
    fun sameAccountSigningInAgainKeepsUnsyncedChanges() = runBlocking {
        engine().sync()
        repository.save(item)
        server.login(LoginRequest("tri@example.com", "secret123"))

        engine().sync()

        assertEquals("Lab", server.getAssignments(null).single().title)
    }

    @Test
    fun joiningAClassDoesNotNotifyOldPostsButLaterOnesDo() = runBlocking {
        val course = createClassAsOwner()
        post(course, "p1", "Old post", 0)
        server.login(LoginRequest("tri@example.com", "secret123"))
        engine().sync()
        server.joinCourse(JoinCourseRequest(course.joinCode))

        engine().sync()
        assertEquals(emptyList<String>(), notified)

        server.login(LoginRequest("owner@example.com", "secret123"))
        post(course, "p2", "New post", 60)
        server.login(LoginRequest("tri@example.com", "secret123"))
        engine().sync()
        assertEquals(listOf("New post"), notified)
    }

    @Test
    fun firstPostInAnEmptyClassIsNotified() = runBlocking {
        val course = createClassAsOwner()
        server.login(LoginRequest("tri@example.com", "secret123"))
        server.joinCourse(JoinCourseRequest(course.joinCode))
        engine().sync()

        server.login(LoginRequest("owner@example.com", "secret123"))
        post(course, "p1", "First post", 0)
        server.login(LoginRequest("tri@example.com", "secret123"))
        engine().sync()

        assertEquals(listOf("First post"), notified)
    }

    private suspend fun createClassAsOwner(): CourseDto {
        server.register(RegisterRequest("owner@example.com", "secret123", "Owner"))
        return server.createCourse(CreateCourseRequest("Mobile", "IT133IU"))
    }

    private suspend fun post(course: CourseDto, id: String, title: String, secondsLater: Long) {
        server.upsertAssignment(
            id,
            AssignmentUpsertRequest(
                title = title,
                dueAt = item.dueAt.toString(),
                courseId = course.id,
                updatedAt = Instant.now().plusSeconds(secondsLater).toString(),
            ),
        )
    }
}
