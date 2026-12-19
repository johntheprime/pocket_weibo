package com.pocketweibo.data.prefs

/** How post-card action icons are presented: symbol only, or symbol with a text label. */
enum class ActionButtonStyle(val storageValue: String) {
    ICON_ONLY("icon"),
    ICON_WITH_LABEL("label");

    companion object {
        fun fromStorage(value: String?): ActionButtonStyle =
            entries.firstOrNull { it.storageValue == value } ?: ICON_ONLY
    }
}

/** Which elements a post card shows in feeds. All default on to preserve the stock look. */
data class PostCardStyle(
    val showAvatar: Boolean = true,
    val showAuthor: Boolean = true,
    val showTimestamp: Boolean = true,
    val showPinnedBadge: Boolean = true,
    val showReminderBadge: Boolean = true,
    val showImageIndicator: Boolean = true,
    val showActionRow: Boolean = true,
    val showShareAction: Boolean = true,
    val showRemindAction: Boolean = true,
    val showCommentAction: Boolean = true,
    val actionButtonStyle: ActionButtonStyle = ActionButtonStyle.ICON_ONLY,
)

/**
 * User-level UI style overrides, persisted independently from color themes.
 * Extensible: add a new nested style group (e.g. detail card, tab bar) and wire it
 * through [UiStyleCodec] with default-on values so older stored values still load.
 */
data class UiStyle(
    val postCard: PostCardStyle = PostCardStyle(),
) {
    companion object {
        val Default = UiStyle()
    }
}

/** Stable, tolerant key=value codec for [UiStyle] stored in DataStore. */
object UiStyleCodec {
    private const val VERSION = 1
    private const val VERSION_KEY = "v"

    private const val AVATAR = "pc.avatar"
    private const val AUTHOR = "pc.author"
    private const val TIMESTAMP = "pc.time"
    private const val PIN = "pc.pin"
    private const val REMINDER = "pc.reminder"
    private const val IMAGE = "pc.image"
    private const val ACTIONS = "pc.actions"
    private const val SHARE = "pc.share"
    private const val REMIND = "pc.remind"
    private const val COMMENT = "pc.comment"
    private const val BUTTON_STYLE = "pc.button"

    fun encode(style: UiStyle): String {
        val card = style.postCard
        return listOf(
            "$VERSION_KEY=$VERSION",
            bool(AVATAR, card.showAvatar),
            bool(AUTHOR, card.showAuthor),
            bool(TIMESTAMP, card.showTimestamp),
            bool(PIN, card.showPinnedBadge),
            bool(REMINDER, card.showReminderBadge),
            bool(IMAGE, card.showImageIndicator),
            bool(ACTIONS, card.showActionRow),
            bool(SHARE, card.showShareAction),
            bool(REMIND, card.showRemindAction),
            bool(COMMENT, card.showCommentAction),
            "$BUTTON_STYLE=${card.actionButtonStyle.storageValue}",
        ).joinToString(";")
    }

    fun decode(raw: String?): UiStyle {
        if (raw.isNullOrBlank()) return UiStyle.Default
        val values = raw.split(';')
            .mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null else part.substring(0, idx).trim() to part.substring(idx + 1).trim()
            }
            .toMap()
        val defaults = PostCardStyle()
        return UiStyle(
            postCard = PostCardStyle(
                showAvatar = values.bool(AVATAR, defaults.showAvatar),
                showAuthor = values.bool(AUTHOR, defaults.showAuthor),
                showTimestamp = values.bool(TIMESTAMP, defaults.showTimestamp),
                showPinnedBadge = values.bool(PIN, defaults.showPinnedBadge),
                showReminderBadge = values.bool(REMINDER, defaults.showReminderBadge),
                showImageIndicator = values.bool(IMAGE, defaults.showImageIndicator),
                showActionRow = values.bool(ACTIONS, defaults.showActionRow),
                showShareAction = values.bool(SHARE, defaults.showShareAction),
                showRemindAction = values.bool(REMIND, defaults.showRemindAction),
                showCommentAction = values.bool(COMMENT, defaults.showCommentAction),
                actionButtonStyle = ActionButtonStyle.fromStorage(values[BUTTON_STYLE]),
            )
        )
    }

    fun toPostCardStyle(style: UiStyle): PostCardStyle = style.postCard

    fun withPostCard(style: UiStyle, card: PostCardStyle): UiStyle = style.copy(postCard = card)

    private fun bool(key: String, value: Boolean): String = "$key=${if (value) 1 else 0}"

    private fun Map<String, String>.bool(key: String, default: Boolean): Boolean =
        when (this[key]?.lowercase()) {
            "1", "true", "yes", "on" -> true
            "0", "false", "no", "off" -> false
            else -> default
        }
}
