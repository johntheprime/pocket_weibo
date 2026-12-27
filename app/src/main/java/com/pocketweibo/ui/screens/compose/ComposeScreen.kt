package com.pocketweibo.ui.screens.compose

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.pocketweibo.R
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.data.AnonymousIdentity
import com.pocketweibo.data.media.PostAttachmentStorage
import com.pocketweibo.ui.theme.PocketTheme
import com.pocketweibo.ui.util.clipComposeText
import com.pocketweibo.ui.util.deriveRecentHashtags
import com.pocketweibo.ui.util.insertComposeHashtag
import com.pocketweibo.ui.util.insertComposeTodoPrefix
import com.pocketweibo.ui.util.findActivity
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
    val composeReminderAutoPublish by
        com.pocketweibo.data.prefs.UiPreferences.composeReminderAutoPublishFlow(app)
            .collectAsStateWithLifecycle(initialValue = true)
    val composeRecentTopicsEnabled by
        com.pocketweibo.data.prefs.UiPreferences.composeRecentTopicsEnabledFlow(app)
            .collectAsStateWithLifecycle(initialValue = false)
    val composeTodoShortcutEnabled by
        com.pocketweibo.data.prefs.UiPreferences.composeTodoShortcutEnabledFlow(app)
            .collectAsStateWithLifecycle(initialValue = true)
    val allPosts by app.repository.allPosts.collectAsStateWithLifecycle(initialValue = emptyList())
    val topicAliasRows by app.repository.topicAliases.collectAsStateWithLifecycle(initialValue = emptyList())
    val recentTopics = remember(allPosts, topicAliasRows, composeRecentTopicsEnabled) {
        if (!composeRecentTopicsEnabled) {
            emptyList()
        } else {
            deriveRecentHashtags(
                posts = allPosts.map { it.createdAt to it.content },
                aliases = topicAliasRows.associate { it.fromKey to it.toKey }
            )
        }
    }
    val scope = rememberCoroutineScope()
    val prepMutex = remember { Mutex() }
    val contentFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var pendingCameraFilePath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }

    var selectedIdentityId by rememberSaveable { mutableStateOf<Long?>(null) }
    // F-132: zen posts through one constant account, regardless of the active identity.
    val zenAnonymous = PocketTheme.style.useAnonymousIdentity
    // When no user identity is selected or active, fall back to the anonymous account so
    // composing is always possible.
    val effectiveIdentity = resolveComposeAuthorIdentity(
        identities = identities,
        zenAnonymous = zenAnonymous,
        selectedIdentityId = selectedIdentityId,
        activeIdentity = activeIdentity,
    )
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

    val openExactAlarmSettings: () -> Unit = { openComposeExactAlarmSettings(context) }
    val openAppDetailsSettings: () -> Unit = { openComposeAppDetailsSettings(context) }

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
            if (!privateMode && content.text.isNotBlank() && effectiveIdentity != null) {
                app.repository.saveDraft(content.text, effectiveIdentity.id)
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

    ComposeIdentityBootstrap(
        app = app,
        zenAnonymous = zenAnonymous,
        identities = identities,
        activeIdentity = activeIdentity,
        selectedIdentityId = selectedIdentityId,
        onSelectedIdentityIdChange = { selectedIdentityId = it },
    )

    fun performSend(reminderSpecOverride: Pair<Long, String>? = null): Boolean {
        if (effectiveIdentity == null) return false
        if (!content.text.isNotBlank() && preparedImagePaths.isEmpty()) return false
        if (isSending || isPreparingImages) return false
        isSending = true
        lastPostedAt = SystemClock.elapsedRealtime()
        val identityId = effectiveIdentity.id
        val text = content.text
        val filesToSend = preparedImageFiles.toList()
        val reminderSpec = reminderSpecOverride ?: pendingComposeReminder
        pendingComposeReminder = null
        scope.launch {
            try {
                publishComposePost(
                    repository = app.repository,
                    context = context,
                    identityId = identityId,
                    text = text,
                    filesToSend = filesToSend,
                    reminderSpec = reminderSpec,
                    onRequestNotificationPermission = { postId, fireAt, rule ->
                        setPostIdAwaitingReminderPermission(postId to (fireAt to rule))
                        notifyPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                    onPublished = { newPostId ->
                        preparedImagePaths = emptyList()
                        onPublished(newPostId)
                        onDismiss()
                    }
                )
            } finally {
                isSending = false
            }
        }
        return true
    }

    val canQuickSend =
        (content.text.isNotBlank() || preparedImagePaths.isNotEmpty()) &&
            effectiveIdentity != null &&
            !isSending &&
            !isPreparingImages
    val canQuickSendState by rememberUpdatedState(canQuickSend)
    val performSendAction by rememberUpdatedState(newValue = { performSend() })

    ShakeToSendEffect(
        canSend = (content.text.isNotBlank() || preparedImagePaths.isNotEmpty()) &&
            effectiveIdentity != null &&
            !isSending &&
            !isPreparingImages,
        lastContentEditedAtMark = lastContentEditedAt,
        composeOpenedAtMark = composeOpenedAt,
        lastPostedAtMark = lastPostedAt,
        onShakeSend = { performSend() }
    )

    val sendEnabled = canQuickSend

    ComposeScreenLayout(
        modifier = modifier,
        privateMode = privateMode,
        isPreparingImages = isPreparingImages,
        isSending = isSending,
        sendEnabled = sendEnabled,
        onClose = {
            pendingComposeReminder = null
            if (privateMode) {
                onExitPrivateMode()
            } else {
                // X close keeps a draft (explicit "save for later").
                if (content.text.isNotBlank()) {
                    scope.launch { app.repository.saveDraft(content.text, effectiveIdentity?.id ?: 0L) }
                }
                onDismiss()
            }
        },
        onSend = { performSend() },
        onBack = { handleBack() },
        canQuickSend = canQuickSend,
        onQuickSend = { performSend() },
        identities = AnonymousIdentity.visibleUserIdentities(identities),
        selectedIdentity = effectiveIdentity,
        identitySelectionEnabled = !zenAnonymous,
        showIdentityPicker = showIdentityPicker && !zenAnonymous,
        onToggleIdentityPicker = { showIdentityPicker = !showIdentityPicker },
        onSelectIdentity = { id ->
            selectedIdentityId = id
            showIdentityPicker = false
        },
        onInsertTodo = {
            val updated = insertComposeTodoPrefix(content)
            if (updated != content) {
                content = updated
                lastContentEditedAt = SystemClock.elapsedRealtime()
            }
            runCatching { contentFocusRequester.requestFocus() }
        },
        showTodoShortcut = composeTodoShortcutEnabled,
        content = content,
        onContentChange = { newValue ->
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
        recentTopics = recentTopics,
        onSelectRecentTopic = { tag ->
            content = insertComposeHashtag(content, tag.displayName)
            lastContentEditedAt = SystemClock.elapsedRealtime()
            runCatching { contentFocusRequester.requestFocus() }
        },
        contentFocusRequester = contentFocusRequester,
        preparedImageFiles = preparedImageFiles,
        onRemoveImage = { file ->
            if (file.exists()) file.delete()
            preparedImagePaths = preparedImagePaths.filter { it != file.absolutePath }
        },
        onMoveImage = { from, to ->
            preparedImagePaths = preparedImagePaths.toMutableList()
                .apply { add(to, removeAt(from)) }
        },
        useOriginalForThisPost = useOriginalForThisPost,
        onUseOriginalChange = { useOriginalForThisPost = it },
        pendingComposeReminder = pendingComposeReminder,
        onEditReminder = { showRemindPicker = true },
        onRemoveReminder = { pendingComposeReminder = null },
        onPickImage = { imagePickerLauncher.launch("image/*") },
        onCameraClick = {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                startComposeCameraCapture()
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        },
        onRemindClick = { showRemindPicker = true },
        showRemindPicker = showRemindPicker,
        reminderAutoPublish = composeReminderAutoPublish,
        onDismissRemindPicker = { showRemindPicker = false },
        onAttachReminder = { spec ->
            showRemindPicker = false
            val publishing = composeReminderAutoPublish && performSend(spec)
            if (!publishing) pendingComposeReminder = spec
            publishing
        },
        onOpenExactAlarmSettings = openExactAlarmSettings,
        onOpenAppDetailsSettings = openAppDetailsSettings,
        showDiscardConfirm = showDiscardConfirm,
        onDismissDiscardConfirm = { showDiscardConfirm = false },
        onDiscardConfirm = {
            showDiscardConfirm = false
            discardAndDismiss()
        }
    )
}
