package com.duesoon.data.repo

import com.duesoon.data.model.Course
import com.duesoon.data.model.CourseMember
import com.duesoon.data.remote.NetworkResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bản giả của [CourseRepository], mô phỏng cả lỗi server để Bảo làm UI xử lý lỗi:
 * - Mã [JOINABLE_CODE] -> tham gia thành công.
 * - Mã của lớp đã tham gia -> HttpError(409).
 * - Mã khác -> HttpError(404).
 */
@Singleton
class FakeCourseRepository @Inject constructor() : CourseRepository {

    private val courses = MutableStateFlow(
        listOf(
            Course(id = "c1", name = "Mobile App Development", code = "IT133IU", joinCode = "MAD26A", isOwner = true),
            Course(id = "c2", name = "Software Engineering", code = "IT076IU", joinCode = "SE2026", isOwner = false),
        ),
    )

    override fun observeCourses(): Flow<List<Course>> = courses

    override suspend fun createCourse(name: String, code: String): NetworkResult<Course> {
        val course = Course(
            id = UUID.randomUUID().toString(),
            name = name,
            code = code,
            joinCode = UUID.randomUUID().toString().filter { it.isLetterOrDigit() }.take(6).uppercase(),
            isOwner = true,
        )
        courses.update { it + course }
        return NetworkResult.Success(course)
    }

    override suspend fun joinCourse(joinCode: String): NetworkResult<Course> {
        val code = joinCode.trim().uppercase()
        if (courses.value.any { it.joinCode == code }) {
            return NetworkResult.HttpError(409, "Bạn đã ở trong lớp này")
        }
        if (code != JOINABLE_CODE) {
            return NetworkResult.HttpError(404, "Không tìm thấy lớp với mã này")
        }
        val course = Course(id = "c3", name = "Data Structures", code = "IT013IU", joinCode = code, isOwner = false)
        courses.update { it + course }
        return NetworkResult.Success(course)
    }

    override suspend fun getMembers(courseId: String): NetworkResult<List<CourseMember>> {
        val course = courses.value.firstOrNull { it.id == courseId }
            ?: return NetworkResult.HttpError(404, "Không tìm thấy lớp")
        if (!course.isOwner) return NetworkResult.HttpError(403, "Chỉ lớp trưởng xem được")
        return NetworkResult.Success(
            listOf(
                CourseMember("u1", "Tú", "tu@example.com", isOwner = true, completedCount = 2, totalCount = 2),
                CourseMember("u2", "Khôi", "khoi@example.com", isOwner = false, completedCount = 1, totalCount = 2),
                CourseMember("u3", "Đăng", "dang@example.com", isOwner = false, completedCount = 0, totalCount = 2),
            ),
        )
    }

    override suspend fun refresh() = Unit

    companion object {
        const val JOINABLE_CODE = "DSA123"
    }
}
