package com.pocketweibo.ui.screens.identity

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.data.local.entity.Gender
import com.pocketweibo.data.local.entity.IdentityEntity
import com.pocketweibo.ui.components.Avatar
import com.pocketweibo.ui.components.PocketDropdownMenu
import com.pocketweibo.ui.components.PocketMenuItem
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.theme.Background
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.WeiboOrange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdentityDetailScreen(
    identityId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as PocketWeiboApp
    
    var identity by remember { mutableStateOf<IdentityEntity?>(null) }
    var isEditing by remember { mutableStateOf(identityId == 0L) }
    
    var name by remember { mutableStateOf("") }
    var avatarResName by remember { mutableStateOf("avatar_default") }
    var nationality by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf(Gender.OTHER) }
    var birthYear by remember { mutableStateOf("") }
    var deathYear by remember { mutableStateOf("") }
    var occupation by remember { mutableStateOf("") }
    var motto by remember { mutableStateOf("") }
    var famousWork by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    
    val identities by app.repository.allIdentities.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeIdentity by app.repository.activeIdentity.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    val isCurrentIdentity = identityId > 0 && activeIdentity?.id == identityId

    var pendingAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var preferCustomAvatar by remember { mutableStateOf(false) }
    var titleMenuExpanded by remember { mutableStateOf(false) }
    var showDeleteIdentityDialog by remember { mutableStateOf(false) }

    val pickAvatarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingAvatarUri = uri
            preferCustomAvatar = true
        }
    }

    LaunchedEffect(isEditing, identityId, identity) {
        if (!isEditing) return@LaunchedEffect
        pendingAvatarUri = null
        preferCustomAvatar = when {
            identityId == 0L -> false
            else -> identity?.customAvatarUri.isNullOrBlank().not()
        }
    }

    if (identityId > 0 && identity == null) {
        identity = identities.find { it.id == identityId }
        identity?.let { i ->
            name = i.name
            avatarResName = i.avatarResName
            nationality = i.nationality
            gender = i.gender
            birthYear = i.birthYear?.toString() ?: ""
            deathYear = i.deathYear?.toString() ?: ""
            occupation = i.occupation
            motto = i.motto
            famousWork = i.famousWork
            bio = i.bio
        }
    }
    
    val title = when {
        identityId == 0L -> stringResource(R.string.identity_add_title)
        isEditing -> stringResource(R.string.identity_edit_title)
        else -> stringResource(R.string.identity_detail_title)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
            .imePadding()
    ) {
        WeiboTitleBar(
            title = title,
            leftIcon = {
                IconButton(onClick = {
                    if (isEditing && identityId > 0) {
                        isEditing = false
                        identity?.let { i ->
                            name = i.name
                            avatarResName = i.avatarResName
                            nationality = i.nationality
                            gender = i.gender
                            birthYear = i.birthYear?.toString() ?: ""
                            deathYear = i.deathYear?.toString() ?: ""
                            occupation = i.occupation
                            motto = i.motto
                            famousWork = i.famousWork
                            bio = i.bio
                        }
                    } else {
                        onBack()
                    }
                }) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = stringResource(R.string.back_cd),
                        tint = WeiboOrange,
                        modifier = Modifier.size(24.dp)
                    )
                }
            },
            rightIcon = if (identityId > 0) {
                {
                    Box {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.identity_detail_more_cd),
                            tint = WeiboOrange,
                            modifier = Modifier.size(24.dp)
                        )
                        PocketDropdownMenu(
                            expanded = titleMenuExpanded,
                            onDismissRequest = { titleMenuExpanded = false },
                            header = stringResource(R.string.identity_detail_menu_header)
                        ) {
                            PocketMenuItem(
                                text = stringResource(R.string.identity_delete_title),
                                subtitle = stringResource(R.string.identity_detail_delete_desc),
                                icon = Icons.Default.DeleteOutline,
                                destructive = true,
                                onClick = {
                                    titleMenuExpanded = false
                                    showDeleteIdentityDialog = true
                                }
                            )
                        }
                    }
                }
            } else {
                null
            },
            onRightIconClick = if (identityId > 0) {
                { titleMenuExpanded = !titleMenuExpanded }
            } else {
                null
            }
        )

        if (showDeleteIdentityDialog && identity != null) {
            val del = identity!!
            AlertDialog(
                onDismissRequest = { showDeleteIdentityDialog = false },
                title = { Text(stringResource(R.string.identity_delete_title)) },
                text = { Text(stringResource(R.string.identity_delete_message, del.name)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    app.repository.deleteIdentity(del)
                                }
                                showDeleteIdentityDialog = false
                                onBack()
                            }
                        }
                    ) {
                        Text(stringResource(R.string.delete), color = Color.Red)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteIdentityDialog = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            )
        }

        Divider(thickness = 0.5.dp)

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val displayName =
                            (if (isEditing) name else identity?.name ?: name).ifBlank { "?" }
                        val displayCustom: String? = when {
                            !isEditing -> identity?.customAvatarUri
                            pendingAvatarUri != null -> pendingAvatarUri.toString()
                            preferCustomAvatar -> identity?.customAvatarUri
                            else -> null
                        }
                        val displayRes =
                            if (isEditing) avatarResName else identity?.avatarResName ?: avatarResName
                        Avatar(
                            name = displayName,
                            color = Color(0xFF4A90D9),
                            size = 80.dp,
                            avatarResName = displayRes,
                            customAvatarUri = displayCustom
                        )

                        if (isEditing) {
                            Text(
                                text = stringResource(R.string.identity_tap_avatar),
                                fontSize = 12.sp,
                                color = GrayMiddle,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        } else if (identityId > 0) {
                            if (isCurrentIdentity) {
                                Text(
                                    text = stringResource(R.string.identity_current_badge),
                                    fontSize = 13.sp,
                                    color = WeiboOrange,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .padding(top = 10.dp)
                                        .background(
                                            WeiboOrange.copy(alpha = 0.1f),
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            withContext(Dispatchers.IO) {
                                                app.repository.setActiveIdentity(identityId)
                                            }
                                        }
                                    },
                                    modifier = Modifier.padding(top = 10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WeiboOrange)
                                ) {
                                    Text(stringResource(R.string.identity_set_current))
                                }
                            }
                        }
                    }
                }
            }

            if (isEditing) {
                identityAvatarEditorItems(
                    selectedAvatarRes = avatarResName,
                    preferCustomAvatar = preferCustomAvatar,
                    showClearCustom = preferCustomAvatar &&
                        (pendingAvatarUri != null || !identity?.customAvatarUri.isNullOrBlank()),
                    onPickGallery = {
                        pickAvatarLauncher.launch(
                            PickVisualMediaRequest(PickVisualMedia.ImageOnly)
                        )
                    },
                    onClearCustom = {
                        pendingAvatarUri = null
                        preferCustomAvatar = false
                    },
                    onSelectPreset = { resName ->
                        preferCustomAvatar = false
                        pendingAvatarUri = null
                        avatarResName = resName
                    }
                )

                identityEditFormItems(
                    name = name,
                    onNameChange = { name = it },
                    nationality = nationality,
                    onNationalityChange = { nationality = it },
                    occupation = occupation,
                    onOccupationChange = { occupation = it },
                    gender = gender,
                    onGenderChange = { gender = it },
                    birthYear = birthYear,
                    onBirthYearChange = { birthYear = signedYearInput(it) },
                    deathYear = deathYear,
                    onDeathYearChange = { deathYear = signedYearInput(it) },
                    motto = motto,
                    onMottoChange = { motto = it },
                    famousWork = famousWork,
                    onFamousWorkChange = { famousWork = it },
                    bio = bio,
                    onBioChange = { bio = it }
                )

                item {
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        val picked =
                                            pendingAvatarUri.takeIf { preferCustomAvatar }
                                        val deleteCustom =
                                            !preferCustomAvatar &&
                                                !identity?.customAvatarUri.isNullOrBlank()
                                        val newIdentity = IdentityEntity(
                                            id = if (identityId > 0) identityId else 0,
                                            name = name.trim(),
                                            avatarResName = avatarResName,
                                            customAvatarUri = identity?.customAvatarUri,
                                            nationality = nationality,
                                            gender = gender,
                                            birthYear = birthYear.toIntOrNull(),
                                            deathYear = deathYear.toIntOrNull(),
                                            occupation = occupation,
                                            motto = motto,
                                            famousWork = famousWork,
                                            bio = bio,
                                            createdAt = identity?.createdAt
                                                ?: System.currentTimeMillis(),
                                            isActive = identity?.isActive ?: false
                                        )
                                        app.repository.saveIdentityWithAvatarOptions(
                                            identity = newIdentity,
                                            pickedAvatarUri = picked,
                                            deleteCustomAvatar = deleteCustom
                                        )
                                    }
                                    onBack()
                                }
                            }
                        },
                        enabled = name.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WeiboOrange
                        )
                    ) {
                        Text(stringResource(R.string.save))
                    }
                }
            } else {
                identity?.let { i ->
                    identityDetailInfoItems(
                        i = i,
                        onEdit = { isEditing = true }
                    )
                }
            }

            item { Divider(modifier = Modifier.padding(bottom = 32.dp)) }
        }
    }
}
