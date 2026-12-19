package com.pocketweibo.ui.screens.me

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.pocketweibo.R
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.data.backup.AutoBackupCrypto
import com.pocketweibo.data.backup.AutoDailyBackup
import com.pocketweibo.data.backup.DayBackupSlot
import com.pocketweibo.data.prefs.BackupPreferences
import com.pocketweibo.data.prefs.FontScale
import com.pocketweibo.data.prefs.ShakeReminderSettings
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.diagnostic.DiagnosticLog
import com.pocketweibo.diagnostic.DiagnosticLogBuffer
import com.pocketweibo.reminder.PostReminderCalendarSync
import com.pocketweibo.ui.components.PocketTimePickerDialog
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.theme.Background
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.GrayLight
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.WeiboOrange
import com.pocketweibo.ui.util.findActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import com.pocketweibo.data.media.ShareCache
import com.pocketweibo.data.media.StorageUsage
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Calendar
import java.util.Locale

private const val RepoUrl = "https://github.com/johntheprime/pocket_weibo"
private const val RepoLicenseUrl = "https://github.com/johntheprime/pocket_weibo/blob/main/LICENSE"

@Composable
private fun ShakeReminderSettingsSection() {
    val context = LocalContext.current
    val app = context.applicationContext as PocketWeiboApp
    val scope = rememberCoroutineScope()
    val settings by UiPreferences.shakeReminderSettingsFlow(app)
        .collectAsStateWithLifecycle(initialValue = ShakeReminderSettings.Default)
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var pickingSlot by rememberSaveable { mutableStateOf<String?>(null) }

    fun formatLocalTime(hour: Int, minute: Int): String {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return DateFormat.getTimeFormat(context).format(cal.time)
    }

    Column(
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(top = 6.dp, bottom = 8.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_shake_reminder_section_title),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = GrayDark
            )
            Text(
                text = stringResource(R.string.settings_shake_reminder_section_desc),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ShakeReminderTimeRow(
                    title = stringResource(R.string.settings_shake_reminder_evening_title),
                    subtitle = stringResource(R.string.settings_shake_reminder_evening_subtitle),
                    timeText = formatLocalTime(settings.eveningHour, settings.eveningMinute),
                    onClick = { pickingSlot = SLOT_EVENING }
                )
                Divider(thickness = 0.5.dp, color = GrayLight.copy(alpha = 0.5f))
                ShakeReminderTimeRow(
                    title = stringResource(R.string.settings_shake_reminder_morning_title),
                    subtitle = stringResource(R.string.settings_shake_reminder_morning_subtitle),
                    timeText = formatLocalTime(settings.morningHour, settings.morningMinute),
                    onClick = { pickingSlot = SLOT_MORNING }
                )
                Divider(thickness = 0.5.dp, color = GrayLight.copy(alpha = 0.5f))
                SettingsHintDisclosure(
                    expanded = showHelp,
                    onToggle = { showHelp = !showHelp },
                    hint = stringResource(R.string.settings_shake_reminder_help)
                )
            }
        }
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

private const val SLOT_EVENING = "evening"
private const val SLOT_MORNING = "morning"

@Composable
private fun ShakeReminderTimeRow(
    title: String,
    subtitle: String,
    timeText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = GrayDark
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Spacer(modifier = Modifier.size(12.dp))
        Text(
            text = timeText,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = WeiboOrange,
            maxLines = 1
        )
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = GrayLight,
            modifier = Modifier.padding(start = 2.dp)
        )
    }
}

