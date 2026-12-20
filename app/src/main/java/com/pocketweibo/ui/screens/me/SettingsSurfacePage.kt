package com.pocketweibo.ui.screens.me

import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketweibo.R
import com.pocketweibo.data.prefs.SurfaceStyle
import com.pocketweibo.data.prefs.SurfaceTone
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.data.prefs.UiStyle
import com.pocketweibo.data.prefs.UiStyleCodec
import com.pocketweibo.ui.settings.SettingsChoice
import com.pocketweibo.ui.settings.SettingsGroupCard
import com.pocketweibo.ui.settings.SettingsItem
import com.pocketweibo.ui.settings.SettingsNote
import com.pocketweibo.ui.settings.SettingsResetButton
import com.pocketweibo.ui.settings.SettingsSubpage
import kotlinx.coroutines.launch

/** F-111: independent surface tints for post list, post detail and comments. */
@Composable
internal fun SurfaceColorSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val uiStyle by UiPreferences.uiStyleFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = UiStyle.Default)
    val surface = uiStyle.surface

    fun update(transform: (SurfaceStyle) -> SurfaceStyle) {
        scope.launch {
            UiPreferences.setUiStyle(
                appCtx,
                UiStyleCodec.withSurface(uiStyle, transform(uiStyle.surface))
            )
        }
    }

    val toneOptions = listOf(
        SettingsChoice(SurfaceTone.AUTO.storageValue, stringResource(R.string.settings_surface_auto)),
        SettingsChoice(SurfaceTone.PLAIN.storageValue, stringResource(R.string.settings_surface_plain)),
        SettingsChoice(SurfaceTone.WARM.storageValue, stringResource(R.string.settings_surface_warm)),
        SettingsChoice(SurfaceTone.SAGE.storageValue, stringResource(R.string.settings_surface_sage)),
        SettingsChoice(SurfaceTone.SKY.storageValue, stringResource(R.string.settings_surface_sky)),
        SettingsChoice(SurfaceTone.ROSE.storageValue, stringResource(R.string.settings_surface_rose)),
        SettingsChoice(SurfaceTone.LAVENDER.storageValue, stringResource(R.string.settings_surface_lavender)),
    )

    SettingsSubpage(title = stringResource(R.string.settings_surface_title), onBack = onBack) {
        SettingsNote(stringResource(R.string.settings_surface_page_desc))

        SettingsGroupCard(
            items = listOf(
                surfaceChoice(
                    key = "surface_post_list",
                    title = stringResource(R.string.settings_surface_list_title),
                    summary = stringResource(R.string.settings_surface_list_desc),
                    icon = Icons.Default.ViewAgenda,
                    selected = surface.postList,
                    options = toneOptions,
                    onSelect = { tone -> update { it.copy(postList = tone) } }
                ),
                surfaceChoice(
                    key = "surface_post_detail",
                    title = stringResource(R.string.settings_surface_detail_title),
                    summary = stringResource(R.string.settings_surface_detail_desc),
                    icon = Icons.Default.Article,
                    selected = surface.postDetail,
                    options = toneOptions,
                    onSelect = { tone -> update { it.copy(postDetail = tone) } }
                ),
                surfaceChoice(
                    key = "surface_comment",
                    title = stringResource(R.string.settings_surface_comment_title),
                    summary = stringResource(R.string.settings_surface_comment_desc),
                    icon = Icons.Default.ChatBubbleOutline,
                    selected = surface.comment,
                    options = toneOptions,
                    onSelect = { tone -> update { it.copy(comment = tone) } }
                ),
            )
        )
        SettingsResetButton(
            label = stringResource(R.string.settings_surface_reset),
            enabled = surface != SurfaceStyle(),
            onClick = {
                scope.launch {
                    UiPreferences.setUiStyle(appCtx, uiStyle.copy(surface = SurfaceStyle()))
                    Toast.makeText(
                        context,
                        context.getString(R.string.settings_style_reset_done),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }
}

@Composable
private fun surfaceChoice(
    key: String,
    title: String,
    summary: String,
    icon: ImageVector,
    selected: SurfaceTone,
    options: List<SettingsChoice>,
    onSelect: (SurfaceTone) -> Unit,
): SettingsItem = SettingsItem.Choice(
    key = key,
    title = title,
    summary = summary,
    icon = icon,
    options = options,
    selected = selected.storageValue,
    columns = 4,
    onSelect = { value -> onSelect(SurfaceTone.fromStorage(value)) }
)
