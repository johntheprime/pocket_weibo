package com.pocketweibo.ui.screens.identity

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.R
import com.pocketweibo.data.backup.AvatarCatalog
import com.pocketweibo.data.local.entity.Gender
import com.pocketweibo.data.local.entity.IdentityEntity
import com.pocketweibo.ui.components.PocketDropdownMenu
import com.pocketweibo.ui.components.PocketMenuItem
import com.pocketweibo.ui.components.WeiboTitleBar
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
    var isEditing by rememberSaveable(identityId) { mutableStateOf(identityId == 0L) }

    var name by rememberSaveable(identityId) { mutableStateOf("") }
    var avatarResName by rememberSaveable(identityId) {
        mutableStateOf(AvatarCatalog.DEFAULT_AVATAR_RES)
    }
    var nationality by rememberSaveable(identityId) { mutableStateOf("") }
    var genderName by rememberSaveable(identityId) { mutableStateOf(Gender.OTHER.name) }
    var birthYear by rememberSaveable(identityId) { mutableStateOf("") }
    var deathYear by rememberSaveable(identityId) { mutableStateOf("") }
    var occupation by rememberSaveable(identityId) { mutableStateOf("") }
    var motto by rememberSaveable(identityId) { mutableStateOf("") }
    var famousWork by rememberSaveable(identityId) { mutableStateOf("") }
    var bio by rememberSaveable(identityId) { mutableStateOf("") }

    val gender = Gender.entries.firstOrNull { it.name == genderName } ?: Gender.OTHER

    val identities by app.repository.allIdentities.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeIdentity by app.repository.activeIdentity.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    val isCurrentIdentity = identityId > 0 && activeIdentity?.id == identityId

    var pendingAvatarUri by rememberSaveable(identityId) { mutableStateOf<Uri?>(null) }
    var preferCustomAvatar by rememberSaveable(identityId) { mutableStateOf(false) }
    var showAvatarPicker by rememberSaveable { mutableStateOf(false) }
    var showAvatarViewer by rememberSaveable(identityId) { mutableStateOf(false) }
    var titleMenuExpanded by remember { mutableStateOf(false) }
    var showDeleteIdentityDialog by remember { mutableStateOf(false) }
    var nameBlurred by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    fun populateFrom(source: IdentityEntity) {
        name = source.name
        avatarResName = source.avatarResName
        nationality = source.nationality
        genderName = source.gender.name
        birthYear = source.birthYear?.toString() ?: ""
        deathYear = source.deathYear?.toString() ?: ""
        occupation = source.occupation
        motto = source.motto
        famousWork = source.famousWork
        bio = source.bio
    }

    LaunchedEffect(identityId, identities) {
        if (identityId > 0 && identity == null) {
            identities.find { it.id == identityId }?.let { found ->
                identity = found
                populateFrom(found)
            }
        }
    }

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
            else -> !identity?.customAvatarUri.isNullOrBlank()
        }
    }

    fun exitEditing() {
        isEditing = false
        identity?.let(::populateFrom)
        pendingAvatarUri = null
        preferCustomAvatar = false
        showAvatarPicker = false
        nameBlurred = false
    }

    val title = when {
        identityId == 0L -> stringResource(R.string.identity_add_title)
        isEditing -> stringResource(R.string.identity_edit_title)
        else -> stringResource(R.string.identity_detail_title)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            WeiboTitleBar(
                title = title,
                leftIcon = {
                    IconButton(onClick = {
                        if (isEditing && identityId > 0) exitEditing() else onBack()
                    }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.back_cd),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
                rightIcon = if (identityId > 0) {
                    {
                        // F-134: edit lives in the title bar as a pen right beside the overflow menu.
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!isEditing && identity != null) {
                                IconButton(
                                    onClick = {
                                        nameBlurred = false
                                        isEditing = true
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = stringResource(R.string.identity_edit),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Box {
                                IconButton(
                                    onClick = { titleMenuExpanded = !titleMenuExpanded },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = stringResource(
                                            R.string.identity_detail_more_cd
                                        ),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                PocketDropdownMenu(
                                    expanded = titleMenuExpanded,
                                    onDismissRequest = { titleMenuExpanded = false },
                                    header = stringResource(R.string.identity_detail_menu_header)
                                ) {
                                    PocketMenuItem(
                                        text = stringResource(R.string.identity_delete_title),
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
                    }
                } else {
                    null
                },
                rightIconWrapContent = true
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

            Divider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 20.dp),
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
                                if (isEditing) avatarResName
                                else identity?.avatarResName ?: avatarResName
                            IdentityAvatarHero(
                                name = displayName,
                                color = MaterialTheme.colorScheme.primary,
                                avatarResName = displayRes,
                                customAvatarUri = displayCustom,
                                editable = isEditing,
                                onEditAvatar = { showAvatarPicker = true },
                                onViewAvatar = if (!isEditing) {
                                    { showAvatarViewer = true }
                                } else {
                                    null
                                }
                            )
                            if (!isEditing) {
                                Text(
                                    text = displayName,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(top = 10.dp)
                                )
                                if (identityId > 0) {
                                    if (isCurrentIdentity) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(top = 10.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.identity_current_badge),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(
                                                    horizontal = 12.dp,
                                                    vertical = 5.dp
                                                )
                                            )
                                        }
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
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = MaterialTheme.colorScheme.primary
                                            )
                                        ) {
                                            Text(stringResource(R.string.identity_set_current))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isEditing) {
                    identityEditFormItems(
                        name = name,
                        onNameChange = { name = it },
                        nameError = nameBlurred && name.isBlank(),
                        onNameBlur = { nameBlurred = true },
                        nationality = nationality,
                        onNationalityChange = { nationality = it },
                        occupation = occupation,
                        onOccupationChange = { occupation = it },
                        gender = gender,
                        onGenderChange = { genderName = it.name },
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
                } else {
                    identity?.let { current ->
                        identityDetailInfoItems(current)
                    }
                }
            }

            if (isEditing) {
                IdentityBottomActionBar(
                    text = stringResource(R.string.save),
                    enabled = name.isNotBlank() && !isSaving,
                    onClick = {
                        if (name.isNotBlank() && !isSaving) {
                            isSaving = true
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) {
                                        val picked = pendingAvatarUri.takeIf { preferCustomAvatar }
                                        val deleteCustom = !preferCustomAvatar &&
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
                                } finally {
                                    isSaving = false
                                }
                                onBack()
                            }
                        }
                    }
                )
            }
        }

        if (showAvatarViewer && !isEditing && identity != null) {
            val current = identity!!
            IdentityAvatarViewerDialog(
                name = current.name.ifBlank { "?" },
                color = MaterialTheme.colorScheme.primary,
                avatarResName = current.avatarResName,
                customAvatarUri = current.customAvatarUri,
                onDismiss = { showAvatarViewer = false }
            )
        }

        if (showAvatarPicker) {
            IdentityAvatarPickerSheet(
                selectedAvatarRes = avatarResName,
                preferCustomAvatar = preferCustomAvatar,
                showClearCustom = preferCustomAvatar &&
                    (pendingAvatarUri != null || !identity?.customAvatarUri.isNullOrBlank()),
                onSelectPreset = { resName ->
                    preferCustomAvatar = false
                    pendingAvatarUri = null
                    avatarResName = resName
                },
                onPickGallery = {
                    pickAvatarLauncher.launch(
                        PickVisualMediaRequest(PickVisualMedia.ImageOnly)
                    )
                },
                onClearCustom = {
                    pendingAvatarUri = null
                    preferCustomAvatar = false
                },
                onDismissRequest = { showAvatarPicker = false }
            )
        }
    }
}

@Composable
private fun IdentityBottomActionBar(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Divider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .heightIn(min = 50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