/** Quiet, collapsed-by-default explanation row so optional details stay out of the main flow. */
@Composable
private fun SettingsHintDisclosure(
    expanded: Boolean,
    onToggle: () -> Unit,
    hint: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = GrayMiddle,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = stringResource(
                    if (expanded) R.string.settings_hint_collapse
                    else R.string.settings_hint_expand
                ),
                fontSize = 12.5.sp,
                color = GrayMiddle,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = GrayMiddle,
                modifier = Modifier.size(18.dp)
            )
        }
        if (expanded) {
            Text(
                text = hint,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComposeBackSettingsSection() {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val selected by UiPreferences.composeBackActionFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = UiPreferences.COMPOSE_BACK_DISCARD)

    val options = listOf(
        UiPreferences.COMPOSE_BACK_DISCARD to stringResource(R.string.settings_compose_back_discard),
        UiPreferences.COMPOSE_BACK_ASK to stringResource(R.string.settings_compose_back_ask),
        UiPreferences.COMPOSE_BACK_SAVE_DRAFT to stringResource(R.string.settings_compose_back_save_draft),
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_compose_section_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = GrayDark
            )
            Text(
                text = stringResource(R.string.settings_compose_back_desc),
                fontSize = 13.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 6.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                options.forEach { (value, label) ->
                    FilterChip(
                        selected = selected == value,
                        onClick = {
                            scope.launch { UiPreferences.setComposeBackAction(appCtx, value) }
                        },
                        label = {
                            Text(
                                text = label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 12.sp
                            )
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 36.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarSyncSettingsSection() {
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

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_calendar_sync_section_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = GrayDark
            )
            Text(
                text = stringResource(R.string.settings_calendar_sync_section_desc),
                fontSize = 13.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 6.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_calendar_sync_toggle_title),
                        fontSize = 15.sp,
                        color = GrayDark
                    )
                    Text(
                        text = stringResource(
                            when {
                                busy -> R.string.settings_calendar_sync_state_busy
                                enabled -> R.string.settings_calendar_sync_state_on
                                else -> R.string.settings_calendar_sync_state_off
                            }
                        ),
                        fontSize = 12.sp,
                        color = if (enabled) WeiboOrange else GrayMiddle,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Switch(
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
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clickable { showHelp = !showHelp }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = GrayMiddle,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = stringResource(
                        if (showHelp) R.string.settings_hint_collapse
                        else R.string.settings_hint_expand
                    ),
                    fontSize = 12.5.sp,
                    color = GrayMiddle,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (showHelp) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = GrayMiddle,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (showHelp) {
                Text(
                    text = stringResource(R.string.settings_calendar_sync_hint),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = GrayMiddle,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
    }
}

@Composable
fun MeSettingsScreen(
    onBack: () -> Unit,
    onOpenIdentities: () -> Unit = {},
    onOpenSchedule: () -> Unit = {},
    onOpenExportSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as PocketWeiboApp
    val scope = rememberCoroutineScope()

    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var advancedExpanded by remember { mutableStateOf(false) }

    // Restores only post reminders + identity schedules from any backup file (JSON / ZIP / .pwb).
    val restoreTimersLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val r = runCatching { app.repository.restoreTimersFromBackup(uri) }.getOrNull()
            Toast.makeText(
                context,
                if (r == null) context.getString(R.string.toast_restore_timers_fail)
                else context.getString(R.string.toast_restore_timers_done, r.reminders, r.schedules),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // FP-P1: "Save to file…" streams the ZIP straight to the chosen document (no cache copy).
    val saveZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = runCatching { app.repository.exportAllDataZipTo(uri) }.getOrDefault(false)
            Toast.makeText(
                context,
                context.getString(if (ok) R.string.toast_export_saved else R.string.toast_export_fail),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
    ) {
        WeiboTitleBar(
            title = stringResource(R.string.title_settings),
            leftIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = stringResource(R.string.back_cd),
                        tint = WeiboOrange,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        )

        Divider(thickness = 0.5.dp)

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                SettingsSectionHeader(
                    title = stringResource(R.string.settings_section_general),
                    first = true
                )
                LanguagePreferenceSection(
                    onApplied = { context.findActivity()?.recreate() }
                )
            }
            item {
                Divider()
                DisplaySettingsSection()
            }

            item {
                SettingsSectionHeader(title = stringResource(R.string.settings_section_identities))
                MenuItem(
                    title = stringResource(R.string.me_identity_title),
                    subtitle = stringResource(R.string.me_identity_subtitle),
                    onClick = onOpenIdentities
                )
            }
            item {
                Divider()
                MenuItem(
                    title = stringResource(R.string.schedule_title),
                    subtitle = stringResource(R.string.schedule_settings_subtitle),
                    onClick = onOpenSchedule
                )
            }

            item {
                SettingsSectionHeader(title = stringResource(R.string.settings_section_reminders))
                ShakeReminderSettingsSection()
            }
            item {
                Divider()
                CalendarSyncSettingsSection()
            }

            item {
                SettingsSectionHeader(title = stringResource(R.string.settings_section_data_backup))
                MenuItem(
                    title = stringResource(R.string.settings_export_title),
                    subtitle = stringResource(R.string.settings_export_subtitle),
                    onClick = { showExportDialog = true }
                )
                Divider()
                MenuItem(
                    title = stringResource(R.string.settings_export_settings_title),
                    subtitle = stringResource(R.string.settings_export_settings_subtitle),
                    onClick = onOpenExportSettings
                )
            }
            item {
                Divider()
                MenuItem(
                    title = stringResource(R.string.settings_import_title),
                    subtitle = stringResource(R.string.settings_import_subtitle),
                    onClick = { showImportDialog = true }
                )
            }
            item {
                Divider()
                MenuItem(
                    title = stringResource(R.string.settings_restore_timers_title),
                    subtitle = stringResource(R.string.settings_restore_timers_subtitle),
                    onClick = { restoreTimersLauncher.launch(arrayOf("*/*")) }
                )
            }
            item {
                Divider()
                AutoBackupSettingsSection()
            }

            item {
                SettingsSectionHeader(
                    title = stringResource(R.string.settings_section_advanced),
                    collapsible = true,
                    expanded = advancedExpanded,
                    onToggle = { advancedExpanded = !advancedExpanded }
                )
            }
            if (advancedExpanded) {
                item {
                    ComposeBackSettingsSection()
                }
                item {
                    Divider()
                    StorageSettingsSection()
                }
                item {
                    Divider()
                    DiagnosticLogSection()
                }
            }

            item {
                SettingsSectionHeader(title = stringResource(R.string.settings_section_about))
            }
            item {
                AboutSection(
                    versionLabel = rememberAppVersionLabel(context),
                    onOpenRepo = {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(RepoUrl))
                        )
                    },
                    onOpenLicense = {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(RepoLicenseUrl))
                        )
                    }
                )
            }
            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showImportDialog) {
        ImportDialog(
            onDismiss = { showImportDialog = false },
            onImportFromText = { json, override ->
                scope.launch {
                    val success = app.repository.importData(json, override)
                    Toast.makeText(
                        context,
                        if (success) context.getString(R.string.toast_import_ok)
                        else context.getString(R.string.toast_import_fail),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onImportFromFile = { uri, override ->
                scope.launch {
                    val success = app.repository.importBackupFromUri(uri, override)
                    Toast.makeText(
                        context,
                        if (success) context.getString(R.string.toast_import_ok)
                        else context.getString(R.string.toast_import_fail),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    if (showExportDialog) {
        ExportDialog(
            onDismiss = { showExportDialog = false },
            onSaveZipToFile = {
                showExportDialog = false
                saveZipLauncher.launch("pocket_weibo_backup_${java.time.LocalDate.now()}.zip")
            },
            onExport = { format ->
                scope.launch {
                    try {
                        when (format) {
                            "ZIP" -> {
                                val zipFile = withContext(Dispatchers.IO) { app.repository.exportAllDataZip() }
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.provider",
                                    zipFile
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/zip"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(
                                    Intent.createChooser(shareIntent, context.getString(R.string.export_share_title))
                                )
                            }
                            "JSON" -> {
                                val content = app.repository.exportAllData()
                                val file = ShareCache.file(context, "pocket_weibo_backup.json")
                                file.writeText(content)
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.provider",
                                    file
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(
                                    Intent.createChooser(shareIntent, context.getString(R.string.export_share_title))
                                )
                            }
                            else -> {
                                val content = app.repository.exportAllDataToMarkdown()
                                val file = ShareCache.file(context, "pocket_weibo_backup.md")
                                file.writeText(content)
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.provider",
                                    file
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/markdown"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(
                                    Intent.createChooser(shareIntent, context.getString(R.string.export_share_title))
                                )
                            }
                        }
                        Toast.makeText(context, context.getString(R.string.toast_export_done), Toast.LENGTH_SHORT)
                            .show()
                        showExportDialog = false
                    } catch (_: Exception) {
                        Toast.makeText(context, context.getString(R.string.toast_export_fail), Toast.LENGTH_SHORT)
                            .show()
                    }
                }
            }
        )
    }
}

private fun shareDecryptedJsonForBackup(context: Context, plain: ByteArray) {
    // FP-P1: fixed name, overwritten on each share; CacheSweeper removes it after 24 h.
    val out = ShareCache.file(context, "pw_decrypted.json")
    out.writeBytes(plain)
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.provider",
        out
    )
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(send, context.getString(R.string.settings_auto_backup_share_decrypted_title))
    )
}

@Composable
private fun AutoBackupSettingsSection() {
    val context = LocalContext.current
    val app = context.applicationContext as PocketWeiboApp
    val scope = rememberCoroutineScope()
    var lastDay by remember { mutableStateOf<String?>(null) }
    var daySlots by remember { mutableStateOf<List<DayBackupSlot>>(emptyList()) }
    val dateFormatter = remember {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault())
    }

    fun load() {
        scope.launch(Dispatchers.IO) {
            val d = BackupPreferences.getLastAutoTextBackupDay(app)
            val slots = AutoDailyBackup.listLastThreeCalendarDaySlots(app)
            withContext(Dispatchers.Main) {
                lastDay = d
                daySlots = slots
            }
        }
    }

    LaunchedEffect(Unit) {
        load()
    }

    val pickLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("empty")
                    AutoBackupCrypto.decrypt(bytes, app)
                }
            }
            result.fold(
                onSuccess = { bytes ->
                    shareDecryptedJsonForBackup(context, bytes)
                    Toast.makeText(
                        context,
                        context.getString(R.string.settings_auto_backup_toast_decrypt_ok),
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onFailure = {
                    Toast.makeText(
                        context,
                        context.getString(R.string.settings_auto_backup_toast_decrypt_fail),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_auto_backup_section),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = GrayDark
            )
            Text(
                text = stringResource(R.string.settings_auto_backup_subtitle),
                fontSize = 13.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                text = stringResource(R.string.settings_auto_backup_last_prefix) +
                    (lastDay ?: stringResource(R.string.settings_auto_backup_never)),
                fontSize = 13.sp,
                color = GrayDark,
                modifier = Modifier.padding(top = 10.dp)
            )
            Text(
                text = stringResource(R.string.settings_auto_backup_three_slots_title),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = GrayDark,
                modifier = Modifier.padding(top = 14.dp)
            )
            daySlots.forEach { slot ->
                val dateLabel = slot.date.format(dateFormatter)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    Text(
                        text = dateLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = GrayDark
                    )
                    val file = slot.file
                    if (file != null) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        runCatching {
                                            AutoBackupCrypto.decrypt(file.readBytes(), app)
                                        }
                                    }
                                    result.fold(
                                        onSuccess = { bytes ->
                                            shareDecryptedJsonForBackup(context, bytes)
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.settings_auto_backup_toast_decrypt_ok),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        onFailure = {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.settings_auto_backup_toast_decrypt_fail),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_auto_backup_decrypt_share),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.settings_auto_backup_slot_missing),
                            fontSize = 13.sp,
                            color = GrayMiddle,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = { pickLauncher.launch(arrayOf("*/*")) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.settings_auto_backup_pick_file))
                    Text(
                        text = stringResource(R.string.settings_auto_backup_pick_file_sub),
                        fontSize = 12.sp,
                        color = GrayMiddle,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DiagnosticLogSection() {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    var captureOn by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        captureOn = UiPreferences.isDiagnosticLogCaptureEnabled(appCtx)
        DiagnosticLogBuffer.captureEnabled = captureOn
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_diagnostic_section),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = GrayDark
            )
            Text(
                text = stringResource(R.string.settings_diagnostic_subtitle),
                fontSize = 13.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 6.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_diagnostic_capture_label),
                    fontSize = 15.sp,
                    color = GrayDark,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = captureOn,
                    onCheckedChange = { v ->
                        scope.launch {
                            UiPreferences.setDiagnosticLogCaptureEnabled(appCtx, v)
                            DiagnosticLogBuffer.captureEnabled = v
                            captureOn = v
                            if (v) {
                                DiagnosticLog.i("PW_Reminder", "Diagnostic in-memory capture enabled (settings)")
                            }
                        }
                    }
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = {
                        scope.launch {
                            val file = withContext(Dispatchers.IO) {
                                val header = buildDiagnosticLogHeader(context)
                                val lines = DiagnosticLogBuffer.dumpLines()
                                val body = if (lines.isEmpty()) {
                                    context.getString(R.string.settings_diagnostic_buffer_empty)
                                } else {
                                    lines.joinToString("\n")
                                }
                                val f = File(
                                    ShareCache.dir(context),
                                    "pocket_weibo_diag.txt"
                                )
                                f.writeText(header + body + "\n")
                                f
                            }
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.provider",
                                file
                            )
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(
                                Intent.createChooser(
                                    shareIntent,
                                    context.getString(R.string.settings_diagnostic_share_title)
                                )
                            )
                            Toast.makeText(
                                context,
                                context.getString(R.string.settings_diagnostic_toast_exported),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) {
                    Text(
                        stringResource(R.string.settings_diagnostic_export),
                        color = WeiboOrange
                    )
                }
                TextButton(
                    onClick = {
                        DiagnosticLogBuffer.clear()
                        Toast.makeText(
                            context,
                            context.getString(R.string.settings_diagnostic_toast_cleared),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                ) {
                    Text(
                        stringResource(R.string.settings_diagnostic_clear),
                        color = GrayMiddle
                    )
                }
            }
        }
    }
}

private fun buildDiagnosticLogHeader(context: android.content.Context): String {
    val versionLine = runCatching {
        @Suppress("DEPRECATION")
        val pinfo = context.packageManager.getPackageInfo(context.packageName, 0)
        val name = pinfo.versionName ?: ""
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pinfo.longVersionCode.toString()
        } else {
            @Suppress("DEPRECATION")
            pinfo.versionCode.toString()
        }
        context.getString(R.string.about_version_format, name, code)
    }.getOrElse { context.getString(R.string.about_version_unknown) }
    val device =
        "${Build.MANUFACTURER.orEmpty()} ${Build.MODEL} (Android ${Build.VERSION.SDK_INT})".trim()
    return buildString {
        appendLine("PocketWeibo diagnostic log")
        appendLine(versionLine)
        appendLine(device)
        appendLine("bufferLines=${DiagnosticLogBuffer.lineCount()}")
        appendLine("---")
        appendLine()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguagePreferenceSection(onApplied: () -> Unit) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf("system") }

    LaunchedEffect(Unit) {
        selected = UiPreferences.getLanguageCode(appCtx)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_language_section),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = GrayMiddle
            )
            val chooseLanguage: (String) -> Unit = { code ->
                scope.launch {
                    UiPreferences.setLanguageCode(appCtx, code)
                    UiPreferences.applyLanguageCode(code)
                    selected = code
                    onApplied()
                }
            }
            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LanguageChoiceChip(
                        code = "system",
                        label = stringResource(R.string.settings_language_system),
                        selected = selected,
                        onClick = chooseLanguage,
                        modifier = Modifier.weight(1f)
                    )
                    LanguageChoiceChip(
                        code = "zh",
                        label = stringResource(R.string.settings_language_zh),
                        selected = selected,
                        onClick = chooseLanguage,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LanguageChoiceChip(
                        code = "zh-TW",
                        label = stringResource(R.string.settings_language_zh_tw),
                        selected = selected,
                        onClick = chooseLanguage,
                        modifier = Modifier.weight(1f)
                    )
                    LanguageChoiceChip(
                        code = "en",
                        label = stringResource(R.string.settings_language_en),
                        selected = selected,
                        onClick = chooseLanguage,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageChoiceChip(
    code: String,
    label: String,
    selected: String,
    onClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected == code,
        onClick = { onClick(code) },
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 12.sp
            )
        },
        modifier = modifier.heightIn(min = 36.dp)
    )
}

@Composable
private fun rememberAppVersionLabel(context: android.content.Context): String {
    return remember(context) {
        runCatching {
            @Suppress("DEPRECATION")
            val pinfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val name = pinfo.versionName ?: ""
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pinfo.longVersionCode.toString()
            } else {
                @Suppress("DEPRECATION")
                pinfo.versionCode.toString()
            }
            context.getString(R.string.about_version_format, name, code)
        }.getOrElse { context.getString(R.string.about_version_unknown) }
    }
}

@Composable
private fun AboutSection(
    versionLabel: String,
    onOpenRepo: () -> Unit,
    onOpenLicense: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.about_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = GrayDark
            )
            Text(
                text = stringResource(R.string.about_app_line),
                fontSize = 15.sp,
                color = GrayDark,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                text = versionLabel,
                fontSize = 14.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                text = stringResource(R.string.about_desc),
                fontSize = 13.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 10.dp)
            )
            Text(
                text = stringResource(R.string.about_authors),
                fontSize = 13.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .clickable(onClick = onOpenRepo),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.about_links_title),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = GrayDark
                    )
                    Text(
                        text = RepoUrl,
                        fontSize = 12.sp,
                        color = WeiboOrange,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = GrayLight
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clickable(onClick = onOpenLicense),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.about_license_title),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = GrayDark
                    )
                    Text(
                        text = stringResource(R.string.about_license_value),
                        fontSize = 12.sp,
                        color = WeiboOrange,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = GrayLight
                )
            }
        }
    }
}

