package com.pocketweibo.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.ui.reminder.formatReminderDate
import com.pocketweibo.ui.reminder.lunarCellLabel
import com.pocketweibo.ui.reminder.solarToLunarDate
import com.pocketweibo.ui.theme.WeiboOrange
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun SearchRangeSummaryCard(
    startDay: LocalDate?,
    endDay: LocalDate?,
    zone: ZoneId,
    primaryText: Color,
    secondaryText: Color
) {
    val context = LocalContext.current
    val unsetLabel = stringResource(R.string.home_search_range_unset)
    fun labelFor(day: LocalDate?): String {
        if (day == null) return unsetLabel
        val millis = day.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        return formatReminderDate(context, millis, includeYear = true)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SummaryDateColumn(
                label = stringResource(R.string.home_search_range_start),
                value = labelFor(startDay),
                active = startDay != null,
                primaryText = primaryText,
                secondaryText = secondaryText,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "→",
                fontSize = 16.sp,
                color = secondaryText,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            SummaryDateColumn(
                label = stringResource(R.string.home_search_range_end),
                value = labelFor(endDay),
                active = endDay != null,
                primaryText = primaryText,
                secondaryText = secondaryText,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SummaryDateColumn(
    label: String,
    value: String,
    active: Boolean,
    primaryText: Color,
    secondaryText: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = secondaryText,
            maxLines = 1
        )
        Text(
            text = value,
            fontSize = 13.5.sp,
            lineHeight = 18.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) WeiboOrange else primaryText.copy(alpha = 0.55f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
internal fun SearchRangeDayCell(
    day: Int,
    epochDay: Long,
    startEpochDay: Long?,
    endEpochDay: Long?,
    todayEpochDay: Long,
    todayYear: Int,
    showLunar: Boolean,
    traditionalLunar: Boolean,
    cellHeight: Dp,
    primaryText: Color,
    secondaryText: Color,
    zone: ZoneId,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val enabled = epochDay <= todayEpochDay
    val isToday = epochDay == todayEpochDay
    val role = rangeDayRole(epochDay, startEpochDay, endEpochDay)
    val endpoint = role == RangeDayRole.START || role == RangeDayRole.END || role == RangeDayRole.SINGLE
    val inRange = role == RangeDayRole.IN_RANGE
    val dateCd = remember(context, epochDay, todayYear, zone) {
        val millis = LocalDate.ofEpochDay(epochDay).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        formatReminderDate(
            context,
            millis,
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
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .height(cellHeight)
            .clip(shape)
            .semantics(mergeDescendants = true) {
                contentDescription = if (lunarLabel != null) "$dateCd $lunarLabel" else dateCd
            }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    when {
                        endpoint -> WeiboOrange
                        inRange -> WeiboOrange.copy(alpha = 0.12f)
                        isToday -> WeiboOrange.copy(alpha = 0.08f)
                        else -> Color.Transparent
                    },
                    shape
                )
                .then(
                    if (isToday && !endpoint && !inRange) {
                        Modifier.border(
                            width = 1.dp,
                            color = WeiboOrange.copy(alpha = 0.45f),
                            shape = shape
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = day.toString(),
                    fontSize = 14.sp,
                    lineHeight = 17.sp,
                    fontWeight = if (endpoint || isToday || inRange) FontWeight.SemiBold else FontWeight.Normal,
                    color = when {
                        endpoint -> Color.White
                        !enabled -> primaryText.copy(alpha = 0.28f)
                        isToday -> WeiboOrange
                        else -> primaryText
                    }
                )
                if (lunarLabel != null) {
                    Text(
                        text = lunarLabel,
                        fontSize = 9.sp,
                        lineHeight = 12.sp,
                        color = when {
                            endpoint -> Color.White.copy(alpha = 0.92f)
                            !enabled -> secondaryText.copy(alpha = 0.5f)
                            else -> secondaryText
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
