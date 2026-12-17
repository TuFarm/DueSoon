package com.duesoon.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.duesoon.data.model.Assignment
import java.time.Instant

/**
 * Bảng bài tập trong Room (Phụ lục A). Owner: Trí.
 * UI không đọc trực tiếp entity mà đọc [Assignment] qua Repository.
 */
@Entity(tableName = "assignments")
data class AssignmentEntity(
    @PrimaryKey val id: String,
    val title: String,
    val note: String,
    val dueAt: Instant,
    val courseId: String?,
    val completed: Boolean,
    val updatedAt: Instant,
    val syncState: SyncState,
)

fun AssignmentEntity.toModel(courseName: String? = null) = Assignment(
    id = id,
    title = title,
    note = note,
    dueAt = dueAt,
    courseId = courseId,
    courseName = courseName,
    completed = completed,
    updatedAt = updatedAt,
)

fun Assignment.toEntity(syncState: SyncState) = AssignmentEntity(
    id = id,
    title = title,
    note = note,
    dueAt = dueAt,
    courseId = courseId,
    completed = completed,
    updatedAt = updatedAt,
    syncState = syncState,
)
