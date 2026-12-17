package com.duesoon.data.remote

import com.duesoon.data.remote.dto.AssignmentDto
import com.duesoon.data.remote.dto.AssignmentUpsertRequest
import com.duesoon.data.remote.dto.CourseDto
import com.duesoon.data.remote.dto.CourseMemberDto
import com.duesoon.data.remote.dto.CreateCourseRequest
import com.duesoon.data.remote.dto.JoinCourseRequest
import com.duesoon.data.remote.dto.LoginRequest
import com.duesoon.data.remote.dto.RegisterRequest
import com.duesoon.data.remote.dto.StatusRequest
import com.duesoon.data.remote.dto.TokenResponse
import com.duesoon.data.remote.dto.UserDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit API theo Phụ lục B (bản nháp – nguồn chính thức là docs/API.md do Tú giữ).
 * Mọi endpoint trừ `auth/` cần header `Authorization: Bearer <token>` (AuthInterceptor thêm).
 *
 * Owner: Toàn. Khi Tú đổi API.md, cập nhật file này và các DTO cùng lúc.
 */
interface ApiService {

    // ---------- Auth ----------
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): TokenResponse

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): TokenResponse

    @GET("me")
    suspend fun me(): UserDto

    // ---------- Assignments ----------
    /** Bài tập thay đổi sau [since] (ISO-8601), gồm cả bản đã xoá mềm. `null` = lấy tất cả. */
    @GET("assignments")
    suspend fun getAssignments(@Query("since") since: String?): List<AssignmentDto>

    @PUT("assignments/{id}")
    suspend fun upsertAssignment(
        @Path("id") id: String,
        @Body body: AssignmentUpsertRequest,
    ): AssignmentDto

    @DELETE("assignments/{id}")
    suspend fun deleteAssignment(@Path("id") id: String)

    @PUT("assignments/{id}/status")
    suspend fun updateStatus(@Path("id") id: String, @Body body: StatusRequest)

    // ---------- Courses ----------
    @POST("courses")
    suspend fun createCourse(@Body body: CreateCourseRequest): CourseDto

    @POST("courses/join")
    suspend fun joinCourse(@Body body: JoinCourseRequest): CourseDto

    @GET("courses")
    suspend fun getCourses(): List<CourseDto>

    @GET("courses/{id}/members")
    suspend fun getMembers(@Path("id") courseId: String): List<CourseMemberDto>
}
