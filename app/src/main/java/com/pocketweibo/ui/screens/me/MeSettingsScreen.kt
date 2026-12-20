package com.pocketweibo.ui.screens.me

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.R
import com.pocketweibo.data.media.ShareCache
import com.pocketweibo.ui.theme.Background
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * F-102: settings hub. The home page is a calm list of grouped cards; detailed or advanced
 * configuration lives in focused subpages. Adding a preference only touches the home sections
 * or a subpage — navigation and dialogs stay here.
 */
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

    var page by rememberSaveable { mutableStateOf<String?>(null) }
    var showExportDialog by rememberSaveable { mutableStateOf(false) }
    var showImportDialog by rememberSaveable { mutableStateOf(false) }
    // Hoisted so leaving the hub for a subpage (which removes it from composition) does not
    // reset the hub's scroll position or the expanded Advanced section on return.
    val homeScrollState = rememberScrollState()
    var advancedExpanded by rememberSaveable { mutableStateOf(false) }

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

    BackHandler(enabled = page != null) { page = null }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
    ) {
        when (page) {
            PAGE_THEME -> ThemeSettingsPage(onBack = { page = null })
            PAGE_DISPLAY -> DisplaySettingsPage(onBack = { page = null })
            PAGE_SHAKE -> ShakeReminderSettingsPage(onBack = { page = null })
            PAGE_CALENDAR -> CalendarSyncSettingsPage(onBack = { page = null })
            PAGE_AUTO_BACKUP -> AutoBackupSettingsPage(onBack = { page = null })
            PAGE_STORAGE -> StorageSettingsPage(onBack = { page = null })
            PAGE_POST_STYLE -> PostCardStyleSettingsPage(onBack = { page = null })
            PAGE_CHROME -> ChromeSettingsPage(onBack = { page = null })
            PAGE_PHOTO -> PhotoSettingsPage(onBack = { page = null })
            PAGE_POST_DETAIL -> PostDetailSettingsPage(onBack = { page = null })
            PAGE_DISCOVER -> DiscoverSettingsPage(onBack = { page = null })
            PAGE_SURFACE -> SurfaceColorSettingsPage(onBack = { page = null })
            PAGE_COMPOSE_BACK -> ComposeBackSettingsPage(onBack = { page = null })
            PAGE_DIAGNOSTIC -> DiagnosticLogSettingsPage(onBack = { page = null })
            else -> SettingsHomeScreen(
                onBack = onBack,
                onOpenPage = { page = it },
                onOpenIdentities = onOpenIdentities,
                onOpenSchedule = onOpenSchedule,
                onOpenExportSettings = onOpenExportSettings,
                onExport = { showExportDialog = true },
                onImport = { showImportDialog = true },
                onRestoreTimers = { restoreTimersLauncher.launch(arrayOf("*/*")) },
                scrollState = homeScrollState,
                advancedExpanded = advancedExpanded,
                onAdvancedExpandedChange = { advancedExpanded = it },
            )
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