@Composable
internal fun SettingsSectionHeader(
    title: String,
    first: Boolean = false,
    collapsible: Boolean = false,
    expanded: Boolean = true,
    onToggle: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Background)
    ) {
        if (!first) {
            Spacer(modifier = Modifier.height(16.dp))
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (collapsible && onToggle != null) {
                        Modifier.clickable(onClick = onToggle)
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = GrayMiddle,
                modifier = Modifier.weight(1f)
            )
            if (collapsible) {
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = GrayMiddle,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
internal fun MenuItem(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = Color.White
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = GrayDark
                )
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = GrayMiddle,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = GrayLight
            )
        }
    }
}

@Composable
private fun ImportDialog(
    onDismiss: () -> Unit,
    onImportFromText: (String, Boolean) -> Unit,
    onImportFromFile: (Uri, Boolean) -> Unit
) {
    val context = LocalContext.current
    var jsonInput by remember { mutableStateOf("") }
    var pickedFileName by remember { mutableStateOf<String?>(null) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var override by remember { mutableStateOf(false) }

    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val displayName = queryDisplayName(context, uri)
        pickedUri = uri
        pickedFileName = displayName
        jsonInput = ""
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.import_title)) },
        text = {
            Column {
                Text(stringResource(R.string.import_intro), fontSize = 14.sp, color = GrayMiddle)
                TextButton(
                    onClick = {
                        openJsonLauncher.launch(
                            arrayOf(
                                "application/json",
                                "application/zip",
                                "application/x-zip-compressed",
                                "text/plain",
                                "*/*"
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text(stringResource(R.string.import_pick_file), color = WeiboOrange)
                }
                pickedFileName?.let { name ->
                    Text(
                        text = stringResource(R.string.import_loaded, name),
                        fontSize = 12.sp,
                        color = GrayMiddle,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = {
                        jsonInput = it
                        pickedFileName = null
                        pickedUri = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 280.dp),
                    placeholder = { Text(stringResource(R.string.import_placeholder), fontSize = 13.sp) },
                    maxLines = 10,
                    singleLine = false
                )
                Text(
                    if (override) stringResource(R.string.import_warn_override)
                    else stringResource(R.string.import_warn_merge),
                    fontSize = 12.sp,
                    color = WeiboOrange,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Row(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.Checkbox(
                        checked = override,
                        onCheckedChange = { override = it }
                    )
                    Text(stringResource(R.string.import_override_label), fontSize = 14.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val uri = pickedUri
                    if (uri != null) {
                        onImportFromFile(uri, override)
                        onDismiss()
                    } else {
                        val trimmed = jsonInput.trim().trimStart('\uFEFF')
                        if (trimmed.isNotBlank()) {
                            onImportFromText(trimmed, override)
                            onDismiss()
                        }
                    }
                },
                enabled = pickedUri != null || jsonInput.isNotBlank()
            ) {
                Text(stringResource(R.string.import_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.import_cancel))
            }
        }
    )
}

@Composable
private fun ExportDialog(
    onDismiss: () -> Unit,
    onSaveZipToFile: () -> Unit,
    onExport: (String) -> Unit
) {
    var selectedFormat by remember { mutableStateOf("ZIP") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.export_title)) },
        text = {
            Column {
                Text(stringResource(R.string.export_intro), fontSize = 14.sp, color = GrayMiddle)
                Row(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.RadioButton(
                        selected = selectedFormat == "ZIP",
                        onClick = { selectedFormat = "ZIP" }
                    )
                    Text(stringResource(R.string.export_zip), fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
                }
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.RadioButton(
                        selected = selectedFormat == "JSON",
                        onClick = { selectedFormat = "JSON" }
                    )
                    Text(stringResource(R.string.export_json), fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
                }
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.RadioButton(
                        selected = selectedFormat == "Markdown",
                        onClick = { selectedFormat = "Markdown" }
                    )
                    Text(stringResource(R.string.export_markdown), fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
                }
            }
        },
        confirmButton = {
            Button(onClick = { onExport(selectedFormat) }) {
                Text(stringResource(R.string.export_confirm))
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.export_cancel))
                }
                if (selectedFormat == "ZIP") {
                    TextButton(onClick = onSaveZipToFile) {
                        Text(stringResource(R.string.export_save_to_file))
                    }
                }
            }
        }
    )
}

