package com.pocketweibo.ui.screens.me

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketweibo.R
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.data.prefs.ShakeReminderSettings
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.reminder.PostReminderCalendarSync
import com.pocketweibo.ui.components.PocketTimePickerDialog
import com.pocketweibo.ui.settings.SettingsDisclosureRow
import com.pocketweibo.ui.settings.SettingsGroupCard
import com.pocketweibo.ui.settings.SettingsItem
import com.pocketweibo.ui.settings.SettingsNote
import com.pocketweibo.ui.settings.SettingsResetButton
import com.pocketweibo.ui.settings.SettingsSubpage
import kotlinx.coroutines.launch

private const val SLOT_EVENING = "evening"
private const val SLOT_MORNING = "morning"

@Composable
internal fun ShakeReminderSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as PocketWeiboApp
    val scope = rememberCoroutineScope()
    val settings by UiPreferences.shakeReminderSettingsFlow(app)
        .collectAsStateWithLifecycle(initialValue = ShakeReminderSettings.Default)
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var pickingSlot by rememberSaveable { mutableStateOf<String?>(null) }

    SettingsSubpage(
        title = stringResource(R.string.settings_shake_reminder_section_title),
        onBack = onBack
    ) {
        SettingsNote(stringResource(R.string.settings_shake_reminder_section_desc))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Nav(
                    key = "evening",
                    title = stringResource(R.string.settings_shake_reminder_evening_title),
                    summary = stringResource(R.string.settings_shake_reminder_evening_subtitle),
                    icon = Icons.Default.Schedule,
                    value = formatLocalTime(context, settings.eveningHour, settings.eveningMinute),
                    onClick = { pickingSlot = SLOT_EVENING }
                ),
                SettingsItem.Nav(
                    key = "morning",
                    title = stringResource(R.string.settings_shake_reminder_morning_title),
                    summary = stringResource(R.string.settings_shake_reminder_morning_subtitle),
                    icon = Icons.Default.Schedule,
                    value = formatLocalTime(context, settings.morningHour, settings.morningMinute),
                    onClick = { pickingSlot = SLOT_MORNING }
                )
            ),
            modifier = Modifier.padding(top = 16.dp)
        )
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Custom("shake_help") {
                    SettingsDisclosureRow(
                        expandedLabel = stringResource(R.string.settings_hint_collapse),
                        collapsedLabel = stringResource(R.string.settings_hint_expand),
                        expanded = showHelp,
                        onToggle = { showHelp = !showHelp },
                        body = stringResource(R.string.settings_shake_reminder_help),
                        icon = Icons.Default.Info
                    )
                }
            ),
            modifier = Modifier.padding(top = 12.dp)
        )
        SettingsResetButton(
            label = stringResource(R.string.settings_reset_group),
            enabled = settings != ShakeReminderSettings.Default,
            onClick = {
                scope.launch {
                    val def = ShakeReminderSettings.Default
                    UiPreferences.setShakeReminderEvening(app, def.eveningHour, def.eveningMinute)
                    UiPreferences.setShakeReminderMorning(app, def.morningHour, def.morningMinute)
                    Toast.makeText(
                        context,
                        context.getString(R.string.shake_reminder_reset_done),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    val activeSlot = pickingSlot
    if (activeSlot != null) {
        val isEvening = activeSlot == SLOT_EVENING
        PocketTimePickerDialog(
            title = stringResource(
                if (isEvening) R.string.settings_shake_reminder_evening_title
                else R.string.settings_shake_reminder_morning_title
            ),
            initialHour = if (isEvening) settings.eveningHour else settings.morningHour,
            initialMinute = if (isEvening) settings.eveningMinute else settings.morningMinute,
            confirmLabel = stringResource(R.string.save),
            onDismissRequest = { pickingSlot = null },
            onConfirm = { hour, minute ->
                pickingSlot = null
                scope.launch {
                    if (isEvening) {
                        UiPreferences.setShakeReminderEvening(app, hour, minute)
                    } else {
                        UiPreferences.setShakeReminderMorning(app, hour, minute)
                    }
                }
            }
        )
    }
}

@Composable
internal fun CalendarSyncSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as PocketWeiboApp
    val scope = rememberCoroutineScope()
    var enabled by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var showHelp by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        enabled = UiPreferences.isCalendarSyncEnabled(app) &&
            PostReminderCalendarSync.hasPermissions(app)
    }

    fun showToast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun enableAndBackfill() {
        scope.launch {
            busy = true
            UiPreferences.setCalendarSyncEnabled(app, true)
            val result = runCatching { app.repository.backfillRemindersToCalendar() }.getOrNull()
            enabled = true
            busy = false
            val message = when {
                result == null -> context.getString(R.string.settings_calendar_sync_permission_denied_toast)
                result.failed > 0 -> context.getString(R.string.settings_calendar_sync_partial_toast, result.failed)
                else -> context.getString(R.string.settings_calendar_sync_enabled_toast)
            }
            showToast(message)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.READ_CALENDAR] == true &&
            grants[Manifest.permission.WRITE_CALENDAR] == true
        if (granted) {
            enableAndBackfill()
        } else {
            enabled = false
            scope.launch { UiPreferences.setCalendarSyncEnabled(app, false) }
            showToast(context.getString(R.string.settings_calendar_sync_permission_denied_toast))
        }
    }

    SettingsSubpage(
        title = stringResource(R.string.settings_calendar_sync_section_title),
        onBack = onBack
    ) {
        SettingsNote(stringResource(R.string.settings_calendar_sync_section_desc))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Toggle(
                    key = "calendar_sync_toggle",
                    title = stringResource(R.string.settings_calendar_sync_toggle_title),
                    summary = stringResource(
                        when {
                            busy -> R.string.settings_calendar_sync_state_busy
                            enabled -> R.string.settings_calendar_sync_state_on
                            else -> R.string.settings_calendar_sync_state_off
                        }
                    ),
                    icon = Icons.Default.Notifications,
                    checked = enabled,
                    enabled = !busy,
                    onCheckedChange = { want ->
                        if (want) {
                            if (PostReminderCalendarSync.hasPermissions(context)) {
                                enableAndBackfill()
                            } else {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_CALENDAR,
                                        Manifest.permission.WRITE_CALENDAR
                                    )
                                )
                            }
                        } else {
                            scope.launch {
                                busy = true
                                UiPreferences.setCalendarSyncEnabled(app, false)
                                runCatching { app.repository.removeAllCalendarEvents() }
                                enabled = false
                                busy = false
                                showToast(
                                    context.getString(R.string.settings_calendar_sync_disabled_toast)
                                )
                            }
                        }
                    }
                )
            ),
            modifier = Modifier.padding(top = 16.dp)
        )
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Custom("calendar_help") {
                    SettingsDisclosureRow(
                        expandedLabel = stringResource(R.string.settings_hint_collapse),
                        collapsedLabel = stringResource(R.string.settings_hint_expand),
                        expanded = showHelp,
                        onToggle = { showHelp = !showHelp },
                        body = stringResource(R.string.settings_calendar_sync_hint),
                        icon = Icons.Default.Info
                    )
                }
            ),
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}
