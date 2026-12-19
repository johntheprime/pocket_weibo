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
import java.io.File

/**
 * @param customAvatarUri Stored app-private path relative to [android.content.Context.getFilesDir],
 *   or a legacy `content:` / `file:` URI string.
 */

/** F-105: neutral line-art presets (no skin tones) and matching historical-figure sketches. */
internal val neutralAvatarPresets: List<String> = (1..12).map { "avatar_neutral_%02d".format(it) }

internal val historicalFigureAvatarPresets: List<String> = listOf(
    "avatar_figure_confucius",
    "avatar_figure_socrates",
    "avatar_figure_davinci",
    "avatar_figure_lishizhen",
    "avatar_figure_newton",
    "avatar_figure_sushi",
    "avatar_figure_curie",
    "avatar_figure_wangyangming",
    "avatar_figure_shakespeare",
    "avatar_figure_caoxueqin",
)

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
 * F-105: older seeded identities stored a generic legacy avatar name. Resolve those to the
 * matching historical-figure sketch by identity name so existing users see the new art without
 * mutating stored data or backups.
 */
internal fun resolveAvatarResourceName(avatarResName: String?, name: String): String? {
    if (avatarResName.isNullOrBlank()) return avatarResName
    if (avatarResName !in legacyGenericAvatarResNames) return avatarResName
    return historicalFigureAvatarByName[name.trim()] ?: avatarResName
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
    if (resolvedAvatarResName != null && resolvedAvatarResName != "avatar_default") {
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
