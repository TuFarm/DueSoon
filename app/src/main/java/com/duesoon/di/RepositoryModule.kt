package com.duesoon.di

import com.duesoon.data.repo.AssignmentRepository
import com.duesoon.data.repo.CourseRepository
import com.duesoon.data.repo.FakeAssignmentRepository
import com.duesoon.data.repo.FakeCourseRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Chọn bản cài đặt Repository cho toàn app.
 *
 * Hiện đang dùng bản Fake (dữ liệu mẫu) để Khôi, Đăng, Bảo làm UI ngay.
 * Trí – tuần 3: đổi sang `AssignmentRepositoryImpl` / `CourseRepositoryImpl` tại đây.
 * Không màn hình nào phải sửa code khi đổi, vì ViewModel chỉ biết interface.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAssignmentRepository(impl: FakeAssignmentRepository): AssignmentRepository

    @Binds
    @Singleton
    abstract fun bindCourseRepository(impl: FakeCourseRepository): CourseRepository
}
