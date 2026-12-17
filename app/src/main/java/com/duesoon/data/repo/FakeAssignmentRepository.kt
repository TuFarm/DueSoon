package com.duesoon.data.repo

import com.duesoon.data.model.Assignment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bản giả lưu trong bộ nhớ, có sẵn dữ liệu mẫu đủ các trường hợp:
 * quá hạn, sắp đến hạn (< 24h), còn xa, đã hoàn thành, bài của lớp.
 *
 * Dùng để làm UI khi chưa có Room/server, và dùng lại trong unit test.
 */
@Singleton
class FakeAssignmentRepository @Inject constructor() : AssignmentRepository {

    private val items = MutableStateFlow(sampleAssignments())

    override fun observeAssignments(): Flow<List<Assignment>> =
        items.map { list -> list.sortedBy { it.dueAt } }

    override fun observeAssignment(id: String): Flow<Assignment?> =
        items.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun save(assignment: Assignment) {
        val updated = assignment.copy(updatedAt = Instant.now())
        items.update { list -> list.filterNot { it.id == assignment.id } + updated }
    }

    override suspend fun setCompleted(id: String, completed: Boolean) {
        items.update { list ->
            list.map { if (it.id == id) it.copy(completed = completed, updatedAt = Instant.now()) else it }
        }
    }

    override suspend fun delete(id: String) {
        items.update { list -> list.filterNot { it.id == id } }
    }

    override suspend fun refresh() = Unit

    companion object {
        /** Dữ liệu mẫu, thời gian tính tương đối so với [now]. */
        fun sampleAssignments(now: Instant = Instant.now()): List<Assignment> = listOf(
            Assignment(
                id = "a1", title = "Lab 3 – Jetpack Compose", note = "Nộp trên Blackboard",
                dueAt = now.plus(Duration.ofHours(10)), courseId = "c1", courseName = "IT133IU",
            ),
            Assignment(
                id = "a2", title = "Quiz Chương 4", dueAt = now.minus(Duration.ofDays(1)),
                courseName = "Xác suất thống kê",
            ),
            Assignment(
                id = "a3", title = "Báo cáo nhóm – bản nháp", note = "Gửi thầy góp ý",
                dueAt = now.plus(Duration.ofDays(3)), courseId = "c1", courseName = "IT133IU",
            ),
            Assignment(
                id = "a4", title = "Bài tập lớn – Database design",
                dueAt = now.plus(Duration.ofDays(7)), courseName = "Database",
            ),
            Assignment(
                id = "a5", title = "Đọc chương 5", dueAt = now.plus(Duration.ofHours(20)),
                courseName = "Kinh tế vi mô", completed = true,
            ),
            Assignment(
                id = "a6", title = "Presentation slides", dueAt = now.plus(Duration.ofDays(14)),
                courseName = "Kỹ năng mềm",
            ),
        )
    }
}
