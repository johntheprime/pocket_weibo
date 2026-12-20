package com.pocketweibo.ui.screens.identity

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Divider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.FileProvider
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.R
import com.pocketweibo.data.AnonymousIdentity
import com.pocketweibo.data.local.entity.IdentityEntity
import com.pocketweibo.data.media.ShareCache
import com.pocketweibo.ui.components.Avatar
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.theme.Background
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.GrayLight
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.WeiboOrange
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun IdentityListScreen(
    onBack: () -> Unit,
    onIdentityClick: (Long) -> Unit,
    onAddIdentity: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as PocketWeiboApp
    val scope = rememberCoroutineScope()
    val allIdentities by app.repository.allIdentities.collectAsStateWithLifecycle(initialValue = emptyList())
    // F-132: the constant anonymous account is a posting identity, not a user-managed one.
    val identities = remember(allIdentities) {
        allIdentities.filterNot { AnonymousIdentity.isAnonymous(it.name) }
    }
    val activeIdentity by app.repository.activeIdentity.collectAsStateWithLifecycle(initialValue = null)
    var identityToDelete by remember { mutableStateOf<IdentityEntity?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var importState by remember { mutableStateOf<IdentityImportUiState>(IdentityImportUiState.Idle) }

    // Import is opened from "+" > Batch import; show the outcome inline in the sheet.
    fun importRawJson(raw: String) {
        scope.launch {
            importState = IdentityImportUiState.Importing
            val outcome = withContext(Dispatchers.IO) {
                if (raw.isBlank()) {
                    null
                } else {
                    runCatching { app.repository.importIdentitiesFromJson(raw) }.getOrNull()
                }
            }
            importState = when {
                outcome == null || !outcome.valid -> IdentityImportUiState.Failed
                else -> IdentityImportUiState.Success(outcome.imported, outcome.skipped)
            }
        }
    }

    val importIdentitiesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        importState = IdentityImportUiState.Importing
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                }.getOrNull().orEmpty()
            }
            importRawJson(raw)
        }
    }

    fun importFromClipboard() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = clipboard?.primaryClip
        val raw = if (clip != null && clip.itemCount > 0) {
            clip.getItemAt(0).coerceToText(context)?.toString().orEmpty()
        } else {
            ""
        }
        importRawJson(raw)
    }

    fun exportIdentities() {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = app.repository.exportIdentitiesJson()
                    val file = ShareCache.file(context, "pocket_weibo_identities.json")
                    file.writeText(json)
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.provider",
                        file
                    )
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(
                        Intent.createChooser(
                            send,
                            context.getString(R.string.identity_export_share_title)
                        )
                    )
                }
            }
            if (result.isFailure) {
                Toast.makeText(
                    context,
                    context.getString(R.string.toast_export_fail),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
    ) {
        WeiboTitleBar(
            title = stringResource(R.string.title_identities),
            leftIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = stringResource(R.string.back_cd),
                        tint = WeiboOrange,
                        modifier = Modifier.size(24.dp)
                    )
                }
            },
            rightIcon = {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.add_identity_cd),
                    tint = WeiboOrange,
                    modifier = Modifier.size(24.dp)
                )
            },
            onRightIconClick = {
                importState = IdentityImportUiState.Idle
                showAddSheet = true
            }
        )

        Divider(thickness = 0.5.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {
            items(identities, key = { it.id }) { identity ->
                IdentityListItem(
                    identity = identity,
                    isActive = identity.id == activeIdentity?.id,
                    currentSuffix = stringResource(R.string.identity_current_suffix),
                    activateLabel = stringResource(R.string.identity_activate),
                    onClick = { onIdentityClick(identity.id) },
                    onDelete = { identityToDelete = identity },
                    onActivate = {
                        scope.launch {
                            withContext(Dispatchers.IO) { app.repository.setActiveIdentity(identity.id) }
                        }
                    }
                )
                Divider(thickness = 0.5.dp)
            }
        }
    }

    if (showAddSheet) {
        IdentityAddSheet(
            importState = importState,
            onDismissRequest = {
                showAddSheet = false
                importState = IdentityImportUiState.Idle
            },
            onCreateIdentity = {
                showAddSheet = false
                importState = IdentityImportUiState.Idle
                onAddIdentity()
            },
            onPickImportFile = {
                // Any file type so file managers never hide a .json document.
                importIdentitiesLauncher.launch(arrayOf("*/*"))
            },
            onImportFromClipboard = { importFromClipboard() },
            onResetImportState = { importState = IdentityImportUiState.Idle },
            onExportIdentities = {
                showAddSheet = false
                importState = IdentityImportUiState.Idle
                exportIdentities()
            },
        )
    }

    identityToDelete?.let { identity ->
        AlertDialog(
            onDismissRequest = { identityToDelete = null },
            title = { Text(stringResource(R.string.identity_delete_title)) },
            text = {
                Text(stringResource(R.string.identity_delete_message, identity.name))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val toRemove = identity
                        identityToDelete = null
                        scope.launch {
                            withContext(Dispatchers.IO) { app.repository.deleteIdentity(toRemove) }
                        }
                    }
                ) {
                    Text(stringResource(R.string.delete), color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { identityToDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun IdentityListItem(
    identity: IdentityEntity,
    isActive: Boolean,
    currentSuffix: String,
    activateLabel: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onActivate: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = com.pocketweibo.ui.theme.PocketTheme.colors.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onClick)
                    .padding(vertical = 12.dp, horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Avatar(
                    name = identity.name,
                    color = Color(0xFF4A90D9),
                    size = 48.dp,
                    avatarResName = identity.avatarResName,
                    customAvatarUri = identity.customAvatarUri
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = identity.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = GrayDark
                        )
                        if (isActive) {
                            Text(
                                text = currentSuffix,
                                fontSize = 14.sp,
                                color = WeiboOrange
                            )
                        }
                    }
                    if (identity.nationality.isNotEmpty() || identity.occupation.isNotEmpty()) {
                        Text(
                            text = listOf(identity.nationality, identity.occupation)
                                .filter { it.isNotEmpty() }
                                .joinToString(" · "),
                            fontSize = 13.sp,
                            color = GrayMiddle,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }

                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = GrayLight
                )
            }

            if (!isActive) {
                Text(
                    text = activateLabel,
                    fontSize = 13.sp,
                    color = WeiboOrange,
                    modifier = Modifier
                        .background(WeiboOrange.copy(alpha = 0.1f), shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .clickable { onActivate() }
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.identity_delete_cd),
                    tint = GrayMiddle
                )
            }
        }
    }
}
