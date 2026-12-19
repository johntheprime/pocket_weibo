package com.pocketweibo.data.prefs

/** Built-in theme IDs. Themes own colors, shapes and overall visual identity. */
object ThemeIds {
    const val PAPER = "paper"
    const val INK = "ink"
    const val PINE = "pine"
    const val OCEAN = "ocean"

    val all = listOf(PAPER, INK, PINE, OCEAN)

    /** Unknown / legacy values fall back to the default warm-paper theme. */
    fun normalize(value: String?): String =
        if (value != null && value in all) value else PAPER
}

/** Explicit light/dark override; `system` follows the device. */
object AppearanceMode {
    const val SYSTEM = "system"
    const val LIGHT = "light"
    const val DARK = "dark"

    val all = listOf(SYSTEM, LIGHT, DARK)

    fun normalize(value: String?): String =
        if (value != null && value in all) value else SYSTEM

    /** Resolves the final dark-theme flag from the stored mode and the system setting. */
    fun resolveDark(mode: String?, systemDark: Boolean): Boolean = when (normalize(mode)) {
        LIGHT -> false
        DARK -> true
        else -> systemDark
    }
}
