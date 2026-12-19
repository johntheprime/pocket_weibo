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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.R
import com.pocketweibo.data.prefs.ReminderQuickPresetId
import com.pocketweibo.data.prefs.ReminderQuickPresetStats
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.reminder.PostReminderCalendarSync
import com.pocketweibo.reminder.ReminderRepeatRule
import com.pocketweibo.ui.theme.WeiboOrange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

internal fun millisTomorrowAt(hour: Int, minute: Int): Long {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

/** Next local 20:00: today if still in the future (with a short buffer), otherwise tomorrow 20:00. */
internal fun millisNextTodayOrTomorrowAt20(): Long {
    val minFuture = System.currentTimeMillis() + REMINDER_MIN_LEAD_MS
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 20)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    if (cal.timeInMillis <= minFuture) {
        cal.add(Calendar.DAY_OF_MONTH, 1)
    }
    return cal.timeInMillis
}

/**
 * Shared reminder scheduling sheet used from the home feed, post detail and composer.
 * Quick presets are two-tap-free actions, repeat is always visible, custom date & time opens a
 * single unified calendar/clock picker, and setup hints live behind a collapsible help row.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderPickerDialog(
    onDismissRequest: () -> Unit,
    onScheduleAt: (fireAtMillis: Long, repeatRule: String) -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenAppDetailsSettings: () -> Unit,
    titleText: String,
    additionalHint: String? = null,
    /** Prefill when editing an already-attached draft reminder (compose). */
    initialRepeatRule: String = ReminderRepeatRule.NONE,
    initialCustomFireAtMillis: Long? = null,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext as PocketWeiboApp
    val scope = rememberCoroutineScope()
    val quickBar by ReminderQuickPresetStats.barStateFlow(appContext).collectAsStateWithLifecycle(
        initialValue = ReminderQuickPresetStats.defaultBarState()
    )

    var repeatRule by rememberSaveable {
        mutableStateOf(
            initialRepeatRule.takeIf {
                it == ReminderRepeatRule.NONE ||
                    it == ReminderRepeatRule.DAILY ||
                    it == ReminderRepeatRule.WORKDAYS ||
                    it == ReminderRepeatRule.WEEKLY ||
                    it == ReminderRepeatRule.MONTHLY
            } ?: ReminderRepeatRule.NONE
        )
    }
    var showDateTimePicker by rememberSaveable { mutableStateOf(false) }
    var customPickerInitialFireAt by rememberSaveable { mutableStateOf<Long?>(null) }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var canExact by remember { mutableStateOf(canScheduleExactAlarms(context)) }
    var ignoringBattery by remember { mutableStateOf(isIgnoringBatteryOptimizations(context)) }
    var calendarSyncPermission by remember {
        mutableStateOf(PostReminderCalendarSync.hasPermissions(appContext))
    }
    val calendarSyncPref by UiPreferences.calendarSyncEnabledFlow(appContext)
        .collectAsStateWithLifecycle(initialValue = false)
    val calendarSyncOn = calendarSyncPref && calendarSyncPermission

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canExact = canScheduleExactAlarms(context)
                ignoringBattery = isIgnoringBatteryOptimizations(context)
                calendarSyncPermission = PostReminderCalendarSync.hasPermissions(appContext)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val repeatLabel = stringResource(repeatLabelRes(repeatRule))
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)

    fun dismissThenSchedule(fireAtMillis: Long, rule: String) {
        onDismissRequest()
        onScheduleAt(fireAtMillis, rule)
    }

    fun schedulePreset(id: ReminderQuickPresetId) {
        scope.launch(Dispatchers.IO) {
            ReminderQuickPresetStats.recordUse(appContext, id)
        }
        dismissThenSchedule(ReminderQuickPresetStats.millisOffsetMillis(id), repeatRule)
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = titleText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.close_cd),
                        tint = secondaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (!additionalHint.isNullOrBlank()) {
                Spacer(modifier = Modifier.size(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = WeiboOrange.copy(alpha = 0.08f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = WeiboOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = additionalHint,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.size(16.dp))
            SheetSectionLabel(stringResource(R.string.reminder_sheet_quick_title))
            Spacer(modifier = Modifier.size(8.dp))
            val relativePresets = quickBar.topThree + quickBar.remainder
            relativePresets.chunked(3).forEachIndexed { index, rowItems ->
                if (index > 0) Spacer(modifier = Modifier.size(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { id ->
                        ReminderPresetChip(
                            text = stringResource(presetLabelRes(id)),
                            emphasized = false,
                            onClick = { schedulePreset(id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            Spacer(modifier = Modifier.size(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReminderPresetChip(
                    text = stringResource(R.string.post_detail_remind_chip_today_20),
                    emphasized = true,
                    onClick = {
                        dismissThenSchedule(millisNextTodayOrTomorrowAt20(), repeatRule)
                    },
                    modifier = Modifier.weight(1f)
                )
                ReminderPresetChip(
                    text = stringResource(R.string.post_detail_remind_chip_tomorrow_9),
                    emphasized = true,
                    onClick = {
                        dismissThenSchedule(millisTomorrowAt(9, 0), repeatRule)
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.size(18.dp))
            SheetSectionLabel(stringResource(R.string.post_detail_remind_repeat_label))
            Spacer(modifier = Modifier.size(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RepeatChoiceChip(
                    text = stringResource(R.string.reminder_repeat_once),
                    selected = repeatRule == ReminderRepeatRule.NONE,
                    onClick = { repeatRule = ReminderRepeatRule.NONE },
                    modifier = Modifier.weight(1f)
                )
                RepeatChoiceChip(
                    text = stringResource(R.string.reminder_repeat_daily),
                    selected = repeatRule == ReminderRepeatRule.DAILY,
                    onClick = { repeatRule = ReminderRepeatRule.DAILY },
                    modifier = Modifier.weight(1f)
                )
                RepeatChoiceChip(
                    text = stringResource(R.string.reminder_repeat_workdays),
                    selected = repeatRule == ReminderRepeatRule.WORKDAYS,
                    onClick = { repeatRule = ReminderRepeatRule.WORKDAYS },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.size(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RepeatChoiceChip(
                    text = stringResource(R.string.reminder_repeat_weekly),
                    selected = repeatRule == ReminderRepeatRule.WEEKLY,
                    onClick = { repeatRule = ReminderRepeatRule.WEEKLY },
                    modifier = Modifier.weight(1f)
                )
                RepeatChoiceChip(
                    text = stringResource(R.string.reminder_repeat_monthly),
                    selected = repeatRule == ReminderRepeatRule.MONTHLY,
                    onClick = { repeatRule = ReminderRepeatRule.MONTHLY },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.size(18.dp))
            CustomDateTimeCard(
                onClick = {
                    val now = System.currentTimeMillis()
                    customPickerInitialFireAt = initialCustomFireAtMillis
                        ?.takeIf { isReminderFireTimeValid(it, now) }
                        ?: reminderDefaultFireAt(now)
                    showDateTimePicker = true
                }
            )

            if (!canExact || !ignoringBattery) {
                Spacer(modifier = Modifier.size(12.dp))
                ReminderDeliveryCard(
                    canExact = canExact,
                    ignoringBattery = ignoringBattery,
                    onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                    onOpenAppDetailsSettings = onOpenAppDetailsSettings
                )
            }

            Spacer(modifier = Modifier.size(8.dp))
            ReminderHelpSection(
                expanded = showHelp,
                onToggle = { showHelp = !showHelp },
                calendarSyncOn = calendarSyncOn
            )
        }
    }

    if (showDateTimePicker) {
        ReminderDateTimePickerDialog(
            initialFireAtMillis = customPickerInitialFireAt
                ?: reminderDefaultFireAt(System.currentTimeMillis()),
            repeatLabel = repeatLabel,
            onDismissRequest = {
                showDateTimePicker = false
                customPickerInitialFireAt = null
            },
            onConfirm = { fireAtMillis ->
                showDateTimePicker = false
                customPickerInitialFireAt = null
                dismissThenSchedule(fireAtMillis, repeatRule)
            }
        )
    }
}

@Composable
private fun SheetSectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    )
}

@Composable
private fun ReminderPresetChip(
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

@Composable
private fun RepeatChoiceChip(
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
            .padding(horizontal = 6.dp, vertical = 9.dp),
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

@Composable
private fun CustomDateTimeCard(onClick: () -> Unit) {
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
private fun ReminderDeliveryCard(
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
private fun DeliveryActionRow(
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
private fun ReminderHelpSection(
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

private fun presetLabelRes(id: ReminderQuickPresetId): Int = when (id) {
    ReminderQuickPresetId.M15 -> R.string.post_detail_remind_chip_15m
    ReminderQuickPresetId.M30 -> R.string.post_detail_remind_chip_30m
    ReminderQuickPresetId.H1 -> R.string.post_detail_remind_chip_1h
    ReminderQuickPresetId.H3 -> R.string.post_detail_remind_chip_3h
    ReminderQuickPresetId.H6 -> R.string.post_detail_remind_chip_6h
    ReminderQuickPresetId.H10 -> R.string.post_detail_remind_chip_10h
}

private fun repeatLabelRes(rule: String): Int = when (rule) {
    ReminderRepeatRule.DAILY -> R.string.reminder_repeat_daily
    ReminderRepeatRule.WORKDAYS -> R.string.reminder_repeat_workdays
    ReminderRepeatRule.WEEKLY -> R.string.reminder_repeat_weekly
    ReminderRepeatRule.MONTHLY -> R.string.reminder_repeat_monthly
    else -> R.string.reminder_repeat_once
}

private fun canScheduleExactAlarms(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)
            ?.canScheduleExactAlarms() == true

private fun isIgnoringBatteryOptimizations(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)
            ?.isIgnoringBatteryOptimizations(context.packageName) == true
