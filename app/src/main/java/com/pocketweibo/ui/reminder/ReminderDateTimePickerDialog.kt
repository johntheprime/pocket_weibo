package com.pocketweibo.ui.reminder

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pocketweibo.R
import com.pocketweibo.ui.components.PocketTimePickerDialog
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.theme.WeiboOrange
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields

/**
 * Unified custom reminder date & time picker: quick day chips, a month calendar, a tappable
 * clock time and one confirm action. Replaces the old two-step system date → time dialogs.
 */
@Composable
internal fun ReminderDateTimePickerDialog(
    initialFireAtMillis: Long,
    repeatLabel: String,
    onDismissRequest: () -> Unit,
    onConfirm: (fireAtMillis: Long) -> Unit
) {
    val context = LocalContext.current
    val zone = remember { ZoneId.systemDefault() }
    val nowMillis by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(15_000L)
            value = System.currentTimeMillis()
        }
    }

    val initialLocal = remember(initialFireAtMillis, zone) {
        reminderLocalDate(initialFireAtMillis, zone)
    }
    var selectedEpochDay by rememberSaveable { mutableLongStateOf(initialLocal.toEpochDay()) }
    var hour by rememberSaveable { mutableIntStateOf(reminderHour(initialFireAtMillis, zone)) }
    var minute by rememberSaveable { mutableIntStateOf(reminderMinute(initialFireAtMillis, zone)) }
    var displayedMonthIndex by rememberSaveable {
        mutableIntStateOf(initialLocal.year * 12 + initialLocal.monthValue - 1)
    }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    val today = reminderLocalDate(nowMillis, zone)
    val todayEpochDay = today.toEpochDay()
    val currentMonthIndex = today.year * 12 + today.monthValue - 1
    val displayedYear = displayedMonthIndex / 12
    val displayedMonth = displayedMonthIndex % 12 + 1
    val canGoPrevMonth = displayedMonthIndex > currentMonthIndex

    val locale = remember(context) { reminderLocale(context) }
    val firstDayOfWeek = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val cells = remember(displayedYear, displayedMonth, firstDayOfWeek) {
        buildReminderMonthCells(displayedYear, displayedMonth, firstDayOfWeek)
    }
    val weekdayHeaders = remember(context, firstDayOfWeek) {
        reminderWeekdayHeaders(context, firstDayOfWeek)
    }
    val monthTitle = remember(context, displayedYear, displayedMonth) {
        formatReminderMonth(context, displayedYear, displayedMonth)
    }
    val selectedDate = remember(selectedEpochDay) { LocalDate.ofEpochDay(selectedEpochDay) }
    val selectedMillis = remember(selectedEpochDay, hour, minute, zone) {
        dateTimeToEpochMillis(selectedEpochDay, hour, minute, zone)
    }
    val isFuture = isReminderFireTimeValid(selectedMillis, nowMillis)
    val selectedDateLabel = remember(context, selectedDate, selectedMillis, today.year) {
        formatReminderDate(context, selectedMillis, includeYear = selectedDate.year != today.year)
    }
    val timeText = formatReminderClock(context, hour, minute)
    val timeCd = stringResource(R.string.reminder_datetime_time_cd, timeText)

    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    val cardShape = RoundedCornerShape(18.dp)

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                WeiboTitleBar(
                    title = stringResource(R.string.reminder_datetime_title),
                    leftIcon = {
                        IconButton(onClick = onDismissRequest) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = stringResource(R.string.back_cd),
                                tint = WeiboOrange,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                )
                Divider(thickness = 0.5.dp)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Quick days
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val tomorrow = today.plusDays(1)
                        val nextWeek = today.plusDays(REMINDER_QUICK_WEEK_DAYS)
                        listOf(
                            R.string.reminder_datetime_quick_today to today,
                            R.string.reminder_datetime_quick_tomorrow to tomorrow,
                            R.string.reminder_datetime_quick_week to nextWeek
                        ).forEach { (labelRes, date) ->
                            val epochDay = date.toEpochDay()
                            QuickDayChip(
                                text = stringResource(labelRes),
                                selected = selectedEpochDay == epochDay,
                                onClick = {
                                    selectedEpochDay = epochDay
                                    displayedMonthIndex = date.year * 12 + date.monthValue - 1
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Calendar
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = cardShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { displayedMonthIndex -= 1 },
                                    enabled = canGoPrevMonth,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowLeft,
                                        contentDescription = stringResource(R.string.reminder_datetime_month_prev_cd),
                                        tint = if (canGoPrevMonth) WeiboOrange
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
                                    )
                                }
                                Text(
                                    text = monthTitle,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryText,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { displayedMonthIndex += 1 },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowRight,
                                        contentDescription = stringResource(R.string.reminder_datetime_month_next_cd),
                                        tint = WeiboOrange
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp)
                            ) {
                                weekdayHeaders.forEach { label ->
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = secondaryText,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                cells.chunked(7).forEach { week ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        week.forEach { cell ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(42.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                val day = cell.dayOfMonth
                                                val epochDay = cell.epochDay
                                                if (day != null && epochDay != null) {
                                                    val enabled = epochDay >= todayEpochDay
                                                    val selected = epochDay == selectedEpochDay
                                                    val isToday = epochDay == todayEpochDay
                                                    val cellMillis = remember(epochDay, zone) {
                                                        dateTimeToEpochMillis(epochDay, 12, 0, zone)
                                                    }
                                                    val dateCd = remember(context, cellMillis, today.year) {
                                                        formatReminderDate(
                                                            context,
                                                            cellMillis,
                                                            includeYear = LocalDate.ofEpochDay(epochDay).year != today.year
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                when {
                                                                    selected -> WeiboOrange
                                                                    isToday -> WeiboOrange.copy(alpha = 0.10f)
                                                                    else -> Color.Transparent
                                                                }
                                                            )
                                                            .then(
                                                                if (isToday && !selected) {
                                                                    Modifier.border(
                                                                        width = 1.dp,
                                                                        color = WeiboOrange.copy(alpha = 0.45f),
                                                                        shape = CircleShape
                                                                    )
                                                                } else {
                                                                    Modifier
                                                                }
                                                            )
                                                            .semantics { contentDescription = dateCd }
                                                            .selectable(
                                                                selected = selected,
                                                                enabled = enabled,
                                                                role = Role.RadioButton,
                                                                onClick = { selectedEpochDay = epochDay }
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = day.toString(),
                                                            fontSize = 14.sp,
                                                            fontWeight = if (selected || isToday) {
                                                                FontWeight.SemiBold
                                                            } else {
                                                                FontWeight.Normal
                                                            },
                                                            color = when {
                                                                selected -> Color.White
                                                                !enabled -> primaryText.copy(alpha = 0.28f)
                                                                isToday -> WeiboOrange
                                                                else -> primaryText
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Time card
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .clickable { showTimePicker = true }
                            .semantics { contentDescription = timeCd },
                        shape = cardShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.reminder_datetime_time_label),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = secondaryText
                                )
                                Text(
                                    text = timeText,
                                    fontSize = 38.sp,
                                    lineHeight = 44.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryText,
                                    maxLines = 1,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.size(8.dp))
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(WeiboOrange.copy(alpha = 0.12f))
                                    .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = WeiboOrange,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(
                                    text = stringResource(R.string.schedule_time_change),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = WeiboOrange
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedDateLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = " · " + stringResource(R.string.reminder_datetime_repeat_summary, repeatLabel),
                            fontSize = 12.5.sp,
                            color = secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (!isFuture) {
                        Text(
                            text = stringResource(R.string.reminder_datetime_past_error),
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp
                ) {
                    Button(
                        onClick = { onConfirm(selectedMillis) },
                        enabled = isFuture,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WeiboOrange,
                            contentColor = Color.White,
                            disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.reminder_datetime_confirm),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showTimePicker) {
        PocketTimePickerDialog(
            title = stringResource(R.string.remind_selection_pick_time),
            initialHour = hour,
            initialMinute = minute,
            confirmLabel = stringResource(R.string.schedule_time_confirm),
            onDismissRequest = { showTimePicker = false },
            onConfirm = { newHour, newMinute ->
                hour = newHour
                minute = newMinute
                showTimePicker = false
            }
        )
    }
}

@Composable
private fun QuickDayChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (selected) WeiboOrange.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
            )
            .border(
                width = 1.dp,
                color = if (selected) WeiboOrange
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                shape = shape
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) WeiboOrange else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun reminderHour(fireAtMillis: Long, zone: ZoneId): Int =
    java.time.Instant.ofEpochMilli(fireAtMillis).atZone(zone).hour

private fun reminderMinute(fireAtMillis: Long, zone: ZoneId): Int =
    java.time.Instant.ofEpochMilli(fireAtMillis).atZone(zone).minute
