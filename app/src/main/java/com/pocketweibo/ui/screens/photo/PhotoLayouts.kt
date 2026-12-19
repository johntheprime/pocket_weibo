package com.pocketweibo.ui.screens.photo

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.R
import com.pocketweibo.data.local.dao.PostWithIdentity
import com.pocketweibo.data.media.PostAttachmentStorage
import com.pocketweibo.data.prefs.PhotoLayoutStyle
import com.pocketweibo.data.prefs.PhotoStyle
import com.pocketweibo.ui.components.Avatar
import com.pocketweibo.ui.components.RelativeTimeText
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.theme.PocketTheme
import com.pocketweibo.ui.theme.postTextSize
import com.pocketweibo.ui.util.RelativeTimePreset
import com.pocketweibo.ui.util.identityDisplayName

@Composable
internal fun PhotoGallery(
    posts: List<PostWithIdentity>,
    style: PhotoStyle,
    onPostClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketTheme.colors
    val shapes = PocketTheme.shapes
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(posts, key = { it.id }) { post ->
            val paths = remember(post.imageUris) { PostAttachmentStorage.parseStoredPaths(post.imageUris) }
            val model = rememberFirstImageModel(post.imageUris)
            val displayName = identityDisplayName(post.identityName)
            val imageCd = stringResource(R.string.photo_feed_image_cd)
            val resetCd = stringResource(R.string.photo_feed_reset_zoom_a11y)
            val zoomCd = stringResource(R.string.photo_feed_double_tap_zoom_in_a11y)
            val showHeader = style.showAuthor || style.showTime
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(shapes.cardCorner),
                color = colors.card,
                border = BorderStroke(1.dp, colors.divider.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (showHeader) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPostClick(post.id) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (style.showAuthor) {
                                Avatar(
                                    name = displayName,
                                    color = colors.avatarDefault,
                                    size = 32.dp,
                                    avatarResName = post.identityAvatarResName,
                                    customAvatarUri = post.identityCustomAvatarUri
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                if (style.showAuthor) {
                                    Text(
                                        text = displayName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (style.showTime) {
                                    RelativeTimeText(
                                        timestamp = post.createdAt,
                                        preset = RelativeTimePreset.FeedCard,
                                        fontSize = 11.sp,
                                        color = colors.textSecondary,
                                        modifier = if (style.showAuthor) Modifier.padding(top = 1.dp) else Modifier
                                    )
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 8.dp,
                                end = 8.dp,
                                bottom = if (style.showCaption && post.content.isNotBlank()) 0.dp else 8.dp
                            )
                    ) {
                        ZoomablePhoto(
                            postId = post.id,
                            model = model,
                            contentDescription = imageCd,
                            resetZoomDescription = resetCd,
                            zoomInDescription = zoomCd,
                            minHeight = 220.dp,
                            maxHeight = 460.dp,
                            backgroundColor = colors.surfaceMuted,
                            shape = RoundedCornerShape(shapes.controlCorner),
                            onTap = { onPostClick(post.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (style.showImageCount && paths.size > 1) {
                                PhotoCountBadge(
                                    count = paths.size,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                )
                            }
                        }
                    }
                    if (style.showCaption && post.content.isNotBlank()) {
                        Text(
                            text = post.content,
                            fontSize = postTextSize(14.sp),
                            lineHeight = postTextSize(20.sp),
                            color = colors.textPrimary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPostClick(post.id) }
                                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PhotoGrid(
    posts: List<PostWithIdentity>,
    style: PhotoStyle,
    onPostClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketTheme.colors
    val shapes = PocketTheme.shapes
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier,
        contentPadding = PaddingValues(10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        gridItems(posts, key = { it.id }) { post ->
            val paths = remember(post.imageUris) { PostAttachmentStorage.parseStoredPaths(post.imageUris) }
            val model = rememberFirstImageModel(post.imageUris)
            val displayName = identityDisplayName(post.identityName)
            val openCd = stringResource(R.string.settings_photo_open_post_cd)
            val hasOverlay = style.showAuthor || style.showTime || (style.showCaption && post.content.isNotBlank())
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .semantics { contentDescription = openCd }
                    .clickable { onPostClick(post.id) },
                shape = RoundedCornerShape(shapes.controlCorner),
                color = colors.surfaceMuted,
                border = BorderStroke(1.dp, colors.divider.copy(alpha = 0.5f))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (model != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(model)
                                .crossfade(true)
                                .build(),
                            contentDescription = stringResource(R.string.photo_feed_image_cd),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(32.dp)
                        )
                    }
                    if (hasOverlay) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                                    )
                                )
                                .padding(start = 8.dp, end = 8.dp, top = 22.dp, bottom = 8.dp)
                        ) {
                            if (style.showAuthor) {
                                Text(
                                    text = displayName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (style.showTime) {
                                RelativeTimeText(
                                    timestamp = post.createdAt,
                                    preset = RelativeTimePreset.FeedCard,
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                            if (style.showCaption && post.content.isNotBlank()) {
                                Text(
                                    text = post.content,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(
                                        top = if (style.showAuthor || style.showTime) 3.dp else 0.dp
                                    )
                                )
                            }
                        }
                    }
                    if (style.showImageCount && paths.size > 1) {
                        PhotoCountBadge(
                            count = paths.size,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PhotoImmersive(
    posts: List<PostWithIdentity>,
    style: PhotoStyle,
    onPostClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketTheme.colors
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val maxPhotoHeight = remember(screenHeightDp) {
        (screenHeightDp * 0.72f).dp.coerceIn(400.dp, 720.dp)
    }
    LazyColumn(modifier = modifier) {
        items(posts, key = { it.id }) { post ->
            val paths = remember(post.imageUris) { PostAttachmentStorage.parseStoredPaths(post.imageUris) }
            val model = rememberFirstImageModel(post.imageUris)
            val displayName = identityDisplayName(post.identityName)
            val imageCd = stringResource(R.string.photo_feed_image_cd)
            val resetCd = stringResource(R.string.photo_feed_reset_zoom_a11y)
            val zoomCd = stringResource(R.string.photo_feed_double_tap_zoom_in_a11y)
            var overlayVisible by remember(post.id) { mutableStateOf(true) }
            ZoomablePhoto(
                postId = post.id,
                model = model,
                contentDescription = imageCd,
                resetZoomDescription = resetCd,
                zoomInDescription = zoomCd,
                minHeight = 240.dp,
                maxHeight = maxPhotoHeight,
                backgroundColor = PhotoBackdrop,
                shape = RoundedCornerShape(0.dp),
                onTap = { overlayVisible = !overlayVisible },
                modifier = Modifier.fillMaxWidth()
            ) {
                if (style.showImageCount && paths.size > 1) {
                    PhotoCountBadge(
                        count = paths.size,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    )
                }
                if (overlayVisible) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.35f),
                                        Color.Black.copy(alpha = 0.82f)
                                    )
                                )
                            )
                            .clickable { onPostClick(post.id) }
                            .padding(horizontal = 16.dp)
                            .padding(top = 28.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (style.showAuthor) {
                            Text(
                                text = displayName,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (style.showTime) {
                            RelativeTimeText(
                                timestamp = post.createdAt,
                                preset = RelativeTimePreset.FeedCard,
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = 12.sp
                            )
                        }
                        if (style.showCaption && post.content.isNotBlank()) {
                            Text(
                                text = post.content,
                                color = Color.White,
                                fontSize = postTextSize(14.sp),
                                lineHeight = postTextSize(20.sp),
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Divider(thickness = 0.5.dp, color = colors.divider)
        }
    }
}

@Composable
private fun PhotoCountBadge(count: Int, modifier: Modifier = Modifier) {
    val colors = PocketTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = colors.surface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, colors.divider.copy(alpha = 0.6f))
    ) {
        Text(
            text = stringResource(R.string.settings_photo_image_count, count),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun rememberFirstImageModel(imageUris: String): Any? {
    val context = LocalContext.current
    val paths = remember(imageUris) { PostAttachmentStorage.parseStoredPaths(imageUris) }
    val rel = paths.firstOrNull() ?: return null
    return remember(rel) {
        when {
            rel.startsWith("content:") -> Uri.parse(rel)
            rel.startsWith("file:") -> Uri.parse(rel)
            else -> {
                val f = PostAttachmentStorage.fileForRelativePath(context, rel)
                if (f.isFile) f else null
            }
        }
    }
}

@Composable
internal fun PhotoEmptyState() {
    val colors = PocketTheme.colors
    val shapes = PocketTheme.shapes
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(shapes.groupCorner))
                .background(colors.card)
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(colors.accentSoft, RoundedCornerShape(shapes.controlCorner)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Image,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = stringResource(R.string.photo_empty_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                modifier = Modifier.padding(top = 14.dp)
            )
            Text(
                text = stringResource(R.string.photo_empty_subtitle),
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
