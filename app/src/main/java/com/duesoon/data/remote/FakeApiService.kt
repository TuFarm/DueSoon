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
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeParseException
import java.util.UUID

/**
 * API trong bộ nhớ cho test đồng bộ và bản debug -PuseFakeApi=true.
 * Đăng ký tài khoản thử trước khi đăng nhập. Giờ máy chỉ dùng để phân xử xung đột,
 * còn giờ server dùng cho truy vấn since và mốc đồng bộ của từng người.
 */
class FakeApiService(private val now: () -> Instant = Instant::now) : ApiService {
    private var signedIn: UserDto? = null
    private val user: UserDto get() = signedIn ?: fail(401, "Cần đăng nhập")
    private val users = mutableMapOf<String, UserDto>()
    private val accounts = mutableMapOf<String, Pair<UserDto, ByteArray>>()

    private data class Assignment(
        val body: AssignmentUpsertRequest,
        val ownerId: String,
        val editedAt: Instant,
        val changedAt: Instant,
        val deleted: Boolean = false,
    )

    private data class Status(val completed: Boolean, val editedAt: Instant, val changedAt: Instant)

    private val assignments = mutableMapOf<String, Assignment>()
    private val courses = mutableMapOf<String, CourseDto>()
    // Giữ thứ tự tham gia, chủ lớp luôn là người đầu tiên.
    private val members = mutableMapOf<String, MutableMap<String, Instant>>()
    private val statuses = mutableMapOf<Pair<String, String>, Status>()

    override suspend fun register(body: RegisterRequest): TokenResponse {
        val email = emailKey(body.email)
        if (body.displayName.isBlank() || body.displayName.length > 100 ||
            body.password.codePointCount(0, body.password.length) < 6 || body.password.toByteArray().size > 72
        ) fail(422, "Tên hiển thị hoặc mật khẩu không hợp lệ")
        if (email in accounts) fail(409, "Email đã được sử dụng")
        signedIn = UserDto(id(), email, body.displayName.trim())
        users[user.id] = user
        accounts[email] = user to fingerprint(body.password)
        return TokenResponse(id())
    }

    override suspend fun login(body: LoginRequest): TokenResponse {
        val account = accounts[emailKey(body.email)]
        if (account == null || !account.second.contentEquals(fingerprint(body.password))) {
            fail(401, "Email hoặc mật khẩu không đúng")
        }
        signedIn = account.first
        return TokenResponse(id())
    }

    override suspend fun me() = user

    override suspend fun getAssignments(since: String?): List<AssignmentDto> {
        val caller = user.id
        val after = since?.let(::timestamp)
        return assignments.entries.sortedBy { it.value.changedAt }.mapNotNull { (id, item) ->
            if (!item.canRead(caller)) return@mapNotNull null
            val latest = item.lastChangeFor(id, caller)
            if (after == null || latest > after) item.forUser(id, caller, latest) else null
        }
    }

    override suspend fun upsertAssignment(id: String, body: AssignmentUpsertRequest): AssignmentDto {
        val caller = user.id
        val key = assignmentKey(id)
        val edit = timestamp(body.updatedAt)
        val due = timestamp(body.dueAt)
        if (body.title.length !in 1..100) fail(422, "Tiêu đề không hợp lệ")
        val previous = assignments[key]
        val courseId = if (previous == null) body.courseId else previous.body.courseId
        if (courseId != null) {
            requireOwner(courseId)
        } else if (previous != null && previous.ownerId != caller) {
            fail(403, "Không thể sửa bài này")
        }

        if (previous == null || edit > previous.editedAt) {
            assignments[key] = Assignment(
                body.copy(courseId = courseId, dueAt = due.toString()), caller, edit, now(),
            )
        }
        return assignments.getValue(key).forUser(key, caller)
    }

    override suspend fun deleteAssignment(id: String) {
        val key = assignmentKey(id)
        val caller = user.id
        val item = assignments[key]?.takeUnless { it.deleted } ?: return
        if (item.ownerId != caller) fail(403, "Không thể xoá bài này")
        val deletedAt = now()
        assignments[key] = item.copy(deleted = true, editedAt = deletedAt, changedAt = deletedAt)
    }

    override suspend fun updateStatus(id: String, body: StatusRequest) {
        val key = assignmentKey(id)
        val edit = timestamp(body.updatedAt)
        val item = assignments[key]?.takeIf { it.canRead(user.id) }
            ?: fail(404, "Không tìm thấy bài tập")
        if (item.deleted) return
        val statusKey = key to user.id
        val previous = statuses[statusKey]
        if (previous == null || edit > previous.editedAt) {
            statuses[statusKey] = Status(body.completed, edit, now())
        }
    }

