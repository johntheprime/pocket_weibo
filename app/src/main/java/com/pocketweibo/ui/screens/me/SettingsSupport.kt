package com.pocketweibo.ui.screens.me

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.pocketweibo.R
import com.pocketweibo.data.prefs.AppearanceMode
import java.util.Calendar

internal const val RepoUrl = "https://github.com/johntheprime/pocket_weibo"
internal const val RepoLicenseUrl = "https://github.com/johntheprime/pocket_weibo/blob/main/LICENSE"
internal const val AvatarCreditUrl = "https://www.figma.com/community/file/1187092027751513976/500-ai-generated-avatars"

// Settings subpage route keys (rememberSaveable-safe strings).
internal const val PAGE_THEME = "theme"
internal const val PAGE_DISPLAY = "display"
internal const val PAGE_SHAKE = "shake"
internal const val PAGE_CALENDAR = "calendar"
internal const val PAGE_AUTO_BACKUP = "auto_backup"
internal const val PAGE_STORAGE = "storage"
internal const val PAGE_POST_STYLE = "post_style"
internal const val PAGE_CHROME = "chrome"
internal const val PAGE_PHOTO = "photo"
internal const val PAGE_POST_DETAIL = "post_detail"
internal const val PAGE_DISCOVER = "discover"
internal const val PAGE_COMPOSE_BACK = "compose_back"
internal const val PAGE_COMPOSE_REMINDER = "compose_reminder"
internal const val PAGE_COMPOSE_ADVANCED = "compose_advanced"
internal const val PAGE_REMINDER_QUICK_TIMES = "reminder_quick_times"
internal const val PAGE_REMINDER_CALENDAR = "reminder_calendar"
internal const val PAGE_DIAGNOSTIC = "diagnostic"
internal const val PAGE_SURFACE = "surface"
internal const val PAGE_PRESETS = "presets"

internal fun queryDisplayName(context: Context, uri: Uri): String? {
    if (uri.scheme != android.content.ContentResolver.SCHEME_CONTENT) {
        return uri.lastPathSegment
    }
    val nameColumn = OpenableColumns.DISPLAY_NAME
    return context.contentResolver.query(
        uri,
        arrayOf(nameColumn),
        null,
        null,
        null
    )?.use { cursor ->
        val idx = cursor.getColumnIndex(nameColumn)
        if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
    } ?: uri.lastPathSegment
}

@Composable
internal fun rememberAppVersionLabel(context: Context): String {
    return remember(context) {
        runCatching {
            @Suppress("DEPRECATION")
            val pinfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val name = pinfo.versionName ?: ""
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pinfo.longVersionCode.toString()
            } else {
                @Suppress("DEPRECATION")
                pinfo.versionCode.toString()
            }
            context.getString(R.string.about_version_format, name, code)
        }.getOrElse { context.getString(R.string.about_version_unknown) }
    }
}

/** Formats an hour/minute pair in the user's 12/24-hour locale convention. */
internal fun formatLocalTime(context: Context, hour: Int, minute: Int): String {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return DateFormat.getTimeFormat(context).format(cal.time)
}

internal fun tabBarItemStyleLabelRes(style: com.pocketweibo.data.prefs.TabBarItemStyle): Int = when (style) {
    com.pocketweibo.data.prefs.TabBarItemStyle.ICON_ONLY -> R.string.settings_chrome_tab_icon_only
    com.pocketweibo.data.prefs.TabBarItemStyle.LABEL_ONLY -> R.string.settings_chrome_tab_label_only
    else -> R.string.settings_chrome_tab_icon_label
}

internal fun photoLayoutLabelRes(layout: com.pocketweibo.data.prefs.PhotoLayoutStyle): Int = when (layout) {
    com.pocketweibo.data.prefs.PhotoLayoutStyle.GRID -> R.string.settings_photo_layout_grid
    com.pocketweibo.data.prefs.PhotoLayoutStyle.IMMERSIVE -> R.string.settings_photo_layout_immersive
    else -> R.string.settings_photo_layout_gallery
}

internal fun iconTextModeLabelRes(mode: com.pocketweibo.data.prefs.IconTextMode): Int = when (mode) {
    com.pocketweibo.data.prefs.IconTextMode.ICON_ONLY -> R.string.settings_detail_icon_only
    com.pocketweibo.data.prefs.IconTextMode.TEXT_ONLY -> R.string.settings_detail_text_only
    else -> R.string.settings_detail_icon_text_both
}

internal fun discoverDensityLabelRes(density: com.pocketweibo.data.prefs.DiscoverDensity): Int =
    when (density) {
        com.pocketweibo.data.prefs.DiscoverDensity.COMPACT -> R.string.settings_discover_density_compact
        else -> R.string.settings_discover_density_comfortable
    }

internal fun appearanceModeLabelRes(mode: String): Int = when (AppearanceMode.normalize(mode)) {
    AppearanceMode.LIGHT -> R.string.appearance_mode_light
    AppearanceMode.DARK -> R.string.appearance_mode_dark
    else -> R.string.appearance_mode_system
}

@Composable
internal fun languageCodeLabel(code: String): String = stringResource(
    when (code) {
        "zh" -> R.string.settings_language_zh
        "zh-TW" -> R.string.settings_language_zh_tw
        "en" -> R.string.settings_language_en
        else -> R.string.settings_language_system
    }
)
