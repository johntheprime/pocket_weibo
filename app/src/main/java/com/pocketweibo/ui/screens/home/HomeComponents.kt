package com.pocketweibo.ui.screens.home

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketweibo.R
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.data.local.dao.PostWithIdentity
import com.pocketweibo.data.local.entity.IdentityEntity
import com.pocketweibo.ui.components.Avatar
import com.pocketweibo.ui.components.COMMENT_SHEET_MAX_HEIGHT_FRACTION
import com.pocketweibo.ui.components.CommentBottomSheet
import com.pocketweibo.ui.components.PocketDropdownMenu
import com.pocketweibo.ui.components.PocketMenuItem
import com.pocketweibo.ui.components.PostCard
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.theme.Background
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.WeiboOrange
import com.pocketweibo.ui.theme.postTextSize
import com.pocketweibo.ui.reminder.ReminderPickerDialog
import com.pocketweibo.ui.reminder.isReminderFireTimeValid
import com.pocketweibo.ui.util.identityDisplayName
import com.pocketweibo.ui.util.matchesAnySearchKeyword
import com.pocketweibo.ui.util.parseSearchKeywords
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun HomeIdentityFilterStrip(
    identityName: String,
    onClear: () -> Unit
) {
    val clearFilterCd = stringResource(R.string.home_filter_clear_cd)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(WeiboOrange.copy(alpha = 0.1f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.home_filter_strip_label, identityName),
            fontSize = 13.sp,
            color = GrayDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp)
        )
        IconButton(
            onClick = onClear,
            modifier = Modifier.semantics {
                contentDescription = clearFilterCd
            }
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = null,
                tint = GrayMiddle,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun HomeFeedList(
    posts: List<PostWithIdentity>,
    listState: LazyListState,
    onCommentClick: (Long) -> Unit,
    onRemindClick: (Long) -> Unit,
    onShareClick: (PostWithIdentity) -> Unit,
    onPostClick: (Long) -> Unit,
    onTopicClick: (String) -> Unit,
    reminderFireAt: (Long) -> Long?,
    highlightKeywords: List<String>,
    showThumbnails: Boolean,
    showCommentSheet: Boolean,
    commentPanelReserve: Dp
) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp)
    ) {
        items(posts, key = { it.id }) { post ->
            PostCard(
                post = post,
                onCommentClick = { onCommentClick(post.id) },
                onRemindClick = { onRemindClick(post.id) },
                onShareClick = { onShareClick(post) },
                onPostClick = { onPostClick(post.id) },
                onTopicClick = onTopicClick,
                reminderFireAtMillis = reminderFireAt(post.id),
                highlightKeywords = highlightKeywords,
                showThumbnails = showThumbnails
            )
        }
        if (showCommentSheet) {
            item(key = "comment_panel_reserve") {
                Spacer(modifier = Modifier.height(commentPanelReserve))
            }
        }
    }
}

