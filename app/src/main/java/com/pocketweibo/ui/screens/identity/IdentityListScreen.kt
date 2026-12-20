package com.pocketweibo.ui.screens.identity

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import com.pocketweibo.data.media.ShareCache
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.R
import com.pocketweibo.data.local.entity.IdentityEntity
import com.pocketweibo.ui.components.Avatar
import com.pocketweibo.ui.components.PocketDropdownMenu
import com.pocketweibo.ui.components.PocketMenuItem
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

@OptIn(ExperimentalMaterial3Api::class)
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
    val identities by app.repository.allIdentities.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeIdentity by app.repository.activeIdentity.collectAsStateWithLifecycle(initialValue = null)
    var identityToDelete by remember { mutableStateOf<IdentityEntity?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var showFormatHelp by remember { mutableStateOf(false) }

    val importIdentitiesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                }.getOrNull().orEmpty()
            }
            if (raw.isBlank()) {
                Toast.makeText(
                    context,
                    context.getString(R.string.identity_import_fail),
                    Toast.LENGTH_LONG
                ).show()
                return@launch
            }
            val outcome = withContext(Dispatchers.IO) {
                runCatching { app.repository.importIdentitiesFromJson(raw) }.getOrNull()
            }
            Toast.makeText(
                context,
                if (outcome == null || !outcome.valid) {
                    context.getString(R.string.identity_import_fail)
                } else {
                    context.getString(R.string.identity_import_done, outcome.imported, outcome.skipped)
                },
                Toast.LENGTH_LONG
            ).show()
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onAddIdentity) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.add_identity_cd),
                            tint = WeiboOrange,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.identity_more_cd),
                                tint = WeiboOrange,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        PocketDropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            header = stringResource(R.string.identity_menu_header)
                        ) {
                            PocketMenuItem(
                                text = stringResource(R.string.identity_menu_import),
                                icon = Icons.Default.FileDownload,
                                onClick = {
                                    showMenu = false
                                    importIdentitiesLauncher.launch(
                                        arrayOf("application/json", "text/plain", "*/*")
                                    )
                                }
                            )
                            PocketMenuItem(
                                text = stringResource(R.string.identity_menu_export),
                                icon = Icons.Default.Share,
                                onClick = {
                                    showMenu = false
                                    scope.launch {
                                        val result = withContext(Dispatchers.IO) {
                                            runCatching {
                                                val json = app.repository.exportIdentitiesJson()
                                                val file = ShareCache.file(
                                                    context,
                                                    "pocket_weibo_identities.json"
                                                )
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
                                                        context.getString(
                                                            R.string.identity_export_share_title
                                                        )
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
                            )
                            PocketMenuItem(
                                text = stringResource(R.string.identity_menu_format),
                                icon = Icons.Default.Info,
                                onClick = {
                                    showMenu = false
                                    showFormatHelp = true
                                }
                            )
                        }
                    }
                }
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

    if (showFormatHelp) {
        AlertDialog(
            onDismissRequest = { showFormatHelp = false },
            title = { Text(stringResource(R.string.identity_batch_format_title)) },
            text = { Text(stringResource(R.string.identity_batch_format_help)) },
            confirmButton = {
                TextButton(onClick = { showFormatHelp = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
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
