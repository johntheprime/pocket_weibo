package com.pocketweibo.ui.screens.me

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.prefs.FontScale
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.GrayLight
import com.pocketweibo.ui.theme.GrayMiddle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.pocketweibo.data.media.StorageUsage

@Composable
internal fun DisplaySettingsSection() {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val thumbs by UiPreferences.feedThumbnailsFlow(appCtx).collectAsStateWithLifecycle(initialValue = true)
    val dynamic by UiPreferences.dynamicColorFlow(appCtx).collectAsStateWithLifecycle(initialValue = false)
    val uiFontPercent by UiPreferences.uiFontScalePercentFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = FontScale.DEFAULT)
    val postFontPercent by UiPreferences.postFontScalePercentFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = FontScale.DEFAULT)
    val initialOrientation = remember(appCtx) { UiPreferences.orientationModeFromMirror(appCtx) }
    val orientation by UiPreferences.orientationModeFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = initialOrientation)
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Surface(modifier = Modifier.fillMaxWidth(), color = Color.White) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                text = stringResource(R.string.settings_display_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = GrayDark
            )
            FontScaleSettingRow(
                title = stringResource(R.string.settings_font_size_ui_title),
                description = stringResource(R.string.settings_font_size_ui_desc),
                selectedPercent = uiFontPercent
            ) { percent -> scope.launch { UiPreferences.setUiFontScalePercent(appCtx, percent) } }
            FontScaleSettingRow(
                title = stringResource(R.string.settings_font_size_post_title),
                description = stringResource(R.string.settings_font_size_post_desc),
                selectedPercent = postFontPercent
            ) { percent -> scope.launch { UiPreferences.setPostFontScalePercent(appCtx, percent) } }
            OrientationSettingRow(selected = orientation) { mode ->
                scope.launch { UiPreferences.setOrientationMode(appCtx, mode) }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_feed_thumbnails_title), fontSize = 15.sp, color = GrayDark)
                    Text(
                        stringResource(R.string.settings_feed_thumbnails_desc),
                        fontSize = 12.sp, color = GrayMiddle, modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Switch(
                    checked = thumbs,
                    onCheckedChange = { v -> scope.launch { UiPreferences.setFeedThumbnails(appCtx, v) } }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_dynamic_color_title), fontSize = 15.sp, color = GrayDark)
                    Text(
                        stringResource(
                            if (dynamicSupported) R.string.settings_dynamic_color_desc
                            else R.string.settings_dynamic_color_unsupported
                        ),
                        fontSize = 12.sp, color = GrayMiddle, modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Switch(
                    checked = dynamic && dynamicSupported,
                    enabled = dynamicSupported,
                    onCheckedChange = { v -> scope.launch { UiPreferences.setDynamicColor(appCtx, v) } }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FontScaleSettingRow(
    title: String,
    description: String,
    selectedPercent: Int,
    onSelect: (Int) -> Unit
) {
    val labels = listOf(
        stringResource(R.string.settings_font_size_small),
        stringResource(R.string.settings_font_size_default),
        stringResource(R.string.settings_font_size_large),
        stringResource(R.string.settings_font_size_xlarge)
    )
    Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Text(text = title, fontSize = 15.sp, color = GrayDark)
        Text(
            text = description,
            fontSize = 12.sp, color = GrayMiddle, modifier = Modifier.padding(top = 2.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FontScale.steps.zip(labels).forEach { (percent, label) ->
                FilterChip(
                    selected = selectedPercent == percent,
                    onClick = { onSelect(percent) },
                    label = {
                        Text(
                            text = label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 11.sp
                        )
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 36.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrientationSettingRow(
    selected: String,
    onSelect: (String) -> Unit
) {
    val options = listOf(
        UiPreferences.ORIENTATION_SYSTEM to stringResource(R.string.settings_orientation_system),
        UiPreferences.ORIENTATION_PORTRAIT to stringResource(R.string.settings_orientation_portrait),
        UiPreferences.ORIENTATION_LANDSCAPE to stringResource(R.string.settings_orientation_landscape),
    )
    Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Text(
            text = stringResource(R.string.settings_orientation_title),
            fontSize = 15.sp,
            color = GrayDark
        )
        Text(
            text = stringResource(R.string.settings_orientation_desc),
            fontSize = 12.sp, color = GrayMiddle, modifier = Modifier.padding(top = 2.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { (value, label) ->
                FilterChip(
                    selected = selected == value,
                    onClick = { onSelect(value) },
                    label = {
                        Text(
                            text = label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 11.sp
                        )
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 36.dp)
                )
            }
        }
    }
}

/** FP-P1: Settings → Storage. Shows data vs cache size and clears the cache on request. */
@Composable
internal fun StorageSettingsSection() {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    var usage by remember { mutableStateOf<StorageUsage.Usage?>(null) }
    var clearing by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            usage = withContext(Dispatchers.IO) { StorageUsage.measure(appCtx) }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_storage_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = GrayDark
            )
            val u = usage
            Text(
                text = if (u == null) {
                    stringResource(R.string.settings_storage_measuring)
                } else {
                    stringResource(
                        R.string.settings_storage_summary,
                        android.text.format.Formatter.formatShortFileSize(context, u.dataBytes),
                        android.text.format.Formatter.formatShortFileSize(context, u.cacheBytes)
                    )
                },
                fontSize = 13.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                text = stringResource(R.string.settings_storage_hint),
                fontSize = 12.sp,
                color = GrayLight,
                modifier = Modifier.padding(top = 4.dp)
            )
            OutlinedButton(
                onClick = {
                    clearing = true
                    scope.launch {
                        withContext(Dispatchers.IO) { StorageUsage.clearCache(appCtx) }
                        clearing = false
                        Toast.makeText(
                            context,
                            context.getString(R.string.settings_storage_cleared),
                            Toast.LENGTH_SHORT
                        ).show()
                        refresh()
                    }
                },
                enabled = !clearing && (usage?.cacheBytes ?: 0L) > 0L,
                modifier = Modifier.padding(top = 10.dp)
            ) {
                Text(stringResource(R.string.settings_storage_clear))
            }
        }
    }
}

internal fun queryDisplayName(context: android.content.Context, uri: Uri): String? {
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
