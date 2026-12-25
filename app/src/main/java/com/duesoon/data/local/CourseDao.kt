package com.duesoon.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** DAO lớp học. Owner: Trí. */
@Dao
interface CourseDao {

    @Query("SELECT * FROM courses ORDER BY name ASC")
    fun observeAll(): Flow<List<CourseEntity>>

    @Upsert
    suspend fun upsertAll(items: List<CourseEntity>)

    @Query("DELETE FROM courses")
    suspend fun clear()

    @Query("SELECT * FROM courses WHERE id = :id")
    suspend fun getById(id: String): CourseEntity?

    // One transaction, so observers never see an empty list in between.
    @Transaction
    suspend fun replaceAll(items: List<CourseEntity>) {
        clear()
        upsertAll(items)
    }
}
