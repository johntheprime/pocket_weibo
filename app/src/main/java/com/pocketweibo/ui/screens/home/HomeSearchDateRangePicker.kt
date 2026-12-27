package com.pocketweibo.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pocketweibo.R
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.reminder.buildReminderMonthCells
import com.pocketweibo.ui.reminder.formatReminderMonth
import com.pocketweibo.ui.reminder.isChineseLocale
import com.pocketweibo.ui.reminder.isTraditionalChineseLocale
import com.pocketweibo.ui.reminder.reminderLocale
import com.pocketweibo.ui.reminder.reminderWeekdayHeaders
import com.pocketweibo.ui.theme.WeiboOrange
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields

internal const val SEARCH_FILTER_MIN_YEAR = 1900
private const val NO_DAY = Long.MIN_VALUE

internal enum class RangeDayRole { NONE, START, END, SINGLE, IN_RANGE }

internal fun rangeDayRole(
    epochDay: Long,
    startEpochDay: Long?,
    endEpochDay: Long?
): RangeDayRole {
    if (startEpochDay == null) return RangeDayRole.NONE
    val end = endEpochDay ?: return if (epochDay == startEpochDay) RangeDayRole.START else RangeDayRole.NONE
    val lo = minOf(startEpochDay, end)
    val hi = maxOf(startEpochDay, end)
    return when {
        epochDay == lo && epochDay == hi -> RangeDayRole.SINGLE
        epochDay == lo -> RangeDayRole.START
        epochDay == hi -> RangeDayRole.END
        epochDay in (lo + 1) until hi -> RangeDayRole.IN_RANGE
        else -> RangeDayRole.NONE
    }
}

/** Clamps a year/month jump to the supported past range (older than today, current month max). */
internal fun clampSearchMonthIndex(
    year: Int,
    month: Int,
    minYear: Int = SEARCH_FILTER_MIN_YEAR,
    maxYear: Int,
    maxMonth: Int
): Int {
    val safeMaxYear = maxOf(minYear, maxYear)
    val y = year.coerceIn(minYear, safeMaxYear)
    val maxM = if (y == safeMaxYear) maxMonth.coerceIn(1, 12) else 12
    val m = month.coerceIn(1, maxM)
    return y * 12 + m - 1
}

/**
 * Full-screen custom date range picker for home search: a scrollable year bar next to a month
 * calendar, range highlighting, and Chinese lunar day labels when the UI language is Chinese.
 */
