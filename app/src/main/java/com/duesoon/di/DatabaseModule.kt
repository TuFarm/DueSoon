package com.duesoon.di

import android.content.Context
import androidx.room.Room
import com.duesoon.data.local.AppDatabase
import com.duesoon.data.local.AssignmentDao
import com.duesoon.data.local.CourseDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Cung cấp Room database và các DAO. Owner: Trí. */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME).build()

    @Provides
    fun provideAssignmentDao(db: AppDatabase): AssignmentDao = db.assignmentDao()

    @Provides
    fun provideCourseDao(db: AppDatabase): CourseDao = db.courseDao()
}
