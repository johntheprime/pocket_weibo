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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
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
internal fun PendingReminderChip(
    fireAtMillis: Long,
    repeatRule: String,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val fireText = remember(fireAtMillis) { context.resources.formatReminderFireAt(fireAtMillis) }
    val repeatShort = remember(repeatRule) { context.resources.reminderRepeatShortLabel(repeatRule) }
    val label = if (repeatShort != null) {
        stringResource(R.string.compose_reminder_chip_repeat, fireText, repeatShort)
    } else {
        stringResource(R.string.compose_reminder_chip_once, fireText)
    }
    val editCd = stringResource(R.string.compose_reminder_edit_cd)
    val removeCd = stringResource(R.string.compose_reminder_remove_cd)
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = WeiboOrange.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, WeiboOrange.copy(alpha = 0.24f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .clickable(onClickLabel = editCd, onClick = onEdit)
                .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Alarm,
                contentDescription = null,
                tint = WeiboOrange,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = GrayDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = WeiboOrange,
                modifier = Modifier.size(18.dp)
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = removeCd,
                    tint = GrayMiddle,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun TodoShortcutChip(
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    val shortcutCd = stringResource(R.string.compose_todo_shortcut_cd)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (active) WeiboOrange else WeiboOrange.copy(alpha = 0.10f))
            .border(
                width = 1.dp,
                color = if (active) WeiboOrange else WeiboOrange.copy(alpha = 0.28f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = shortcutCd }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (active) Icons.Default.Check else Icons.Default.Add,
            contentDescription = null,
            tint = if (active) Color.White else WeiboOrange,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.size(4.dp))
        Text(
            text = stringResource(R.string.compose_todo_shortcut_label),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) Color.White else WeiboOrange,
            maxLines = 1
        )
    }
}

@Composable
internal fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    contentDescription: String? = null,
    tint: Color = WeiboOrange,
) {
    val cd = contentDescription ?: label
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = cd,
            tint = tint,
            modifier = Modifier.size(28.dp)
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = GrayMiddle,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
