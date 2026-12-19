package com.pocketweibo.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * F-102: declarative settings model. A settings page is a list of [SettingsSection]s, each a
 * group card containing typed [SettingsItem]s. Adding a future preference means adding one
 * item (Nav/Toggle/Action/Choice/Custom) — the shared renderers handle layout, dividers,
 * leading icon tiles, summaries, accessibility and theme colors uniformly.
 */
sealed interface SettingsItem {
    val key: String

    /** Opens another page or dialog; trailing value + chevron. */
    data class Nav(
        override val key: String,
        val title: String,
        val summary: String? = null,
        val icon: ImageVector? = null,
        val value: String? = null,
        val enabled: Boolean = true,
        val onClick: () -> Unit,
    ) : SettingsItem

    /** Boolean preference with a trailing switch; tapping the row toggles too. */
    data class Toggle(
        override val key: String,
        val title: String,
        val summary: String? = null,
        val icon: ImageVector? = null,
        val checked: Boolean,
        val enabled: Boolean = true,
        val onCheckedChange: (Boolean) -> Unit,
    ) : SettingsItem

    /** Runs an action inline (export, restore, clear cache...). */
    data class Action(
        override val key: String,
        val title: String,
        val summary: String? = null,
        val icon: ImageVector? = null,
        val value: String? = null,
        val enabled: Boolean = true,
        val destructive: Boolean = false,
        val onClick: () -> Unit,
    ) : SettingsItem

    /** Inline single/multi-column single-choice chips with a title and optional summary. */
    data class Choice(
        override val key: String,
        val title: String,
        val summary: String? = null,
        val icon: ImageVector? = null,
        val options: List<SettingsChoice>,
        val selected: String,
        /** 0 = all options in one row; otherwise options wrap into this many columns. */
        val columns: Int = 0,
        val onSelect: (String) -> Unit,
    ) : SettingsItem

    /** Escape hatch for bespoke content inside a group card (previews, disclosures...). */
    data class Custom(
        override val key: String,
        val content: @Composable () -> Unit,
    ) : SettingsItem
}

data class SettingsChoice(val value: String, val label: String)

data class SettingsSection(val id: String, val title: String, val items: List<SettingsItem>)
