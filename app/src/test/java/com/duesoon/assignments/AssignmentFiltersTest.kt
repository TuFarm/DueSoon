package com.duesoon.assignments

import com.duesoon.data.model.Assignment
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant

class AssignmentFiltersTest {

    private val baseTime: Instant = Instant.parse("2026-12-21T00:00:00Z")

    private val sampleList = listOf(
        Assignment(
            id = "a1",
            title = "Báo cáo nhóm – bản nháp",
            dueAt = baseTime.plus(Duration.ofDays(3)),
            courseId = "c1",
            completed = false,
        ),
        Assignment(
            id = "a2",
            title = "Lab 3 – Jetpack Compose",
            dueAt = baseTime.plus(Duration.ofHours(10)),
            courseId = "c1",
            completed = false,
        ),
        Assignment(
            id = "a3",
            title = "Đọc chương 5",
            dueAt = baseTime.plus(Duration.ofHours(20)),
            courseId = "c2",
            completed = true,
        ),
        Assignment(
            id = "a4",
            title = "Quiz Chương 4",
            dueAt = baseTime.minus(Duration.ofDays(1)),
            courseId = null,
            completed = false,
        ),
    )

    @Test
    fun `status filter INCOMPLETE returns only incomplete items and COMPLETED returns completed items`() {
        val incomplete = filterAssignments(
            list = sampleList,
            query = "",
            courseId = null,
            status = StatusFilter.INCOMPLETE,
        )
        assertEquals(listOf("a4", "a2", "a1"), incomplete.map { it.id })

        val completed = filterAssignments(
            list = sampleList,
            query = "",
            courseId = null,
            status = StatusFilter.COMPLETED,
        )
        assertEquals(listOf("a3"), completed.map { it.id })
    }

    @Test
    fun `query search matches title ignoring case and surrounding whitespace`() {
        val result = filterAssignments(
            list = sampleList,
            query = "  chương  ",
            courseId = null,
            status = StatusFilter.ALL,
        )

        assertEquals(listOf("a4", "a3"), result.map { it.id })
    }

    @Test
    fun `courseId filter keeps only assignments of that course`() {
        val result = filterAssignments(
            list = sampleList,
            query = "",
            courseId = "c1",
            status = StatusFilter.ALL,
        )

        assertEquals(listOf("a2", "a1"), result.map { it.id })
    }

    @Test
    fun `results are sorted by dueAt ascending even when input is unsorted`() {
        val result = filterAssignments(
            list = sampleList,
            query = "",
            courseId = null,
            status = StatusFilter.ALL,
        )

        assertEquals(listOf("a4", "a2", "a3", "a1"), result.map { it.id })
    }
}
