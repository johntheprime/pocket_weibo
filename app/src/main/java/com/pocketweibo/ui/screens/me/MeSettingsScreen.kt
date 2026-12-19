package com.pocketweibo.ui.screens.me

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.pocketweibo.R
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.theme.Background
import com.pocketweibo.ui.theme.WeiboOrange
import com.pocketweibo.ui.util.findActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.pocketweibo.data.media.ShareCache

internal const val RepoUrl = "https://github.com/johntheprime/pocket_weibo"
internal const val RepoLicenseUrl = "https://github.com/johntheprime/pocket_weibo/blob/main/LICENSE"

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
