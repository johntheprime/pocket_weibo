package com.pocketweibo.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.ui.theme.PocketTheme

/** Small leading icon tile shared by every settings row. */
@Composable
internal fun SettingsIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
) {
    val colors = PocketTheme.colors
    val shapes = PocketTheme.shapes
    Box(
        modifier = modifier
            .size(32.dp)
            .background(
                if (destructive) colors.danger.copy(alpha = 0.12f) else colors.accentSoft,
                RoundedCornerShape(shapes.controlCorner)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (destructive) colors.danger else colors.accent,
            modifier = Modifier.size(18.dp)
        )
    }
}

/** Equal-width choice chips, themed, accessible as radio buttons. */
@Composable
internal fun SettingsChoiceChips(
    options: List<SettingsChoice>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 0,
) {
    val perRow = if (columns <= 0) options.size.coerceAtLeast(1) else columns
    Column(modifier = modifier.fillMaxWidth()) {
        options.chunked(perRow).forEachIndexed { rowIndex, rowOptions ->
            if (rowIndex > 0) Spacer(modifier = Modifier.size(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                rowOptions.forEachIndexed { index, option ->
                    if (index > 0) Spacer(modifier = Modifier.width(8.dp))
                    SettingsChoiceCell(
                        option = option,
                        selected = option.value == selected,
                        onClick = { onSelect(option.value) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(perRow - rowOptions.size) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SettingsChoiceCell(
    option: SettingsChoice,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    val shapes = PocketTheme.shapes
    Surface(
        modifier = modifier
            .heightIn(min = 38.dp)
            .semantics {
                this.selected = selected
            }
            .clickable(role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(shapes.chipCorner),
        color = if (selected) colors.accentSoft else Color.Transparent,
        border = BorderStroke(
            width = if (selected) 1.2.dp else 1.dp,
            color = if (selected) colors.accent else colors.divider
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = option.label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) colors.accent else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Tonal or filled pill button for subpage actions (clear cache, reset style...). */
@Composable
internal fun SettingsPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
    destructive: Boolean = false,
) {
    val colors = PocketTheme.colors
    val shapes = PocketTheme.shapes
    val container = when {
        destructive -> colors.danger.copy(alpha = 0.12f)
        primary -> colors.accent
        else -> colors.accentSoft
    }
    val content = when {
        destructive -> colors.danger
        primary -> colors.onAccent
        else -> colors.accent
    }
    Surface(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(shapes.controlCorner),
        color = if (enabled) container else colors.surfaceMuted,
        border = if (!primary && !destructive) BorderStroke(1.dp, colors.divider) else null
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 11.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) content else colors.textTertiary,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Radio-style option row used inside group cards for detailed multi-line choices. */
@Composable
internal fun SettingsRadioOption(
    title: String,
    description: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketTheme.colors
    val shapes = PocketTheme.shapes
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(shapes.controlCorner),
        color = if (selected) colors.accentSoft else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) colors.accent else colors.divider)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .background(
                        if (selected) colors.accent else Color.Transparent,
                        RoundedCornerShape(9.dp)
                    )
                    .then(
                        if (selected) {
                            Modifier
                        } else {
                            Modifier.background(colors.outline, RoundedCornerShape(9.dp))
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(colors.onAccent, RoundedCornerShape(3.5.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(15.5.dp)
                            .background(colors.surface, RoundedCornerShape(8.dp))
                    )
                }
            }
            Column(modifier = Modifier.padding(start = 10.dp)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) colors.accent else colors.textPrimary
                )
                if (!description.isNullOrBlank()) {
                    Text(
                        text = description,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}


/** F-107: continuous slider row used for text-size percentage controls. */
@Composable
internal fun SettingsSliderRow(
    title: String,
    summary: String?,
    icon: ImageVector?,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = PocketTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                SettingsIconTile(icon = icon)
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) colors.textPrimary else colors.textPrimary.copy(alpha = 0.45f)
                )
                if (!summary.isNullOrBlank()) {
                    Text(
                        text = summary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = if (enabled) colors.textSecondary else colors.textSecondary.copy(alpha = 0.45f),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = valueText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.accent
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            enabled = enabled,
            valueRange = valueRange,
            steps = 0,
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.surfaceMuted,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "${valueRange.start.toInt()}%",
                fontSize = 11.sp,
                color = colors.textTertiary
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "${valueRange.endInclusive.toInt()}%",
                fontSize = 11.sp,
                color = colors.textTertiary
            )
        }
    }
}

/** Collapsible explanation row for optional details; collapsed by default keeps pages calm. */
@Composable
internal fun SettingsDisclosureRow(
    expandedLabel: String,
    collapsedLabel: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    body: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val colors = PocketTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = if (expanded) expandedLabel else collapsedLabel,
                fontSize = 13.sp,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
        if (expanded) {
            Text(
                text = body,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = colors.textSecondary,
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
            )
        }
    }
}

/** F-111: standard per-group "restore defaults" control used at the bottom of style subpages. */
@Composable
internal fun SettingsResetButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsPillButton(
        label = label,
        onClick = onClick,
        enabled = enabled,
        primary = false,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp)
    )
}
