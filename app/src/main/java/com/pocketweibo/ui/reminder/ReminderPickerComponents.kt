package com.pocketweibo.ui.reminder

import android.app.AlarmManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.prefs.ReminderQuickPresetId
import com.pocketweibo.reminder.ReminderRepeatRule
import com.pocketweibo.ui.theme.WeiboOrange

@Composable
internal fun SheetSectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    )
}

@Composable
internal fun ReminderPresetChip(
    text: String,
    emphasized: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (emphasized) WeiboOrange.copy(alpha = 0.10f)
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
            )
            .border(
                width = 1.dp,
                color = if (emphasized) WeiboOrange.copy(alpha = 0.28f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Medium,
            color = if (emphasized) WeiboOrange else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Single-row repeat selector. Once and Daily are one-tap segments right on the row (Once stays the
 * default); any other rule stays reachable through the trailing "More" segment, which opens the
 * full radio dialog and shows the active non-primary rule when one is selected.
 */
@Composable
internal fun RepeatSelectorRow(
    selectedRule: String,
    onSelectRule: (String) -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val usesOtherRule = selectedRule !in ReminderRepeatRule.QUICK_RULES
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.post_detail_remind_repeat_label),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(end = 10.dp)
        )
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ReminderRepeatRule.QUICK_RULES.forEach { rule ->
                    RepeatQuickSegment(
                        text = stringResource(repeatLabelRes(rule)),
                        selected = selectedRule == rule,
                        onClick = { onSelectRule(rule) },
                        modifier = Modifier.weight(1f)
                    )
                }
                RepeatQuickSegment(
                    text = if (usesOtherRule) {
                        stringResource(repeatLabelRes(selectedRule))
                    } else {
                        stringResource(R.string.reminder_repeat_more)
                    },
                    selected = usesOtherRule,
                    onClick = onMoreClick,
                    showMoreIcon = true,
                    modifier = Modifier.weight(1.3f)
                )
            }
        }
    }
}

@Composable
private fun RepeatQuickSegment(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showMoreIcon: Boolean = false
) {
    val shape = RoundedCornerShape(11.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (selected) WeiboOrange else Color.Transparent)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (showMoreIcon) {
            Spacer(modifier = Modifier.size(2.dp))
            Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = null,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
internal fun RepeatRulePickerDialog(
    selectedRule: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.post_detail_remind_repeat_label),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                ReminderRepeatRule.SELECTABLE_RULES.forEach { rule ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .selectable(
                                selected = rule == selectedRule,
                                role = Role.RadioButton,
                                onClick = {
                                    onSelect(rule)
                                    onDismiss()
                                }
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = rule == selectedRule,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = WeiboOrange,
                                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(repeatLabelRes(rule)),
                            fontSize = 15.sp,
                            fontWeight = if (rule == selectedRule) FontWeight.SemiBold
                            else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.cancel),
                    color = WeiboOrange
                )
            }
        }
    )
}

@Composable
internal fun CustomDateTimeCard(onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(WeiboOrange.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = null,
                    tint = WeiboOrange,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.reminder_sheet_custom_title),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.reminder_sheet_custom_subtitle),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = secondaryText,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Spacer(modifier = Modifier.size(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(WeiboOrange.copy(alpha = 0.12f))
                    .padding(start = 11.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.reminder_sheet_custom_action),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WeiboOrange
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = WeiboOrange,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun ReminderDeliveryCard(
    canExact: Boolean,
    ignoringBattery: Boolean,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenAppDetailsSettings: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = WeiboOrange.copy(alpha = 0.07f),
        border = BorderStroke(1.dp, WeiboOrange.copy(alpha = 0.20f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = stringResource(R.string.reminder_sheet_delivery_title),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
            )
            if (!canExact) {
                DeliveryActionRow(
                    icon = Icons.Default.Alarm,
                    title = stringResource(R.string.reminder_perm_exact_title),
                    description = stringResource(R.string.reminder_perm_exact_desc),
                    actionLabel = stringResource(R.string.reminder_perm_action_open),
                    onClick = onOpenExactAlarmSettings
                )
            }
            if (!ignoringBattery) {
                DeliveryActionRow(
                    icon = Icons.Default.BatteryStd,
                    title = stringResource(R.string.reminder_perm_battery_title),
                    description = stringResource(R.string.reminder_perm_battery_desc),
                    actionLabel = stringResource(R.string.reminder_perm_action_open),
                    onClick = onOpenAppDetailsSettings
                )
            }
        }
    }
}

@Composable
internal fun DeliveryActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = WeiboOrange,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.size(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                fontSize = 11.5.sp,
                color = secondaryText,
                modifier = Modifier.padding(top = 1.dp)
            )
        }
        Spacer(modifier = Modifier.size(8.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = WeiboOrange.copy(alpha = 0.14f)
        ) {
            Text(
                text = actionLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = WeiboOrange,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
internal fun ReminderHelpSection(
    expanded: Boolean,
    onToggle: () -> Unit,
    calendarSyncOn: Boolean
) {
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onToggle)
                .padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = secondaryText,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = stringResource(R.string.reminder_sheet_help_toggle),
                fontSize = 13.sp,
                color = secondaryText,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = secondaryText,
                modifier = Modifier.size(20.dp)
            )
        }
        if (expanded) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.post_detail_remind_hint_system),
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = secondaryText
                    )
                    if (!calendarSyncOn) {
                        Text(
                            text = stringResource(R.string.post_detail_remind_calendar_sync_off),
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            color = secondaryText
                        )
                    }
                }
            }
        }
    }
}

internal fun presetLabelRes(id: ReminderQuickPresetId): Int = when (id) {
    ReminderQuickPresetId.M15 -> R.string.post_detail_remind_chip_15m
    ReminderQuickPresetId.M30 -> R.string.post_detail_remind_chip_30m
    ReminderQuickPresetId.H1 -> R.string.post_detail_remind_chip_1h
    ReminderQuickPresetId.H3 -> R.string.post_detail_remind_chip_3h
    ReminderQuickPresetId.H6 -> R.string.post_detail_remind_chip_6h
    ReminderQuickPresetId.H10 -> R.string.post_detail_remind_chip_10h
}

internal fun repeatLabelRes(rule: String): Int = when (rule) {
    ReminderRepeatRule.DAILY -> R.string.reminder_repeat_daily
    ReminderRepeatRule.WORKDAYS -> R.string.reminder_repeat_workdays
    ReminderRepeatRule.WEEKLY -> R.string.reminder_repeat_weekly
    ReminderRepeatRule.MONTHLY -> R.string.reminder_repeat_monthly
    ReminderRepeatRule.YEARLY -> R.string.reminder_repeat_yearly
    ReminderRepeatRule.LUNAR_YEARLY -> R.string.reminder_repeat_lunar_yearly
    else -> R.string.reminder_repeat_once
}

internal fun canScheduleExactAlarms(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)
            ?.canScheduleExactAlarms() == true

internal fun isIgnoringBatteryOptimizations(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)
            ?.isIgnoringBatteryOptimizations(context.packageName) == true