@Composable
internal fun HomeSearchDateRangePickerDialog(
    initial: SearchDateRange,
    onDismissRequest: () -> Unit,
    onConfirm: (SearchDateRange.Custom) -> Unit
) {
    val context = LocalContext.current
    val locale = remember(context) { reminderLocale(context) }
    val firstDayOfWeek = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val weekdayHeaders = remember(context, firstDayOfWeek) {
        reminderWeekdayHeaders(context, firstDayOfWeek)
    }
    val showLunar = remember(locale) { isChineseLocale(locale) }
    val traditionalLunar = remember(locale) { isTraditionalChineseLocale(locale) }
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now() }
    val todayEpochDay = today.toEpochDay()
    val initialCustom = initial as? SearchDateRange.Custom

    var startEpochDay by rememberSaveable {
        mutableLongStateOf(initialCustom?.startDay?.toEpochDay() ?: NO_DAY)
    }
    var endEpochDay by rememberSaveable {
        mutableLongStateOf(initialCustom?.endDay?.toEpochDay() ?: NO_DAY)
    }
    val initialAnchor = initialCustom?.startDay ?: today
    var displayedMonthIndex by rememberSaveable {
        mutableIntStateOf(initialAnchor.year * 12 + initialAnchor.monthValue - 1)
    }

    val minMonthIndex = SEARCH_FILTER_MIN_YEAR * 12
    val maxMonthIndex = today.year * 12 + today.monthValue - 1
    val safeMonthIndex = displayedMonthIndex.coerceIn(minMonthIndex, maxMonthIndex)
    val displayedYear = safeMonthIndex / 12
    val displayedMonth = safeMonthIndex % 12 + 1
    val cells = remember(displayedYear, displayedMonth, firstDayOfWeek) {
        buildReminderMonthCells(displayedYear, displayedMonth, firstDayOfWeek)
    }
    val monthTitle = remember(context, displayedYear, displayedMonth) {
        formatReminderMonth(context, displayedYear, displayedMonth)
    }
    val years = remember(today.year) {
        (today.year downTo SEARCH_FILTER_MIN_YEAR).toList()
    }
    val yearListState = rememberLazyListState(
        initialFirstVisibleItemIndex = (today.year - initialAnchor.year - 1)
            .coerceIn(0, years.lastIndex)
    )
    LaunchedEffect(displayedYear) {
        val index = (today.year - displayedYear).coerceIn(0, years.lastIndex)
        if (yearListState.layoutInfo.visibleItemsInfo.none { it.index == index }) {
            yearListState.animateScrollToItem((index - 1).coerceAtLeast(0))
        }
    }

    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    val startDay = remember(startEpochDay) {
        startEpochDay.takeIf { it != NO_DAY }?.let(LocalDate::ofEpochDay)
    }
    val endDay = remember(endEpochDay) {
        endEpochDay.takeIf { it != NO_DAY }?.let(LocalDate::ofEpochDay)
    }
    val cellHeight = if (showLunar) 52.dp else 42.dp
    val yearBarHeight = cellHeight * 6 + 88.dp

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
                    title = stringResource(R.string.home_search_range_custom),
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
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SearchRangeSummaryCard(
                        startDay = startDay,
                        endDay = endDay,
                        zone = zone,
                        primaryText = primaryText,
                        secondaryText = secondaryText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            modifier = Modifier
                                .width(76.dp)
                                .height(yearBarHeight),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            LazyColumn(
                                state = yearListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                items(years, key = { it }) { year ->
                                    val selected = year == displayedYear
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp)
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (selected) WeiboOrange.copy(alpha = 0.14f)
                                                else Color.Transparent
                                            )
                                            .clickable(role = Role.RadioButton) {
                                                displayedMonthIndex = clampSearchMonthIndex(
                                                    year = year,
                                                    month = displayedMonth,
                                                    maxYear = today.year,
                                                    maxMonth = today.monthValue
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(R.string.reminder_datetime_year_label, year),
                                            fontSize = 14.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (selected) WeiboOrange else primaryText,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, end = 10.dp, top = 6.dp, bottom = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { displayedMonthIndex = (safeMonthIndex - 1).coerceAtLeast(minMonthIndex) },
                                        enabled = safeMonthIndex > minMonthIndex,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowLeft,
                                            contentDescription = stringResource(R.string.reminder_datetime_month_prev_cd),
                                            tint = if (safeMonthIndex > minMonthIndex) WeiboOrange
                                            else primaryText.copy(alpha = 0.22f)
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
                                        onClick = { displayedMonthIndex = (safeMonthIndex + 1).coerceAtMost(maxMonthIndex) },
                                        enabled = safeMonthIndex < maxMonthIndex,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowRight,
                                            contentDescription = stringResource(R.string.reminder_datetime_month_next_cd),
                                            tint = if (safeMonthIndex < maxMonthIndex) WeiboOrange
                                            else primaryText.copy(alpha = 0.22f)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp)
                                ) {
                                    weekdayHeaders.forEach { label ->
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            lineHeight = 14.sp,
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
                                                val day = cell.dayOfMonth
                                                val epochDay = cell.epochDay
                                                if (day == null || epochDay == null) {
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(cellHeight)
                                                    )
                                                } else {
                                                    SearchRangeDayCell(
                                                        day = day,
                                                        epochDay = epochDay,
                                                        startEpochDay = startEpochDay.takeIf { it != NO_DAY },
                                                        endEpochDay = endEpochDay.takeIf { it != NO_DAY },
                                                        todayEpochDay = todayEpochDay,
                                                        todayYear = today.year,
                                                        showLunar = showLunar,
                                                        traditionalLunar = traditionalLunar,
                                                        cellHeight = cellHeight,
                                                        primaryText = primaryText,
                                                        secondaryText = secondaryText,
                                                        zone = zone,
                                                        onClick = {
                                                            val draft = SearchRangeDraft(
                                                                startDay = startDay,
                                                                endDay = endDay
                                                            ).tap(LocalDate.ofEpochDay(epochDay))
                                                            startEpochDay = draft.startDay?.toEpochDay() ?: NO_DAY
                                                            endEpochDay = draft.endDay?.toEpochDay() ?: NO_DAY
                                                        },
                                                        modifier = Modifier.weight(1f)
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

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp
                ) {
                    Button(
                        onClick = {
                            val range = SearchRangeDraft(startDay = startDay, endDay = endDay).toRange()
                            if (range != null) onConfirm(range)
                        },
                        enabled = startDay != null,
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
                            text = stringResource(R.string.home_search_range_apply),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

