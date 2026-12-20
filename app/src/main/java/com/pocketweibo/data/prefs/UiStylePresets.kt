package com.pocketweibo.data.prefs

/** F-111: curated style bundles users can apply as a starting point in Advanced → Style presets. */
enum class StylePreset(val storageValue: String) {
    LIVING("living"),
    ZEN("zen"),
    FOCUS("focus");

    companion object {
        fun fromStorage(value: String?): StylePreset? =
            entries.firstOrNull { it.storageValue == value }
    }
}

/**
 * Tasteful bundles over [UiStyle]: display choices only, so every preset stays editable and
 * survives backups through the regular `ui_style_v1` / `uiPreferences` pipeline.
 */
object UiStylePresets {
    fun styleFor(preset: StylePreset): UiStyle = when (preset) {
        StylePreset.LIVING -> UiStyle(
            postCard = PostCardStyle(actionButtonStyle = ActionButtonStyle.ICON_WITH_LABEL),
            chrome = ChromeStyle(tabBarItemStyle = TabBarItemStyle.ICON_AND_LABEL),
            photo = PhotoStyle(layout = PhotoLayoutStyle.GALLERY),
            postDetail = PostDetailStyle(
                actionButtonStyle = IconTextMode.ICON_AND_TEXT,
                menuStyle = IconTextMode.ICON_AND_TEXT,
                commentCtaStyle = CommentCtaStyle.PROMINENT,
            ),
            discover = DiscoverStyle(density = DiscoverDensity.COMFORTABLE),
            surface = SurfaceStyle(
                postList = SurfaceTone.WARM,
                postDetail = SurfaceTone.WARM,
                comment = SurfaceTone.SAGE,
            ),
        )
        StylePreset.ZEN -> UiStyle(
            postCard = PostCardStyle(
                showAvatar = false,
                showAuthor = false,
                showTimestamp = false,
                showShareAction = false,
                showRemindAction = false,
                showCommentAction = false,
                actionButtonStyle = ActionButtonStyle.ICON_ONLY,
            ),
            chrome = ChromeStyle(
                tabBarItemStyle = TabBarItemStyle.ICON_ONLY,
                showHomeSearch = false,
                showHomeQuickAccessMenu = false,
            ),
            photo = PhotoStyle(
                layout = PhotoLayoutStyle.IMMERSIVE,
                showAuthor = false,
                showTime = false,
                showCaption = false,
            ),
            postDetail = PostDetailStyle(
                showAvatar = false,
                showAuthor = false,
                showTimestamp = false,
                showShareAction = false,
                actionButtonStyle = IconTextMode.ICON_ONLY,
                menuStyle = IconTextMode.ICON_ONLY,
                commentCtaStyle = CommentCtaStyle.HIDDEN,
                menuPosition = PostDetailMenuPosition.BOTTOM_RIGHT,
            ),
            discover = DiscoverStyle(
                density = DiscoverDensity.COMPACT,
                showTopicMeta = false,
                showTodoReason = false,
                showTodoFooter = false,
            ),
            surface = SurfaceStyle(
                postList = SurfaceTone.PLAIN,
                postDetail = SurfaceTone.AUTO,
                comment = SurfaceTone.SAGE,
            ),
            useAnonymousIdentity = true,
        )
        StylePreset.FOCUS -> UiStyle(
            postCard = PostCardStyle(
                showAvatar = false,
                showImageIndicator = false,
                showActionRow = false,
            ),
            chrome = ChromeStyle(showPhotoTab = false),
            photo = PhotoStyle(layout = PhotoLayoutStyle.GALLERY),
            postDetail = PostDetailStyle(
                menuStyle = IconTextMode.ICON_ONLY,
                commentCtaStyle = CommentCtaStyle.PROMINENT,
            ),
            discover = DiscoverStyle(showTodoFooter = false, showTodoReason = false),
            surface = SurfaceStyle(
                postList = SurfaceTone.PLAIN,
                postDetail = SurfaceTone.AUTO,
                comment = SurfaceTone.SKY,
            ),
        )
    }

    /** F-132: applies the preset first, then the user's hard-to-decide toggles on top. */
    fun styleFor(preset: StylePreset, tweaks: PresetTweaks?): UiStyle =
        (tweaks ?: PresetTweaks.None).applyTo(styleFor(preset))
}
