package com.pocketweibo.ui.screens.me

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketweibo.R
import com.pocketweibo.data.prefs.StylePreset
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.data.prefs.UiStyle
import com.pocketweibo.data.prefs.UiStylePresets
import com.pocketweibo.ui.settings.SettingsNote
import com.pocketweibo.ui.settings.SettingsPillButton
import com.pocketweibo.ui.settings.SettingsResetButton
import com.pocketweibo.ui.settings.SettingsSubpage
import com.pocketweibo.ui.theme.PocketTheme
import kotlinx.coroutines.launch

/** F-111: curated style bundles ("living", "zen", "focus") users can apply and then tweak. */
@Composable
internal fun StylePresetsSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val uiStyle by UiPreferences.uiStyleFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = UiStyle.Default)

    SettingsSubpage(title = stringResource(R.string.settings_presets_title), onBack = onBack) {
        SettingsNote(stringResource(R.string.settings_presets_page_desc))

        Column(
            modifier = Modifier.padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StylePreset.entries.forEach { preset ->
                val presetStyle = UiStylePresets.styleFor(preset)
                PresetCard(
                    preset = preset,
                    isCurrent = uiStyle == presetStyle,
                    onApply = {
                        scope.launch {
                            UiPreferences.setUiStyle(appCtx, presetStyle)
                            Toast.makeText(
                                context,
                                context.getString(R.string.settings_presets_applied),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }
        }

        SettingsResetButton(
            label = stringResource(R.string.settings_presets_reset),
            enabled = uiStyle != UiStyle.Default,
            onClick = {
                scope.launch {
                    UiPreferences.setUiStyle(appCtx, UiStyle.Default)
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
private fun PresetCard(
    preset: StylePreset,
    isCurrent: Boolean,
    onApply: () -> Unit,
) {
    val colors = PocketTheme.colors
    val shapes = PocketTheme.shapes
    val nameRes = when (preset) {
        StylePreset.LIVING -> R.string.settings_preset_living_name
        StylePreset.ZEN -> R.string.settings_preset_zen_name
        StylePreset.FOCUS -> R.string.settings_preset_focus_name
    }
    val descRes = when (preset) {
        StylePreset.LIVING -> R.string.settings_preset_living_desc
        StylePreset.ZEN -> R.string.settings_preset_zen_desc
        StylePreset.FOCUS -> R.string.settings_preset_focus_desc
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = shapes.screenPadding),
        shape = RoundedCornerShape(shapes.groupCorner),
        color = colors.surface,
        border = BorderStroke(
            width = if (isCurrent) 1.4.dp else 1.dp,
            color = if (isCurrent) colors.accent else colors.divider
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(nameRes),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (isCurrent) {
                    Text(
                        text = stringResource(R.string.settings_current),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accent
                    )
                }
            }
            Text(
                text = stringResource(descRes),
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = 4.dp)
            )
            val traitsRes = when (preset) {
                StylePreset.LIVING -> R.string.settings_preset_living_traits
                StylePreset.ZEN -> R.string.settings_preset_zen_traits
                StylePreset.FOCUS -> R.string.settings_preset_focus_traits
            }
            Text(
                text = stringResource(traitsRes),
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = colors.textTertiary,
                modifier = Modifier.padding(top = 8.dp)
            )
            SettingsPillButton(
                label = stringResource(R.string.settings_presets_apply),
                onClick = onApply,
                enabled = !isCurrent,
                primary = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            )
        }
    }
}
