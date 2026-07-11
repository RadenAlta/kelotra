package com.kelotra.app.presentation.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kelotra.app.core.date.KelotraDate
import com.kelotra.app.core.date.currentKelotraDate
import com.kelotra.app.core.date.dayOfWeekIndexMondayFirst
import com.kelotra.app.core.date.daysInMonth
import com.kelotra.app.core.date.displayDateValidationError
import com.kelotra.app.core.date.monthNameId
import com.kelotra.app.core.date.nextMonth
import com.kelotra.app.core.date.parseDisplayDate
import com.kelotra.app.core.date.parseDisplayDateToIso
import com.kelotra.app.core.date.previousMonth
import com.kelotra.app.presentation.theme.KelotraGreen
import com.kelotra.app.presentation.theme.KelotraMuted
import com.kelotra.app.presentation.theme.KelotraText

@Composable
fun KelotraDateField(
    label: String,
    displayValue: String,
    onDisplayValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    requiredMessage: String = "$label wajib diisi.",
    externalError: String? = null,
    onIsoValueChange: (String?) -> Unit = {},
) {
    var showCalendar by remember { mutableStateOf(false) }
    var validateManualInput by remember { mutableStateOf(false) }
    val localError = if (validateManualInput) {
        displayDateValidationError(displayValue, requiredMessage)
    } else {
        null
    }
    val visibleError = externalError ?: localError

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (visibleError != null) MaterialTheme.colorScheme.error else KelotraMuted,
        )
        OutlinedTextField(
            value = displayValue,
            onValueChange = { input ->
                val normalized = input.take(MAX_DISPLAY_DATE_LENGTH)
                onDisplayValueChange(normalized)
                onIsoValueChange(parseDisplayDateToIso(normalized))
            },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState ->
                    if (!focusState.isFocused && displayValue.isNotBlank()) {
                        validateManualInput = true
                    }
                },
            placeholder = { Text("dd-MM-yyyy") },
            trailingIcon = {
                IconButton(
                    onClick = { showCalendar = true },
                    enabled = enabled,
                ) {
                    CalendarGlyph(tint = if (enabled) KelotraGreen else KelotraMuted)
                }
            },
            isError = visibleError != null,
            supportingText = visibleError?.let { message -> { Text(message) } },
            enabled = enabled,
            singleLine = true,
        )
    }

    if (showCalendar) {
        KelotraCalendarDialog(
            initialDate = parseDisplayDate(displayValue) ?: currentKelotraDate(),
            onDismiss = { showCalendar = false },
            onDateSelected = { date ->
                val display = date.toDisplayString()
                validateManualInput = false
                onDisplayValueChange(display)
                onIsoValueChange(date.toIsoString())
                showCalendar = false
            },
        )
    }
}

@Composable
private fun KelotraCalendarDialog(
    initialDate: KelotraDate,
    onDismiss: () -> Unit,
    onDateSelected: (KelotraDate) -> Unit,
) {
    var activeYear by remember(initialDate) { mutableIntStateOf(initialDate.year) }
    var activeMonth by remember(initialDate) { mutableIntStateOf(initialDate.month) }
    var selectedDate by remember(initialDate) { mutableStateOf(initialDate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CalendarNavigationButton(pointsRight = false) {
                    val (year, month) = previousMonth(activeYear, activeMonth)
                    activeYear = year
                    activeMonth = month
                }
                Text(
                    text = "${monthNameId(activeMonth)} $activeYear",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = KelotraText,
                )
                CalendarNavigationButton(pointsRight = true) {
                    val (year, month) = nextMonth(activeYear, activeMonth)
                    activeYear = year
                    activeMonth = month
                }
            }
        },
        text = {
            CalendarMonthGrid(
                year = activeYear,
                month = activeMonth,
                selectedDate = selectedDate,
                onDaySelected = { day ->
                    selectedDate = KelotraDate(activeYear, activeMonth, day)
                },
            )
        },
        confirmButton = {
            Button(onClick = { onDateSelected(selectedDate) }) {
                Text("Pilih")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}

@Composable
private fun CalendarMonthGrid(
    year: Int,
    month: Int,
    selectedDate: KelotraDate,
    onDaySelected: (Int) -> Unit,
) {
    val weekdays = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    val firstDayOffset = dayOfWeekIndexMondayFirst(year, month, 1)
    val dayCount = daysInMonth(year, month)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdays.forEach { weekday ->
                Box(
                    modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = weekday,
                        style = MaterialTheme.typography.labelSmall,
                        color = KelotraMuted,
                    )
                }
            }
        }

        repeat(CALENDAR_ROW_COUNT) { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(DAYS_PER_WEEK) { column ->
                    val day = row * DAYS_PER_WEEK + column - firstDayOffset + 1
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (day in 1..dayCount) {
                            val selected =
                                selectedDate.year == year &&
                                    selectedDate.month == month &&
                                    selectedDate.day == day
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(
                                        color = if (selected) KelotraGreen else Color.Transparent,
                                        shape = CircleShape,
                                    )
                                    .clickable { onDaySelected(day) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = day.toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) Color.White else KelotraText,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                        } else {
                            Box(modifier = Modifier.size(36.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarNavigationButton(
    pointsRight: Boolean,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val startX = if (pointsRight) size.width * 0.35f else size.width * 0.65f
            val endX = if (pointsRight) size.width * 0.65f else size.width * 0.35f
            drawLine(
                color = KelotraGreen,
                start = Offset(startX, size.height * 0.2f),
                end = Offset(endX, size.height * 0.5f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = KelotraGreen,
                start = Offset(endX, size.height * 0.5f),
                end = Offset(startX, size.height * 0.8f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun CalendarGlyph(tint: Color) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(size.width * 0.14f, size.height * 0.22f),
            size = Size(size.width * 0.72f, size.height * 0.64f),
            cornerRadius = CornerRadius(2.dp.toPx()),
            style = stroke,
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.14f, size.height * 0.4f),
            end = Offset(size.width * 0.86f, size.height * 0.4f),
            strokeWidth = stroke.width,
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.34f, size.height * 0.12f),
            end = Offset(size.width * 0.34f, size.height * 0.3f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.66f, size.height * 0.12f),
            end = Offset(size.width * 0.66f, size.height * 0.3f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
    }
}

private const val MAX_DISPLAY_DATE_LENGTH = 10
private const val DAYS_PER_WEEK = 7
private const val CALENDAR_ROW_COUNT = 6
