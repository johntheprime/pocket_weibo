package com.pocketweibo.ui.screens.me

import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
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
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.diagnostic.DiagnosticLog
import com.pocketweibo.diagnostic.DiagnosticLogBuffer
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.WeiboOrange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import com.pocketweibo.data.media.ShareCache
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

@Composable
internal fun AutoBackupSettingsSection() {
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
internal fun DiagnosticLogSection() {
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
