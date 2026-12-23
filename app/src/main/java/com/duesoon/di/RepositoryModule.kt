package com.duesoon.di

import com.duesoon.data.repo.AssignmentRepository
import com.duesoon.data.repo.CourseRepository
import com.duesoon.data.repo.AssignmentRepositoryImpl
import com.duesoon.data.repo.CourseRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds the repository implementations; ViewModels only know the interfaces. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAssignmentRepository(impl: AssignmentRepositoryImpl): AssignmentRepository

    @Binds
    @Singleton
    abstract fun bindCourseRepository(impl: CourseRepositoryImpl): CourseRepository
}
