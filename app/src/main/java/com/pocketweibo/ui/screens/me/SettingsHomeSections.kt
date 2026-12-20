package com.pocketweibo.ui.screens.me

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.R
import com.pocketweibo.data.prefs.ActionButtonStyle
import com.pocketweibo.data.prefs.AppearanceMode
import com.pocketweibo.data.prefs.ShakeReminderSettings
import com.pocketweibo.data.prefs.ThemeIds
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.data.prefs.UiStyle
import com.pocketweibo.reminder.PostReminderCalendarSync
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.settings.SettingsChoice
import com.pocketweibo.ui.settings.SettingsGroupCard
import com.pocketweibo.ui.settings.SettingsItem
import com.pocketweibo.ui.settings.SettingsSectionLabel
import com.pocketweibo.ui.settings.SettingsSelectionDialog
import com.pocketweibo.ui.theme.PocketTheme
import com.pocketweibo.ui.theme.ThemeSpecs
import com.pocketweibo.ui.util.findActivity
import kotlinx.coroutines.launch

@Composable
internal fun SettingsHomeScreen(
    onBack: () -> Unit,
    onOpenPage: (String) -> Unit,
    onOpenIdentities: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenExportSettings: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onRestoreTimers: () -> Unit,
    scrollState: ScrollState,
    advancedExpanded: Boolean,
    onAdvancedExpandedChange: (Boolean) -> Unit,
) {
    val colors = PocketTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        WeiboTitleBar(
            title = stringResource(R.string.title_settings),
            leftIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = stringResource(R.string.back_cd),
                        tint = colors.accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        )
        Divider(thickness = 0.5.dp, color = colors.divider)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(bottom = 28.dp)
        ) {
            AppearanceHomeSection(
                onOpenTheme = { onOpenPage(PAGE_THEME) },
                onOpenDisplay = { onOpenPage(PAGE_DISPLAY) }
            )
            ContentHomeSection(
                onOpenIdentities = onOpenIdentities,
                onOpenSchedule = onOpenSchedule
            )
            ReminderHomeSection(
                onOpenShake = { onOpenPage(PAGE_SHAKE) },
                onOpenCalendar = { onOpenPage(PAGE_CALENDAR) }
            )
            DataHomeSection(
                onExport = onExport,
                onOpenExportSettings = onOpenExportSettings,
                onImport = onImport,
                onOpenAutoBackup = { onOpenPage(PAGE_AUTO_BACKUP) },
                onRestoreTimers = onRestoreTimers,
                onOpenStorage = { onOpenPage(PAGE_STORAGE) }
            )
            AdvancedHomeSection(
                expanded = advancedExpanded,
                onExpandedChange = onAdvancedExpandedChange,
                onOpenStyle = { onOpenPage(PAGE_POST_STYLE) },
                onOpenChrome = { onOpenPage(PAGE_CHROME) },
                onOpenPhoto = { onOpenPage(PAGE_PHOTO) },
                onOpenPostDetail = { onOpenPage(PAGE_POST_DETAIL) },
                onOpenDiscover = { onOpenPage(PAGE_DISCOVER) },
                onOpenComposeBack = { onOpenPage(PAGE_COMPOSE_BACK) },
                onOpenDiagnostic = { onOpenPage(PAGE_DIAGNOSTIC) }
            )
            AboutHomeSection()
        }
    }
}

