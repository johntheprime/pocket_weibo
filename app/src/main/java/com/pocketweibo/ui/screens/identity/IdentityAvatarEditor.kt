package com.pocketweibo.ui.screens.identity

import androidx.compose.foundation.lazy.LazyListScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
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
import com.pocketweibo.ui.theme.GrayLight
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.WeiboOrange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Hand-drawn sketch-style presets (Open Peeps, CC0) via DiceBear; see `legal/open_peeps_notice.txt`. */
internal val avatarSketchMalePresets = listOf(
    "avatar_sketch_m1", "avatar_sketch_m2", "avatar_sketch_m3", "avatar_sketch_m4"
)

internal val avatarSketchFemalePresets = listOf(
    "avatar_sketch_f1", "avatar_sketch_f2", "avatar_sketch_f3", "avatar_sketch_f4"
)

@Composable
private fun PresetAvatarThumbnail(resName: String, size: Int) {
    val context = LocalContext.current
    val resourceId = context.resources.getIdentifier(resName, "drawable", context.packageName)
    
    if (resourceId != 0) {
        Image(
            painter = androidx.compose.ui.res.painterResource(id = resourceId),
            contentDescription = null,
            modifier = Modifier
                .size(size.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = Modifier
                .size(size.dp)
                .background(Color(0xFF4A90D9), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.me_avatar_placeholder),
                color = Color.White,
                fontSize = (size / 2).sp
            )
        }
    }
}

@Composable
private fun PresetAvatarRow(
    resName: String,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .border(
                width = if (selected) 3.dp else 0.dp,
                color = if (selected) WeiboOrange else Color.Transparent,
                shape = CircleShape
            )
            .clickable(onClick = onSelect),
        contentAlignment = Alignment.Center
    ) {
        PresetAvatarThumbnail(resName = resName, size = 48)
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = WeiboOrange,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(20.dp)
                    .background(Color.White, CircleShape)
            )
        }
    }
}

internal fun LazyListScope.identityAvatarEditorItems(
    selectedAvatarRes: String,
    preferCustomAvatar: Boolean,
    showClearCustom: Boolean,
    onPickGallery: () -> Unit,
    onClearCustom: () -> Unit,
    onSelectPreset: (String) -> Unit
) {
    item {
        Text(
            text = stringResource(R.string.select_avatar),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = GrayDark,
            modifier = Modifier.padding(16.dp, 12.dp, 16.dp, 8.dp)
        )
    }

    item {
        val galleryCd = stringResource(R.string.identity_avatar_from_gallery_cd)
        val clearCustomCd = stringResource(R.string.identity_avatar_clear_custom_cd)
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
                    text = stringResource(R.string.identity_avatar_section_custom),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GrayDark
                )
                OutlinedButton(
                    onClick = onPickGallery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .semantics {
                            contentDescription = galleryCd
                        },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WeiboOrange)
                ) {
                    Text(stringResource(R.string.identity_avatar_from_gallery))
                }
                if (showClearCustom) {
                    TextButton(
                        onClick = onClearCustom,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .semantics {
                                contentDescription = clearCustomCd
                            }
                    ) {
                        Text(
                            text = stringResource(R.string.identity_avatar_clear_custom),
                            color = GrayMiddle
                        )
                    }
                }
            }
        }
    }

    item {
        Text(
            text = stringResource(R.string.identity_avatar_section_sketch_male),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = GrayDark,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }

    item {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(avatarSketchMalePresets) { resName ->
                    val selected = !preferCustomAvatar && selectedAvatarRes == resName
                    PresetAvatarRow(
                        resName = resName,
                        selected = selected,
                        onSelect = { onSelectPreset(resName) }
                    )
                }
            }
        }
    }

    item {
        Text(
            text = stringResource(R.string.identity_avatar_section_sketch_female),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = GrayDark,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }

    item {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(avatarSketchFemalePresets) { resName ->
                    val selected = !preferCustomAvatar && selectedAvatarRes == resName
                    PresetAvatarRow(
                        resName = resName,
                        selected = selected,
                        onSelect = { onSelectPreset(resName) }
                    )
                }
            }
        }
    }
}
