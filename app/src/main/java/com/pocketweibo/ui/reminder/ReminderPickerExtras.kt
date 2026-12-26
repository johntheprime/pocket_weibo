package com.pocketweibo.ui.reminder

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.ui.theme.WeiboOrange

/** Inline hour/minute stepper at the bottom of the custom date picker (no secondary popup). */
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
                .padding(horizontal = 14.dp, vertical = 10.dp)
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
                    fontSize = 12.sp,
                    color = secondaryText
                )
            }
            Spacer(modifier = Modifier.size(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TimeUnitStepper(
                    unit = stringResource(R.string.reminder_datetime_hour_unit),
                    value = hour,
                    decreaseCd = stringResource(R.string.reminder_datetime_hour_decrease_cd),
                    increaseCd = stringResource(R.string.reminder_datetime_hour_increase_cd),
                    onDecrease = { onHourChange((hour + 23) % 24) },
                    onIncrease = { onHourChange((hour + 1) % 24) },
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = ":",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText
                )
                TimeUnitStepper(
                    unit = stringResource(R.string.reminder_datetime_minute_unit),
                    value = minute,
                    decreaseCd = stringResource(R.string.reminder_datetime_minute_decrease_cd),
                    increaseCd = stringResource(R.string.reminder_datetime_minute_increase_cd),
                    onDecrease = { onMinuteChange((minute + 59) % 60) },
                    onIncrease = { onMinuteChange((minute + 1) % 60) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TimeUnitStepper(
    unit: String,
    value: Int,
    decreaseCd: String,
    increaseCd: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), shape)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onDecrease, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Default.Remove,
                contentDescription = decreaseCd,
                tint = WeiboOrange,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "%02d".format(value),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = unit,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onIncrease, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = increaseCd,
                tint = WeiboOrange,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** Year/month jump dialog for picking a far-away future month without repeated arrow taps. */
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
    var year by rememberSaveable { mutableIntStateOf(initialYear.coerceIn(minYear, maxYear)) }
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
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { year = (year - 1).coerceAtLeast(minYear) },
                        enabled = year > minYear,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.reminder_datetime_year_prev_cd),
                            tint = if (year > minYear) WeiboOrange
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
                        )
                    }
                    Text(
                        text = stringResource(R.string.reminder_datetime_year_label, year),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { year = (year + 1).coerceAtMost(maxYear) },
                        enabled = year < maxYear,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.reminder_datetime_year_next_cd),
                            tint = if (year < maxYear) WeiboOrange
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 3, 5, 10).forEach { delta ->
                        val target = (year + delta).coerceAtMost(maxYear)
                        if (target > year) {
                            TextButton(
                                onClick = { year = target },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = 8.dp,
                                    vertical = 2.dp
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.reminder_datetime_year_jump, delta),
                                    fontSize = 12.sp,
                                    color = WeiboOrange
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.size(10.dp))
                (1..12).toList().chunked(4).forEach { monthRow ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        monthRow.forEach { month ->
                            val enabled = year > minYear || month >= minMonth
                            val selected = year == initialYear && month == initialMonth
                            val shape = RoundedCornerShape(12.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(shape)
                                    .background(
                                        if (selected) WeiboOrange.copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) WeiboOrange
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                        shape = shape
                                    )
                                    .clickable(enabled = enabled, role = Role.Button) {
                                        onSelect(year, month)
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = monthNames[month - 1],
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = when {
                                        !enabled -> secondaryText.copy(alpha = 0.4f)
                                        selected -> WeiboOrange
                                        else -> primaryText
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel), color = WeiboOrange)
            }
        }
    )
}
