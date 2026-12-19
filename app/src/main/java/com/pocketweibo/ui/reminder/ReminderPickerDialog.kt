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