/** Settings → Display. Text sizes, feed thumbnails and Material You colors. */
@Composable
private fun DisplaySettingsSection() {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val thumbs by UiPreferences.feedThumbnailsFlow(appCtx).collectAsStateWithLifecycle(initialValue = true)
    val dynamic by UiPreferences.dynamicColorFlow(appCtx).collectAsStateWithLifecycle(initialValue = false)
    val uiFontPercent by UiPreferences.uiFontScalePercentFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = FontScale.DEFAULT)
    val postFontPercent by UiPreferences.postFontScalePercentFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = FontScale.DEFAULT)
    val initialOrientation = remember(appCtx) { UiPreferences.orientationModeFromMirror(appCtx) }
    val orientation by UiPreferences.orientationModeFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = initialOrientation)
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Surface(modifier = Modifier.fillMaxWidth(), color = Color.White) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                text = stringResource(R.string.settings_display_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = GrayDark
            )
            FontScaleSettingRow(
                title = stringResource(R.string.settings_font_size_ui_title),
                description = stringResource(R.string.settings_font_size_ui_desc),
                selectedPercent = uiFontPercent
            ) { percent -> scope.launch { UiPreferences.setUiFontScalePercent(appCtx, percent) } }
            FontScaleSettingRow(
                title = stringResource(R.string.settings_font_size_post_title),
                description = stringResource(R.string.settings_font_size_post_desc),
                selectedPercent = postFontPercent
            ) { percent -> scope.launch { UiPreferences.setPostFontScalePercent(appCtx, percent) } }
            OrientationSettingRow(selected = orientation) { mode ->
                scope.launch { UiPreferences.setOrientationMode(appCtx, mode) }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_feed_thumbnails_title), fontSize = 15.sp, color = GrayDark)
                    Text(
                        stringResource(R.string.settings_feed_thumbnails_desc),
                        fontSize = 12.sp, color = GrayMiddle, modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Switch(
                    checked = thumbs,
                    onCheckedChange = { v -> scope.launch { UiPreferences.setFeedThumbnails(appCtx, v) } }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_dynamic_color_title), fontSize = 15.sp, color = GrayDark)
                    Text(
                        stringResource(
                            if (dynamicSupported) R.string.settings_dynamic_color_desc
                            else R.string.settings_dynamic_color_unsupported
                        ),
                        fontSize = 12.sp, color = GrayMiddle, modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Switch(
                    checked = dynamic && dynamicSupported,
                    enabled = dynamicSupported,
                    onCheckedChange = { v -> scope.launch { UiPreferences.setDynamicColor(appCtx, v) } }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FontScaleSettingRow(
    title: String,
    description: String,
    selectedPercent: Int,
    onSelect: (Int) -> Unit
) {
    val labels = listOf(
        stringResource(R.string.settings_font_size_small),
        stringResource(R.string.settings_font_size_default),
        stringResource(R.string.settings_font_size_large),
        stringResource(R.string.settings_font_size_xlarge)
    )
    Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Text(text = title, fontSize = 15.sp, color = GrayDark)
        Text(
            text = description,
            fontSize = 12.sp, color = GrayMiddle, modifier = Modifier.padding(top = 2.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FontScale.steps.zip(labels).forEach { (percent, label) ->
                FilterChip(
                    selected = selectedPercent == percent,
                    onClick = { onSelect(percent) },
                    label = {
                        Text(
                            text = label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 11.sp
                        )
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 36.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrientationSettingRow(
    selected: String,
    onSelect: (String) -> Unit
) {
    val options = listOf(
        UiPreferences.ORIENTATION_SYSTEM to stringResource(R.string.settings_orientation_system),
        UiPreferences.ORIENTATION_PORTRAIT to stringResource(R.string.settings_orientation_portrait),
        UiPreferences.ORIENTATION_LANDSCAPE to stringResource(R.string.settings_orientation_landscape),
    )
    Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Text(
            text = stringResource(R.string.settings_orientation_title),
            fontSize = 15.sp,
            color = GrayDark
        )
        Text(
            text = stringResource(R.string.settings_orientation_desc),
            fontSize = 12.sp, color = GrayMiddle, modifier = Modifier.padding(top = 2.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { (value, label) ->
                FilterChip(
                    selected = selected == value,
                    onClick = { onSelect(value) },
                    label = {
                        Text(
                            text = label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 11.sp
                        )
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 36.dp)
                )
            }
        }
    }
}

/** FP-P1: Settings → Storage. Shows data vs cache size and clears the cache on request. */
@Composable
private fun StorageSettingsSection() {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    var usage by remember { mutableStateOf<StorageUsage.Usage?>(null) }
    var clearing by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            usage = withContext(Dispatchers.IO) { StorageUsage.measure(appCtx) }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_storage_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = GrayDark
            )
            val u = usage
            Text(
                text = if (u == null) {
                    stringResource(R.string.settings_storage_measuring)
                } else {
                    stringResource(
                        R.string.settings_storage_summary,
                        android.text.format.Formatter.formatShortFileSize(context, u.dataBytes),
                        android.text.format.Formatter.formatShortFileSize(context, u.cacheBytes)
                    )
                },
                fontSize = 13.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                text = stringResource(R.string.settings_storage_hint),
                fontSize = 12.sp,
                color = GrayLight,
                modifier = Modifier.padding(top = 4.dp)
            )
            OutlinedButton(
                onClick = {
                    clearing = true
                    scope.launch {
                        withContext(Dispatchers.IO) { StorageUsage.clearCache(appCtx) }
                        clearing = false
                        Toast.makeText(
                            context,
                            context.getString(R.string.settings_storage_cleared),
                            Toast.LENGTH_SHORT
                        ).show()
                        refresh()
                    }
                },
                enabled = !clearing && (usage?.cacheBytes ?: 0L) > 0L,
                modifier = Modifier.padding(top = 10.dp)
            ) {
                Text(stringResource(R.string.settings_storage_clear))
            }
        }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? {
    if (uri.scheme != android.content.ContentResolver.SCHEME_CONTENT) {
        return uri.lastPathSegment
    }
    val nameColumn = OpenableColumns.DISPLAY_NAME
    return context.contentResolver.query(
        uri,
        arrayOf(nameColumn),
        null,
        null,
        null
    )?.use { cursor ->
        val idx = cursor.getColumnIndex(nameColumn)
        if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
    } ?: uri.lastPathSegment
}
