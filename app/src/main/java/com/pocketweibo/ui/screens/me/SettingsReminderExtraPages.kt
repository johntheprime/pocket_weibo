package com.pocketweibo.ui.screens.me

import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.TaskAlt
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
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.ui.settings.SettingsChoice
import com.pocketweibo.ui.settings.SettingsGroupCard
import com.pocketweibo.ui.settings.SettingsItem
import com.pocketweibo.ui.settings.SettingsNote
import com.pocketweibo.ui.settings.SettingsResetButton
import com.pocketweibo.ui.settings.SettingsSectionLabel
import com.pocketweibo.ui.settings.SettingsSubpage
import kotlinx.coroutines.launch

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

/** Grouped compose settings opened from an arrow row in Advanced; controls are inline in grouped cards. */
@Composable
internal fun ComposeAdvancedSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val composeBack by UiPreferences.composeBackActionFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = UiPreferences.COMPOSE_BACK_DISCARD)
    val composeReminderAutoPublish by UiPreferences.composeReminderAutoPublishFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = true)
    val composeRecentTopicsEnabled by UiPreferences.composeRecentTopicsEnabledFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = false)
    val composeTodoShortcutEnabled by UiPreferences.composeTodoShortcutEnabledFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = true)
    val hasReset = composeBack != UiPreferences.COMPOSE_BACK_DISCARD ||
        !composeReminderAutoPublish || composeRecentTopicsEnabled || !composeTodoShortcutEnabled

    SettingsSubpage(
        title = stringResource(R.string.settings_compose_settings_title),
        onBack = onBack
    ) {
        SettingsNote(stringResource(R.string.settings_compose_settings_page_desc))

        SettingsSectionLabel(stringResource(R.string.settings_compose_back_section_title))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Choice(
                    key = "compose_back_action",
                    title = stringResource(R.string.settings_compose_back_choice_title),
                    summary = stringResource(R.string.settings_compose_back_desc),
                    icon = Icons.Default.Edit,
                    options = listOf(
                        SettingsChoice(
                            UiPreferences.COMPOSE_BACK_DISCARD,
                            stringResource(R.string.settings_compose_back_discard)
                        ),
                        SettingsChoice(
                            UiPreferences.COMPOSE_BACK_ASK,
                            stringResource(R.string.settings_compose_back_ask)
                        ),
                        SettingsChoice(
                            UiPreferences.COMPOSE_BACK_SAVE_DRAFT,
                            stringResource(R.string.settings_compose_back_save_draft)
                        ),
                    ),
                    selected = composeBack,
                    columns = 0,
                    onSelect = { value ->
                        scope.launch { UiPreferences.setComposeBackAction(appCtx, value) }
                    }
                )
            ),
            modifier = Modifier.padding(top = 16.dp)
        )

        SettingsSectionLabel(stringResource(R.string.settings_compose_options_section_title))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Toggle(
                    key = "compose_reminder_auto_publish",
                    title = stringResource(R.string.settings_compose_reminder_auto_title),
                    summary = stringResource(
                        if (composeReminderAutoPublish) R.string.settings_compose_reminder_auto_desc_on
                        else R.string.settings_compose_reminder_auto_desc_off
                    ),
                    icon = Icons.Default.Alarm,
                    checked = composeReminderAutoPublish,
                    onCheckedChange = { newValue ->
                        scope.launch { UiPreferences.setComposeReminderAutoPublish(appCtx, newValue) }
                    }
                ),
                SettingsItem.Toggle(
                    key = "compose_todo_shortcut",
                    title = stringResource(R.string.settings_compose_todo_shortcut_toggle_title),
                    summary = stringResource(R.string.settings_compose_todo_shortcut_toggle_summary),
                    icon = Icons.Default.TaskAlt,
                    checked = composeTodoShortcutEnabled,
                    onCheckedChange = { newValue ->
                        scope.launch { UiPreferences.setComposeTodoShortcutEnabled(appCtx, newValue) }
                    }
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
            )
        )
        SettingsResetButton(
            label = stringResource(R.string.settings_reset_group),
            enabled = hasReset,
            onClick = {
                scope.launch {
                    UiPreferences.setComposeBackAction(appCtx, UiPreferences.COMPOSE_BACK_DISCARD)
                    UiPreferences.setComposeReminderAutoPublish(appCtx, true)
                    UiPreferences.setComposeRecentTopicsEnabled(appCtx, false)
                    UiPreferences.setComposeTodoShortcutEnabled(appCtx, true)
                    Toast.makeText(
                        context,
                        context.getString(R.string.settings_style_reset_done),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
        SettingsNote(stringResource(R.string.settings_backup_generic_note))
    }
}
