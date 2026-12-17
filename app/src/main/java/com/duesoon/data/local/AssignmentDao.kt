package com.duesoon.data.local

import androidx.room.Dao
import androidx.room.Query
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

    @Upsert
    suspend fun upsert(item: AssignmentEntity)

    @Upsert
    suspend fun upsertAll(items: List<AssignmentEntity>)

    @Query("UPDATE assignments SET syncState = 'SYNCED' WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<String>)

    @Query("DELETE FROM assignments WHERE id IN (:ids)")
    suspend fun hardDelete(ids: List<String>)
}
