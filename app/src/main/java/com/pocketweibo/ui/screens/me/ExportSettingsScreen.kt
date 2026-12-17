package com.pocketweibo.ui.screens.me

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketweibo.R
import com.pocketweibo.data.export.PngResolution
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.theme.Background
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.GrayLight
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.WeiboOrange
import kotlinx.coroutines.launch

/** F-091: dedicated settings screen for single-post PDF / PNG export. */
@Composable
fun ExportSettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val resolution by UiPreferences.exportPngResolutionFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = PngResolution.DEFAULT)
    val header by UiPreferences.exportHeaderAppNameFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = true)
    val footer by UiPreferences.exportFooterAppNameFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = false)

    val options = listOf(
        Triple(
            PngResolution.STANDARD,
            stringResource(R.string.settings_export_png_res_standard),
            stringResource(R.string.settings_export_png_res_standard_desc),
        ),
        Triple(
            PngResolution.HIGH,
            stringResource(R.string.settings_export_png_res_high),
            stringResource(R.string.settings_export_png_res_high_desc),
        ),
        Triple(
            PngResolution.ULTRA,
            stringResource(R.string.settings_export_png_res_ultra),
            stringResource(R.string.settings_export_png_res_ultra_desc),
        ),
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
    ) {
        WeiboTitleBar(
            title = stringResource(R.string.settings_export_settings_title),
            leftIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = stringResource(R.string.back_cd),
                        tint = WeiboOrange,
                        modifier = Modifier.size(24.dp),
                    )
                }
            },
        )
        Divider(thickness = 0.5.dp)

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                SettingsSectionHeader(
                    title = stringResource(R.string.settings_export_png_section_title),
                    first = true,
                )
            }
            item {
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
                            options.forEach { (option, title, desc) ->
                                val selected = resolution == option
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            scope.launch {
                                                UiPreferences.setExportPngResolution(appCtx, option)
                                            }
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) {
                                        WeiboOrange.copy(alpha = 0.08f)
                                    } else {
                                        Background
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) WeiboOrange else GrayLight,
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        RadioButton(
                                            selected = selected,
                                            onClick = {
                                                scope.launch {
                                                    UiPreferences.setExportPngResolution(appCtx, option)
                                                }
                                            },
                                            colors = RadioButtonDefaults.colors(
                                                selectedColor = WeiboOrange,
                                            ),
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
                        }
                    }
                }
            }

            item {
                SettingsSectionHeader(
                    title = stringResource(R.string.settings_export_branding_section_title),
                )
            }
            item {
                Surface(modifier = Modifier.fillMaxWidth(), color = Color.White) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        ExportSwitchRow(
                            title = stringResource(R.string.settings_export_header_app_name_title),
                            desc = stringResource(R.string.settings_export_header_app_name_desc),
                            checked = header,
                            onCheckedChange = { value ->
                                scope.launch { UiPreferences.setExportHeaderAppName(appCtx, value) }
                            },
                        )
                        Divider(modifier = Modifier.padding(vertical = 12.dp))
                        ExportSwitchRow(
                            title = stringResource(R.string.settings_export_footer_app_name_title),
                            desc = stringResource(R.string.settings_export_footer_app_name_desc),
                            checked = footer,
                            onCheckedChange = { value ->
                                scope.launch { UiPreferences.setExportFooterAppName(appCtx, value) }
                            },
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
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
