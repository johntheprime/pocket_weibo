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

internal val PhotoBackdrop = Color(0xFF1E1E1E)

/**
 * F-108: redesigned photo page. Three browsing layouts selected in Advanced → Photo page style:
 * gallery cards (default), compact two-column grid, and full-screen immersive feed. All layouts
 * respect the visible author/time/caption/image-count options and open post detail on tap.
 */
@Composable
fun PhotoScreen(
    onPostClick: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext as PocketWeiboApp
    val posts by app.repository.allPosts.collectAsStateWithLifecycle(initialValue = emptyList())
    val photoPosts = remember(posts) {
        posts
            .filter { PostAttachmentStorage.parseStoredPaths(it.imageUris).isNotEmpty() }
            .sortedByDescending { it.createdAt }
    }
    val style = PocketTheme.style.photo
    val colors = PocketTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        WeiboTitleBar(title = stringResource(R.string.title_photo))
        Divider(thickness = 0.5.dp, color = colors.divider)
        when {
            photoPosts.isEmpty() -> PhotoEmptyState()
            style.layout == PhotoLayoutStyle.GRID -> PhotoGrid(
                posts = photoPosts,
                style = style,
                onPostClick = onPostClick,
                modifier = Modifier.fillMaxSize()
            )
            style.layout == PhotoLayoutStyle.IMMERSIVE -> PhotoImmersive(
                posts = photoPosts,
                style = style,
                onPostClick = onPostClick,
                modifier = Modifier.fillMaxSize()
            )
            else -> PhotoGallery(
                posts = photoPosts,
                style = style,
                onPostClick = onPostClick,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
