package com.duesoon.assignments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.duesoon.R
import com.duesoon.data.model.Course
import com.duesoon.ui.theme.DueSoonTheme

/**
 * Hàng chip cuộn ngang stateless gồm bộ lọc trạng thái hoàn thành và danh sách lớp học.
 * Bấm lại chip lớp đang chọn sẽ bỏ lọc lớp (quay về hiển thị mọi môn/lớp).
 */
@Composable
fun FilterRow(
    statusFilter: StatusFilter,
    selectedCourseId: String?,
    courses: List<Course>,
    onStatusChange: (StatusFilter) -> Unit,
    onCourseChange: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(
            items = StatusFilter.entries,
            key = { status -> "status_${status.name}" },
            contentType = { "status_chip" },
        ) { status ->
            val selected = statusFilter == status
            val labelRes = when (status) {
                StatusFilter.ALL -> R.string.assignment_filter_all
                StatusFilter.INCOMPLETE -> R.string.assignment_filter_incomplete
                StatusFilter.COMPLETED -> R.string.assignment_filter_completed
            }
            FilterChip(
                selected = selected,
                onClick = { onStatusChange(status) },
                label = { Text(stringResource(labelRes)) },
                leadingIcon = if (selected) {
                    {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    }
                } else {
                    null
                },
            )
        }

        if (courses.isNotEmpty()) {
            item(
                key = "course_divider",
                contentType = "divider",
            ) {
                VerticalDivider(modifier = Modifier.height(24.dp))
            }
            items(
                items = courses,
                key = { course -> "course_${course.id}" },
                contentType = { "course_chip" },
            ) { course ->
                val selected = selectedCourseId == course.id
                FilterChip(
                    selected = selected,
                    onClick = { onCourseChange(if (selected) null else course.id) },
                    label = { Text(course.code.ifBlank { course.name }) },
                    leadingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FilterRowPreview() {
    DueSoonTheme {
        FilterRow(
            statusFilter = StatusFilter.INCOMPLETE,
            selectedCourseId = "c1",
            courses = listOf(
                Course("c1", "Mobile App Development", "IT133IU", "MAD26A", isOwner = true),
                Course("c2", "Software Engineering", "IT076IU", "SE2026", isOwner = false),
            ),
            onStatusChange = {},
            onCourseChange = {},
        )
    }
}
