package com.pocketweibo.ui.screens.me

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.WeiboOrange
import kotlinx.coroutines.launch

@Composable
internal fun ImportDialog(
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
internal fun ExportDialog(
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
