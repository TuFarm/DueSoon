package com.duesoon.assignments

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.duesoon.R
import com.duesoon.data.model.Assignment
import com.duesoon.ui.theme.DueSoonTheme
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Múi giờ hiển thị hạn nộp trên thẻ bài tập. */
val AssignmentDisplayZone: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")

private val SameYearDeadlineFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM HH:mm", Locale.ROOT)

private val FullYearDeadlineFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.ROOT)

/** Mức độ khẩn cấp của hạn nộp để chọn màu chữ theo MaterialTheme. */
enum class DueUrgency {
    NORMAL,
    DUE_SOON,
    OVERDUE,
    COMPLETED,
}

/** Dữ liệu đếm ngược thuần (không phụ thuộc Context/Compose) để dễ viết unit test. */
sealed interface DueCountdown {
    data object Completed : DueCountdown
    data object Overdue : DueCountdown
    data class InMinutes(val minutes: Long) : DueCountdown
    data class InHours(val hours: Long) : DueCountdown
    data class InDays(val days: Long) : DueCountdown
}

/** Kết quả tính toán hiển thị hạn nộp cho một bài tập tại thời điểm [now]. */
@Immutable
data class DueDisplayInfo(
    val urgency: DueUrgency,
    val countdown: DueCountdown,
    val formattedDeadline: String,
)

/**
 * Hàm thuần tính mức độ khẩn cấp, thời gian còn lại và chuỗi ngày giờ theo múi giờ [zone].
 */
fun resolveDueDisplay(
    dueAt: Instant,
    completed: Boolean,
    now: Instant,
    zone: ZoneId = AssignmentDisplayZone,
): DueDisplayInfo {
    val localDue = dueAt.atZone(zone)
    val localNow = now.atZone(zone)
    val formatter = if (localDue.year == localNow.year) {
        SameYearDeadlineFormatter
    } else {
        FullYearDeadlineFormatter
    }
    val formattedDeadline = localDue.format(formatter)

    if (completed) {
        return DueDisplayInfo(
            urgency = DueUrgency.COMPLETED,
            countdown = DueCountdown.Completed,
            formattedDeadline = formattedDeadline,
        )
    }

    if (dueAt.isBefore(now)) {
        return DueDisplayInfo(
            urgency = DueUrgency.OVERDUE,
            countdown = DueCountdown.Overdue,
            formattedDeadline = formattedDeadline,
        )
    }

    val remaining = Duration.between(now, dueAt)
    return if (remaining <= Duration.ofHours(24)) {
        val countdown = if (remaining < Duration.ofHours(1)) {
            DueCountdown.InMinutes(maxOf(1L, remaining.toMinutes()))
        } else {
            DueCountdown.InHours(remaining.toHours())
        }
        DueDisplayInfo(
            urgency = DueUrgency.DUE_SOON,
            countdown = countdown,
            formattedDeadline = formattedDeadline,
        )
    } else {
        DueDisplayInfo(
            urgency = DueUrgency.NORMAL,
            countdown = DueCountdown.InDays(remaining.toDays()),
            formattedDeadline = formattedDeadline,
        )
    }
}

/**
 * Thẻ bài tập stateless hiển thị tiêu đề, môn/lớp, hạn nộp và ô đánh dấu hoàn thành.
 *
 * @param assignment dữ liệu bài tập cần hiển thị.
 * @param onToggleDone gọi khi người dùng bật/tắt ô hoàn thành.
 * @param onClick gọi khi người dùng bấm vào thẻ để xem chi tiết.
 * @param modifier tuỳ chỉnh bố cục bên ngoài thẻ.
 * @param selected `true` khi bài tập đang được chọn ở chế độ hai khung (landscape/tablet).
 * @param now mốc thời gian hiện tại (truyền cố định trong `@Preview` để giao diện ổn định).
 */
