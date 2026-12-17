package com.duesoon.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// DTO = dạng JSON trao đổi với server (snake_case). Owner: Toàn – tuần 1, theo docs/API.md.

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    @SerialName("display_name") val displayName: String,
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
)

@Serializable
data class TokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String = "bearer",
)

@Serializable
data class UserDto(
    val id: String,
    val email: String,
    @SerialName("display_name") val displayName: String,
)

/** Body lỗi chuẩn của FastAPI: `{"detail": "..."}`. */
@Serializable
data class ErrorBody(val detail: String? = null)
