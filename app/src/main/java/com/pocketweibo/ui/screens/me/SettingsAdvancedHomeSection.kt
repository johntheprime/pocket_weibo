package com.pocketweibo.ui.screens.me

import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketweibo.R
import com.pocketweibo.data.prefs.ActionButtonStyle
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.data.prefs.UiStyle
import com.pocketweibo.ui.settings.SettingsGroupCard
import com.pocketweibo.ui.settings.SettingsItem
import com.pocketweibo.ui.settings.SettingsSectionLabel
import kotlinx.coroutines.launch

@Composable
internal fun AdvancedHomeSection(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onOpenStyle: () -> Unit,
    onOpenChrome: () -> Unit,
    onOpenPhoto: () -> Unit,
    onOpenPostDetail: () -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenSurface: () -> Unit,
    onOpenPresets: () -> Unit,
    onOpenComposeBack: () -> Unit,
    onOpenComposeReminder: () -> Unit,
    onOpenDiagnostic: () -> Unit,
) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val uiStyle by UiPreferences.uiStyleFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = UiStyle.Default)
    val composeBack by UiPreferences.composeBackActionFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = UiPreferences.COMPOSE_BACK_DISCARD)
    val composeReminderAutoPublish by UiPreferences.composeReminderAutoPublishFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = true)
    val composeRecentTopicsEnabled by UiPreferences.composeRecentTopicsEnabledFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = false)
    val diagnosticOn by UiPreferences.diagnosticLogCaptureFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = false)
    val defaultLunarCalendarEnabled = remember(context) {
        UiPreferences.defaultLunarCalendarEnabled(context)
    }
    val lunarCalendarFlow = remember(context) {
        UiPreferences.lunarCalendarEnabledFlow(context)
    }
    val lunarCalendarEnabled by lunarCalendarFlow
        .collectAsStateWithLifecycle(initialValue = defaultLunarCalendarEnabled)
    val hasAdvancedReset = uiStyle != UiStyle.Default ||
        composeBack != UiPreferences.COMPOSE_BACK_DISCARD ||
        !composeReminderAutoPublish ||
        composeRecentTopicsEnabled ||
        lunarCalendarEnabled != defaultLunarCalendarEnabled

    SettingsSectionLabel(
        title = stringResource(R.string.settings_section_advanced),
        expanded = expanded,
        actionLabel = stringResource(
            if (expanded) R.string.settings_collapse else R.string.settings_expand
        ),
        onToggle = { onExpandedChange(!expanded) }
    )
    if (expanded) {
        val buttonStyleLabel = stringResource(
            if (uiStyle.postCard.actionButtonStyle == ActionButtonStyle.ICON_WITH_LABEL) {
                R.string.settings_style_button_with_label
            } else {
                R.string.settings_style_button_icon_only
            }
        )
        val composeBackLabel = stringResource(
            when (composeBack) {
                UiPreferences.COMPOSE_BACK_ASK -> R.string.settings_compose_back_ask
                UiPreferences.COMPOSE_BACK_SAVE_DRAFT -> R.string.settings_compose_back_save_draft
                else -> R.string.settings_compose_back_discard
            }
        )
        SettingsGroupCard(
            listOf(
                SettingsItem.Nav(
                    key = "presets",
                    title = stringResource(R.string.settings_presets_title),
                    summary = stringResource(R.string.settings_presets_summary),
                    icon = Icons.Default.Style,
                    onClick = onOpenPresets
                ),
                SettingsItem.Nav(
                    key = "surface_colors",
                    title = stringResource(R.string.settings_surface_title),
                    summary = stringResource(R.string.settings_surface_summary),
                    icon = Icons.Default.Palette,
                    onClick = onOpenSurface
                ),
                SettingsItem.Nav(
                    key = "post_style",
                    title = stringResource(R.string.settings_style_title),
                    summary = stringResource(R.string.settings_style_summary),
                    icon = Icons.Default.Tune,
                    value = buttonStyleLabel,
                    onClick = onOpenStyle
                ),
                SettingsItem.Nav(
                    key = "chrome",
                    title = stringResource(R.string.settings_chrome_title),
                    summary = stringResource(R.string.settings_chrome_summary),
                    icon = Icons.Default.ViewAgenda,
                    value = stringResource(
                        tabBarItemStyleLabelRes(uiStyle.chrome.tabBarItemStyle)
                    ),
                    onClick = onOpenChrome
                ),
                SettingsItem.Nav(
                    key = "photo_page",
                    title = stringResource(R.string.settings_photo_title),
                    summary = stringResource(R.string.settings_photo_summary),
                    icon = Icons.Default.PhotoLibrary,
                    value = stringResource(photoLayoutLabelRes(uiStyle.photo.layout)),
                    onClick = onOpenPhoto
                ),
                SettingsItem.Nav(
                    key = "post_detail_style",
                    title = stringResource(R.string.settings_detail_title),
                    summary = stringResource(R.string.settings_detail_summary),
                    icon = Icons.Default.ChatBubbleOutline,
                    value = stringResource(iconTextModeLabelRes(uiStyle.postDetail.actionButtonStyle)),
                    onClick = onOpenPostDetail
                ),
                SettingsItem.Nav(
                    key = "discover_style",
                    title = stringResource(R.string.settings_discover_title),
                    summary = stringResource(R.string.settings_discover_summary),
                    icon = Icons.Default.Explore,
                    value = stringResource(discoverDensityLabelRes(uiStyle.discover.density)),
                    onClick = onOpenDiscover
                ),
                SettingsItem.Toggle(
                    key = "lunar_calendar",
                    title = stringResource(R.string.settings_lunar_calendar_toggle_title),
                    summary = stringResource(R.string.settings_lunar_calendar_toggle_summary),
                    icon = Icons.Default.DateRange,
                    checked = lunarCalendarEnabled,
                    onCheckedChange = { newValue ->
                        scope.launch { UiPreferences.setLunarCalendarEnabled(appCtx, newValue) }
                    }
                ),
                SettingsItem.Nav(
                    key = "diagnostic",
                    title = stringResource(R.string.settings_diagnostic_section),
                    icon = Icons.Default.BugReport,
                    value = stringResource(
                        if (diagnosticOn) R.string.settings_calendar_sync_state_on
                        else R.string.settings_calendar_sync_state_off
                    ),
                    onClick = onOpenDiagnostic
                )
            )
        )
        SettingsSectionLabel(stringResource(R.string.settings_advanced_compose_group))
        SettingsGroupCard(
            listOf(
                SettingsItem.Nav(
                    key = "compose_back",
                    title = stringResource(R.string.settings_compose_section_title),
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
                        if (composeReminderAutoPublish) {
                            R.string.settings_compose_reminder_value_auto
                        } else {
                            R.string.settings_compose_reminder_value_manual
                        }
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
            )
        )
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Action(
                    key = "reset_advanced",
                    title = stringResource(R.string.settings_advanced_reset_all),
                    summary = stringResource(R.string.settings_advanced_reset_all_desc),
                    icon = Icons.Default.Restore,
                    enabled = hasAdvancedReset,
                    onClick = {
                        scope.launch {
                            UiPreferences.setUiStyle(appCtx, UiStyle.Default)
                            UiPreferences.setComposeBackAction(
                                appCtx,
                                UiPreferences.COMPOSE_BACK_DISCARD
                            )
                            UiPreferences.setComposeReminderAutoPublish(appCtx, true)
                            UiPreferences.setComposeRecentTopicsEnabled(appCtx, false)
                            UiPreferences.setLunarCalendarEnabled(
                                appCtx,
                                UiPreferences.defaultLunarCalendarEnabled(appCtx)
                            )
                            Toast.makeText(
                                context,
                                context.getString(R.string.settings_advanced_reset_done),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            ),
            modifier = androidx.compose.ui.Modifier.padding(top = 12.dp)
        )
    }
}