@Composable
internal fun HomeTitleQuickAccessSheet(
    sortedIdentities: List<IdentityEntity>,
    postsByIdentity: Map<Long?, List<PostWithIdentity>>,
    activeIdentityId: Long?,
    filterIdentityId: Long?,
    onChooseAll: () -> Unit,
    onChooseIdentity: (Long) -> Unit,
    onOpenPost: (Long) -> Unit
) {
    val allRowCd = stringResource(R.string.home_filter_all_row_cd)
    val postOpenCd = stringResource(R.string.home_title_sheet_post_open_cd)
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        item {
            Text(
                text = stringResource(R.string.home_title_sheet_title),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = GrayDark,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            val allSelected = filterIdentityId == null
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (allSelected) WeiboOrange.copy(alpha = 0.12f) else Color.White,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .border(
                        width = if (allSelected) 2.dp else 1.dp,
                        color = if (allSelected) WeiboOrange else GrayMiddle.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .semantics { contentDescription = allRowCd }
                    .clickable(onClick = onChooseAll)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.home_filter_all_title),
                            color = if (allSelected) WeiboOrange else GrayDark,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.home_filter_all_subtitle),
                            color = GrayMiddle,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    if (allSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = WeiboOrange,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Divider(modifier = Modifier.padding(horizontal = 20.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.home_filter_section_identities),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = GrayDark,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        items(sortedIdentities, key = { it.id }) { identity ->
            val displayName = identityDisplayName(identity.name)
            val identityRowCd = stringResource(R.string.home_title_sheet_identity_row_cd, displayName)
            val filteredToThis = filterIdentityId != null && filterIdentityId == identity.id
            val list = postsByIdentity[identity.id].orEmpty()
            val top = list.take(3)
            val more = (list.size - 3).coerceAtLeast(0)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .then(
                        if (filteredToThis) {
                            Modifier.border(
                                width = 2.dp,
                                color = WeiboOrange.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = identityRowCd }
                        .clickable { onChooseIdentity(identity.id) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(
                        name = identity.name,
                        color = Color(0xFF4A90D9),
                        size = 36.dp,
                        avatarResName = identity.avatarResName,
                        customAvatarUri = identity.customAvatarUri
                    )
                    Row(
                        modifier = Modifier
                            .padding(start = 10.dp)
                            .weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = displayName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = GrayDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (activeIdentityId != null && identity.id == activeIdentityId) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = WeiboOrange.copy(alpha = 0.15f),
                                modifier = Modifier.padding(start = 8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.home_title_sheet_badge_active),
                                    fontSize = 10.sp,
                                    color = WeiboOrange,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (filteredToThis) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = WeiboOrange,
                                modifier = Modifier
                                    .padding(start = 6.dp)
                                    .size(20.dp)
                            )
                        }
                    }
                }
                if (top.isEmpty()) {
                    Text(
                        text = stringResource(R.string.home_title_sheet_empty_identity_posts),
                        fontSize = 12.sp,
                        color = GrayMiddle,
                        modifier = Modifier.padding(start = 46.dp, top = 8.dp)
                    )
                } else {
                    top.forEach { post ->
                        Text(
                            text = post.content,
                            fontSize = postTextSize(13.sp),
                            color = GrayDark,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(start = 46.dp, top = 8.dp)
                                .fillMaxWidth()
                                .semantics { contentDescription = postOpenCd }
                                .clickable { onOpenPost(post.id) }
                        )
                    }
                }
                if (more > 0) {
                    Text(
                        text = stringResource(R.string.home_title_sheet_more_posts, more),
                        fontSize = 12.sp,
                        color = GrayMiddle,
                        modifier = Modifier.padding(start = 46.dp, top = 6.dp)
                    )
                }
                Divider(modifier = Modifier.padding(top = 12.dp))
            }
        }
        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
internal fun EmptyFilteredFeed(onShowAll: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.home_empty_filter_identity),
                fontSize = 16.sp,
                color = GrayMiddle
            )
            TextButton(onClick = onShowAll, modifier = Modifier.padding(top = 8.dp)) {
                Text(stringResource(R.string.home_empty_show_all))
            }
        }
    }
}

@Composable
internal fun EmptySearch(onClear: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.home_empty_search),
                fontSize = 16.sp,
                color = GrayMiddle
            )
            TextButton(onClick = onClear, modifier = Modifier.padding(top = 8.dp)) {
                Text(stringResource(R.string.home_empty_clear_search))
            }
        }
    }
}

internal fun sharePost(context: Context, authorName: String, content: String) {
    val shareText = "$authorName: $content"
    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, shareText)
        type = "text/plain"
    }
    val shareIntent = Intent.createChooser(sendIntent, context.getString(R.string.share_chooser_title))
    try {
        context.startActivity(shareIntent)
    } catch (e: Exception) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(context.getString(R.string.share_clip_label), shareText)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, context.getString(R.string.toast_clipboard_copied), Toast.LENGTH_SHORT).show()
    }
}

@Composable
internal fun EmptyFeed(onCompose: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.empty_feed_title),
                fontSize = 16.sp,
                color = GrayMiddle
            )
            Text(
                text = stringResource(R.string.empty_feed_subtitle),
                fontSize = 14.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 8.dp)
            )
            // FP-P3: first-run state offers the action directly.
            androidx.compose.material3.Button(
                onClick = onCompose,
                modifier = Modifier.padding(top = 16.dp)
            ) {
                Text(stringResource(R.string.empty_feed_action))
            }
        }
    }
}
