package com.duesoon.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Cơ sở dữ liệu Room – nguồn dữ liệu duy nhất (single source of truth) cho UI.
 * Khi đổi schema: tăng [version] và viết Migration (hoặc fallbackToDestructiveMigration khi dev).
 * Owner: Trí.
 */
@Database(
    entities = [AssignmentEntity::class, CourseEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun assignmentDao(): AssignmentDao
    abstract fun courseDao(): CourseDao

    companion object {
        const val NAME = "duesoon.db"
    }
}
