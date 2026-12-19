package com.pocketweibo.ui.screens.me

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.R
import com.pocketweibo.data.backup.AutoBackupCrypto
import com.pocketweibo.data.backup.AutoDailyBackup
import com.pocketweibo.data.backup.DayBackupSlot
import com.pocketweibo.data.media.ShareCache
import com.pocketweibo.data.media.StorageUsage
import com.pocketweibo.data.prefs.BackupPreferences
import com.pocketweibo.ui.settings.SettingsGroupCard
import com.pocketweibo.ui.settings.SettingsItem
import com.pocketweibo.ui.settings.SettingsNote
import com.pocketweibo.ui.settings.SettingsPillButton
import com.pocketweibo.ui.settings.SettingsSectionLabel
import com.pocketweibo.ui.settings.SettingsSubpage
import com.pocketweibo.ui.theme.PocketTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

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

private suspend fun decryptAndShareBackup(
    context: Context,
    app: PocketWeiboApp,
    readBytes: () -> ByteArray,
) {
    val result = withContext(Dispatchers.IO) {
        runCatching { AutoBackupCrypto.decrypt(readBytes(), app) }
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

@Composable
internal fun AutoBackupSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as PocketWeiboApp
    val colors = PocketTheme.colors
    val scope = rememberCoroutineScope()
    var lastDay by remember { mutableStateOf<String?>(null) }
    var daySlots by remember { mutableStateOf<List<DayBackupSlot>>(emptyList()) }
    val dateFormatter = remember {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault())
    }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            BackupPreferences.getLastAutoTextBackupDay(app) to
                AutoDailyBackup.listLastThreeCalendarDaySlots(app)
        }
        lastDay = loaded.first
        daySlots = loaded.second
    }

    val pickLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            decryptAndShareBackup(context, app) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("empty")
            }
        }
    }

    SettingsSubpage(
        title = stringResource(R.string.settings_auto_backup_section),
        onBack = onBack
    ) {
        SettingsNote(stringResource(R.string.settings_auto_backup_subtitle))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Custom("last_backup") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_auto_backup_last_prefix),
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                        Text(
                            text = lastDay ?: stringResource(R.string.settings_auto_backup_never),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            ),
            modifier = Modifier.padding(top = 16.dp)
        )
        SettingsSectionLabel(stringResource(R.string.settings_auto_backup_three_slots_title))
        if (daySlots.isEmpty()) {
            SettingsGroupCard(
                items = listOf(
                    SettingsItem.Custom("empty_slots") {
                        Text(
                            text = stringResource(R.string.settings_auto_backup_no_slots),
                            fontSize = 13.sp,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp)
                        )
                    }
                )
            )
        } else {
            SettingsGroupCard(
                items = daySlots.map { slot ->
                    SettingsItem.Custom("slot_${slot.date}") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = slot.date.format(dateFormatter),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                            val file = slot.file
                            if (file != null) {
                                SettingsPillButton(
                                    label = stringResource(R.string.settings_auto_backup_decrypt_share),
                                    onClick = {
                                        scope.launch {
                                            decryptAndShareBackup(context, app) { file.readBytes() }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    primary = false
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.settings_auto_backup_slot_missing),
                                    fontSize = 12.sp,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            )
        }
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Action(
                    key = "pick_backup_file",
                    title = stringResource(R.string.settings_auto_backup_pick_file),
                    summary = stringResource(R.string.settings_auto_backup_pick_file_sub),
                    icon = Icons.Default.FileOpen,
                    onClick = { pickLauncher.launch(arrayOf("*/*")) }
                )
            ),
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}

@Composable
internal fun StorageSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val colors = PocketTheme.colors
    val scope = rememberCoroutineScope()
    var usage by remember { mutableStateOf<StorageUsage.Usage?>(null) }
    var clearing by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            usage = withContext(Dispatchers.IO) { StorageUsage.measure(appCtx) }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    SettingsSubpage(title = stringResource(R.string.settings_storage_title), onBack = onBack) {
        SettingsNote(stringResource(R.string.settings_storage_hint))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Custom("storage_summary") {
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
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp)
                    )
                }
            ),
            modifier = Modifier.padding(top = 16.dp)
        )
        SettingsPillButton(
            label = stringResource(R.string.settings_storage_clear),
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
            primary = false,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        )
    }
}
