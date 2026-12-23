package com.duesoon.data.repo

import com.duesoon.data.local.AssignmentDao
import com.duesoon.data.local.AssignmentEntity
import com.duesoon.data.local.CourseDao
import com.duesoon.data.local.SyncState
import com.duesoon.data.local.toEntity
import com.duesoon.data.local.toModel
import com.duesoon.data.model.Assignment
import com.duesoon.sync.SyncScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Offline-first: every change is written to Room first, then a sync is scheduled. */
@Singleton
class AssignmentRepositoryImpl @Inject constructor(
    private val assignments: AssignmentDao,
    private val courses: CourseDao,
    private val scheduler: SyncScheduler,
) : AssignmentRepository {

    override fun observeAssignments(): Flow<List<Assignment>> =
        combine(assignments.observeAll(), courses.observeAll()) { items, classes ->
            val names = classes.associate { it.id to it.name }
            items.map { it.toModel(names[it.courseId]) }
        }

    override fun observeAssignment(id: String): Flow<Assignment?> =
        combine(assignments.observeById(id), courses.observeAll()) { item, classes ->
            item?.toModel(classes.firstOrNull { it.id == item.courseId }?.name)
        }

    override suspend fun save(assignment: Assignment) {
        write(assignment.toEntity(SyncState.PENDING))
    }

    override suspend fun setCompleted(id: String, completed: Boolean) {
        val current = assignments.getById(id) ?: return
        if (current.syncState == SyncState.DELETED) return
        write(current.copy(completed = completed, syncState = SyncState.PENDING))
    }

    override suspend fun delete(id: String) {
        val current = assignments.getById(id) ?: return
        write(current.copy(syncState = SyncState.DELETED))
    }

    override suspend fun refresh() = scheduler.syncNow()

    private suspend fun write(item: AssignmentEntity) {
        // Room keeps milliseconds only; truncate so the row is still equal after reading it back.
        assignments.upsert(item.copy(updatedAt = Instant.now().truncatedTo(ChronoUnit.MILLIS)))
        scheduler.syncNow()
    }
}
