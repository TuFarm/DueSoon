package com.duesoon.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Bài tập server trả về. Thời gian dạng chuỗi ISO-8601 UTC, ví dụ "2026-12-20T16:59:00Z". */
@Serializable
data class AssignmentDto(
    val id: String,
    val title: String,
    val note: String = "",
    @SerialName("due_at") val dueAt: String,
    @SerialName("course_id") val courseId: String? = null,
    @SerialName("owner_id") val ownerId: String,
    val completed: Boolean = false,
    @SerialName("updated_at") val updatedAt: String,
    val deleted: Boolean = false,
)

/** Body của `PUT /assignments/{id}` (upsert theo UUID do app tạo). */
@Serializable
data class AssignmentUpsertRequest(
    val title: String,
    val note: String = "",
    @SerialName("due_at") val dueAt: String,
    @SerialName("course_id") val courseId: String? = null,
    @SerialName("updated_at") val updatedAt: String,
)

/** Body của `PUT /assignments/{id}/status`. */
@Serializable
data class StatusRequest(
    val completed: Boolean,
    @SerialName("updated_at") val updatedAt: String,
)
