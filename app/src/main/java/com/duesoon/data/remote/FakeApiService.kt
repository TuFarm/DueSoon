package com.duesoon.data.remote

import com.duesoon.data.remote.dto.AssignmentDto
import com.duesoon.data.remote.dto.AssignmentUpsertRequest
import com.duesoon.data.remote.dto.CourseDto
import com.duesoon.data.remote.dto.CourseMemberDto
import com.duesoon.data.remote.dto.CreateCourseRequest
import com.duesoon.data.remote.dto.ErrorBody
import com.duesoon.data.remote.dto.JoinCourseRequest
import com.duesoon.data.remote.dto.LoginRequest
import com.duesoon.data.remote.dto.RegisterRequest
import com.duesoon.data.remote.dto.StatusRequest
import com.duesoon.data.remote.dto.TokenResponse
import com.duesoon.data.remote.dto.UserDto
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.security.MessageDigest
import java.time.Instant
import java.util.UUID

/**
 * API trong bộ nhớ cho test đồng bộ và bản debug -PuseFakeApi=true.
 * Có sẵn người dùng cho test repository. Đăng ký tài khoản thử trước khi đăng nhập từ UI.
 */
class FakeApiService(private val now: () -> Instant = Instant::now) : ApiService {
    private var user = UserDto(id(), "demo@example.com", "Demo")
    private val users = mutableMapOf(user.id to user)
    private val accounts = mutableMapOf<String, Pair<UserDto, ByteArray>>()
    private val assignments = mutableMapOf<String, AssignmentDto>()
    private val courses = mutableMapOf<String, CourseDto>()
    private val members = mutableMapOf<String, MutableSet<String>>()
    private val completed = mutableSetOf<Pair<String, String>>()

    override suspend fun register(body: RegisterRequest): TokenResponse {
        val email = body.email.lowercase()
        if (email in accounts) fail(409, "Email đã được sử dụng")
        user = UserDto(id(), email, body.displayName)
        users[user.id] = user
        accounts[email] = user to fingerprint(body.password)
        return TokenResponse(id())
    }

    override suspend fun login(body: LoginRequest): TokenResponse {
        val account = accounts[body.email.lowercase()]
        if (account == null || !account.second.contentEquals(fingerprint(body.password))) {
            fail(401, "Email hoặc mật khẩu không đúng")
        }
        user = account.first
        return TokenResponse(id())
    }

    override suspend fun me() = user

    override suspend fun getAssignments(since: String?): List<AssignmentDto> {
        val after = since?.let(Instant::parse)
        return assignments.values.filter {
            canRead(it) && (after == null || Instant.parse(it.updatedAt) > after)
        }.map { it.copy(completed = it.id to user.id in completed) }
    }

    override suspend fun upsertAssignment(id: String, body: AssignmentUpsertRequest): AssignmentDto {
        val previous = assignments[id]
        if (previous != null && previous.ownerId != user.id) fail(403, "Không thể sửa bài này")
        body.courseId?.let { requireOwner(it) }
        val item = AssignmentDto(
            id = id, title = body.title, note = body.note, dueAt = body.dueAt,
            courseId = body.courseId, ownerId = user.id, updatedAt = body.updatedAt,
            completed = id to user.id in completed,
        )
        assignments[id] = item
        return item
    }

    override suspend fun deleteAssignment(id: String) {
        val item = assignments[id] ?: fail(404, "Không tìm thấy bài tập")
        if (item.ownerId != user.id) fail(403, "Không thể xoá bài này")
        assignments[id] = item.copy(deleted = true, updatedAt = now().toString())
    }

    override suspend fun updateStatus(id: String, body: StatusRequest) {
        val item = assignments[id]?.takeIf { canRead(it) && !it.deleted }
            ?: fail(404, "Không tìm thấy bài tập")
        if (body.completed) completed.add(id to user.id) else completed.remove(id to user.id)
        assignments[id] = item.copy(updatedAt = body.updatedAt)
    }

    override suspend fun createCourse(body: CreateCourseRequest): CourseDto {
        val code = generateSequence { id().take(6).uppercase() }
            .first { code -> courses.values.none { it.joinCode == code } }
        val course = CourseDto(id(), body.name, body.code, code, isOwner = true)
        courses[course.id] = course
        members[course.id] = linkedSetOf(user.id)
        return course
    }

    override suspend fun joinCourse(body: JoinCourseRequest): CourseDto {
        val course = courses.values.find { it.joinCode == body.joinCode }
            ?: fail(404, "Mã lớp không đúng")
        if (!members.getValue(course.id).add(user.id)) fail(409, "Bạn đã tham gia lớp này")
        return course.copy(isOwner = false)
    }

    override suspend fun getCourses() = courses.values
        .filter { user.id in members.getValue(it.id) }
        .map { it.copy(isOwner = members.getValue(it.id).first() == user.id) }

    override suspend fun getMembers(courseId: String): List<CourseMemberDto> {
        requireOwner(courseId)
        val items = assignments.values.filter { it.courseId == courseId && !it.deleted }
        return members.getValue(courseId).map { memberId ->
            val member = users.getValue(memberId)
            CourseMemberDto(
                member.id, member.displayName, member.email,
                role = if (memberId == user.id) "OWNER" else "MEMBER",
                completedCount = items.count { it.id to memberId in completed },
                totalCount = items.size,
            )
        }
    }

    private fun requireOwner(courseId: String) {
        val owner = members[courseId]?.first() ?: fail(404, "Không tìm thấy lớp")
        if (owner != user.id) fail(403, "Chỉ chủ lớp có quyền thực hiện")
    }

    private fun canRead(item: AssignmentDto) = item.ownerId == user.id ||
        item.courseId?.let { user.id in members.getValue(it) } == true

    private fun id() = UUID.randomUUID().toString()

    private fun fingerprint(value: String) =
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray())

    private fun fail(code: Int, message: String): Nothing {
        val json = apiJson.encodeToString(ErrorBody(message))
        throw HttpException(Response.error<Unit>(code, json.toResponseBody("application/json".toMediaType())))
    }
}
