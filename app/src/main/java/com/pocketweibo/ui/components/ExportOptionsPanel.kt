package com.pocketweibo.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.export.ExportTimeFormat
import com.pocketweibo.data.export.PngResolution
import com.pocketweibo.ui.settings.SettingsChoice
import com.pocketweibo.ui.settings.SettingsGroupCard
import com.pocketweibo.ui.settings.SettingsItem
import com.pocketweibo.ui.settings.SettingsRadioOption
import com.pocketweibo.ui.settings.SettingsSectionLabel
import com.pocketweibo.ui.theme.PocketTheme

/** F-092: snapshot of all persisted single-post export customization options. */
data class ExportSettingsUi(
    val headerAppName: Boolean = true,
    val footerAppName: Boolean = false,
    val showAuthor: Boolean = true,
    val timeFormat: ExportTimeFormat = ExportTimeFormat.DEFAULT,
    val pngResolution: PngResolution = PngResolution.DEFAULT,
)

/**
 * F-092: shared export customization controls. Rendered both in the standalone settings
 * screen and inside the export preview, so changes in either place stay in sync and the
 * preview can refresh immediately. Uses the shared settings group/row components (F-102).
 */
@Composable
fun ExportOptionsContent(
    settings: ExportSettingsUi,
    showResolution: Boolean,
    onHeaderAppNameChange: (Boolean) -> Unit,
    onFooterAppNameChange: (Boolean) -> Unit,
    onShowAuthorChange: (Boolean) -> Unit,
    onTimeFormatChange: (ExportTimeFormat) -> Unit,
    onPngResolutionChange: (PngResolution) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        SettingsSectionLabel(
            title = stringResource(R.string.settings_export_content_section_title),
            modifier = Modifier.padding(top = 4.dp)
        )
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Toggle(
                    key = "show_author",
                    title = stringResource(R.string.settings_export_show_author_title),
                    summary = stringResource(R.string.settings_export_show_author_desc),
                    icon = Icons.Default.Person,
                    checked = settings.showAuthor,
                    onCheckedChange = onShowAuthorChange
                ),
                SettingsItem.Toggle(
                    key = "header_app_name",
                    title = stringResource(R.string.settings_export_header_app_name_title),
                    summary = stringResource(R.string.settings_export_header_app_name_desc),
                    icon = Icons.Default.Label,
                    checked = settings.headerAppName,
                    onCheckedChange = onHeaderAppNameChange
                ),
                SettingsItem.Toggle(
                    key = "footer_app_name",
                    title = stringResource(R.string.settings_export_footer_app_name_title),
                    summary = stringResource(R.string.settings_export_footer_app_name_desc),
                    icon = Icons.Default.Notes,
                    checked = settings.footerAppName,
                    onCheckedChange = onFooterAppNameChange
                ),
            )
        )
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Choice(
                    key = "time_format",
                    title = stringResource(R.string.settings_export_time_section_title),
                    summary = stringResource(R.string.settings_export_time_format_desc),
                    icon = Icons.Default.Schedule,
                    options = listOf(
                        SettingsChoice(
                            ExportTimeFormat.FULL.storageValue,
                            stringResource(R.string.settings_export_time_format_full)
                        ),
                        SettingsChoice(
                            ExportTimeFormat.DATE_ONLY.storageValue,
                            stringResource(R.string.settings_export_time_format_date)
                        ),
                        SettingsChoice(
                            ExportTimeFormat.TIME_ONLY.storageValue,
                            stringResource(R.string.settings_export_time_format_time)
                        ),
                        SettingsChoice(
                            ExportTimeFormat.HIDDEN.storageValue,
                            stringResource(R.string.settings_export_time_format_hidden)
                        ),
                    ),
                    selected = settings.timeFormat.storageValue,
                    columns = 2,
                    onSelect = { value ->
                        val format = ExportTimeFormat.entries.firstOrNull { it.storageValue == value }
                        if (format != null) onTimeFormatChange(format)
                    }
                )
            ),
            modifier = Modifier.padding(top = 16.dp)
        )

        if (showResolution) {
            SettingsSectionLabel(stringResource(R.string.settings_export_png_section_title))
            SettingsGroupCard(
                items = listOf(
                    SettingsItem.Custom("png_resolution") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_export_png_section_desc),
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = colors.textSecondary
                            )
                            ResolutionOption(
                                option = PngResolution.STANDARD,
                                title = stringResource(R.string.settings_export_png_res_standard),
                                desc = stringResource(R.string.settings_export_png_res_standard_desc),
                                selected = settings.pngResolution == PngResolution.STANDARD,
                                onSelect = onPngResolutionChange,
                            )
                            ResolutionOption(
                                option = PngResolution.HIGH,
                                title = stringResource(R.string.settings_export_png_res_high),
                                desc = stringResource(R.string.settings_export_png_res_high_desc),
                                selected = settings.pngResolution == PngResolution.HIGH,
                                onSelect = onPngResolutionChange,
                            )
                            ResolutionOption(
                                option = PngResolution.ULTRA,
                                title = stringResource(R.string.settings_export_png_res_ultra),
                                desc = stringResource(R.string.settings_export_png_res_ultra_desc),
                                selected = settings.pngResolution == PngResolution.ULTRA,
                                onSelect = onPngResolutionChange,
                            )
                        }
                    }
                )
            )
        }
    }
}

@Composable
private fun ResolutionOption(
    option: PngResolution,
    title: String,
    desc: String,
    selected: Boolean,
    onSelect: (PngResolution) -> Unit,
) {
    SettingsRadioOption(
        title = title,
        description = desc,
        selected = selected,
        onClick = { onSelect(option) }
    )
}
