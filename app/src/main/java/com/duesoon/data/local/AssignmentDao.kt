package com.duesoon.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * DAO bài tập. Các hàm `observe*` trả về [Flow] để UI tự cập nhật khi Room thay đổi.
 * Owner: Trí.
 */
@Dao
interface AssignmentDao {

    @Query("SELECT * FROM assignments WHERE syncState != 'DELETED' ORDER BY dueAt ASC")
    fun observeAll(): Flow<List<AssignmentEntity>>

    @Query("SELECT * FROM assignments WHERE id = :id AND syncState != 'DELETED'")
    fun observeById(id: String): Flow<AssignmentEntity?>

    @Query("SELECT * FROM assignments WHERE id = :id")
    suspend fun getById(id: String): AssignmentEntity?

    /** Các bản ghi cần đẩy lên server (PENDING và DELETED). */
    @Query("SELECT * FROM assignments WHERE syncState != 'SYNCED'")
    suspend fun getPending(): List<AssignmentEntity>

    @Query("SELECT id FROM assignments")
    suspend fun getAllIds(): List<String>

    @Query("DELETE FROM assignments")
    suspend fun clearAll()

    @Upsert
    suspend fun upsert(item: AssignmentEntity)

    @Upsert
    suspend fun upsertAll(items: List<AssignmentEntity>)

    @Query("UPDATE assignments SET syncState = 'SYNCED' WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<String>)

    @Query("DELETE FROM assignments WHERE id IN (:ids)")
    suspend fun hardDelete(ids: List<String>)

    /**
     * Saves a push result, unless the row was edited while waiting for the server.
     * A `null` [replacement] deletes the row.
     */
    @Transaction
    suspend fun replaceIfUnchanged(expected: AssignmentEntity, replacement: AssignmentEntity?) {
        if (getById(expected.id) != expected) return
        if (replacement == null) hardDelete(listOf(expected.id)) else upsert(replacement)
    }

    /**
     * Saves a pulled row. PENDING/DELETED rows are kept: the server settles conflicts at PUT
     * (docs/API.md).
     * @return `true` if the assignment was not on this device yet.
     */
    @Transaction
    suspend fun applyRemote(item: AssignmentEntity, deleted: Boolean): Boolean {
        val local = getById(item.id)
        if (local != null && local.syncState != SyncState.SYNCED) return false
        if (deleted) hardDelete(listOf(item.id)) else upsert(item)
        return local == null && !deleted
    }
}
