package com.pocketweibo.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.theme.PocketTheme

/** Section caption above a group card. When [onToggle] is set it renders an expansion affordance. */
@Composable
internal fun SettingsSectionLabel(
    title: String,
    modifier: Modifier = Modifier,
    expanded: Boolean? = null,
    actionLabel: String? = null,
    onToggle: (() -> Unit)? = null,
) {
    val colors = PocketTheme.colors
    val shapes = PocketTheme.shapes
    val base = modifier
        .fillMaxWidth()
        .padding(
            start = shapes.screenPadding + 4.dp,
            end = shapes.screenPadding + 4.dp,
            top = 20.dp,
            bottom = 8.dp
        )
    if (onToggle == null) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            color = colors.textSecondary,
            modifier = base
        )
    } else {
        Row(
            modifier = base.clickable(role = Role.Button, onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f)
            )
            if (actionLabel != null) {
                Text(
                    text = actionLabel,
                    fontSize = 12.sp,
                    color = colors.accent
                )
                Spacer(modifier = Modifier.width(2.dp))
            }
            Icon(
                imageVector = if (expanded == true) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** Rounded card grouping related settings rows with inset dividers. */
@Composable
internal fun SettingsGroupCard(
    items: List<SettingsItem>,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val colors = PocketTheme.colors
    val shapes = PocketTheme.shapes
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = shapes.screenPadding),
        shape = RoundedCornerShape(shapes.groupCorner),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.divider.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { index, item ->
                if (index > 0) {
                    Divider(
                        modifier = Modifier.padding(
                            start = if (item.hasLeadingIcon()) 58.dp else 14.dp,
                            end = 14.dp
                        ),
                        thickness = 0.6.dp,
                        color = colors.divider.copy(alpha = 0.75f)
                    )
                }
                SettingsItemRow(item)
            }
        }
    }
}

private fun SettingsItem.hasLeadingIcon(): Boolean = when (this) {
    is SettingsItem.Nav -> icon != null
    is SettingsItem.Toggle -> icon != null
    is SettingsItem.Action -> icon != null
    is SettingsItem.Choice -> icon != null
    is SettingsItem.Custom -> false
}

@Composable
private fun SettingsItemRow(item: SettingsItem) {
    when (item) {
        is SettingsItem.Nav -> SettingsNavRow(
            title = item.title,
            summary = item.summary,
            icon = item.icon,
            value = item.value,
            enabled = item.enabled,
            destructive = false,
            onClick = item.onClick
        )
        is SettingsItem.Action -> SettingsNavRow(
            title = item.title,
            summary = item.summary,
            icon = item.icon,
            value = item.value,
            enabled = item.enabled,
            destructive = item.destructive,
            onClick = item.onClick
        )
        is SettingsItem.Toggle -> SettingsToggleRow(item)
        is SettingsItem.Choice -> SettingsChoiceItemRow(item)
        is SettingsItem.Custom -> item.content()
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    summary: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    value: String?,
    enabled: Boolean,
    destructive: Boolean,
    onClick: () -> Unit,
) {
    val colors = PocketTheme.colors
    val contentAlpha = if (enabled) 1f else 0.4f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            SettingsIconTile(icon = icon, destructive = destructive)
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = (if (destructive) colors.danger else colors.textPrimary).copy(alpha = contentAlpha),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!summary.isNullOrBlank()) {
                Text(
                    text = summary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = colors.textSecondary.copy(alpha = contentAlpha),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (!value.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = value,
                fontSize = 13.sp,
                color = colors.textSecondary.copy(alpha = contentAlpha),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 132.dp)
            )
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = colors.textTertiary.copy(alpha = contentAlpha),
            modifier = Modifier
                .padding(start = 2.dp)
                .size(20.dp)
        )
    }
}

@Composable
private fun SettingsToggleRow(item: SettingsItem.Toggle) {
    val colors = PocketTheme.colors
    val contentAlpha = if (item.enabled) 1f else 0.45f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(enabled = item.enabled, role = Role.Switch) {
                item.onCheckedChange(!item.checked)
            }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (item.icon != null) {
            SettingsIconTile(icon = item.icon)
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary.copy(alpha = contentAlpha)
            )
            if (!item.summary.isNullOrBlank()) {
                Text(
                    text = item.summary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = colors.textSecondary.copy(alpha = contentAlpha),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = item.checked,
            onCheckedChange = item.onCheckedChange,
            enabled = item.enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.surface,
                uncheckedTrackColor = colors.surfaceMuted,
                uncheckedBorderColor = colors.outline
            )
        )
    }
}

@Composable
private fun SettingsChoiceItemRow(item: SettingsItem.Choice) {
    val colors = PocketTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            if (item.icon != null) {
                SettingsIconTile(icon = item.icon)
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary
                )
                if (!item.summary.isNullOrBlank()) {
                    Text(
                        text = item.summary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
        SettingsChoiceChips(
            options = item.options,
            selected = item.selected,
            onSelect = item.onSelect,
            columns = item.columns,
            modifier = Modifier.padding(top = 10.dp)
        )
    }
}

/** Full-screen settings subpage shell: shared back title bar + themed background. */
@Composable
internal fun SettingsSubpage(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PocketTheme.colors
    BackHandler(onBack = onBack)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        WeiboTitleBar(
            title = title,
            leftIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = stringResource(R.string.back_cd),
                        tint = colors.accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        )
        Divider(thickness = 0.5.dp, color = colors.divider)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
            content = content
        )
    }
}

/** Small descriptive paragraph under/above a settings group. */
@Composable
internal fun SettingsNote(text: String, modifier: Modifier = Modifier) {
    val colors = PocketTheme.colors
    val shapes = PocketTheme.shapes
    Text(
        text = text,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        color = colors.textSecondary,
        modifier = modifier.padding(
            start = shapes.screenPadding + 4.dp,
            end = shapes.screenPadding + 4.dp,
            top = 12.dp
        )
    )
}

/** Simple single-choice dialog for short lists such as interface language. */
@Composable
internal fun SettingsSelectionDialog(
    title: String,
    options: List<SettingsChoice>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = PocketTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = colors.textPrimary, fontWeight = FontWeight.SemiBold) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.RadioButton) {
                                onSelect(option.value)
                                onDismiss()
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = option.value == selected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = colors.accent,
                                unselectedColor = colors.outline
                            )
                        )
                        Text(
                            text = option.label,
                            fontSize = 15.sp,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel), color = colors.accent)
            }
        }
    )
}
