package com.pocketweibo.ui.reminder

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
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
import com.pocketweibo.R
import com.pocketweibo.ui.theme.WeiboOrange
import java.time.LocalDate
import java.time.ZoneId

/**
 * F-135: month grid of the reminder date picker. When [showLunar] is on, each day cell also
 * shows its lunar day (or lunar month name on the 1st of a lunar month) below the solar day.
 * The solar month title stays unchanged.
 */
@Composable
internal fun ReminderMonthCalendar(
    canGoPrevMonth: Boolean,
    monthTitle: String,
    weekdayHeaders: List<String>,
    cells: List<ReminderMonthCell>,
    todayEpochDay: Long,
    todayYear: Int,
    selectedEpochDay: Long,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectEpochDay: (Long) -> Unit,
    showLunar: Boolean = false,
    onMonthTitleClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val zone = remember { ZoneId.systemDefault() }
    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    val cardShape = RoundedCornerShape(18.dp)
    val locale = LocalConfiguration.current.locales[0]
    val traditionalLunar = isTraditionalChineseLocale(locale)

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
                .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPrevMonth,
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
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .then(
                            if (onMonthTitleClick != null) {
                                Modifier.clickable(onClick = onMonthTitleClick)
                            } else {
                                Modifier
                            }
                        )
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = monthTitle,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (onMonthTitleClick != null) {
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = secondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onNextMonth,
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
                            val day = cell.dayOfMonth
                            val epochDay = cell.epochDay
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (showLunar) 54.dp else 42.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (day != null && epochDay != null) {
                                    val enabled = epochDay >= todayEpochDay
                                    val selected = epochDay == selectedEpochDay
                                    val isToday = epochDay == todayEpochDay
                                    val cellMillis = remember(epochDay, zone) {
                                        dateTimeToEpochMillis(epochDay, 12, 0, zone)
                                    }
                                    val dateCd = remember(context, cellMillis, todayYear) {
                                        formatReminderDate(
                                            context,
                                            cellMillis,
                                            includeYear = LocalDate.ofEpochDay(epochDay).year != todayYear
                                        )
                                    }
                                    val lunarLabel = if (showLunar) {
                                        remember(epochDay, traditionalLunar) {
                                            solarToLunarDate(LocalDate.ofEpochDay(epochDay))
                                                ?.let { lunarCellLabel(it, traditionalLunar) }
                                        }
                                    } else {
                                        null
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(if (showLunar) 54.dp else 42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .semantics(mergeDescendants = true) {
                                                contentDescription = dateCd
                                            }
                                            .selectable(
                                                selected = selected,
                                                enabled = enabled,
                                                role = Role.RadioButton,
                                                onClick = { onSelectEpochDay(epochDay) }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (lunarLabel != null) {
                                            Column(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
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
                                                                shape = RoundedCornerShape(12.dp)
                                                            )
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                                    .padding(horizontal = 3.dp, vertical = 2.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = day.toString(),
                                                    fontSize = 14.sp,
                                                    lineHeight = 17.sp,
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
                                                Text(
                                                    text = lunarLabel,
                                                    fontSize = 9.sp,
                                                    lineHeight = 12.sp,
                                                    color = when {
                                                        selected -> Color.White.copy(alpha = 0.92f)
                                                        !enabled -> secondaryText.copy(alpha = 0.5f)
                                                        else -> secondaryText
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        } else {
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
        }
    }
}
