package com.pocketweibo.ui.screens.compose

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pocketweibo.R
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.data.local.entity.IdentityEntity
import com.pocketweibo.data.media.PostAttachmentStorage
import com.pocketweibo.reminder.ReminderRepeatRule
import com.pocketweibo.ui.components.Avatar
import com.pocketweibo.ui.components.SwipeBackHandler
import com.pocketweibo.ui.reminder.ReminderPickerDialog
import com.pocketweibo.ui.reminder.isReminderFireTimeValid
import com.pocketweibo.ui.theme.Background
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.GrayLight
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.Surface
import com.pocketweibo.ui.theme.WeiboOrange
import com.pocketweibo.ui.util.COMPOSE_MAX_CHARS
import com.pocketweibo.ui.util.clipComposeText
import com.pocketweibo.ui.util.findActivity
import com.pocketweibo.ui.util.formatReminderFireAt
import com.pocketweibo.ui.util.identityDisplayName
import com.pocketweibo.ui.util.isTodoMarked
import com.pocketweibo.ui.util.reminderRepeatShortLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import com.pocketweibo.data.media.ShareCache

private val reminderSaver: Saver<Pair<Long, String>?, Any> = listSaver(
    save = { value -> if (value == null) emptyList() else listOf(value.first, value.second) },
    restore = { list ->
        if (list.size == 2) {
            val fireAt = list[0] as? Long
            val rule = list[1] as? String
            if (fireAt != null && rule != null) fireAt to rule else null
        } else {
            null
        }
    }
)

@Composable
internal fun ComposeEditorCard(
    identities: List<IdentityEntity>,
    selectedIdentity: IdentityEntity?,
    identitySelectionEnabled: Boolean,
    showIdentityPicker: Boolean,
    onToggleIdentityPicker: () -> Unit,
    onSelectIdentity: (Long) -> Unit,
    onInsertTodo: () -> Unit,
    showTodoShortcut: Boolean,
    content: TextFieldValue,
    onContentChange: (TextFieldValue) -> Unit,
    contentFocusRequester: FocusRequester,
    preparedImageFiles: List<File>,
    onRemoveImage: (File) -> Unit,
    onMoveImage: (from: Int, to: Int) -> Unit,
    isPreparingImages: Boolean,
    useOriginalForThisPost: Boolean,
    onUseOriginalChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val selectedName = selectedIdentity?.let { identityDisplayName(it.name) }
    val todoActive = isTodoMarked(content.text)
Surface(
    modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp),
    color = Surface,
    shape = RoundedCornerShape(8.dp)
) {
    Column(
        modifier = Modifier.padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = identitySelectionEnabled) { onToggleIdentityPicker() }
                    .padding(vertical = 2.dp)
            ) {
                if (selectedIdentity != null && selectedName != null) {
                    Avatar(
                        name = selectedName,
                        color = Color(0xFF4A90D9),
                        size = 32.dp,
                        avatarResName = selectedIdentity.avatarResName,
                        customAvatarUri = selectedIdentity.customAvatarUri
                    )
                    Text(
                        text = selectedName,
                        fontSize = 14.sp,
                        color = GrayDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(GrayLight, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "?", fontSize = 14.sp, color = GrayMiddle)
                    }
                    Text(
                        text = stringResource(R.string.compose_select_identity),
                        fontSize = 14.sp,
                        color = GrayMiddle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
            if (showTodoShortcut) {
                Spacer(modifier = Modifier.size(8.dp))
                TodoShortcutChip(active = todoActive, onClick = onInsertTodo)
            }
        }

        if (identitySelectionEnabled && showIdentityPicker && identities.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(identities) { identity ->
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                if (selectedIdentity?.id == identity.id)
                                    Color(0xFF4A90D9)
                                else
                                    GrayLight,
                                CircleShape
                            )
                            .border(
                                width = if (selectedIdentity?.id == identity.id) 2.dp else 0.dp,
                                color = if (selectedIdentity?.id == identity.id) GrayDark else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { onSelectIdentity(identity.id) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = identityDisplayName(identity.name).first().toString().uppercase(),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        TextField(
            value = content,
            onValueChange = onContentChange,
            placeholder = { Text(stringResource(R.string.compose_content_hint), color = GrayMiddle) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .focusRequester(contentFocusRequester),
            colors = TextFieldDefaults.colors(
                unfocusedContainerColor = Color.Transparent,
                focusedContainerColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent
            ),
            minLines = 5
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.End
        ) {
            // FP-P3: counter turns red and is announced when close to the limit.
            val nearLimit = content.text.length > COMPOSE_MAX_CHARS - 100
            val remaining = (COMPOSE_MAX_CHARS - content.text.length).coerceAtLeast(0)
            val counterCd = stringResource(R.string.compose_chars_remaining_cd, remaining)
            Text(
                text = "${content.text.length}/$COMPOSE_MAX_CHARS",
                fontSize = 12.sp,
                color = if (nearLimit) Color(0xFFFF5136) else GrayMiddle,
                modifier = Modifier.semantics {
                    contentDescription = counterCd
                    if (nearLimit) liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite
                }
            )
        }
        if (preparedImageFiles.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.compose_per_post_original_title),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = GrayDark,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
                Switch(
                    checked = useOriginalForThisPost,
                    onCheckedChange = onUseOriginalChange
                )
            }
        }
        if (isPreparingImages) {
            Text(
                text = stringResource(R.string.compose_preparing_images),
                fontSize = 11.sp,
                color = WeiboOrange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            )
        }

        if (preparedImageFiles.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(preparedImageFiles, key = { _, f -> f.absolutePath }) { index, file ->
                    Box(
                        modifier = Modifier.size(80.dp)
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(file)
                                .crossfade(true)
                                .build(),
                            contentDescription = stringResource(R.string.compose_image_cd),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(80.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        IconButton(
                            onClick = { onRemoveImage(file) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(20.dp)
                                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.compose_remove_image_cd),
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        // FP-P3: reorder attached images; order is kept when publishing.
                        if (preparedImageFiles.size > 1) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (index > 0) {
                                    IconButton(
                                        onClick = { onMoveImage(index, index - 1) },
                                        modifier = Modifier
                                            .size(24.dp)
                                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowLeft,
                                            contentDescription = stringResource(R.string.compose_move_image_left_cd, index + 1),
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else {
                                    Box(modifier = Modifier.size(24.dp))
                                }
                                if (index < preparedImageFiles.lastIndex) {
                                    IconButton(
                                        onClick = { onMoveImage(index, index + 1) },
                                        modifier = Modifier
                                            .size(24.dp)
                                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowRight,
                                            contentDescription = stringResource(R.string.compose_move_image_right_cd, index + 1),
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
}
