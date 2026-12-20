package com.pocketweibo.ui.components

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pocketweibo.data.backup.AvatarCatalog
import java.io.File

/**
 * @param customAvatarUri Stored app-private path relative to [android.content.Context.getFilesDir],
 *   or a legacy `content:` / `file:` URI string.
 */

/** F-127: the 3 neutral warm-yellow preset avatars (male, female, unknown). */
internal val avatarPresets: List<String> = AvatarCatalog.presets

private val legacyGenericAvatarResNames = setOf(
    "avatar_chinese_scholar",
    "avatar_western",
    "avatar_artist",
    "avatar_scientist",
    "avatar_female_scholar",
    "avatar_writer",
)

private val historicalFigureAvatarByName = mapOf(
    "孔子" to "avatar_figure_confucius",
    "苏格拉底" to "avatar_figure_socrates",
    "达芬奇" to "avatar_figure_davinci",
    "李时珍" to "avatar_figure_lishizhen",
    "牛顿" to "avatar_figure_newton",
    "苏轼" to "avatar_figure_sushi",
    "居里夫人" to "avatar_figure_curie",
    "王阳明" to "avatar_figure_wangyangming",
    "莎士比亚" to "avatar_figure_shakespeare",
    "曹雪芹" to "avatar_figure_caoxueqin",
)

/**
 * F-127: legacy stored/backed-up avatar names resolve to one of the 3 current presets without
 * mutating existing rows or backups. Legacy generic names use the seeded historical-figure name
 * to recover a matching gender when possible; everything else falls back to the unknown preset.
 */
internal fun resolveAvatarResourceName(avatarResName: String?, name: String): String? {
    if (avatarResName.isNullOrBlank()) return avatarResName
    val candidate = if (avatarResName in legacyGenericAvatarResNames) {
        historicalFigureAvatarByName[name.trim()] ?: avatarResName
    } else {
        avatarResName
    }
    return AvatarCatalog.normalizeResName(candidate)
}

@Composable
fun Avatar(
    name: String,
    color: Color,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
    avatarResName: String? = null,
    customAvatarUri: String? = null
) {
    val context = LocalContext.current

    if (!customAvatarUri.isNullOrBlank()) {
        when {
            !customAvatarUri.contains("://") -> {
                val f = File(context.filesDir, customAvatarUri)
                if (f.isFile) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(f).crossfade(true).build(),
                        contentDescription = name,
                        modifier = modifier
                            .size(size)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    return
                }
            }
            customAvatarUri.startsWith("content:") || customAvatarUri.startsWith("file:") -> {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(Uri.parse(customAvatarUri)).crossfade(true).build(),
                    contentDescription = name,
                    modifier = modifier
                        .size(size)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                return
            }
        }
    }

    val resolvedAvatarResName = resolveAvatarResourceName(avatarResName, name)
    if (resolvedAvatarResName != null) {
        val resourceId = context.resources.getIdentifier(resolvedAvatarResName, "drawable", context.packageName)
        if (resourceId != 0) {
            Image(
                painter = androidx.compose.ui.res.painterResource(id = resourceId),
                contentDescription = name,
                modifier = modifier
                    .size(size)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            return
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.firstOrNull()?.uppercase() ?: "?",
            color = Color.White,
            fontSize = (size.value / 2).sp,
            fontWeight = FontWeight.Bold
        )
    }
}
