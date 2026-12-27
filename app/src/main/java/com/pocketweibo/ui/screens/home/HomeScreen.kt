package com.pocketweibo.ui.screens.home

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketweibo.R
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.data.AnonymousIdentity
import com.pocketweibo.data.local.dao.PostWithIdentity
import com.pocketweibo.data.local.entity.IdentityEntity
import com.pocketweibo.ui.components.COMMENT_SHEET_MAX_HEIGHT_FRACTION
import com.pocketweibo.ui.components.CommentBottomSheet
import com.pocketweibo.ui.theme.Background
import com.pocketweibo.ui.theme.PocketTheme
import com.pocketweibo.ui.theme.WeiboOrange
import com.pocketweibo.ui.reminder.ReminderPickerDialog
import com.pocketweibo.ui.reminder.isReminderFireTimeValid
import com.pocketweibo.ui.util.identityDisplayName
import com.pocketweibo.ui.util.parseSearchKeywords
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class PendingHomeReminder(val postId: Long, val fireAt: Long, val rule: String)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class, ExperimentalComposeUiApi::class)
@Composable
fun HomeScreen(
    onPostClick: (Long) -> Unit = {},
    onTopicClick: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onNavigateToDiscover: () -> Unit = {},
    /** FP-P3: empty-feed action opens the composer. */
    onCompose: () -> Unit = {},
    listState: LazyListState,
    /** Incremented when user double-taps the Home tab or publishes a post: clear search filter and replay refresh affordance. */
    scrollToLatestSignal: Int = 0,
    /** Last `scrollToLatestSignal` already applied (lives in `MainScreen` so remounting this composable does not replay the affordance). */
    scrollToLatestConsumedSignal: Int = 0,
    onScrollToLatestConsumed: () -> Unit = {},
    /** Search lives in MainScreen so it survives opening a post and coming back. */
    search: HomeSearchState = HomeSearchState(),
    onSearchChange: (HomeSearchState) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as PocketWeiboApp
    val chrome = PocketTheme.style.chrome
    val homeTitleText = chrome.resolvedHomeTitle(
        stringResource(R.string.title_home),
        stringResource(R.string.app_name)
    )
    val viewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(app.repository)
    )

    // null = not loaded yet; avoids flashing the empty state when HomeScreen remounts.
    val posts by app.repository.allPosts.collectAsStateWithLifecycle(initialValue = null)
    val commentSearchRows by app.repository.allCommentsForSearch.collectAsStateWithLifecycle(initialValue = emptyList())
    val identities by app.repository.allIdentities.collectAsStateWithLifecycle(initialValue = emptyList())
    val pendingReminders by app.repository.observePostReminders()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val nextReminderByPostId = remember(pendingReminders) {
        pendingReminders
            .groupBy { it.postId }
            .mapValues { (_, rows) -> rows.minBy { it.fireAtMillis } }
    }
    val comments by viewModel.comments.collectAsStateWithLifecycle()
    val showCommentSheet by viewModel.showCommentSheet.collectAsStateWithLifecycle()
    val selectedPostId by viewModel.selectedPostId.collectAsStateWithLifecycle()
    val activeIdentity by app.repository.activeIdentity.collectAsStateWithLifecycle(initialValue = null)
    val commentAuthorIdentity = activeIdentity
        ?: identities.firstOrNull { AnonymousIdentity.isAnonymous(it.name) }

    val commentSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val titleQuickAccessSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val scope = rememberCoroutineScope()

    // Room under the last feed item so any post can be pinned to the top of the list while the
    // comment panel (half the screen) is open, including the last post of a short feed.
    val commentPanelReserve =
        (LocalConfiguration.current.screenHeightDp * COMMENT_SHEET_MAX_HEIGHT_FRACTION).dp

    var remindPickerPostId by remember { mutableStateOf<Long?>(null) }
    var pendingHomeReminder by remember { mutableStateOf<PendingHomeReminder?>(null) }

    val notifyPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingHomeReminder
        pendingHomeReminder = null
        if (granted && pending != null) {
            scope.launch {
                app.repository.schedulePostReminder(pending.postId, pending.fireAt, pending.rule)
            }
            Toast.makeText(
                context,
                context.getString(R.string.reminder_scheduled_toast),
                Toast.LENGTH_SHORT
            ).show()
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

    fun tryScheduleHomeReminder(postId: Long, fireAt: Long, repeatRule: String) {
        if (!isReminderFireTimeValid(fireAt, System.currentTimeMillis())) {
            Toast.makeText(
                context,
                context.getString(R.string.post_detail_remind_time_past),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingHomeReminder = PendingHomeReminder(postId, fireAt, repeatRule)
            notifyPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        scope.launch {
            app.repository.schedulePostReminder(postId, fireAt, repeatRule)
        }
        Toast.makeText(
            context,
            context.getString(R.string.reminder_scheduled_toast),
            Toast.LENGTH_SHORT
        ).show()
    }

    val postsByIdentity = remember(posts) {
        posts.orEmpty().groupBy { it.identityId }.mapValues { (_, list) ->
            // BUG-006: pinned first, same order as the main feed.
            list.sortedWith(compareByDescending<PostWithIdentity> { it.isPinned }.thenByDescending { it.createdAt })
        }
    }
    val sortedIdentitiesForSheet = remember(identities, activeIdentity?.id) {
        val aid = activeIdentity?.id
        AnonymousIdentity.visibleUserIdentities(identities).sortedWith(
            compareBy<IdentityEntity> { e ->
                if (aid != null && e.id == aid) 0 else 1
            }.thenBy { it.name }
        )
    }

    var showTitleQuickAccessSheet by remember { mutableStateOf(false) }
    val searchQuery = search.query
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    /** `null` = show every identity on the home feed; non-null = only posts by that identity. */
    var homeIdentityFilterId by remember { mutableStateOf<Long?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(chrome.showHomeSearch) {
        if (!chrome.showHomeSearch && (search.open || search.isActive)) {
            onSearchChange(HomeSearchState())
        }
    }
    LaunchedEffect(chrome.showHomeTitle, chrome.showHomeQuickAccessMenu) {
        if (!(chrome.showHomeTitle && chrome.showHomeQuickAccessMenu)) {
            showTitleQuickAccessSheet = false
        }
    }

    // Focus the bar when it opens; the cursor is placed at the end (append position).
    LaunchedEffect(search.open) {
        if (search.open) {
            withFrameNanos { }
            searchFocusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    val pullRefreshState = rememberPullRefreshState(
        refreshing = isRefreshing,
        onRefresh = {
            isRefreshing = true
            scope.launch {
                delay(450L)
                isRefreshing = false
            }
        }
    )

    val searchKeywords = remember(searchQuery) { parseSearchKeywords(searchQuery) }
    val feedThumbnails by com.pocketweibo.data.prefs.UiPreferences.feedThumbnailsFlow(context.applicationContext)
        .collectAsStateWithLifecycle(initialValue = true)
    val filteredPosts = remember(posts, searchQuery, search.range, homeIdentityFilterId, commentSearchRows) {
        val allPosts = posts.orEmpty()
        val byIdentity = homeIdentityFilterId?.let { fid -> allPosts.filter { it.identityId == fid } } ?: allPosts
        filterHomeSearch(byIdentity, searchQuery, search.range, commentSearchRows)
    }

    LaunchedEffect(scrollToLatestSignal, scrollToLatestConsumedSignal) {
        if (scrollToLatestSignal <= scrollToLatestConsumedSignal) return@LaunchedEffect
        onSearchChange(HomeSearchState())
        homeIdentityFilterId = null
        isRefreshing = true
        delay(450L)
        isRefreshing = false
        onScrollToLatestConsumed()
    }

    // F-140: opening comments no longer jumps the feed to the top. The comment sheet exposes a
    // "View post" button that scrolls the commented post to the top without closing the sheet.
    var commentJumpToPostSignal by remember { mutableStateOf(0) }
    LaunchedEffect(commentJumpToPostSignal) {
        if (commentJumpToPostSignal <= 0 || !showCommentSheet) return@LaunchedEffect
        val postId = selectedPostId ?: return@LaunchedEffect
        withFrameNanos { }
        withFrameNanos { }
        val index = filteredPosts.indexOfFirst { it.id == postId }
        if (index >= 0) {
            listState.animateScrollToItem(index)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
        ) {
            HomeTopBar(
                chrome = chrome,
                homeTitleText = homeTitleText,
                search = search,
                onSearchChange = onSearchChange,
                onOpenSettings = onOpenSettings,
                onNavigateToDiscover = onNavigateToDiscover,
                onTitleClick = { showTitleQuickAccessSheet = true }
            )
            Divider(thickness = 0.5.dp)

            if (chrome.showHomeSearch && search.open) {
                HomeSearchBar(
                    state = search,
                    resultCount = filteredPosts.size,
                    focusRequester = searchFocusRequester,
                    onChange = onSearchChange,
                    onDone = { keyboardController?.hide() },
                    onClose = {
                        keyboardController?.hide()
                        onSearchChange(search.close())
                    }
                )
                Divider(thickness = 0.5.dp)
            }

            homeIdentityFilterId?.let { fid ->
                val labelName = identities.find { it.id == fid }?.name?.let { identityDisplayName(it) } ?: "—"
                HomeIdentityFilterStrip(
                    identityName = labelName,
                    onClear = { homeIdentityFilterId = null }
                )
                Divider(thickness = 0.5.dp)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pullRefresh(pullRefreshState)
            ) {
                when {
                    posts == null -> {
                        // First Room emission not received yet; keep the background stable.
                        Box(modifier = Modifier.fillMaxSize())
                    }
                    posts?.isEmpty() == true -> EmptyFeed(onCompose = onCompose)
                    filteredPosts.isEmpty() && search.isActive -> EmptySearch(
                        onClear = { onSearchChange(HomeSearchState()) }
                    )
                    filteredPosts.isEmpty() -> EmptyFilteredFeed(
                        onShowAll = { homeIdentityFilterId = null }
                    )
                    else -> {
                        HomeFeedList(
                            posts = filteredPosts,
                            listState = listState,
                            onCommentClick = { postId -> viewModel.openComments(postId) },
                            onRemindClick = { postId -> remindPickerPostId = postId },
                            onShareClick = { post ->
                                sharePost(
                                    context,
                                    context.identityDisplayName(post.identityName),
                                    post.content
                                )
                            },
                            onPostClick = { postId -> onPostClick(postId) },
                            onTopicClick = onTopicClick,
                            reminderFireAt = { postId -> nextReminderByPostId[postId]?.fireAtMillis },
                            highlightKeywords = searchKeywords,
                            showThumbnails = feedThumbnails,
                            showCommentSheet = showCommentSheet,
                            commentPanelReserve = commentPanelReserve
                        )
                    }
                }
                PullRefreshIndicator(
                    refreshing = isRefreshing,
                    state = pullRefreshState,
                    modifier = Modifier.align(Alignment.TopCenter),
                    contentColor = WeiboOrange
                )
            }
        }

        if (showCommentSheet && selectedPostId != null) {
            CommentBottomSheet(
                sheetState = commentSheetState,
                comments = comments,
                activeIdentity = commentAuthorIdentity,
                onDismiss = { viewModel.closeComments() },
                onSendComment = { content, voiceFile, replyingToCommentId ->
                    viewModel.addComment(selectedPostId!!, content, voiceFile, replyingToCommentId)
                },
                onDeleteComment = { commentId ->
                    viewModel.deleteComment(commentId)
                },
                onJumpToPost = { commentJumpToPostSignal++ }
            )
        }

        remindPickerPostId?.let { postIdForRemind ->
            ReminderPickerDialog(
                onDismissRequest = { remindPickerPostId = null },
                onScheduleAt = { fireAt, repeatRule ->
                    remindPickerPostId = null
                    tryScheduleHomeReminder(postIdForRemind, fireAt, repeatRule)
                },
                onOpenExactAlarmSettings = openExactAlarmSettings,
                onOpenAppDetailsSettings = openAppDetailsSettings,
                titleText = stringResource(R.string.post_detail_remind_title),
                additionalHint = null
            )
        }
    }

    if (showTitleQuickAccessSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTitleQuickAccessSheet = false },
            sheetState = titleQuickAccessSheetState
        ) {
            HomeTitleQuickAccessSheet(
                sortedIdentities = sortedIdentitiesForSheet,
                postsByIdentity = postsByIdentity,
                activeIdentityId = activeIdentity?.id,
                filterIdentityId = homeIdentityFilterId,
                onChooseAll = {
                    homeIdentityFilterId = null
                    showTitleQuickAccessSheet = false
                },
                onChooseIdentity = { id ->
                    scope.launch {
                        app.repository.setActiveIdentity(id)
                        homeIdentityFilterId = id
                        showTitleQuickAccessSheet = false
                    }
                },
                onOpenPost = { postId ->
                    showTitleQuickAccessSheet = false
                    onPostClick(postId)
                }
            )
        }
    }
}
