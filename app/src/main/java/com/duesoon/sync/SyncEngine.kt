package com.duesoon.sync

import com.duesoon.data.local.AssignmentDao
import com.duesoon.data.local.AssignmentEntity
import com.duesoon.data.local.CourseDao
import com.duesoon.data.local.SyncState
import com.duesoon.data.local.toModel
import com.duesoon.data.model.Assignment
import com.duesoon.data.remote.ApiService
import com.duesoon.data.remote.NetworkResult
import com.duesoon.data.remote.dto.AssignmentUpsertRequest
import com.duesoon.data.remote.dto.StatusRequest
import com.duesoon.data.remote.safeApiCall
import com.duesoon.data.repo.toEntity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Called for a new assignment in a class the user was already in. */
fun interface NewAssignmentNotifier {
    fun notify(assignment: Assignment)
}

/** Result of one sync. FAILED means retrying right away would not help (e.g. a 4xx error). */
enum class SyncOutcome { SUCCESS, RETRY, FAILED }

/**
 * Two-way sync: check the account, refresh courses, push local changes, then pull server changes.
 * Push runs first so the server settles conflicts at PUT (newer wins); pull never overwrites
 * rows still waiting to be pushed. See docs/API.md.
 */
@Singleton
class SyncEngine @Inject constructor(
    private val assignments: AssignmentDao,
    private val courses: CourseDao,
    private val api: ApiService,
    private val lastSync: LastSyncStore,
    private val notifier: NewAssignmentNotifier,
    private val status: SyncStatusHolder,
) {
    private val mutex = Mutex()

    suspend fun sync(): SyncOutcome = mutex.withLock {
        status.set(SyncStatus.SYNCING)
        var outcome = SyncOutcome.FAILED
        try {
            outcome = run()
        } finally {
            status.set(if (outcome == SyncOutcome.SUCCESS) SyncStatus.IDLE else SyncStatus.FAILED)
        }
        outcome
    }

    /** Remembers which rows belong to the account that just signed out. */
    suspend fun onSignedOut() = mutex.withLock {
        lastSync.writeSignedOutIds(assignments.getAllIds().toSet())
    }

    private suspend fun run(): SyncOutcome {
        // Never push before knowing whose data is on the device.
        when (val result = safeApiCall { api.me() }) {
            is NetworkResult.Success -> switchOwner(result.data.id)
            else -> return outcomeOf(result)
        }

        // Courses come next: push needs to know whether the user owns the class.
        val courseIds = when (val result = safeApiCall { api.getCourses() }) {
            is NetworkResult.Success -> {
                courses.replaceAll(result.data.map { it.toEntity() })
                result.data.map { it.id }.toSet()
            }
            else -> return outcomeOf(result)
        }

        var pushOutcome = SyncOutcome.SUCCESS
        for (item in assignments.getPending()) {
            val result = push(item)
            if (result !is NetworkResult.Success) {
                val failed = outcomeOf(result)
                // Offline or server down: the remaining items would fail too, so stop here.
                if (failed == SyncOutcome.RETRY) return failed
                pushOutcome = failed
            }
        }

        val pullOutcome = pull()
        if (pullOutcome == SyncOutcome.SUCCESS) lastSync.writeKnownCourses(courseIds)
        return if (pullOutcome == SyncOutcome.SUCCESS) pushOutcome else pullOutcome
    }

    /**
     * Drops the previous account's data when a different user signs in. Signing out alone keeps
     * it, so an expired token does not lose unsynced changes. Rows added after the sign-out
     * belong to the new user and are kept.
     */
    private suspend fun switchOwner(userId: String) {
        val previous = lastSync.readOwner()
        if (previous == userId) return
        if (previous != null) {
            val old = lastSync.readSignedOutIds()
            if (old == null) {
                assignments.clearAll()
            } else {
                // Chunked: older SQLite limits the number of query parameters.
                old.chunked(500).forEach { assignments.hardDelete(it) }
            }
            courses.clear()
            lastSync.reset()
        }
        // Written last: if the app dies while clearing, the next sync clears again.
        lastSync.writeOwner(userId)
    }

    /** On failure the row keeps its state, so the next sync tries it again. */
    private suspend fun push(item: AssignmentEntity): NetworkResult<Unit> = safeApiCall {
        if (item.syncState == SyncState.DELETED) {
            api.deleteAssignment(item.id)
            assignments.replaceIfUnchanged(item, null)
            return@safeApiCall
        }
        val isClassMember = item.courseId != null && courses.getById(item.courseId)?.isOwner != true
        // Class members cannot edit the assignment, only their own completed status.
        val remote = if (isClassMember) {
            null
        } else {
            api.upsertAssignment(
                item.id,
                AssignmentUpsertRequest(
                    title = item.title,
                    note = item.note,
                    dueAt = item.dueAt.toString(),
                    courseId = item.courseId,
                    updatedAt = item.updatedAt.toString(),
                ),
            )
        }
        if (remote?.deleted == true) {
            assignments.replaceIfUnchanged(item, null)
            return@safeApiCall
        }
        // The assignment PUT does not carry `completed`, so it is sent separately.
        api.updateStatus(item.id, StatusRequest(item.completed, item.updatedAt.toString()))
        val saved = remote?.toEntity()?.copy(completed = item.completed)
            ?: item.copy(syncState = SyncState.SYNCED)
        assignments.replaceIfUnchanged(item, saved)
    }

    private suspend fun pull(): SyncOutcome {
        val since = lastSync.read()
        val result = safeApiCall { api.getAssignments(since) }
        if (result !is NetworkResult.Success) return outcomeOf(result)
        // Empty on the first sync, and lacks just joined classes: their old posts are not "new".
        val knownCourses = lastSync.readKnownCourses()

        for (dto in result.data) {
            val entity = dto.toEntity()
            val isNew = assignments.applyRemote(entity, dto.deleted)
            if (isNew && entity.courseId in knownCourses) notifyIfFromClass(entity)
        }
        result.data.map { Instant.parse(it.updatedAt) }.maxOrNull()
            ?.let { lastSync.write(it.toString()) }
        return SyncOutcome.SUCCESS
    }

    private suspend fun notifyIfFromClass(item: AssignmentEntity) {
        val course = item.courseId?.let { courses.getById(it) } ?: return
        if (!course.isOwner) notifier.notify(item.toModel(course.name))
    }

    private fun outcomeOf(result: NetworkResult<*>): SyncOutcome = when {
        result is NetworkResult.NoInternet || result is NetworkResult.Timeout -> SyncOutcome.RETRY
        result is NetworkResult.HttpError && result.code >= 500 -> SyncOutcome.RETRY
        else -> SyncOutcome.FAILED
    }
}