@Composable
fun AssignmentCard(
    assignment: Assignment,
    onToggleDone: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    now: Instant = Instant.now(),
) {
    val dueInfo = remember(assignment.dueAt, assignment.completed, now) {
        resolveDueDisplay(
            dueAt = assignment.dueAt,
            completed = assignment.completed,
            now = now,
        )
    }
    val dueText = when (val countdown = dueInfo.countdown) {
        DueCountdown.Completed -> stringResource(
            R.string.assignment_completed_at,
            dueInfo.formattedDeadline,
        )
        DueCountdown.Overdue -> stringResource(
            R.string.assignment_overdue_at,
            dueInfo.formattedDeadline,
        )
        is DueCountdown.InMinutes -> stringResource(
            R.string.assignment_due_in_minutes,
            countdown.minutes,
            dueInfo.formattedDeadline,
        )
        is DueCountdown.InHours -> stringResource(
            R.string.assignment_due_in_hours,
            countdown.hours,
            dueInfo.formattedDeadline,
        )
        is DueCountdown.InDays -> stringResource(
            R.string.assignment_due_in_days,
            countdown.days,
            dueInfo.formattedDeadline,
        )
    }
    val dueColor = when (dueInfo.urgency) {
        DueUrgency.OVERDUE -> MaterialTheme.colorScheme.error
        DueUrgency.DUE_SOON -> MaterialTheme.colorScheme.tertiary
        DueUrgency.NORMAL, DueUrgency.COMPLETED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val courseLabel = assignment.courseName
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: stringResource(R.string.assignment_personal)

    val cardColors = if (selected) {
        CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
        )
    } else if (dueInfo.urgency == DueUrgency.DUE_SOON) {
        CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        )
    } else {
        CardDefaults.outlinedCardColors()
    }
    val cardBorder = if (selected) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    OutlinedCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = cardColors,
        border = cardBorder,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = assignment.completed,
                onCheckedChange = onToggleDone,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = assignment.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (assignment.completed) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textDecoration = if (assignment.completed) {
                        TextDecoration.LineThrough
                    } else {
                        TextDecoration.None
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = courseLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (assignment.completed) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = dueText,
                    style = MaterialTheme.typography.bodySmall,
                    color = dueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private val PreviewNow: Instant = Instant.parse("2026-12-21T03:00:00Z") // 10:00 giờ Việt Nam

@Preview(name = "Normal (> 24h)", showBackground = true)
@Composable
private fun AssignmentCardNormalPreview() {
    DueSoonTheme {
        AssignmentCard(
            assignment = Assignment(
                id = "a3",
                title = "Báo cáo nhóm – bản nháp",
                dueAt = PreviewNow.plus(Duration.ofDays(2)),
                courseId = "c1",
                courseName = "IT133IU",
            ),
            onToggleDone = {},
            onClick = {},
            modifier = Modifier.padding(12.dp),
            now = PreviewNow,
        )
    }
}

@Preview(name = "Due Soon (<= 24h)", showBackground = true)
@Composable
private fun AssignmentCardDueSoonPreview() {
    DueSoonTheme {
        AssignmentCard(
            assignment = Assignment(
                id = "a1",
                title = "Lab 3 – Jetpack Compose",
                dueAt = PreviewNow.plus(Duration.ofHours(8)),
                courseId = "c1",
                courseName = "IT133IU",
            ),
            onToggleDone = {},
            onClick = {},
            modifier = Modifier.padding(12.dp),
            now = PreviewNow,
        )
    }
}

@Preview(name = "Overdue", showBackground = true)
@Composable
private fun AssignmentCardOverduePreview() {
    DueSoonTheme {
        AssignmentCard(
            assignment = Assignment(
                id = "a2",
                title = "Quiz Chương 4",
                dueAt = PreviewNow.minus(Duration.ofHours(11)),
                courseName = null,
            ),
            onToggleDone = {},
            onClick = {},
            modifier = Modifier.padding(12.dp),
            now = PreviewNow,
        )
    }
}

@Preview(name = "Completed", showBackground = true)
@Composable
private fun AssignmentCardCompletedPreview() {
    DueSoonTheme {
        AssignmentCard(
            assignment = Assignment(
                id = "a5",
                title = "Đọc chương 5",
                dueAt = PreviewNow.plus(Duration.ofHours(6)),
                courseName = "Kinh tế vi mô",
                completed = true,
            ),
            onToggleDone = {},
            onClick = {},
            modifier = Modifier.padding(12.dp),
            now = PreviewNow,
        )
    }
}
