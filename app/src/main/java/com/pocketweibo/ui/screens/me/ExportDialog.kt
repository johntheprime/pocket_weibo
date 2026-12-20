package com.pocketweibo.ui.screens.me

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pocketweibo.R
import com.pocketweibo.data.backup.BackupExportFormat
import com.pocketweibo.data.backup.BackupExportSelection
import com.pocketweibo.ui.settings.SettingsRadioOption
import com.pocketweibo.ui.theme.PocketTheme

/**
 * F-111: export as an explicit combination of content sections (multi-select) and file format
 * (ZIP / JSON / Markdown). Markdown is no longer treated as a content type.
 */
@Composable
internal fun ExportDialog(
    onDismiss: () -> Unit,
    onSaveZipToFile: (BackupExportSelection) -> Unit,
    onExport: (BackupExportSelection, BackupExportFormat) -> Unit,
) {
    val colors = PocketTheme.colors
    var selection by remember { mutableStateOf(BackupExportSelection.All) }
    var format by remember { mutableStateOf(BackupExportFormat.ZIP) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.divider),
            tonalElevation = 3.dp,
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.export_title),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.export_cancel),
                            tint = colors.textSecondary
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.export_intro_combo),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                ExportSectionLabel(stringResource(R.string.export_section_content))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceMuted.copy(alpha = 0.55f),
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        SelectionRow(
                            title = stringResource(R.string.export_content_posts),
                            desc = stringResource(R.string.export_content_posts_desc),
                            checked = selection.posts,
                            onCheckedChange = { selection = selection.copy(posts = it) }
                        )
                        SelectionRow(
                            title = stringResource(R.string.export_content_comments),
                            desc = stringResource(R.string.export_content_comments_desc),
                            checked = selection.comments,
                            onCheckedChange = { selection = selection.copy(comments = it) }
                        )
                        SelectionRow(
                            title = stringResource(R.string.export_content_identities),
                            desc = stringResource(R.string.export_content_identities_desc),
                            checked = selection.identities,
                            onCheckedChange = { selection = selection.copy(identities = it) }
                        )
                        SelectionRow(
                            title = stringResource(R.string.export_content_reminders),
                            desc = stringResource(R.string.export_content_reminders_desc),
                            checked = selection.reminders,
                            onCheckedChange = { selection = selection.copy(reminders = it) }
                        )
                        SelectionRow(
                            title = stringResource(R.string.export_content_settings),
                            desc = stringResource(R.string.export_content_settings_desc),
                            checked = selection.settings,
                            onCheckedChange = { selection = selection.copy(settings = it) }
                        )
                    }
                }

                ExportSectionLabel(stringResource(R.string.export_section_format))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormatOption(
                        title = stringResource(R.string.export_format_zip),
                        desc = stringResource(R.string.export_format_zip_desc),
                        selected = format == BackupExportFormat.ZIP,
                        onClick = { format = BackupExportFormat.ZIP }
                    )
                    FormatOption(
                        title = stringResource(R.string.export_format_json),
                        desc = stringResource(R.string.export_format_json_desc),
                        selected = format == BackupExportFormat.JSON,
                        onClick = { format = BackupExportFormat.JSON }
                    )
                    FormatOption(
                        title = stringResource(R.string.export_format_markdown),
                        desc = stringResource(R.string.export_format_markdown_desc),
                        selected = format == BackupExportFormat.MARKDOWN,
                        onClick = { format = BackupExportFormat.MARKDOWN }
                    )
                }

                if (!selection.isAll && format != BackupExportFormat.MARKDOWN) {
                    Text(
                        text = stringResource(R.string.export_partial_hint),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.export_cancel), color = colors.textSecondary)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (format == BackupExportFormat.ZIP) {
                        TextButton(
                            onClick = { onSaveZipToFile(selection) },
                            enabled = !selection.isEmpty
                        ) {
                            Text(stringResource(R.string.export_save_to_file), color = colors.accent)
                        }
                    }
                    Button(
                        onClick = { onExport(selection, format) },
                        enabled = !selection.isEmpty,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        )
                    ) {
                        Text(stringResource(R.string.export_confirm), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ExportSectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.3.sp,
        color = PocketTheme.colors.textSecondary,
        modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
    )
}

@Composable
private fun SelectionRow(
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = PocketTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Checkbox) { onCheckedChange(!checked) }
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = colors.accent,
                checkmarkColor = colors.onAccent,
                uncheckedColor = colors.outline
            )
        )
        Column(modifier = Modifier.padding(start = 6.dp)) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary
            )
            Text(
                text = desc,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = 1.dp)
            )
        }
    }
}

@Composable
private fun FormatOption(
    title: String,
    desc: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    SettingsRadioOption(
        title = title,
        description = desc,
        selected = selected,
        onClick = onClick,
    )
}
