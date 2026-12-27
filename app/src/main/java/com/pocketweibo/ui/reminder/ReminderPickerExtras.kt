package com.pocketweibo.ui.reminder

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.ui.theme.WeiboOrange
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull

/**
 * Inline hour/minute snap-wheel selector at the bottom of the custom date picker.
 * Directly scrollable and tappable with no secondary popup, per the original design requirement.
 */
@Composable
internal fun ReminderInlineTimeSelector(
    hour: Int,
    minute: Int,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    val cardShape = RoundedCornerShape(18.dp)
    val wheelItemHeight = 40.dp
    val wheelHeight = wheelItemHeight * 3

    Surface(
        modifier = modifier.fillMaxWidth(),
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
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.reminder_datetime_time_label),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = secondaryText,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatReminderClock(context, hour, minute),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WeiboOrange
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.reminder_datetime_hour_unit),
                        fontSize = 11.sp,
                        color = secondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(28.dp))
                    Text(
                        text = stringResource(R.string.reminder_datetime_minute_unit),
                        fontSize = 11.sp,
                        color = secondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Center selection band behind both wheels.
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .height(wheelItemHeight)
                            .clip(RoundedCornerShape(10.dp))
                            .background(WeiboOrange.copy(alpha = 0.10f))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WheelColumn(
                            value = hour,
                            values = (0..23).toList(),
                            itemHeight = wheelItemHeight,
                            height = wheelHeight,
                            onValueChange = onHourChange,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = ":",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(28.dp)
                        )
                        WheelColumn(
                            value = minute,
                            values = (0..59).toList(),
                            itemHeight = wheelItemHeight,
                            height = wheelHeight,
                            onValueChange = onMinuteChange,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WheelColumn(
    value: Int,
    values: List<Int>,
    itemHeight: Dp,
    height: Dp,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = values.indexOf(value).coerceAtLeast(0)
    )
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val density = LocalDensity.current
    val itemHeightPx = with(density) { itemHeight.toPx() }

    // External value changes (or tap) animate the wheel to center the requested value.
    LaunchedEffect(value, listState) {
        val targetIndex = values.indexOf(value)
        if (targetIndex >= 0 && !listState.isScrollInProgress) {
            if (listState.firstVisibleItemIndex != targetIndex ||
                listState.firstVisibleItemScrollOffset != 0
            ) {
                listState.animateScrollToItem(targetIndex)
            }
        }
    }

    // When a drag/fling finishes, report whichever value is closest to the center row.
    LaunchedEffect(listState, values, itemHeightPx) {
        snapshotFlow {
            if (listState.isScrollInProgress) {
                null
            } else {
                val n = listState.firstVisibleItemIndex
                val s = listState.firstVisibleItemScrollOffset
                val idx = (if (s > itemHeightPx / 2f) n + 1 else n).coerceIn(0, values.size - 1)
                values[idx]
            }
        }.distinctUntilChanged().filterNotNull().collect { settled ->
            onValueChange(settled)
        }
    }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        contentPadding = PaddingValues(vertical = itemHeight),
        modifier = modifier.height(height)
    ) {
        items(values, key = { it }) { item ->
            val selected = item == value
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.RadioButton) { onValueChange(item) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "%02d".format(item),
                    fontSize = if (selected) 20.sp else 17.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) WeiboOrange
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** Year/month jump dialog: scrollable year list beside a month grid for quick remote-year jumps. */
@Composable
internal fun ReminderMonthYearPickerDialog(
    initialYear: Int,
    initialMonth: Int,
    minYear: Int,
    minMonth: Int,
    maxYear: Int = 2100,
    onDismiss: () -> Unit,
    onSelect: (year: Int, month: Int) -> Unit
) {
    val context = LocalContext.current
    val safeMinYear = minOf(minYear, maxYear)
    var year by rememberSaveable { mutableIntStateOf(initialYear.coerceIn(safeMinYear, maxYear)) }
    val years = remember(safeMinYear, maxYear) { (safeMinYear..maxYear).toList() }
    val yearListState = rememberLazyListState(
        initialFirstVisibleItemIndex = (year - safeMinYear - 2).coerceAtLeast(0)
    )
    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    val monthNames = remember(context) {
        (1..12).map { formatReminderMonthShort(context, it) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.reminder_datetime_month_title_cd),
                color = primaryText,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                LazyColumn(
                    state = yearListState,
                    modifier = Modifier
                        .width(92.dp)
                        .height(216.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(years, key = { it }) { y ->
                        val selected = y == year
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) WeiboOrange.copy(alpha = 0.14f)
                                    else MaterialTheme.colorScheme.surface
                                )
                                .clickable(role = Role.RadioButton) { year = y },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.reminder_datetime_year_label, y),
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) WeiboOrange else primaryText,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..12).toList().chunked(3).forEach { monthRow ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            monthRow.forEach { month ->
                                val enabled = year > safeMinYear || month >= minMonth
                                val selected = year == initialYear && month == initialMonth
                                val shape = RoundedCornerShape(10.dp)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(shape)
                                        .background(
                                            if (selected) WeiboOrange.copy(alpha = 0.14f)
                                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                                        )
                                        .clickable(enabled = enabled, role = Role.Button) {
                                            onSelect(year, month)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = monthNames[month - 1],
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = when {
                                            !enabled -> secondaryText.copy(alpha = 0.35f)
                                            selected -> WeiboOrange
                                            else -> primaryText
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.reminder_datetime_year_label, year),
                        fontSize = 12.sp,
                        color = secondaryText,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = WeiboOrange)
            }
        }
    )
}
