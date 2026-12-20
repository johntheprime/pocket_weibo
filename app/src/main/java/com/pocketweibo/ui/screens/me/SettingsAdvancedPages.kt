package com.pocketweibo.ui.screens.me

import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Style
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
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketweibo.R
import com.pocketweibo.data.media.ShareCache
import com.pocketweibo.data.prefs.ActionButtonStyle
import com.pocketweibo.data.prefs.PostCardStyle
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.data.prefs.UiStyle
import com.pocketweibo.diagnostic.DiagnosticLog
import com.pocketweibo.diagnostic.DiagnosticLogBuffer
import com.pocketweibo.ui.settings.SettingsChoice
import com.pocketweibo.ui.settings.SettingsGroupCard
import com.pocketweibo.ui.settings.SettingsItem
import com.pocketweibo.ui.settings.SettingsNote
import com.pocketweibo.ui.settings.SettingsPillButton
import com.pocketweibo.ui.settings.SettingsResetButton
import com.pocketweibo.ui.settings.SettingsSectionLabel
import com.pocketweibo.ui.settings.SettingsSubpage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
internal fun PostCardStyleSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val uiStyle by UiPreferences.uiStyleFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = UiStyle.Default)
    val card = uiStyle.postCard

    fun update(transform: (PostCardStyle) -> PostCardStyle) {
        scope.launch {
            UiPreferences.setUiStyle(appCtx, uiStyle.copy(postCard = transform(uiStyle.postCard)))
        }
    }

    SettingsSubpage(title = stringResource(R.string.settings_style_title), onBack = onBack) {
        SettingsNote(stringResource(R.string.settings_style_page_desc))

        SettingsSectionLabel(stringResource(R.string.settings_style_section_elements))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Toggle(
                    key = "show_avatar",
                    title = stringResource(R.string.settings_style_show_avatar),
                    summary = stringResource(R.string.settings_style_show_avatar_desc),
                    icon = Icons.Default.AccountCircle,
                    checked = card.showAvatar,
                    onCheckedChange = { value -> update { it.copy(showAvatar = value) } }
                ),
                SettingsItem.Toggle(
                    key = "show_author",
                    title = stringResource(R.string.settings_style_show_author),
                    summary = stringResource(R.string.settings_style_show_author_desc),
                    icon = Icons.Default.Badge,
                    checked = card.showAuthor,
                    onCheckedChange = { value -> update { it.copy(showAuthor = value) } }
                ),
                SettingsItem.Toggle(
                    key = "show_timestamp",
                    title = stringResource(R.string.settings_style_show_timestamp),
                    summary = stringResource(R.string.settings_style_show_timestamp_desc),
                    icon = Icons.Default.Schedule,
                    checked = card.showTimestamp,
                    onCheckedChange = { value -> update { it.copy(showTimestamp = value) } }
                ),
                SettingsItem.Toggle(
                    key = "show_pinned",
                    title = stringResource(R.string.settings_style_show_pinned),
                    icon = Icons.Default.PushPin,
                    checked = card.showPinnedBadge,
                    onCheckedChange = { value -> update { it.copy(showPinnedBadge = value) } }
                ),
                SettingsItem.Toggle(
                    key = "show_reminder",
                    title = stringResource(R.string.settings_style_show_reminder),
                    icon = Icons.Default.Notifications,
                    checked = card.showReminderBadge,
                    onCheckedChange = { value -> update { it.copy(showReminderBadge = value) } }
                ),
                SettingsItem.Toggle(
                    key = "show_image_indicator",
                    title = stringResource(R.string.settings_style_show_image_indicator),
                    summary = stringResource(R.string.settings_style_show_image_indicator_desc),
                    icon = Icons.Default.Image,
                    checked = card.showImageIndicator,
                    onCheckedChange = { value -> update { it.copy(showImageIndicator = value) } }
                )
            )
        )

        SettingsSectionLabel(stringResource(R.string.settings_style_section_actions))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Toggle(
                    key = "show_action_row",
                    title = stringResource(R.string.settings_style_show_actions),
                    summary = stringResource(R.string.settings_style_show_actions_desc),
                    icon = Icons.Default.MoreHoriz,
                    checked = card.showActionRow,
                    onCheckedChange = { value -> update { it.copy(showActionRow = value) } }
                ),
                SettingsItem.Toggle(
                    key = "show_share_action",
                    title = stringResource(R.string.settings_style_show_share),
                    icon = Icons.Default.Share,
                    checked = card.showShareAction,
                    enabled = card.showActionRow,
                    onCheckedChange = { value -> update { it.copy(showShareAction = value) } }
                ),
                SettingsItem.Toggle(
                    key = "show_remind_action",
                    title = stringResource(R.string.settings_style_show_remind),
                    icon = Icons.Default.Alarm,
                    checked = card.showRemindAction,
                    enabled = card.showActionRow,
                    onCheckedChange = { value -> update { it.copy(showRemindAction = value) } }
                ),
                SettingsItem.Toggle(
                    key = "show_comment_action",
                    title = stringResource(R.string.settings_style_show_comment),
                    icon = Icons.Default.ChatBubbleOutline,
                    checked = card.showCommentAction,
                    enabled = card.showActionRow,
                    onCheckedChange = { value -> update { it.copy(showCommentAction = value) } }
                ),
                SettingsItem.Choice(
                    key = "action_button_style",
                    title = stringResource(R.string.settings_style_button_style),
                    summary = stringResource(R.string.settings_style_button_style_desc),
                    icon = Icons.Default.Style,
                    options = listOf(
                        SettingsChoice(
                            ActionButtonStyle.ICON_ONLY.storageValue,
                            stringResource(R.string.settings_style_button_icon_only)
                        ),
                        SettingsChoice(
                            ActionButtonStyle.ICON_WITH_LABEL.storageValue,
                            stringResource(R.string.settings_style_button_with_label)
                        )
                    ),
                    selected = card.actionButtonStyle.storageValue,
                    columns = 0,
                    onSelect = { value ->
                        update { it.copy(actionButtonStyle = ActionButtonStyle.fromStorage(value)) }
                    }
                )
            )
        )

        SettingsPillButton(
            label = stringResource(R.string.settings_style_reset),
            onClick = {
                scope.launch {
                    UiPreferences.setUiStyle(appCtx, uiStyle.copy(postCard = PostCardStyle()))
                    Toast.makeText(
                        context,
                        context.getString(R.string.settings_style_reset_done),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            enabled = card != PostCardStyle(),
            primary = false,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp)
        )
        SettingsNote(stringResource(R.string.settings_style_actions_note))
    }
}

