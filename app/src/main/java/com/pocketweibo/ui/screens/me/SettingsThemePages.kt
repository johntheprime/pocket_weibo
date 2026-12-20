package com.pocketweibo.ui.screens.me

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketweibo.R
import com.pocketweibo.data.prefs.AppearanceMode
import com.pocketweibo.data.prefs.FontScale
import com.pocketweibo.data.prefs.ThemeIds
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.ui.settings.SettingsChoice
import com.pocketweibo.ui.settings.SettingsGroupCard
import com.pocketweibo.ui.settings.SettingsItem
import com.pocketweibo.ui.settings.SettingsNote
import com.pocketweibo.ui.settings.SettingsResetButton
import com.pocketweibo.ui.settings.SettingsSectionLabel
import com.pocketweibo.ui.settings.SettingsSliderRow
import com.pocketweibo.ui.settings.SettingsSubpage
import com.pocketweibo.ui.theme.LocalDarkTheme
import com.pocketweibo.ui.theme.PocketTheme
import com.pocketweibo.ui.theme.ThemeSpec
import com.pocketweibo.ui.theme.ThemeSpecs
import com.pocketweibo.ui.util.findActivity
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
internal fun ThemeSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val themeId by UiPreferences.themeIdFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = ThemeIds.PAPER)
    val appearance by UiPreferences.appearanceModeFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = AppearanceMode.SYSTEM)
    val dark = LocalDarkTheme.current
    val colors = PocketTheme.colors
    val shapes = PocketTheme.shapes

    SettingsSubpage(title = stringResource(R.string.settings_theme_title), onBack = onBack) {
        SettingsNote(stringResource(R.string.settings_theme_page_desc))
        Column(modifier = Modifier.padding(top = 16.dp)) {
            SettingsGroupCard(
                listOf(
                    SettingsItem.Choice(
                        key = "appearance",
                        title = stringResource(R.string.settings_theme_appearance_title),
                        summary = stringResource(R.string.settings_theme_appearance_desc),
                        icon = Icons.Default.Palette,
                        options = listOf(
                            SettingsChoice(AppearanceMode.SYSTEM, stringResource(R.string.appearance_mode_system)),
                            SettingsChoice(AppearanceMode.LIGHT, stringResource(R.string.appearance_mode_light)),
                            SettingsChoice(AppearanceMode.DARK, stringResource(R.string.appearance_mode_dark)),
                        ),
                        selected = appearance,
                        columns = 0,
                        onSelect = { mode ->
                            scope.launch { UiPreferences.setAppearanceMode(appCtx, mode) }
                        }
                    )
                )
            )
        }
        SettingsSectionLabel(stringResource(R.string.settings_theme_title))
        Column(
            modifier = Modifier.padding(horizontal = shapes.screenPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ThemeSpecs.BuiltInThemes.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { spec ->
                        ThemePreviewCard(
                            spec = spec,
                            selected = spec.id == themeId,
                            dark = dark,
                            onSelect = {
                                scope.launch { UiPreferences.setThemeId(appCtx, spec.id) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (row.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        Text(
            text = stringResource(R.string.settings_theme_applied_hint),
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = colors.textTertiary,
            modifier = Modifier.padding(
                start = shapes.screenPadding + 4.dp,
                end = shapes.screenPadding + 4.dp,
                top = 14.dp
            )
        )
    }
}

@Composable
private fun ThemePreviewCard(
    spec: ThemeSpec,
    selected: Boolean,
    dark: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketTheme.colors
    val shapes = PocketTheme.shapes
    val palette = spec.colors(dark)
    Surface(
        modifier = modifier
            .semantics { this.selected = selected }
            .clickable(role = Role.RadioButton, onClick = onSelect),
        shape = RoundedCornerShape(shapes.groupCorner),
        color = colors.surface,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) colors.accent else colors.divider
        )
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .background(palette.background, RoundedCornerShape(shapes.controlCorner))
                    .padding(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.surface, RoundedCornerShape(7.dp))
                        .padding(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .background(palette.accent, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.5f)
                                    .height(4.dp)
                                    .background(
                                        palette.textPrimary.copy(alpha = 0.75f),
                                        RoundedCornerShape(2.dp)
                                    )
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.32f)
                                    .height(3.dp)
                                    .background(palette.textTertiary, RoundedCornerShape(1.5.dp))
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(
                                palette.textSecondary.copy(alpha = 0.6f),
                                RoundedCornerShape(1.5.dp)
                            )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(3.dp)
                            .background(
                                palette.textSecondary.copy(alpha = 0.35f),
                                RoundedCornerShape(1.5.dp)
                            )
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(18.dp)
                            .background(colors.accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = colors.onAccent,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(spec.nameRes),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Text(
                        text = stringResource(R.string.settings_current),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accent
                    )
                }
            }
            Text(
                text = stringResource(spec.summaryRes),
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = colors.textSecondary,
                minLines = 2,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
internal fun DisplaySettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val thumbs by UiPreferences.feedThumbnailsFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = true)
    val dynamic by UiPreferences.dynamicColorFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = false)
    val uiFontPercent by UiPreferences.uiFontScalePercentFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = FontScale.DEFAULT)
    val postFontPercent by UiPreferences.postFontScalePercentFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = FontScale.DEFAULT)
    val initialOrientation = remember(appCtx) { UiPreferences.orientationModeFromMirror(appCtx) }
    val orientation by UiPreferences.orientationModeFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = initialOrientation)
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val fontRange = FontScale.MIN.toFloat()..FontScale.MAX.toFloat()
    var uiFontSlider by remember(uiFontPercent) { mutableFloatStateOf(uiFontPercent.toFloat()) }
    var postFontSlider by remember(postFontPercent) { mutableFloatStateOf(postFontPercent.toFloat()) }

    SettingsSubpage(title = stringResource(R.string.settings_display_page_title), onBack = onBack) {
        SettingsNote(stringResource(R.string.settings_display_page_desc))
        SettingsSectionLabel(stringResource(R.string.settings_display_text_section))
        SettingsGroupCard(
            listOf(
                SettingsItem.Custom("ui_font") {
                    SettingsSliderRow(
                        title = stringResource(R.string.settings_font_size_ui_title),
                        summary = stringResource(R.string.settings_font_size_ui_desc),
                        icon = Icons.Default.FormatSize,
                        value = uiFontSlider,
                        valueRange = fontRange,
                        valueText = "${uiFontSlider.roundToInt()}%",
                        onValueChange = { uiFontSlider = it },
                        onValueChangeFinished = {
                            scope.launch {
                                UiPreferences.setUiFontScalePercent(appCtx, uiFontSlider.roundToInt())
                            }
                        }
                    )
                },
                SettingsItem.Custom("post_font") {
                    SettingsSliderRow(
                        title = stringResource(R.string.settings_font_size_post_title),
                        summary = stringResource(R.string.settings_font_size_post_desc),
                        icon = Icons.Default.TextFields,
                        value = postFontSlider,
                        valueRange = fontRange,
                        valueText = "${postFontSlider.roundToInt()}%",
                        onValueChange = { postFontSlider = it },
                        onValueChangeFinished = {
                            scope.launch {
                                UiPreferences.setPostFontScalePercent(appCtx, postFontSlider.roundToInt())
                            }
                        }
                    )
                },
                SettingsItem.Choice(
                    key = "orientation",
                    title = stringResource(R.string.settings_orientation_title),
                    summary = stringResource(R.string.settings_orientation_desc),
                    icon = Icons.Default.ScreenRotation,
                    options = listOf(
                        SettingsChoice(
                            UiPreferences.ORIENTATION_SYSTEM,
                            stringResource(R.string.settings_orientation_system)
                        ),
                        SettingsChoice(
                            UiPreferences.ORIENTATION_PORTRAIT,
                            stringResource(R.string.settings_orientation_portrait)
                        ),
                        SettingsChoice(
                            UiPreferences.ORIENTATION_LANDSCAPE,
                            stringResource(R.string.settings_orientation_landscape)
                        ),
                    ),
                    selected = orientation,
                    onSelect = { mode -> scope.launch { UiPreferences.setOrientationMode(appCtx, mode) } }
                )
            )
        )
        SettingsSectionLabel(stringResource(R.string.settings_display_feed_section))
        SettingsGroupCard(
            listOf(
                SettingsItem.Toggle(
                    key = "feed_thumbnails",
                    title = stringResource(R.string.settings_feed_thumbnails_title),
                    summary = stringResource(R.string.settings_feed_thumbnails_desc),
                    icon = Icons.Default.Image,
                    checked = thumbs,
                    onCheckedChange = { enabled ->
                        scope.launch { UiPreferences.setFeedThumbnails(appCtx, enabled) }
                    }
                ),
                SettingsItem.Toggle(
                    key = "dynamic_color",
                    title = stringResource(R.string.settings_dynamic_color_title),
                    summary = stringResource(
                        if (dynamicSupported) R.string.settings_dynamic_color_desc
                        else R.string.settings_dynamic_color_unsupported
                    ),
                    icon = Icons.Default.Palette,
                    checked = dynamic && dynamicSupported,
                    enabled = dynamicSupported,
                    onCheckedChange = { enabled ->
                        scope.launch { UiPreferences.setDynamicColor(appCtx, enabled) }
                    }
                )
            )
        )
        SettingsNote(stringResource(R.string.settings_dynamic_color_note))
        val displayIsDefault = thumbs &&
            !(dynamic && dynamicSupported) &&
            uiFontPercent == FontScale.DEFAULT &&
            postFontPercent == FontScale.DEFAULT &&
            orientation == UiPreferences.ORIENTATION_SYSTEM
        SettingsResetButton(
            label = stringResource(R.string.settings_reset_group),
            enabled = !displayIsDefault,
            onClick = {
                scope.launch {
                    UiPreferences.resetDisplaySettings(appCtx)
                    UiPreferences.applyScreenOrientation(
                        context.findActivity() ?: return@launch,
                        UiPreferences.ORIENTATION_SYSTEM
                    )
                    Toast.makeText(
                        context,
                        context.getString(R.string.settings_display_reset_done),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }
}
