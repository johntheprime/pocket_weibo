package com.pocketweibo.ui.screens.me

import android.widget.Toast
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketweibo.R
import com.pocketweibo.data.export.ExportTimeFormat
import com.pocketweibo.data.export.PngResolution
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.ui.components.ExportOptionsContent
import com.pocketweibo.ui.components.ExportSettingsUi
import com.pocketweibo.ui.settings.SettingsResetButton
import com.pocketweibo.ui.settings.SettingsSubpage
import kotlinx.coroutines.launch

/** F-091 / F-092: dedicated settings screen for single-post PDF / PNG export. */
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
    val showAuthor by UiPreferences.exportShowAuthorFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = true)
    val timeFormat by UiPreferences.exportTimeFormatFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = ExportTimeFormat.DEFAULT)

    val settings = ExportSettingsUi(
        headerAppName = header,
        footerAppName = footer,
        showAuthor = showAuthor,
        timeFormat = timeFormat,
        pngResolution = resolution,
    )

    SettingsSubpage(
        title = stringResource(R.string.settings_export_settings_title),
        onBack = onBack,
        modifier = modifier
    ) {
        ExportOptionsContent(
            settings = settings,
            showResolution = true,
            onHeaderAppNameChange = { value ->
                scope.launch { UiPreferences.setExportHeaderAppName(appCtx, value) }
            },
            onFooterAppNameChange = { value ->
                scope.launch { UiPreferences.setExportFooterAppName(appCtx, value) }
            },
            onShowAuthorChange = { value ->
                scope.launch { UiPreferences.setExportShowAuthor(appCtx, value) }
            },
            onTimeFormatChange = { value ->
                scope.launch { UiPreferences.setExportTimeFormat(appCtx, value) }
            },
            onPngResolutionChange = { value ->
                scope.launch { UiPreferences.setExportPngResolution(appCtx, value) }
            },
        )
        val isDefault = header && !footer && showAuthor &&
            timeFormat == ExportTimeFormat.DEFAULT && resolution == PngResolution.DEFAULT
        SettingsResetButton(
            label = stringResource(R.string.settings_reset_group),
            enabled = !isDefault,
            onClick = {
                scope.launch {
                    UiPreferences.setExportHeaderAppName(appCtx, true)
                    UiPreferences.setExportFooterAppName(appCtx, false)
                    UiPreferences.setExportShowAuthor(appCtx, true)
                    UiPreferences.setExportTimeFormat(appCtx, ExportTimeFormat.DEFAULT)
                    UiPreferences.setExportPngResolution(appCtx, PngResolution.DEFAULT)
                    Toast.makeText(
                        context,
                        context.getString(R.string.settings_style_reset_done),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}