@Composable
internal fun ComposeBackSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val selected by UiPreferences.composeBackActionFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = UiPreferences.COMPOSE_BACK_DISCARD)

    SettingsSubpage(
        title = stringResource(R.string.settings_compose_section_title),
        onBack = onBack
    ) {
        SettingsNote(stringResource(R.string.settings_compose_back_desc))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Choice(
                    key = "compose_back_action",
                    title = stringResource(R.string.settings_compose_back_choice_title),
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
                    selected = selected,
                    columns = 0,
                    onSelect = { value ->
                        scope.launch { UiPreferences.setComposeBackAction(appCtx, value) }
                    }
                )
            ),
            modifier = Modifier.padding(top = 16.dp)
        )
        SettingsResetButton(
            label = stringResource(R.string.settings_reset_group),
            enabled = selected != UiPreferences.COMPOSE_BACK_DISCARD,
            onClick = {
                scope.launch {
                    UiPreferences.setComposeBackAction(appCtx, UiPreferences.COMPOSE_BACK_DISCARD)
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

@Composable
internal fun DiagnosticLogSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    var captureOn by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        captureOn = UiPreferences.isDiagnosticLogCaptureEnabled(appCtx)
        DiagnosticLogBuffer.captureEnabled = captureOn
    }

    SettingsSubpage(
        title = stringResource(R.string.settings_diagnostic_section),
        onBack = onBack
    ) {
        SettingsNote(stringResource(R.string.settings_diagnostic_subtitle))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Toggle(
                    key = "diagnostic_capture",
                    title = stringResource(R.string.settings_diagnostic_capture_label),
                    icon = Icons.Default.BugReport,
                    checked = captureOn,
                    onCheckedChange = { value ->
                        scope.launch {
                            UiPreferences.setDiagnosticLogCaptureEnabled(appCtx, value)
                            DiagnosticLogBuffer.captureEnabled = value
                            captureOn = value
                            if (value) {
                                DiagnosticLog.i("PW_Reminder", "Diagnostic in-memory capture enabled (settings)")
                            }
                        }
                    }
                )
            ),
            modifier = Modifier.padding(top = 16.dp)
        )
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Action(
                    key = "diagnostic_export",
                    title = stringResource(R.string.settings_diagnostic_export),
                    icon = Icons.Default.FileUpload,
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
                ),
                SettingsItem.Action(
                    key = "diagnostic_clear",
                    title = stringResource(R.string.settings_diagnostic_clear),
                    icon = Icons.Default.DeleteSweep,
                    destructive = true,
                    onClick = {
                        DiagnosticLogBuffer.clear()
                        Toast.makeText(
                            context,
                            context.getString(R.string.settings_diagnostic_toast_cleared),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            ),
            modifier = Modifier.padding(top = 12.dp)
        )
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
