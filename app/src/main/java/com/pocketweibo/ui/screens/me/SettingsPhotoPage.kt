package com.pocketweibo.ui.screens.me

import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketweibo.R
import com.pocketweibo.data.prefs.PhotoLayoutStyle
import com.pocketweibo.data.prefs.PhotoStyle
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.data.prefs.UiStyle
import com.pocketweibo.ui.settings.SettingsChoice
import com.pocketweibo.ui.settings.SettingsGroupCard
import com.pocketweibo.ui.settings.SettingsItem
import com.pocketweibo.ui.settings.SettingsNote
import com.pocketweibo.ui.settings.SettingsResetButton
import com.pocketweibo.ui.settings.SettingsSectionLabel
import com.pocketweibo.ui.settings.SettingsSubpage
import kotlinx.coroutines.launch

/** F-108: photo page layout and visible card details, persisted in UiStyle + backups. */
@Composable
internal fun PhotoSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val uiStyle by UiPreferences.uiStyleFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = UiStyle.Default)
    val photo = uiStyle.photo

    fun update(transform: (PhotoStyle) -> PhotoStyle) {
        scope.launch {
            UiPreferences.setUiStyle(appCtx, uiStyle.copy(photo = transform(uiStyle.photo)))
        }
    }

    SettingsSubpage(title = stringResource(R.string.settings_photo_title), onBack = onBack) {
        SettingsNote(stringResource(R.string.settings_photo_page_desc))

        SettingsSectionLabel(stringResource(R.string.settings_photo_layout_section))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Choice(
                    key = "photo_layout",
                    title = stringResource(R.string.settings_photo_layout_title),
                    summary = stringResource(R.string.settings_photo_layout_desc),
                    icon = Icons.Default.PhotoLibrary,
                    options = listOf(
                        SettingsChoice(
                            PhotoLayoutStyle.GALLERY.storageValue,
                            stringResource(R.string.settings_photo_layout_gallery)
                        ),
                        SettingsChoice(
                            PhotoLayoutStyle.GRID.storageValue,
                            stringResource(R.string.settings_photo_layout_grid)
                        ),
                        SettingsChoice(
                            PhotoLayoutStyle.IMMERSIVE.storageValue,
                            stringResource(R.string.settings_photo_layout_immersive)
                        ),
                    ),
                    selected = photo.layout.storageValue,
                    columns = 0,
                    onSelect = { value ->
                        update { it.copy(layout = PhotoLayoutStyle.fromStorage(value)) }
                    }
                )
            ),
            modifier = Modifier.padding(top = 16.dp)
        )

        SettingsSectionLabel(stringResource(R.string.settings_photo_details_section))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Toggle(
                    key = "photo_show_author",
                    title = stringResource(R.string.settings_photo_show_author),
                    summary = stringResource(R.string.settings_photo_show_author_desc),
                    icon = Icons.Default.Person,
                    checked = photo.showAuthor,
                    onCheckedChange = { value -> update { it.copy(showAuthor = value) } }
                ),
                SettingsItem.Toggle(
                    key = "photo_show_time",
                    title = stringResource(R.string.settings_photo_show_time),
                    summary = stringResource(R.string.settings_photo_show_time_desc),
                    icon = Icons.Default.Schedule,
                    checked = photo.showTime,
                    onCheckedChange = { value -> update { it.copy(showTime = value) } }
                ),
                SettingsItem.Toggle(
                    key = "photo_show_caption",
                    title = stringResource(R.string.settings_photo_show_caption),
                    summary = stringResource(R.string.settings_photo_show_caption_desc),
                    icon = Icons.Default.TextFields,
                    checked = photo.showCaption,
                    onCheckedChange = { value -> update { it.copy(showCaption = value) } }
                ),
                SettingsItem.Toggle(
                    key = "photo_show_count",
                    title = stringResource(R.string.settings_photo_show_count),
                    summary = stringResource(R.string.settings_photo_show_count_desc),
                    icon = Icons.Default.Image,
                    checked = photo.showImageCount,
                    onCheckedChange = { value -> update { it.copy(showImageCount = value) } }
                )
            )
        )
        SettingsResetButton(
            label = stringResource(R.string.settings_reset_group),
            enabled = photo != PhotoStyle(),
            onClick = {
                scope.launch {
                    UiPreferences.setUiStyle(appCtx, uiStyle.copy(photo = PhotoStyle()))
                    Toast.makeText(
                        context,
                        context.getString(R.string.settings_style_reset_done),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
        SettingsNote(stringResource(R.string.settings_backup_generic_note))
    }
}
