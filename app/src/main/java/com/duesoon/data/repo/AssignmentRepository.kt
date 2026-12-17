package com.duesoon.data.repo

import com.duesoon.data.model.Assignment
import kotlinx.coroutines.flow.Flow

/**
 * Hợp đồng (contract) dữ liệu bài tập cho cả nhóm. ViewModel CHỈ phụ thuộc interface này.
 *
 * - Bản giả: [FakeAssignmentRepository] (dữ liệu mẫu, dùng ngay từ tuần 2).
 * - Bản thật (Trí – tuần 3): `AssignmentRepositoryImpl` offline-first: ghi vào Room với
 *   syncState = PENDING rồi xếp lịch SyncWorker. Đổi binding trong `di/RepositoryModule.kt`.
 *
 * Owner: Trí.
 */
interface AssignmentRepository {

    /** Toàn bộ bài tập chưa xoá (cá nhân + của các lớp đã tham gia), sắp theo hạn nộp. */
    fun observeAssignments(): Flow<List<Assignment>>

    /** Một bài tập theo id; phát `null` nếu không tồn tại hoặc đã bị xoá. */
    fun observeAssignment(id: String): Flow<Assignment?>

    /** Thêm mới hoặc cập nhật (upsert theo [Assignment.id]). */
    suspend fun save(assignment: Assignment)

    /** Đánh dấu hoàn thành / chưa hoàn thành cho người dùng hiện tại. */
    suspend fun setCompleted(id: String, completed: Boolean)

    /** Xoá mềm. */
    suspend fun delete(id: String)

    /** Yêu cầu đồng bộ ngay (dùng cho PullToRefresh). */
    suspend fun refresh()
}