@Composable
private fun AppearanceHomeSection(
    onOpenTheme: () -> Unit,
    onOpenDisplay: () -> Unit,
) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val themeId by UiPreferences.themeIdFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = ThemeIds.PAPER)
    val appearance by UiPreferences.appearanceModeFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = AppearanceMode.SYSTEM)
    val uiFontPercent by UiPreferences.uiFontScalePercentFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = com.pocketweibo.data.prefs.FontScale.DEFAULT)
    val postFontPercent by UiPreferences.postFontScalePercentFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = com.pocketweibo.data.prefs.FontScale.DEFAULT)
    val initialOrientation = remember(appCtx) { UiPreferences.orientationModeFromMirror(appCtx) }
    val orientation by UiPreferences.orientationModeFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = initialOrientation)
    var language by remember { mutableStateOf("system") }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { language = UiPreferences.getLanguageCode(appCtx) }

    val spec = ThemeSpecs.byId(themeId)
    val themeName = stringResource(spec.nameRes)
    val appearanceLabel = stringResource(appearanceModeLabelRes(appearance))
    val orientationLabel = stringResource(
        when (orientation) {
            UiPreferences.ORIENTATION_PORTRAIT -> R.string.settings_orientation_portrait
            UiPreferences.ORIENTATION_LANDSCAPE -> R.string.settings_orientation_landscape
            else -> R.string.settings_orientation_system
        }
    )
    val displaySummary = stringResource(
        R.string.settings_display_summary,
        uiFontPercent,
        postFontPercent,
        orientationLabel
    )

    SettingsSectionLabel(stringResource(R.string.settings_section_appearance))
    SettingsGroupCard(
        listOf(
            SettingsItem.Nav(
                key = "theme",
                title = stringResource(R.string.settings_theme_title),
                summary = "$appearanceLabel · ${stringResource(spec.summaryRes)}",
                icon = Icons.Default.Palette,
                value = themeName,
                onClick = onOpenTheme
            ),
            SettingsItem.Nav(
                key = "language",
                title = stringResource(R.string.settings_language_section),
                icon = Icons.Default.Translate,
                value = languageCodeLabel(language),
                onClick = { showLanguageDialog = true }
            ),
            SettingsItem.Nav(
                key = "display",
                title = stringResource(R.string.settings_display_page_title),
                summary = displaySummary,
                icon = Icons.Default.FormatSize,
                onClick = onOpenDisplay
            )
        )
    )

    if (showLanguageDialog) {
        SettingsSelectionDialog(
            title = stringResource(R.string.settings_language_section),
            options = listOf(
                SettingsChoice("system", stringResource(R.string.settings_language_system)),
                SettingsChoice("zh", stringResource(R.string.settings_language_zh)),
                SettingsChoice("zh-TW", stringResource(R.string.settings_language_zh_tw)),
                SettingsChoice("en", stringResource(R.string.settings_language_en)),
            ),
            selected = language,
            onSelect = { code ->
                scope.launch {
                    UiPreferences.setLanguageCode(appCtx, code)
                    UiPreferences.applyLanguageCode(code)
                    language = code
                    context.findActivity()?.recreate()
                }
            },
            onDismiss = { showLanguageDialog = false }
        )
    }
}

@Composable
private fun ContentHomeSection(
    onOpenIdentities: () -> Unit,
    onOpenSchedule: () -> Unit,
) {
    SettingsSectionLabel(stringResource(R.string.settings_section_content))
    SettingsGroupCard(
        listOf(
            SettingsItem.Nav(
                key = "identities",
                title = stringResource(R.string.me_identity_title),
                summary = stringResource(R.string.me_identity_subtitle),
                icon = Icons.Default.Person,
                onClick = onOpenIdentities
            ),
            SettingsItem.Nav(
                key = "schedule",
                title = stringResource(R.string.schedule_title),
                summary = stringResource(R.string.schedule_settings_subtitle),
                icon = Icons.Default.Schedule,
                onClick = onOpenSchedule
            )
        )
    )
}

