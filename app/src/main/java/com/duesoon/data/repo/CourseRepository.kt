package com.duesoon.data.repo

import com.duesoon.data.model.Course
import com.duesoon.data.model.CourseMember
import com.duesoon.data.remote.NetworkResult
import kotlinx.coroutines.flow.Flow

/**
 * Hợp đồng dữ liệu lớp học chung. Các thao tác tạo/tham gia lớp cần mạng nên trả về
 * [NetworkResult] để UI hiện đúng lỗi (404 mã sai, 409 đã tham gia...).
 *
 * - Bản giả: [FakeCourseRepository].
 * - Bản thật (Trí – tuần 3): `CourseRepositoryImpl`.
 *
 * Owner: Trí (interface), Bảo (người dùng chính).
 */
interface CourseRepository {

    /** Các lớp đã tham gia (đọc từ Room). */
    fun observeCourses(): Flow<List<Course>>

    /** Tạo lớp; server sinh join code. */
    suspend fun createCourse(name: String, code: String): NetworkResult<Course>

    /** Tham gia lớp bằng mã 6 ký tự. 404 = mã sai, 409 = đã là thành viên. */
    suspend fun joinCourse(joinCode: String): NetworkResult<Course>

    /** Thành viên và tiến độ – chỉ owner gọi được (403 nếu không phải owner). */
    suspend fun getMembers(courseId: String): NetworkResult<List<CourseMember>>

    /** Tải lại danh sách lớp từ server. */
    suspend fun refresh()
}
