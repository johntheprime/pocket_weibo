package com.pocketweibo.ui.screens.me

import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DensityMedium
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketweibo.R
import com.pocketweibo.data.prefs.DiscoverDensity
import com.pocketweibo.data.prefs.DiscoverStyle
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.data.prefs.UiStyle
import com.pocketweibo.data.prefs.UiStyleCodec
import com.pocketweibo.ui.settings.SettingsChoice
import com.pocketweibo.ui.settings.SettingsGroupCard
import com.pocketweibo.ui.settings.SettingsItem
import com.pocketweibo.ui.settings.SettingsNote
import com.pocketweibo.ui.settings.SettingsResetButton
import com.pocketweibo.ui.settings.SettingsSectionLabel
import com.pocketweibo.ui.settings.SettingsSubpage
import kotlinx.coroutines.launch

/**
 * F-110: Advanced → Discover page style. Topic card density and visible details for the
 * topic list, todo list and topic timeline; changes apply immediately and are backed up.
 */
@Composable
internal fun DiscoverSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val uiStyle by UiPreferences.uiStyleFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = UiStyle.Default)
    val discover = uiStyle.discover

    fun update(transform: (DiscoverStyle) -> DiscoverStyle) {
        scope.launch {
            UiPreferences.setUiStyle(appCtx, UiStyleCodec.withDiscover(uiStyle, transform(discover)))
        }
    }

    SettingsSubpage(title = stringResource(R.string.settings_discover_title), onBack = onBack) {
        SettingsNote(stringResource(R.string.settings_discover_page_desc))

        SettingsSectionLabel(stringResource(R.string.settings_discover_layout_section))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Choice(
                    key = "density",
                    title = stringResource(R.string.settings_discover_density_title),
                    summary = stringResource(R.string.settings_discover_density_desc),
                    icon = Icons.Default.DensityMedium,
                    options = listOf(
                        SettingsChoice(
                            DiscoverDensity.COMFORTABLE.storageValue,
                            stringResource(R.string.settings_discover_density_comfortable)
                        ),
                        SettingsChoice(
                            DiscoverDensity.COMPACT.storageValue,
                            stringResource(R.string.settings_discover_density_compact)
                        )
                    ),
                    selected = discover.density.storageValue,
                    onSelect = { value ->
                        update { it.copy(density = DiscoverDensity.fromStorage(value)) }
                    }
                )
            )
        )

        SettingsSectionLabel(stringResource(R.string.settings_discover_topics_section))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Toggle(
                    key = "topic_meta",
                    title = stringResource(R.string.settings_discover_show_topic_meta),
                    summary = stringResource(R.string.settings_discover_show_topic_meta_desc),
                    icon = Icons.Default.Tag,
                    checked = discover.showTopicMeta,
                    onCheckedChange = { value -> update { it.copy(showTopicMeta = value) } }
                ),
                SettingsItem.Toggle(
                    key = "topic_span",
                    title = stringResource(R.string.settings_discover_show_topic_span),
                    summary = stringResource(R.string.settings_discover_show_topic_span_desc),
                    icon = Icons.Default.Tag,
                    checked = discover.showTopicYearSpan,
                    onCheckedChange = { value -> update { it.copy(showTopicYearSpan = value) } }
                ),
                SettingsItem.Toggle(
                    key = "year_headers",
                    title = stringResource(R.string.settings_discover_show_year_headers),
                    summary = stringResource(R.string.settings_discover_show_year_headers_desc),
                    icon = Icons.Default.Explore,
                    checked = discover.showTimelineYearHeaders,
                    onCheckedChange = { value ->
                        update { it.copy(showTimelineYearHeaders = value) }
                    }
                )
            )
        )

        SettingsSectionLabel(stringResource(R.string.settings_discover_todo_section))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Toggle(
                    key = "todo_dot",
                    title = stringResource(R.string.settings_discover_show_todo_dot),
                    summary = stringResource(R.string.settings_discover_show_todo_dot_desc),
                    icon = Icons.Default.TaskAlt,
                    checked = discover.showTodoStatusDot,
                    onCheckedChange = { value -> update { it.copy(showTodoStatusDot = value) } }
                ),
                SettingsItem.Toggle(
                    key = "todo_reason",
                    title = stringResource(R.string.settings_discover_show_todo_reason),
                    summary = stringResource(R.string.settings_discover_show_todo_reason_desc),
                    icon = Icons.Default.TaskAlt,
                    checked = discover.showTodoReason,
                    onCheckedChange = { value -> update { it.copy(showTodoReason = value) } }
                ),
                SettingsItem.Toggle(
                    key = "todo_footer",
                    title = stringResource(R.string.settings_discover_show_todo_footer),
                    summary = stringResource(R.string.settings_discover_show_todo_footer_desc),
                    icon = Icons.Default.TaskAlt,
                    checked = discover.showTodoFooter,
                    onCheckedChange = { value -> update { it.copy(showTodoFooter = value) } }
                )
            )
        )

        SettingsResetButton(
            label = stringResource(R.string.settings_reset_group),
            enabled = discover != DiscoverStyle(),
            onClick = {
                scope.launch {
                    UiPreferences.setUiStyle(
                        appCtx,
                        UiStyleCodec.withDiscover(uiStyle, DiscoverStyle())
                    )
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
