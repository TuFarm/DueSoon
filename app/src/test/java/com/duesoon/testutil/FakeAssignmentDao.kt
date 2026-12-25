package com.duesoon.testutil

import com.duesoon.data.local.AssignmentDao
import com.duesoon.data.local.AssignmentEntity
import com.duesoon.data.local.SyncState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory [AssignmentDao] for unit tests. */
class FakeAssignmentDao : AssignmentDao {
    private val rows = MutableStateFlow(emptyMap<String, AssignmentEntity>())

    override fun observeAll(): Flow<List<AssignmentEntity>> = rows.map { all ->
        all.values.filter { it.syncState != SyncState.DELETED }.sortedBy { it.dueAt }
    }

    override fun observeById(id: String): Flow<AssignmentEntity?> =
        rows.map { all -> all[id]?.takeIf { it.syncState != SyncState.DELETED } }

    override suspend fun getById(id: String) = rows.value[id]

    override suspend fun getPending() = rows.value.values.filter { it.syncState != SyncState.SYNCED }

    override suspend fun getAllIds() = rows.value.keys.toList()

    override suspend fun clearAll() {
        rows.value = emptyMap()
    }

    override suspend fun upsert(item: AssignmentEntity) = rows.update { it + (item.id to item) }

    override suspend fun upsertAll(items: List<AssignmentEntity>) =
        rows.update { all -> all + items.associateBy { it.id } }

    override suspend fun markSynced(ids: List<String>) = rows.update { all ->
        all.mapValues { (id, row) -> if (id in ids) row.copy(syncState = SyncState.SYNCED) else row }
    }

    override suspend fun hardDelete(ids: List<String>) = rows.update { it - ids.toSet() }
}
