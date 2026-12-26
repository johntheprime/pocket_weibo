package com.pocketweibo.ui.screens.me

import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketweibo.R
import com.pocketweibo.data.prefs.ReminderQuickTimes
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.ui.components.PocketTimePickerDialog
import com.pocketweibo.ui.settings.SettingsGroupCard
import com.pocketweibo.ui.settings.SettingsItem
import com.pocketweibo.ui.settings.SettingsNote
import com.pocketweibo.ui.settings.SettingsResetButton
import com.pocketweibo.ui.settings.SettingsSubpage
import kotlinx.coroutines.launch

/** F-140: configure the two absolute quick reminder chips shown in the reminder sheet. */
@Composable
internal fun ReminderQuickTimesSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val times by UiPreferences.reminderQuickTimesFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = ReminderQuickTimes.Default)
    var picker by rememberSaveable { mutableStateOf<String?>(null) }

    SettingsSubpage(
        title = stringResource(R.string.settings_reminder_quick_times_title),
        onBack = onBack
    ) {
        SettingsNote(stringResource(R.string.settings_reminder_quick_times_page_desc))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Nav(
                    key = "reminder_quick_evening",
                    title = stringResource(R.string.settings_reminder_quick_evening_title),
                    summary = stringResource(R.string.settings_reminder_quick_evening_desc),
                    icon = Icons.Default.Schedule,
                    value = formatLocalTime(context, times.eveningHour, times.eveningMinute),
                    onClick = { picker = "evening" }
                ),
                SettingsItem.Nav(
                    key = "reminder_quick_morning",
                    title = stringResource(R.string.settings_reminder_quick_morning_title),
                    summary = stringResource(R.string.settings_reminder_quick_morning_desc),
                    icon = Icons.Default.Alarm,
                    value = formatLocalTime(context, times.morningHour, times.morningMinute),
                    onClick = { picker = "morning" }
                )
            ),
            modifier = Modifier.padding(top = 16.dp)
        )
        SettingsResetButton(
            label = stringResource(R.string.settings_reset_group),
            enabled = times != ReminderQuickTimes.Default,
            onClick = {
                scope.launch {
                    UiPreferences.setReminderQuickTimes(appCtx, ReminderQuickTimes.Default)
                    Toast.makeText(
                        context,
                        context.getString(R.string.settings_reminder_quick_reset_done),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    picker?.let { target ->
        val evening = target == "evening"
        PocketTimePickerDialog(
            title = stringResource(
                if (evening) R.string.settings_reminder_quick_evening_title
                else R.string.settings_reminder_quick_morning_title
            ),
            initialHour = if (evening) times.eveningHour else times.morningHour,
            initialMinute = if (evening) times.eveningMinute else times.morningMinute,
            confirmLabel = stringResource(R.string.save),
            onDismissRequest = { picker = null },
            onConfirm = { hour, minute ->
                picker = null
                scope.launch {
                    if (evening) {
                        UiPreferences.setReminderQuickEveningTime(appCtx, hour, minute)
                    } else {
                        UiPreferences.setReminderQuickMorningTime(appCtx, hour, minute)
                    }
                }
            }
        )
    }
}

/** F-140: reminder calendar lunar-date toggle moved from inline advanced row to its own page. */
@Composable
internal fun ReminderCalendarSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val defaultEnabled = UiPreferences.defaultLunarCalendarEnabled(appCtx)
    val lunarEnabled by UiPreferences.lunarCalendarEnabledFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = defaultEnabled)

    SettingsSubpage(
        title = stringResource(R.string.settings_reminder_calendar_title),
        onBack = onBack
    ) {
        SettingsNote(stringResource(R.string.settings_lunar_calendar_toggle_summary))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Toggle(
                    key = "lunar_calendar",
                    title = stringResource(R.string.settings_lunar_calendar_toggle_title),
                    summary = stringResource(R.string.settings_lunar_calendar_toggle_summary),
                    icon = Icons.Default.DateRange,
                    checked = lunarEnabled,
                    onCheckedChange = { newValue ->
                        scope.launch { UiPreferences.setLunarCalendarEnabled(appCtx, newValue) }
                    }
                )
            ),
            modifier = Modifier.padding(top = 16.dp)
        )
        SettingsResetButton(
            label = stringResource(R.string.settings_reset_group),
            enabled = lunarEnabled != defaultEnabled,
            onClick = {
                scope.launch {
                    UiPreferences.setLunarCalendarEnabled(appCtx, defaultEnabled)
                    Toast.makeText(
                        context,
                        context.getString(R.string.settings_reminder_calendar_reset_done),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }
}

/** F-139/F-140: grouped compose settings opened from an arrow row in Advanced. */
@Composable
internal fun ComposeAdvancedSettingsPage(
    onBack: () -> Unit,
    onOpenComposeBack: () -> Unit,
    onOpenComposeReminder: () -> Unit
) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val composeBack by UiPreferences.composeBackActionFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = UiPreferences.COMPOSE_BACK_DISCARD)
    val composeReminderAutoPublish by UiPreferences.composeReminderAutoPublishFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = true)
    val composeRecentTopicsEnabled by UiPreferences.composeRecentTopicsEnabledFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = false)
    val composeBackLabel = stringResource(
        when (composeBack) {
            UiPreferences.COMPOSE_BACK_ASK -> R.string.settings_compose_back_ask
            UiPreferences.COMPOSE_BACK_SAVE_DRAFT -> R.string.settings_compose_back_save_draft
            else -> R.string.settings_compose_back_discard
        }
    )
    val hasReset = composeBack != UiPreferences.COMPOSE_BACK_DISCARD ||
        !composeReminderAutoPublish || composeRecentTopicsEnabled

    SettingsSubpage(
        title = stringResource(R.string.settings_compose_settings_title),
        onBack = onBack
    ) {
        SettingsNote(stringResource(R.string.settings_compose_settings_page_desc))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Nav(
                    key = "compose_back",
                    title = stringResource(R.string.settings_compose_section_title),
                    summary = stringResource(R.string.settings_compose_back_desc),
                    icon = Icons.Default.Edit,
                    value = composeBackLabel,
                    onClick = onOpenComposeBack
                ),
                SettingsItem.Nav(
                    key = "compose_reminder",
                    title = stringResource(R.string.settings_compose_reminder_section_title),
                    summary = stringResource(R.string.settings_compose_reminder_summary),
                    icon = Icons.Default.Alarm,
                    value = stringResource(
                        if (composeReminderAutoPublish) R.string.settings_compose_reminder_value_auto
                        else R.string.settings_compose_reminder_value_manual
                    ),
                    onClick = onOpenComposeReminder
                ),
                SettingsItem.Toggle(
                    key = "compose_recent_topics",
                    title = stringResource(R.string.settings_compose_recent_topics_toggle_title),
                    summary = stringResource(R.string.settings_compose_recent_topics_toggle_summary),
                    icon = Icons.Default.Tag,
                    checked = composeRecentTopicsEnabled,
                    onCheckedChange = { newValue ->
                        scope.launch { UiPreferences.setComposeRecentTopicsEnabled(appCtx, newValue) }
                    }
                )
            ),
            modifier = Modifier.padding(top = 16.dp)
        )
        SettingsResetButton(
            label = stringResource(R.string.settings_reset_group),
            enabled = hasReset,
            onClick = {
                scope.launch {
                    UiPreferences.setComposeBackAction(appCtx, UiPreferences.COMPOSE_BACK_DISCARD)
                    UiPreferences.setComposeReminderAutoPublish(appCtx, true)
                    UiPreferences.setComposeRecentTopicsEnabled(appCtx, false)
                    Toast.makeText(
                        context,
                        context.getString(R.string.settings_style_reset_done),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }
}
