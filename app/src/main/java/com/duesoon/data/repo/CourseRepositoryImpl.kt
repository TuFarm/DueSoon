package com.duesoon.data.repo

import com.duesoon.data.local.CourseDao
import com.duesoon.data.local.toModel
import com.duesoon.data.model.Course
import com.duesoon.data.model.CourseMember
import com.duesoon.data.remote.ApiService
import com.duesoon.data.remote.NetworkResult
import com.duesoon.data.remote.dto.CourseDto
import com.duesoon.data.remote.dto.CreateCourseRequest
import com.duesoon.data.remote.dto.JoinCourseRequest
import com.duesoon.data.remote.safeApiCall
import com.duesoon.sync.SyncScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Course calls go to the server first; successful results are cached in Room. */
@Singleton
class CourseRepositoryImpl @Inject constructor(
    private val api: ApiService,
    private val courses: CourseDao,
    private val scheduler: SyncScheduler,
) : CourseRepository {

    override fun observeCourses(): Flow<List<Course>> =
        courses.observeAll().map { list -> list.map { it.toModel() } }

    override suspend fun createCourse(name: String, code: String): NetworkResult<Course> =
        store(safeApiCall { api.createCourse(CreateCourseRequest(name, code)) })

    override suspend fun joinCourse(joinCode: String): NetworkResult<Course> {
        val result = store(safeApiCall { api.joinCourse(JoinCourseRequest(joinCode)) })
        // The class's existing assignments only arrive with the next pull.
        if (result is NetworkResult.Success) scheduler.syncNow()
        return result
    }

    override suspend fun getMembers(courseId: String): NetworkResult<List<CourseMember>> =
        safeApiCall {
            api.getMembers(courseId).map {
                CourseMember(
                    userId = it.userId,
                    displayName = it.displayName,
                    email = it.email,
                    isOwner = it.role == "OWNER",
                    completedCount = it.completedCount,
                    totalCount = it.totalCount,
                )
            }
        }

    /** Network errors are ignored: the UI keeps showing the list cached in Room. */
    override suspend fun refresh() {
        val result = safeApiCall { api.getCourses() }
        if (result is NetworkResult.Success) {
            courses.replaceAll(result.data.map { it.toEntity() })
        }
    }

    private suspend fun store(result: NetworkResult<CourseDto>): NetworkResult<Course> =
        when (result) {
            is NetworkResult.Success -> {
                val entity = result.data.toEntity()
                courses.upsertAll(listOf(entity))
                NetworkResult.Success(entity.toModel())
            }
            is NetworkResult.HttpError -> result
            is NetworkResult.NoInternet -> result
            is NetworkResult.Timeout -> result
            is NetworkResult.Unknown -> result
        }
}
