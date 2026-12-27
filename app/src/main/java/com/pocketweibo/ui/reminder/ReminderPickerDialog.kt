package com.pocketweibo.ui.reminder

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import com.pocketweibo.data.prefs.ShakeReminderSettings
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.reminder.PostReminderCalendarSync
import com.pocketweibo.reminder.ReminderRepeatRule
import com.pocketweibo.ui.theme.WeiboOrange
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Shared reminder scheduling sheet used from the home feed, post detail and composer.
 * Quick presets are compact chips; the two absolute quick times come from Advanced settings;
 * repeat shows Once/Daily first and hides the rest behind "More repeat"; custom date & time opens
 * the full-screen calendar picker with inline time controls.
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
    val quickTimes by UiPreferences.shakeReminderSettingsFlow(appContext)
        .collectAsStateWithLifecycle(initialValue = ShakeReminderSettings.Default)
    val lastBeyondTodayFireAt by ReminderQuickPresetStats.lastBeyondTodayFireAtFlow(appContext)
        .collectAsStateWithLifecycle(initialValue = null)

    val hiddenRepeatRules = remember {
        listOf(
            ReminderRepeatRule.WORKDAYS,
            ReminderRepeatRule.WEEKLY,
            ReminderRepeatRule.MONTHLY,
            ReminderRepeatRule.YEARLY,
            ReminderRepeatRule.LUNAR_YEARLY
        )
    }
    var repeatRule by rememberSaveable {
        mutableStateOf(
            initialRepeatRule.takeIf {
                it == ReminderRepeatRule.NONE || ReminderRepeatRule.isRepeating(it)
            } ?: ReminderRepeatRule.NONE
        )
    }
    var repeatExpanded by rememberSaveable { mutableStateOf(false) }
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

    val now = System.currentTimeMillis()
    val eveningFireAt = millisNextAt(quickTimes.eveningHour, quickTimes.eveningMinute, now)
    val eveningIsToday = reminderLocalDate(eveningFireAt).toEpochDay() == reminderLocalDate(now).toEpochDay()
    val eveningLabel = stringResource(
        if (eveningIsToday) R.string.reminder_quick_chip_today else R.string.reminder_quick_chip_tomorrow,
        formatReminderClock(context, quickTimes.eveningHour, quickTimes.eveningMinute)
    )
    val morningFireAt = millisTomorrowAt(quickTimes.morningHour, quickTimes.morningMinute, now)
    val morningLabel = stringResource(
        R.string.reminder_quick_chip_tomorrow,
        formatReminderClock(context, quickTimes.morningHour, quickTimes.morningMinute)
    )
    val lastBeyondTodayFireAtValid = lastBeyondTodayFireAt?.takeIf { fireAt ->
        fireAt > now &&
            reminderLocalDate(fireAt) > reminderLocalDate(now) &&
            fireAt != eveningFireAt &&
            fireAt != morningFireAt
    }
    val lastBeyondTodayLabel = lastBeyondTodayFireAtValid?.let { fireAt ->
        val zdt = Instant.ofEpochMilli(fireAt).atZone(ZoneId.systemDefault())
        val datePart = formatReminderDate(
            context,
            fireAt,
            includeYear = reminderLocalDate(fireAt).year != reminderLocalDate(now).year
        )
        stringResource(
            R.string.reminder_quick_chip_last,
            "$datePart ${formatReminderClock(context, zdt.hour, zdt.minute)}"
        )
    }

    fun dismissThenSchedule(fireAtMillis: Long, rule: String) {
        val currentMillis = System.currentTimeMillis()
        if (reminderLocalDate(fireAtMillis) > reminderLocalDate(currentMillis)) {
            scope.launch(Dispatchers.IO) {
                ReminderQuickPresetStats.recordLastBeyondTodayFireAt(appContext, fireAtMillis)
            }
        }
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
                    text = eveningLabel,
                    emphasized = false,
                    onClick = { dismissThenSchedule(eveningFireAt, repeatRule) },
                    modifier = Modifier.weight(1f)
                )
                ReminderPresetChip(
                    text = morningLabel,
                    emphasized = false,
                    onClick = { dismissThenSchedule(morningFireAt, repeatRule) },
                    modifier = Modifier.weight(1f)
                )
            }
            if (lastBeyondTodayFireAtValid != null && lastBeyondTodayLabel != null) {
                Spacer(modifier = Modifier.size(8.dp))
                ReminderPresetChip(
                    text = lastBeyondTodayLabel,
                    emphasized = false,
                    onClick = { dismissThenSchedule(lastBeyondTodayFireAtValid, repeatRule) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.size(18.dp))
            SheetSectionLabel(stringResource(R.string.post_detail_remind_repeat_label))
            Spacer(modifier = Modifier.size(8.dp))
            val visibleRules = if (repeatExpanded) {
                listOf(ReminderRepeatRule.NONE, ReminderRepeatRule.DAILY) + hiddenRepeatRules
            } else {
                listOf(ReminderRepeatRule.NONE, ReminderRepeatRule.DAILY) +
                    hiddenRepeatRules.filter { it == repeatRule }
            }
            visibleRules.chunked(3).forEachIndexed { index, rowRules ->
                if (index > 0) Spacer(modifier = Modifier.size(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowRules.forEach { rule ->
                        RepeatChoiceChip(
                            text = stringResource(repeatLabelRes(rule)),
                            selected = repeatRule == rule,
                            onClick = { repeatRule = rule },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - rowRules.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            if (repeatExpanded || repeatRule in hiddenRepeatRules) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = stringResource(
                            if (repeatExpanded) R.string.reminder_repeat_less
                            else R.string.reminder_repeat_more
                        ),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = WeiboOrange,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { repeatExpanded = !repeatExpanded }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start
                ) {
                    Text(
                        text = stringResource(R.string.reminder_repeat_more),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = WeiboOrange,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { repeatExpanded = true }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.size(10.dp))
            CustomDateTimeCard(
                onClick = {
                    val nowMillis = System.currentTimeMillis()
                    customPickerInitialFireAt = initialCustomFireAtMillis
                        ?.takeIf { isReminderFireTimeValid(it, nowMillis) }
                        ?: reminderDefaultFireAt(nowMillis)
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
