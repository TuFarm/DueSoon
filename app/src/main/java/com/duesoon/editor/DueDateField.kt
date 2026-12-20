package com.duesoon.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.format.DateTimeFormatter

private val displayFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(DueSoonZone)

/** Chọn ngày rồi chọn giờ; chỉ cập nhật hạn sau khi người dùng xác nhận cả hai. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueDateField(
    dueAt: Instant?,
    onDueAtChange: (Instant) -> Unit,
    error: String?,
    warning: String?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    var showDate by rememberSaveable { mutableStateOf(false) }
    var pendingDate by rememberSaveable { mutableStateOf<Long?>(null) }
    val initial = (dueAt ?: Instant.now()).atZone(DueSoonZone)

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = dueAt?.let(displayFormatter::format).orEmpty(),
            onValueChange = {},
            label = { Text("Hạn nộp *") },
            placeholder = { Text("Chọn ngày và giờ") },
            readOnly = true,
            enabled = enabled,
            isError = error != null,
            supportingText = if (error != null || warning != null) {
                { Text(error ?: warning.orEmpty()) }
            } else null,
            trailingIcon = { Icon(Icons.Default.DateRange, contentDescription = null) },
            modifier = Modifier.fillMaxWidth(),
        )
        // Lớp clickable toàn trường để bàn phím không bật lên.
        Box(Modifier.matchParentSize().clickable(enabled = enabled, onClickLabel = "Chọn hạn nộp") {
            showDate = true
        })
    }

    if (showDate) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = datePickerMillis(initial.toInstant())
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(enabled = picker.selectedDateMillis != null, onClick = {
                    pendingDate = picker.selectedDateMillis
                    showDate = false
                }) { Text("Tiếp tục") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Hủy") } },
        ) {
            // Dialog có thể cuộn được cả khi xoay ngang.
            Column(Modifier.heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.7f).dp)
                .verticalScroll(rememberScrollState())) {
                DatePicker(state = picker, showModeToggle = true)
            }
        }
    }

    pendingDate?.let { dateMillis ->
        AssignmentTimeDialog(
            title = "Chọn giờ nộp",
            hour = initial.hour,
            minute = initial.minute,
            onDismiss = { pendingDate = null },
            onConfirm = { hour, minute ->
                onDueAtChange(deadlineFromPicker(dateMillis, hour, minute))
                pendingDate = null
            },
        )
    }
}

/** Hộp chọn giờ dùng chung cho editor và settings, dùng TimeInput khi màn hình thấp. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignmentTimeDialog(
    title: String,
    hour: Int,
    minute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
) {
    val time = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(top = 8.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                if (LocalConfiguration.current.screenHeightDp < 600) TimeInput(state = time)
                else TimePicker(state = time)
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(time.hour, time.minute) }) { Text("Xác nhận") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } },
    )
}