@Composable
private fun ReminderHomeSection(
    onOpenShake: () -> Unit,
    onOpenCalendar: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as PocketWeiboApp
    val shake by UiPreferences.shakeReminderSettingsFlow(app)
        .collectAsStateWithLifecycle(initialValue = ShakeReminderSettings.Default)
    var calendarEnabled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        calendarEnabled = UiPreferences.isCalendarSyncEnabled(app) &&
            PostReminderCalendarSync.hasPermissions(app)
    }
    val evening = formatLocalTime(context, shake.eveningHour, shake.eveningMinute)
    val morning = formatLocalTime(context, shake.morningHour, shake.morningMinute)

    SettingsSectionLabel(stringResource(R.string.settings_section_reminders))
    SettingsGroupCard(
        listOf(
            SettingsItem.Nav(
                key = "shake",
                title = stringResource(R.string.settings_shake_reminder_section_title),
                summary = stringResource(R.string.settings_shake_reminder_home_summary, evening, morning),
                icon = Icons.Default.Notifications,
                onClick = onOpenShake
            ),
            SettingsItem.Nav(
                key = "calendar",
                title = stringResource(R.string.settings_calendar_sync_section_title),
                icon = Icons.Default.CalendarMonth,
                value = stringResource(
                    if (calendarEnabled) R.string.settings_calendar_sync_state_on
                    else R.string.settings_calendar_sync_state_off
                ),
                onClick = onOpenCalendar
            )
        )
    )
}

@Composable
private fun DataHomeSection(
    onExport: () -> Unit,
    onOpenExportSettings: () -> Unit,
    onImport: () -> Unit,
    onOpenAutoBackup: () -> Unit,
    onRestoreTimers: () -> Unit,
    onOpenStorage: () -> Unit,
) {
    SettingsSectionLabel(stringResource(R.string.settings_section_data_backup))
    SettingsGroupCard(
        listOf(
            SettingsItem.Nav(
                key = "export",
                title = stringResource(R.string.settings_export_title),
                summary = stringResource(R.string.settings_export_subtitle),
                icon = Icons.Default.FileUpload,
                onClick = onExport
            ),
            SettingsItem.Nav(
                key = "export_settings",
                title = stringResource(R.string.settings_export_settings_title),
                summary = stringResource(R.string.settings_export_settings_subtitle),
                icon = Icons.Default.Tune,
                onClick = onOpenExportSettings
            ),
            SettingsItem.Nav(
                key = "import",
                title = stringResource(R.string.settings_import_title),
                summary = stringResource(R.string.settings_import_subtitle),
                icon = Icons.Default.FileDownload,
                onClick = onImport
            ),
            SettingsItem.Nav(
                key = "auto_backup",
                title = stringResource(R.string.settings_auto_backup_section),
                summary = stringResource(R.string.settings_auto_backup_home_summary),
                icon = Icons.Default.Backup,
                onClick = onOpenAutoBackup
            ),
            SettingsItem.Nav(
                key = "restore_timers",
                title = stringResource(R.string.settings_restore_timers_title),
                summary = stringResource(R.string.settings_restore_timers_subtitle),
                icon = Icons.Default.Restore,
                onClick = onRestoreTimers
            ),
            SettingsItem.Nav(
                key = "storage",
                title = stringResource(R.string.settings_storage_title),
                summary = stringResource(R.string.settings_storage_home_summary),
                icon = Icons.Default.Storage,
                onClick = onOpenStorage
            )
        )
    )
}

@Composable
private fun AdvancedHomeSection(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onOpenStyle: () -> Unit,
    onOpenChrome: () -> Unit,
    onOpenPhoto: () -> Unit,
    onOpenPostDetail: () -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenComposeBack: () -> Unit,
    onOpenDiagnostic: () -> Unit,
) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val uiStyle by UiPreferences.uiStyleFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = UiStyle.Default)
    val composeBack by UiPreferences.composeBackActionFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = UiPreferences.COMPOSE_BACK_DISCARD)
    val diagnosticOn by UiPreferences.diagnosticLogCaptureFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = false)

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
                SettingsItem.Nav(
                    key = "compose_back",
                    title = stringResource(R.string.settings_compose_section_title),
                    icon = Icons.Default.Edit,
                    value = composeBackLabel,
                    onClick = onOpenComposeBack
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
    }
}

