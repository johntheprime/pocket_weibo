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

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ComposeScreen(
    onDismiss: () -> Unit,
    initialShareText: String = "",
    onConsumeInitialShare: () -> Unit = {},
    /** Called after a post is saved successfully, before [onDismiss], with the new post id. */
    onPublished: (Long) -> Unit = {},
    /** Privacy shortcut mode: never load/save drafts and exit instead of revealing the feed. */
    privateMode: Boolean = false,
    onExitPrivateMode: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as PocketWeiboApp
    val identities by app.repository.allIdentities.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeIdentity by app.repository.activeIdentity.collectAsStateWithLifecycle(initialValue = null)
    val composeBackAction by com.pocketweibo.data.prefs.UiPreferences.composeBackActionFlow(app)
        .collectAsStateWithLifecycle(initialValue = com.pocketweibo.data.prefs.UiPreferences.COMPOSE_BACK_DISCARD)
    val scope = rememberCoroutineScope()
    val prepMutex = remember { Mutex() }
    val contentFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var pendingCameraFilePath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }

    var selectedIdentityId by rememberSaveable { mutableStateOf<Long?>(null) }
    val selectedIdentity = identities.find { it.id == selectedIdentityId }
    var content by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    var showIdentityPicker by rememberSaveable { mutableStateOf(false) }
    var preparedImagePaths by rememberSaveable { mutableStateOf(listOf<String>()) }
    val preparedImageFiles = remember(preparedImagePaths) { preparedImagePaths.map(::File) }
    var isPreparingImages by remember { mutableStateOf(false) }
    var isSending by remember { mutableStateOf(false) }
    var useOriginalForThisPost by rememberSaveable { mutableStateOf(false) }
    var showRemindPicker by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    /** When non-null, schedule this reminder on the new post id after a successful publish. */
    var pendingComposeReminder by rememberSaveable(stateSaver = reminderSaver) { mutableStateOf<Pair<Long, String>?>(null) }
    /** Post id + reminder spec waiting for POST_NOTIFICATIONS after publish. */
    var postIdAwaitingReminderPermissionPostId by rememberSaveable { mutableStateOf<Long?>(null) }
    var postIdAwaitingReminderPermissionFireAt by rememberSaveable { mutableStateOf<Long?>(null) }
    var postIdAwaitingReminderPermissionRule by rememberSaveable { mutableStateOf<String?>(null) }
    val postIdAwaitingReminderPermission = remember(
        postIdAwaitingReminderPermissionPostId,
        postIdAwaitingReminderPermissionFireAt,
        postIdAwaitingReminderPermissionRule
    ) {
        val postId = postIdAwaitingReminderPermissionPostId
        val fireAt = postIdAwaitingReminderPermissionFireAt
        val rule = postIdAwaitingReminderPermissionRule
        if (postId != null && fireAt != null && rule != null) postId to (fireAt to rule) else null
    }
    fun setPostIdAwaitingReminderPermission(value: Pair<Long, Pair<Long, String>>?) {
        postIdAwaitingReminderPermissionPostId = value?.first
        postIdAwaitingReminderPermissionFireAt = value?.second?.first
        postIdAwaitingReminderPermissionRule = value?.second?.second
    }

    val notifyPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = postIdAwaitingReminderPermission
        setPostIdAwaitingReminderPermission(null)
        if (granted && pending != null) {
            val (postId, spec) = pending
            val (fireAt, rule) = spec
            scope.launch {
                app.repository.schedulePostReminder(postId, fireAt, rule)
                Toast.makeText(
                    context,
                    context.getString(R.string.reminder_scheduled_toast),
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else if (!granted && pending != null) {
            Toast.makeText(
                context,
                context.getString(R.string.reminder_permission_denied_toast),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val openExactAlarmSettings: () -> Unit = {
        if (Build.VERSION.SDK_INT >= 31) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }
    val openAppDetailsSettings: () -> Unit = {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    LaunchedEffect(preparedImageFiles.size) {
        if (preparedImageFiles.isEmpty()) useOriginalForThisPost = false
    }

    var lastContentEditedAt by remember { mutableStateOf(SystemClock.elapsedRealtime()) }
    val composeOpenedAt = remember { SystemClock.elapsedRealtime() }
    var lastPostedAt by remember { mutableStateOf(0L) }

    val preparedSnapshot by rememberUpdatedState(preparedImagePaths)
    DisposableEffect(Unit) {
        onDispose {
            // Rotation recreates the composer; keep the staged images so they can be restored.
            if (context.findActivity()?.isChangingConfigurations == true) return@onDispose
            preparedSnapshot.forEach { path ->
                val f = File(path)
                if (f.exists()) f.delete()
            }
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            prepMutex.withLock {
                isPreparingImages = true
                try {
                    val merged = preparedImagePaths.toMutableList()
                    val slotsLeft = (9 - merged.size).coerceAtLeast(0)
                    if (slotsLeft == 0) return@withLock
                    val toProcess = uris.take(slotsLeft)
                    for (u in toProcess) {
                        val f = PostAttachmentStorage.prepareOneGalleryImage(
                            context,
                            u,
                            useOriginalForThisPost
                        )
                        if (f != null) merged.add(f.absolutePath)
                    }
                    preparedImagePaths = merged.take(9)
                } finally {
                    isPreparingImages = false
                }
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUriString?.let(Uri::parse)
        val cap = pendingCameraFilePath?.let(::File)
        pendingCameraUriString = null
        pendingCameraFilePath = null
        if (!success) {
            cap?.delete()
            return@rememberLauncherForActivityResult
        }
        if (uri == null) {
            cap?.delete()
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            prepMutex.withLock {
                isPreparingImages = true
                try {
                    val merged = preparedImagePaths.toMutableList()
                    val slotsLeft = (9 - merged.size).coerceAtLeast(0)
                    if (slotsLeft == 0) {
                        cap?.delete()
                        return@withLock
                    }
                    try {
                        val f = PostAttachmentStorage.prepareOneGalleryImage(
                            context,
                            uri,
                            useOriginalForThisPost
                        )
                        if (f != null) {
                            merged.add(f.absolutePath)
                            preparedImagePaths = merged.take(9)
                        }
                    } finally {
                        cap?.delete()
                    }
                } finally {
                    isPreparingImages = false
                }
            }
        }
    }

    fun startComposeCameraCapture() {
        val slotsLeft = (9 - preparedImagePaths.size).coerceAtLeast(0)
        if (slotsLeft == 0 || isPreparingImages) return
        val file = ShareCache.file(context, "compose_capture_${System.currentTimeMillis()}.jpg")
        val u = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file
        )
        pendingCameraFilePath = file.absolutePath
        pendingCameraUriString = u.toString()
        takePictureLauncher.launch(u)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startComposeCameraCapture()
    }

    var didInit by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!didInit) {
            if (initialShareText.isNotBlank()) {
                // Keep a trailing space (topic "Post again" prefill) and put the cursor after it.
                val prefilled = clipComposeText(initialShareText.trimStart())
                content = TextFieldValue(
                    text = prefilled,
                    selection = TextRange(prefilled.length)
                )
                lastContentEditedAt = SystemClock.elapsedRealtime()
                onConsumeInitialShare()
            } else if (!privateMode && content.text.isEmpty() && preparedImagePaths.isEmpty()) {
                // Private shortcut mode must not surface an older draft on screen.
                // Skip draft reload when state was already restored (e.g. after rotation).
                val draft = app.repository.loadDraft()
                if (draft != null) {
                    val draftText = clipComposeText(draft.first)
                    content = TextFieldValue(
                        text = draftText,
                        selection = TextRange(draftText.length)
                    )
                    lastContentEditedAt = SystemClock.elapsedRealtime()
                    val identityId = draft.second
                    if (identityId > 0L) {
                        selectedIdentityId = identityId
                    }
                }
            }
            didInit = true
        }
        delay(50L)
        contentFocusRequester.requestFocus()
        keyboardController?.show()
    }

    fun saveDraftAndDismiss() {
        scope.launch {
            if (!privateMode && content.text.isNotBlank() && selectedIdentity != null) {
                app.repository.saveDraft(content.text, selectedIdentity!!.id)
            }
            onDismiss()
        }
    }

    fun discardAndDismiss() {
        pendingComposeReminder = null
        scope.launch {
            if (!privateMode) {
                app.repository.clearDraft()
            }
            preparedImagePaths.forEach { path ->
                val f = File(path)
                if (f.exists()) f.delete()
            }
            preparedImagePaths = emptyList()
            if (privateMode) {
                onExitPrivateMode()
            } else {
                onDismiss()
            }
        }
    }

    fun handleBack() {
        val hasContent = content.text.isNotBlank() || preparedImagePaths.isNotEmpty()
        when {
            privateMode -> onExitPrivateMode()
            !hasContent -> {
                scope.launch {
                    app.repository.clearDraft()
                    onDismiss()
                }
            }
            composeBackAction == com.pocketweibo.data.prefs.UiPreferences.COMPOSE_BACK_SAVE_DRAFT -> saveDraftAndDismiss()
            composeBackAction == com.pocketweibo.data.prefs.UiPreferences.COMPOSE_BACK_ASK -> showDiscardConfirm = true
            else -> discardAndDismiss() // default: discard
        }
    }

    LaunchedEffect(activeIdentity) {
        if (selectedIdentityId == null && activeIdentity != null) {
            selectedIdentityId = activeIdentity!!.id
        }
    }

    fun performSend() {
        if (selectedIdentity == null) return
        if (!content.text.isNotBlank() && preparedImagePaths.isEmpty()) return
        if (isSending || isPreparingImages) return
        isSending = true
        lastPostedAt = SystemClock.elapsedRealtime()
        val identityId = selectedIdentity!!.id
        val text = content.text
        val filesToSend = preparedImageFiles.toList()
        scope.launch {
            try {
                val reminderSpec = pendingComposeReminder
                pendingComposeReminder = null
                val newPostId = app.repository.insertPostWithPreparedGallery(
                    identityId = identityId,
                    content = text,
                    preparedFiles = filesToSend,
                )
                if (reminderSpec != null) {
                    val (fireAt, rule) = reminderSpec
                    if (!isReminderFireTimeValid(fireAt, System.currentTimeMillis())) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.post_detail_remind_time_past),
                            Toast.LENGTH_SHORT
                        ).show()
                    } else if (
                        Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        setPostIdAwaitingReminderPermission(newPostId to (fireAt to rule))
                        notifyPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        app.repository.schedulePostReminder(newPostId, fireAt, rule)
                        Toast.makeText(
                            context,
                            context.getString(R.string.reminder_scheduled_toast),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                app.repository.clearDraft()
                preparedImagePaths = emptyList()
                onPublished(newPostId)
                onDismiss()
            } finally {
                isSending = false
            }
        }
    }

    val canQuickSend =
        (content.text.isNotBlank() || preparedImagePaths.isNotEmpty()) &&
            selectedIdentity != null &&
            !isSending &&
            !isPreparingImages
    val canQuickSendState by rememberUpdatedState(canQuickSend)
    val performSendAction by rememberUpdatedState(newValue = { performSend() })

    ShakeToSendEffect(
        canSend = (content.text.isNotBlank() || preparedImagePaths.isNotEmpty()) &&
            selectedIdentity != null &&
            !isSending &&
            !isPreparingImages,
        lastContentEditedAtMark = lastContentEditedAt,
        composeOpenedAtMark = composeOpenedAt,
        lastPostedAtMark = lastPostedAt,
        onShakeSend = { performSend() }
    )

    val formScrollState = rememberScrollState()

    SwipeBackHandler(onSwipeBack = { handleBack() }, enabled = !privateMode) {
        Surface(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        color = Background
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            if (isPreparingImages) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = WeiboOrange
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    pendingComposeReminder = null
                    if (privateMode) {
                        onExitPrivateMode()
                    } else {
                        // X close keeps a draft (explicit "save for later").
                        if (content.text.isNotBlank()) {
                            scope.launch { app.repository.saveDraft(content.text, selectedIdentity?.id ?: 0L) }
                        }
                        onDismiss()
                    }
                }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.close_cd),
                        tint = GrayDark
                    )
                }

                Text(
                    text = stringResource(R.string.title_compose),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = GrayDark
                )

                Button(
                    onClick = { performSend() },
                    enabled = (content.text.isNotBlank() || preparedImageFiles.isNotEmpty()) &&
                        selectedIdentity != null &&
                        !isSending &&
                        !isPreparingImages,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WeiboOrange,
                        disabledContainerColor = GrayLight
                    )
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(stringResource(R.string.compose_send))
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = true)
                    .fillMaxWidth()
                    .verticalScroll(formScrollState)
            ) {
                val composeDoubleTapBlankCd = stringResource(R.string.compose_double_tap_blank_cd)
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
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { showIdentityPicker = !showIdentityPicker }
                        ) {
                            if (selectedIdentity != null) {
                                Avatar(
                                    name = selectedIdentity!!.name,
                                    color = Color(0xFF4A90D9),
                                    size = 32.dp,
                                    avatarResName = selectedIdentity!!.avatarResName,
                                    customAvatarUri = selectedIdentity!!.customAvatarUri
                                )
                                Text(
                                    text = selectedIdentity!!.name,
                                    fontSize = 14.sp,
                                    color = GrayDark,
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
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }

                        if (showIdentityPicker && identities.isNotEmpty()) {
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
                                            .clickable {
                                                selectedIdentityId = identity.id
                                                showIdentityPicker = false
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = identity.name.first().toString().uppercase(),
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
                            onValueChange = { newValue ->
                                // Never reject an edit (e.g. a large clipboard paste) outright:
                                // keep as much as fits in the character limit instead.
                                val clipped = clipComposeText(newValue.text)
                                if (clipped != content.text) {
                                    content = newValue.copy(
                                        text = clipped,
                                        selection = TextRange(
                                            newValue.selection.start.coerceAtMost(clipped.length),
                                            newValue.selection.end.coerceAtMost(clipped.length)
                                        )
                                    )
                                    lastContentEditedAt = SystemClock.elapsedRealtime()
                                } else {
                                    content = newValue
                                }
                            },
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
                                    onCheckedChange = { useOriginalForThisPost = it }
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
                                            onClick = {
                                                if (file.exists()) file.delete()
                                                preparedImagePaths =
                                                    preparedImagePaths.filter { it != file.absolutePath }
                                            },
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
                                                        onClick = {
                                                            preparedImagePaths = preparedImagePaths.toMutableList()
                                                                .apply { add(index - 1, removeAt(index)) }
                                                        },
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
                                                        onClick = {
                                                            preparedImagePaths = preparedImagePaths.toMutableList()
                                                                .apply { add(index + 1, removeAt(index)) }
                                                        },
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 160.dp)
                        .semantics { contentDescription = composeDoubleTapBlankCd }
                        .pointerInput(canQuickSend) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (canQuickSendState) performSendAction()
                                }
                            )
                        }
                )
            }

            pendingComposeReminder?.let { (fireAt, rule) ->
                PendingReminderChip(
                    fireAtMillis = fireAt,
                    repeatRule = rule,
                    onEdit = { showRemindPicker = true },
                    onRemove = { pendingComposeReminder = null },
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(top = 4.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ActionButton(
                    icon = Icons.Default.Image,
                    label = stringResource(R.string.compose_label_image),
                    onClick = { imagePickerLauncher.launch("image/*") }
                )
                ActionButton(
                    icon = Icons.Default.PhotoCamera,
                    label = stringResource(R.string.compose_label_camera),
                    onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                            PackageManager.PERMISSION_GRANTED
                        ) {
                            startComposeCameraCapture()
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }
                )
                ActionButton(
                    icon = Icons.Default.Alarm,
                    label = stringResource(R.string.compose_label_remind),
                    contentDescription = stringResource(R.string.compose_remind_cd),
                    onClick = { showRemindPicker = true }
                )
            }

            if (identities.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.compose_no_identity_hint),
                        fontSize = 14.sp,
                        color = GrayMiddle
                    )
                }
            }
        }

        if (showRemindPicker) {
            ReminderPickerDialog(
                onDismissRequest = { showRemindPicker = false },
                onScheduleAt = { fireAt, rule ->
                    if (!isReminderFireTimeValid(fireAt, System.currentTimeMillis())) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.post_detail_remind_time_past),
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        // Attach to the draft; publishing is always an explicit Send tap.
                        pendingComposeReminder = fireAt to rule
                        showRemindPicker = false
                        Toast.makeText(
                            context,
                            context.getString(R.string.compose_reminder_attached_toast),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onOpenExactAlarmSettings = openExactAlarmSettings,
                onOpenAppDetailsSettings = openAppDetailsSettings,
                titleText = stringResource(R.string.compose_remind_title),
                additionalHint = stringResource(R.string.compose_remind_after_publish_hint),
                initialRepeatRule = pendingComposeReminder?.second ?: ReminderRepeatRule.NONE,
                initialCustomFireAtMillis = pendingComposeReminder?.first
            )
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text(stringResource(R.string.compose_discard_confirm_title)) },
            text = { Text(stringResource(R.string.compose_discard_confirm_message)) },
            confirmButton = {
                Button(onClick = {
                    showDiscardConfirm = false
                    discardAndDismiss()
                }) {
                    Text(stringResource(R.string.compose_discard_confirm_discard))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text(stringResource(R.string.compose_discard_confirm_keep))
                }
            }
        )
    }
    }
}

@Composable
private fun PendingReminderChip(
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
private fun ActionButton(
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
