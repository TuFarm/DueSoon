package com.duesoon.testutil

import com.duesoon.data.local.CourseDao
import com.duesoon.data.local.CourseEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory [CourseDao] for unit tests. */
class FakeCourseDao : CourseDao {
    private val rows = MutableStateFlow(emptyMap<String, CourseEntity>())

    override fun observeAll(): Flow<List<CourseEntity>> =
        rows.map { all -> all.values.sortedBy { it.name } }

    override suspend fun getById(id: String) = rows.value[id]

    override suspend fun upsertAll(items: List<CourseEntity>) =
        rows.update { all -> all + items.associateBy { it.id } }

    override suspend fun clear() {
        rows.value = emptyMap()
    }
}