    override suspend fun createCourse(body: CreateCourseRequest): CourseDto {
        if (body.name.isBlank() || body.code.isBlank() || body.name.length > 100 || body.code.length > 20) {
            fail(422, "Tên lớp hoặc mã môn học không hợp lệ")
        }
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        val code = generateSequence {
            buildString { repeat(6) { append(alphabet.random()) } }
        }
            .first { code -> courses.values.none { it.joinCode == code } }
        val course = CourseDto(id(), body.name.trim(), body.code.trim(), code, isOwner = true)
        val ownerId = user.id
        courses[course.id] = course
        members[course.id] = linkedMapOf(ownerId to now())
        return course
    }

    override suspend fun joinCourse(body: JoinCourseRequest): CourseDto {
        if (body.joinCode.length != 6) fail(422, "Mã tham gia phải có 6 ký tự")
        val course = courses.values.find { it.joinCode.equals(body.joinCode, ignoreCase = true) }
            ?: fail(404, "Mã lớp không đúng")
        val roster = members.getValue(course.id)
        if (user.id in roster) fail(409, "Bạn đã tham gia lớp này")
        roster[user.id] = now()
        return course.copy(isOwner = false)
    }

    override suspend fun getCourses(): List<CourseDto> {
        val caller = user.id
        return courses.values
            .filter { caller in members.getValue(it.id) }
            .sortedBy { members.getValue(it.id).getValue(caller) }
            .map { it.copy(isOwner = members.getValue(it.id).keys.first() == caller) }
    }

    override suspend fun getMembers(courseId: String): List<CourseMemberDto> {
        requireOwner(courseId)
        val items = assignments.filterValues { it.body.courseId == courseId && !it.deleted }.keys
        return members.getValue(courseId).keys.map { memberId ->
            val member = users.getValue(memberId)
            CourseMemberDto(
                member.id, member.displayName, member.email,
                role = if (memberId == user.id) "OWNER" else "MEMBER",
                completedCount = items.count { statuses[it to memberId]?.completed == true },
                totalCount = items.size,
            )
        }
    }

    private fun requireOwner(courseId: String) {
        val owner = members[courseId]?.keys?.first() ?: fail(404, "Không tìm thấy lớp")
        if (owner != user.id) fail(403, "Chỉ chủ lớp có quyền thực hiện")
    }

    private fun Assignment.canRead(caller: String) =
        body.courseId?.let { caller in members.getValue(it) } ?: (ownerId == caller)

    private fun Assignment.lastChangeFor(id: String, caller: String): Instant {
        val status = statuses[id to caller]
        val joinedAt = body.courseId?.let { members.getValue(it)[caller] }
        return maxOf(changedAt, status?.changedAt ?: changedAt, joinedAt ?: changedAt)
    }

    private fun Assignment.forUser(
        id: String,
        caller: String,
        latest: Instant = lastChangeFor(id, caller),
    ): AssignmentDto {
        return AssignmentDto(
            id = id, title = body.title, note = body.note, dueAt = body.dueAt,
            courseId = body.courseId, ownerId = ownerId, updatedAt = latest.toString(),
            completed = statuses[id to caller]?.completed == true, deleted = deleted,
        )
    }

    private fun assignmentKey(value: String): String {
        if (!uuidPattern.matches(value)) fail(422, "ID bài tập phải là UUID")
        return value.lowercase()
    }

    private fun timestamp(value: String): Instant = try {
        LocalDateTime.parse(value).toInstant(ZoneOffset.UTC)
    } catch (_: DateTimeParseException) {
        try {
            Instant.parse(value)
        } catch (_: DateTimeParseException) {
            fail(422, "Thời gian không hợp lệ")
        }
    }

    private fun emailKey(value: String): String {
        val email = value.trim().lowercase()
        if (!emailPattern.matches(email)) fail(422, "Email không hợp lệ")
        return email
    }

    private val emailPattern = Regex("""[^@\s]+@[^@\s.]+(?:\.[^@\s.]+)+""")
    private val uuidPattern = Regex("(?i)[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}")

    private fun id() = UUID.randomUUID().toString()

    private fun fingerprint(value: String) =
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray())

    private fun fail(code: Int, message: String): Nothing {
        val json = apiJson.encodeToString(ErrorBody(message))
        throw HttpException(Response.error<Unit>(code, json.toResponseBody("application/json".toMediaType())))
    }
}
