package com.duesoon.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CourseDto(
    val id: String,
    val name: String,
    val code: String,
    @SerialName("join_code") val joinCode: String,
    @SerialName("is_owner") val isOwner: Boolean,
)

@Serializable
data class CreateCourseRequest(
    val name: String,
    val code: String,
)

@Serializable
data class JoinCourseRequest(
    @SerialName("join_code") val joinCode: String,
)

@Serializable
data class CourseMemberDto(
    @SerialName("user_id") val userId: String,
    @SerialName("display_name") val displayName: String,
    val email: String,
    val role: String,
    @SerialName("completed_count") val completedCount: Int,
    @SerialName("total_count") val totalCount: Int,
)
