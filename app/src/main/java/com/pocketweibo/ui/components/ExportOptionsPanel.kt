package com.pocketweibo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.export.ExportTimeFormat
import com.pocketweibo.data.export.PngResolution
import com.pocketweibo.ui.screens.me.SettingsSectionHeader
import com.pocketweibo.ui.theme.Background
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.GrayLight
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.WeiboOrange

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
 * preview can refresh immediately.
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
    Column(modifier = modifier.fillMaxWidth()) {
        SettingsSectionHeader(
            title = stringResource(R.string.settings_export_content_section_title),
            first = true,
        )
        Surface(modifier = Modifier.fillMaxWidth(), color = Color.White) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                ExportSwitchRow(
                    title = stringResource(R.string.settings_export_show_author_title),
                    desc = stringResource(R.string.settings_export_show_author_desc),
                    checked = settings.showAuthor,
                    onCheckedChange = onShowAuthorChange,
                )
                Divider(modifier = Modifier.padding(vertical = 12.dp))
                ExportSwitchRow(
                    title = stringResource(R.string.settings_export_header_app_name_title),
                    desc = stringResource(R.string.settings_export_header_app_name_desc),
                    checked = settings.headerAppName,
                    onCheckedChange = onHeaderAppNameChange,
                )
                Divider(modifier = Modifier.padding(vertical = 12.dp))
                ExportSwitchRow(
                    title = stringResource(R.string.settings_export_footer_app_name_title),
                    desc = stringResource(R.string.settings_export_footer_app_name_desc),
                    checked = settings.footerAppName,
                    onCheckedChange = onFooterAppNameChange,
                )
            }
        }

        SettingsSectionHeader(
            title = stringResource(R.string.settings_export_time_section_title),
        )
        Surface(modifier = Modifier.fillMaxWidth(), color = Color.White) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_export_time_format_desc),
                    fontSize = 13.sp,
                    color = GrayMiddle,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeFormatRow(
                        selected = settings.timeFormat,
                        options = listOf(
                            ExportTimeFormat.FULL to stringResource(R.string.settings_export_time_format_full),
                            ExportTimeFormat.DATE_ONLY to stringResource(R.string.settings_export_time_format_date),
                        ),
                        onSelect = onTimeFormatChange,
                    )
                    TimeFormatRow(
                        selected = settings.timeFormat,
                        options = listOf(
                            ExportTimeFormat.TIME_ONLY to stringResource(R.string.settings_export_time_format_time),
                            ExportTimeFormat.HIDDEN to stringResource(R.string.settings_export_time_format_hidden),
                        ),
                        onSelect = onTimeFormatChange,
                    )
                }
            }
        }

        if (showResolution) {
            SettingsSectionHeader(
                title = stringResource(R.string.settings_export_png_section_title),
            )
            Surface(modifier = Modifier.fillMaxWidth(), color = Color.White) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_export_png_section_desc),
                        fontSize = 13.sp,
                        color = GrayMiddle,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeFormatRow(
    selected: ExportTimeFormat,
    options: List<Pair<ExportTimeFormat, String>>,
    onSelect: (ExportTimeFormat) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (option, label) ->
            FilterChip(
                selected = selected == option,
                onClick = { onSelect(option) },
                label = { Text(label) },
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
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect(option) },
        shape = RoundedCornerShape(10.dp),
        color = if (selected) WeiboOrange.copy(alpha = 0.08f) else Background,
        border = BorderStroke(1.dp, if (selected) WeiboOrange else GrayLight),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(
                selected = selected,
                onClick = { onSelect(option) },
                colors = RadioButtonDefaults.colors(selectedColor = WeiboOrange),
            )
            Column(modifier = Modifier.padding(start = 6.dp)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = GrayDark,
                )
                Text(
                    text = desc,
                    fontSize = 12.sp,
                    color = GrayMiddle,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun ExportSwitchRow(
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                color = GrayDark,
            )
            Text(
                text = desc,
                fontSize = 12.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
