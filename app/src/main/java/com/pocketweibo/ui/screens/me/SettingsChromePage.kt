package com.pocketweibo.ui.screens.me

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShortText
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Explore
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketweibo.R
import com.pocketweibo.data.prefs.ChromeStyle
import com.pocketweibo.data.prefs.HomeTitleMode
import com.pocketweibo.data.prefs.TabBarItemStyle
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.data.prefs.UiStyle
import com.pocketweibo.ui.settings.SettingsChoice
import com.pocketweibo.ui.settings.SettingsGroupCard
import com.pocketweibo.ui.settings.SettingsItem
import com.pocketweibo.ui.settings.SettingsNote
import com.pocketweibo.ui.settings.SettingsResetButton
import com.pocketweibo.ui.settings.SettingsSectionLabel
import com.pocketweibo.ui.settings.SettingsSubpage
import com.pocketweibo.ui.theme.PocketTheme
import kotlinx.coroutines.launch

/**
 * F-103: app chrome/navigation customization (bottom tab style, Home title/search/menu
 * visibility, Home title text). Every change persists immediately through `ui_style_v1` and
 * is included in backups.
 */
@Composable
internal fun ChromeSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val uiStyle by UiPreferences.uiStyleFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = UiStyle.Default)
    val chrome = uiStyle.chrome
    var editTitle by rememberSaveable { mutableStateOf(false) }

    fun update(transform: (ChromeStyle) -> ChromeStyle) {
        scope.launch {
            UiPreferences.setUiStyle(appCtx, uiStyle.copy(chrome = transform(uiStyle.chrome)))
        }
    }

    SettingsSubpage(title = stringResource(R.string.settings_chrome_title), onBack = onBack) {
        SettingsNote(stringResource(R.string.settings_chrome_page_desc))

        SettingsSectionLabel(stringResource(R.string.settings_chrome_tab_section))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Choice(
                    key = "tab_bar_item_style",
                    title = stringResource(R.string.settings_chrome_tab_style),
                    summary = stringResource(R.string.settings_chrome_tab_style_desc),
                    icon = Icons.Default.ViewAgenda,
                    options = listOf(
                        SettingsChoice(
                            TabBarItemStyle.ICON_AND_LABEL.storageValue,
                            stringResource(R.string.settings_chrome_tab_icon_label)
                        ),
                        SettingsChoice(
                            TabBarItemStyle.ICON_ONLY.storageValue,
                            stringResource(R.string.settings_chrome_tab_icon_only)
                        ),
                        SettingsChoice(
                            TabBarItemStyle.LABEL_ONLY.storageValue,
                            stringResource(R.string.settings_chrome_tab_label_only)
                        ),
                    ),
                    selected = chrome.tabBarItemStyle.storageValue,
                    columns = 0,
                    onSelect = { value ->
                        update { it.copy(tabBarItemStyle = TabBarItemStyle.fromStorage(value)) }
                    }
                )
            ),
            modifier = Modifier.padding(top = 16.dp)
        )
        SettingsSectionLabel(stringResource(R.string.settings_chrome_tabs_section))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Toggle(
                    key = "show_photo_tab",
                    title = stringResource(R.string.settings_chrome_show_photo_tab),
                    summary = stringResource(R.string.settings_chrome_show_photo_tab_desc),
                    icon = Icons.Default.PhotoLibrary,
                    checked = chrome.showPhotoTab,
                    onCheckedChange = { value -> update { it.copy(showPhotoTab = value) } }
                ),
                SettingsItem.Toggle(
                    key = "show_discover_tab",
                    title = stringResource(R.string.settings_chrome_show_discover_tab),
                    summary = stringResource(R.string.settings_chrome_show_discover_tab_desc),
                    icon = Icons.Default.Explore,
                    checked = chrome.showDiscoverTab,
                    onCheckedChange = { value -> update { it.copy(showDiscoverTab = value) } }
                )
            )
        )

        SettingsSectionLabel(stringResource(R.string.settings_chrome_home_section))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Toggle(
                    key = "home_title_visible",
                    title = stringResource(R.string.settings_chrome_show_title),
                    summary = stringResource(R.string.settings_chrome_show_title_desc),
                    icon = Icons.Default.Title,
                    checked = chrome.showHomeTitle,
                    onCheckedChange = { value -> update { it.copy(showHomeTitle = value) } }
                ),
                SettingsItem.Toggle(
                    key = "home_quick_access",
                    title = stringResource(R.string.settings_chrome_show_quick_menu),
                    summary = stringResource(R.string.settings_chrome_show_quick_menu_desc),
                    icon = Icons.Default.Dashboard,
                    checked = chrome.showHomeQuickAccessMenu && chrome.showHomeTitle,
                    enabled = chrome.showHomeTitle,
                    onCheckedChange = { value ->
                        update { it.copy(showHomeQuickAccessMenu = value) }
                    }
                ),
                SettingsItem.Toggle(
                    key = "home_search_button",
                    title = stringResource(R.string.settings_chrome_show_search),
                    summary = stringResource(R.string.settings_chrome_show_search_desc),
                    icon = Icons.Default.Search,
                    checked = chrome.showHomeSearch,
                    onCheckedChange = { value -> update { it.copy(showHomeSearch = value) } }
                ),
                SettingsItem.Toggle(
                    key = "home_more_menu",
                    title = stringResource(R.string.settings_chrome_show_more),
                    summary = stringResource(R.string.settings_chrome_show_more_desc),
                    icon = Icons.Default.MoreHoriz,
                    checked = chrome.showHomeMoreMenu,
                    onCheckedChange = { value -> update { it.copy(showHomeMoreMenu = value) } }
                )
            )
        )

        SettingsSectionLabel(stringResource(R.string.settings_chrome_title_section))
        SettingsGroupCard(
            items = buildList {
                add(
                    SettingsItem.Choice(
                        key = "home_title_mode",
                        title = stringResource(R.string.settings_chrome_title_mode),
                        summary = stringResource(R.string.settings_chrome_title_mode_desc),
                        icon = Icons.Default.ShortText,
                        options = listOf(
                            SettingsChoice(
                                HomeTitleMode.DEFAULT.storageValue,
                                stringResource(R.string.settings_chrome_title_default)
                            ),
                            SettingsChoice(
                                HomeTitleMode.APP_NAME.storageValue,
                                stringResource(R.string.settings_chrome_title_app_name)
                            ),
                            SettingsChoice(
                                HomeTitleMode.CUSTOM.storageValue,
                                stringResource(R.string.settings_chrome_title_custom)
                            ),
                        ),
                        selected = chrome.homeTitleMode.storageValue,
                        columns = 0,
                        onSelect = { value ->
                            update { it.copy(homeTitleMode = HomeTitleMode.fromStorage(value)) }
                        }
                    )
                )
                if (chrome.homeTitleMode == HomeTitleMode.CUSTOM) {
                    add(
                        SettingsItem.Action(
                            key = "home_custom_title",
                            title = stringResource(R.string.settings_chrome_custom_title),
                            value = chrome.homeCustomTitle.ifBlank {
                                stringResource(R.string.settings_chrome_custom_title_empty)
                            },
                            icon = Icons.Default.Edit,
                            onClick = { editTitle = true }
                        )
                    )
                }
            }
        )
        SettingsResetButton(
            label = stringResource(R.string.settings_reset_group),
            enabled = chrome != ChromeStyle(),
            onClick = {
                scope.launch {
                    UiPreferences.setUiStyle(appCtx, uiStyle.copy(chrome = ChromeStyle()))
                    Toast.makeText(
                        context,
                        context.getString(R.string.settings_style_reset_done),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
        SettingsNote(stringResource(R.string.settings_chrome_backup_note))
    }

    if (editTitle) {
        HomeTitleEditDialog(
            initial = chrome.homeCustomTitle,
            onDismiss = { editTitle = false },
            onConfirm = { text ->
                editTitle = false
                update {
                    it.copy(
                        homeTitleMode = HomeTitleMode.CUSTOM,
                        homeCustomTitle = ChromeStyle.normalizeCustomTitle(text)
                    )
                }
            }
        )
    }
}

@Composable
private fun HomeTitleEditDialog(
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val colors = PocketTheme.colors
    var value by rememberSaveable(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.settings_chrome_custom_title_dialog_title),
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = value,
                    onValueChange = {
                        value = it.take(ChromeStyle.MAX_CUSTOM_TITLE_LENGTH)
                    },
                    singleLine = true,
                    placeholder = {
                        Text(stringResource(R.string.settings_chrome_custom_title_placeholder))
                    },
                    supportingText = {
                        Text(
                            stringResource(
                                R.string.settings_chrome_custom_title_hint,
                                ChromeStyle.MAX_CUSTOM_TITLE_LENGTH
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value) }) {
                Text(stringResource(R.string.save), color = colors.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = colors.textSecondary)
            }
        }
    )
}
