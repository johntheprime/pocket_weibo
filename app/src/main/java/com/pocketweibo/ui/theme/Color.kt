package com.pocketweibo.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

// F-102: legacy color names now read the active theme's semantic tokens, so every existing
// screen adopts theme colors (light/dark + theme swaps) without per-call-site changes.

val WeiboOrange: Color @Composable @ReadOnlyComposable get() = LocalPocketColors.current.accent
val WeiboOrangePressed: Color @Composable @ReadOnlyComposable get() = LocalPocketColors.current.accentPressed
val Primary: Color @Composable @ReadOnlyComposable get() = LocalPocketColors.current.secondary
val PrimaryDark: Color @Composable @ReadOnlyComposable get() = LocalPocketColors.current.secondary
val Background: Color @Composable @ReadOnlyComposable get() = LocalPocketColors.current.background
val Surface: Color @Composable @ReadOnlyComposable get() = LocalPocketColors.current.surface
val GrayLight: Color @Composable @ReadOnlyComposable get() = LocalPocketColors.current.textTertiary
val GrayMiddle: Color @Composable @ReadOnlyComposable get() = LocalPocketColors.current.textSecondary
val GrayDark: Color @Composable @ReadOnlyComposable get() = LocalPocketColors.current.textPrimary
val Divider: Color @Composable @ReadOnlyComposable get() = LocalPocketColors.current.divider
val TabBackground: Color @Composable @ReadOnlyComposable get() = LocalPocketColors.current.surfaceMuted
val TabSelected: Color @Composable @ReadOnlyComposable get() = LocalPocketColors.current.accent
val TabUnselected: Color @Composable @ReadOnlyComposable get() = LocalPocketColors.current.textSecondary
val TodoPending: Color @Composable @ReadOnlyComposable get() = LocalPocketColors.current.warning
val TodoDone: Color @Composable @ReadOnlyComposable get() = LocalPocketColors.current.success
