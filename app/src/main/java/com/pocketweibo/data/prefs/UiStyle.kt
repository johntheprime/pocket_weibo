package com.pocketweibo.data.prefs

import java.net.URLDecoder
import java.net.URLEncoder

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

/** Bottom tab presentation: icon + label, symbol only, or text only (F-103). */
enum class TabBarItemStyle(val storageValue: String) {
    ICON_AND_LABEL("both"),
    ICON_ONLY("icon"),
    LABEL_ONLY("label");

    companion object {
        fun fromStorage(value: String?): TabBarItemStyle =
            entries.firstOrNull { it.storageValue == value } ?: ICON_AND_LABEL
    }
}

/** Source of the Home title-bar title (F-103). */
enum class HomeTitleMode(val storageValue: String) {
    DEFAULT("default"),
    APP_NAME("app_name"),
    CUSTOM("custom");

    companion object {
        fun fromStorage(value: String?): HomeTitleMode =
            entries.firstOrNull { it.storageValue == value } ?: DEFAULT
    }
}

/**
 * App chrome/navigation customization (F-103): bottom tab style, Home title/search/menu
 * visibility, and the Home title text. Defaults preserve the stock layout.
 */
data class ChromeStyle(
    val tabBarItemStyle: TabBarItemStyle = TabBarItemStyle.ICON_AND_LABEL,
    val showHomeSearch: Boolean = true,
    val showHomeTitle: Boolean = true,
    val showHomeQuickAccessMenu: Boolean = true,
    val showHomeMoreMenu: Boolean = true,
    val homeTitleMode: HomeTitleMode = HomeTitleMode.DEFAULT,
    val homeCustomTitle: String = "",
    /** F-119: allow hiding the Photo / Discover bottom tabs in Advanced → Interface & Navigation. */
    val showPhotoTab: Boolean = true,
    val showDiscoverTab: Boolean = true,
) {
    fun resolvedHomeTitle(defaultTitle: String, appName: String): String = when (homeTitleMode) {
        HomeTitleMode.APP_NAME -> appName
        HomeTitleMode.CUSTOM -> normalizeCustomTitle(homeCustomTitle).ifEmpty { defaultTitle }
        HomeTitleMode.DEFAULT -> defaultTitle
    }

    companion object {
        const val MAX_CUSTOM_TITLE_LENGTH = 24

        fun normalizeCustomTitle(value: String): String =
            value.trim().take(MAX_CUSTOM_TITLE_LENGTH)
    }
}

/** F-108: photo page browsing layout. */
enum class PhotoLayoutStyle(val storageValue: String) {
    GALLERY("gallery"),
    GRID("grid"),
    IMMERSIVE("immersive");

    companion object {
        fun fromStorage(value: String?): PhotoLayoutStyle =
            entries.firstOrNull { it.storageValue == value } ?: GALLERY
    }
}

/** F-108: photo page layout and visible card details. */
data class PhotoStyle(
    val layout: PhotoLayoutStyle = PhotoLayoutStyle.GALLERY,
    val showAuthor: Boolean = true,
    val showTime: Boolean = true,
    val showCaption: Boolean = true,
    val showImageCount: Boolean = true,
)

/** F-109: how detail actions, copy-all and dropdown menu items present icon vs text. */
enum class IconTextMode(val storageValue: String) {
    ICON_AND_TEXT("both"),
    ICON_ONLY("icon"),
    TEXT_ONLY("text");

    companion object {
        fun fromStorage(value: String?): IconTextMode =
            entries.firstOrNull { it.storageValue == value } ?: ICON_AND_TEXT
    }
}

/** F-122: where the post-detail reminder action sits in the bottom action row. */
enum class RemindActionPosition(val storageValue: String) {
    LEADING("leading"),
    TRAILING("trailing");

    companion object {
        fun fromStorage(value: String?): RemindActionPosition =
            entries.firstOrNull { it.storageValue == value } ?: LEADING
    }
}

/** F-132: where the post-detail overflow menu sits in the card. */
enum class PostDetailMenuPosition(val storageValue: String) {
    TOP_RIGHT("top_right"),
    BOTTOM_RIGHT("bottom_right");

    companion object {
        fun fromStorage(value: String?): PostDetailMenuPosition =
            entries.firstOrNull { it.storageValue == value } ?: TOP_RIGHT
    }
}

/** F-109: prominence of the empty-comments first-comment call to action. */
enum class CommentCtaStyle(val storageValue: String) {
    QUIET("quiet"),
    PROMINENT("prominent"),
    HIDDEN("hidden");

    companion object {
        /** F-112: the empty-comments card defaults to a compact, clearly tappable button. */
        fun fromStorage(value: String?): CommentCtaStyle =
            entries.firstOrNull { it.storageValue == value } ?: PROMINENT
    }
}

/** F-109: post detail card/actions/menu/first-comment customization. */
data class PostDetailStyle(
    val showAvatar: Boolean = true,
    val showAuthor: Boolean = true,
    val showTimestamp: Boolean = true,
    val showRemindAction: Boolean = true,
    /** F-122: share is opt-in from now on; existing stored preferences are preserved. */
    val showShareAction: Boolean = false,
    val actionButtonStyle: IconTextMode = IconTextMode.ICON_AND_TEXT,
    val menuStyle: IconTextMode = IconTextMode.ICON_AND_TEXT,
    val commentCtaStyle: CommentCtaStyle = CommentCtaStyle.PROMINENT,
    /** F-122: comment section header defaults to the calm symbol-only presentation. */
    val commentHeaderStyle: IconTextMode = IconTextMode.ICON_ONLY,
    /** F-122: reminder action stays at the start unless moved to the trailing end. */
    val remindActionPosition: RemindActionPosition = RemindActionPosition.LEADING,
    /** F-132: zen keeps the post body first and docks the overflow menu at the bottom right. */
    val menuPosition: PostDetailMenuPosition = PostDetailMenuPosition.TOP_RIGHT,
    /** F-148: optional dropdown menu items, all shown by default. */
    val showMenuCopyPost: Boolean = true,
    val showMenuCopyAllComments: Boolean = true,
    val showMenuExportPdf: Boolean = true,
    val showMenuExportPng: Boolean = true,
    val showMenuPrint: Boolean = true,
)

/** F-110: density of Discover topic cards, todo rows and topic timeline rows. */
enum class DiscoverDensity(val storageValue: String) {
    COMFORTABLE("comfortable"),
    COMPACT("compact");

    companion object {
        fun fromStorage(value: String?): DiscoverDensity =
            entries.firstOrNull { it.storageValue == value } ?: COMFORTABLE
    }
}

/** F-110: Discover page topic list, todo list and topic timeline customization. */
data class DiscoverStyle(
    val density: DiscoverDensity = DiscoverDensity.COMFORTABLE,
    val showTopicMeta: Boolean = true,
    val showTopicYearSpan: Boolean = true,
    val showTodoStatusDot: Boolean = true,
    val showTodoReason: Boolean = true,
    val showTodoFooter: Boolean = true,
    val showTimelineYearHeaders: Boolean = true,
)

/** F-111: surface tint for post list cards, post detail and comments. */
enum class SurfaceTone(val storageValue: String) {
    AUTO("auto"),
    PLAIN("plain"),
    WARM("warm"),
    SAGE("sage"),
    SKY("sky"),
    ROSE("rose"),
    LAVENDER("lavender");

    companion object {
        fun fromStorage(value: String?): SurfaceTone =
            entries.firstOrNull { it.storageValue == value } ?: AUTO
    }
}

/**
 * F-111: independent surface tints. AUTO follows each role's theme-derived tint (list = card,
 * detail = soft accent wash, comments = soft secondary wash), so the three areas look distinct
 * out of the box while remaining customizable.
 */
data class SurfaceStyle(
    val postList: SurfaceTone = SurfaceTone.AUTO,
    val postDetail: SurfaceTone = SurfaceTone.AUTO,
    val comment: SurfaceTone = SurfaceTone.AUTO,
)

/**
 * F-132: hard-to-decide choices layered on top of a preset. Null follows the preset; the three
 * toggles always keep the post card and post detail in sync. Time is the key choice for zen.
 */
data class PresetTweaks(
    val showTimestamp: Boolean? = null,
    val showAuthor: Boolean? = null,
    val showAvatar: Boolean? = null,
) {
    val isEmpty: Boolean
        get() = showTimestamp == null && showAuthor == null && showAvatar == null

    fun applyTo(base: UiStyle): UiStyle = if (isEmpty) base else base.copy(
        postCard = base.postCard.copy(
            showAvatar = showAvatar ?: base.postCard.showAvatar,
            showAuthor = showAuthor ?: base.postCard.showAuthor,
            showTimestamp = showTimestamp ?: base.postCard.showTimestamp,
        ),
        postDetail = base.postDetail.copy(
            showAvatar = showAvatar ?: base.postDetail.showAvatar,
            showAuthor = showAuthor ?: base.postDetail.showAuthor,
            showTimestamp = showTimestamp ?: base.postDetail.showTimestamp,
        ),
    )

    companion object {
        val None = PresetTweaks()
    }
}

/**
 * User-level UI style overrides, persisted independently from color themes.
 * Extensible: add a new nested style group (e.g. detail card, tab bar) and wire it
 * through [UiStyleCodec] with default-on values so older stored values still load.
 */
data class UiStyle(
    val postCard: PostCardStyle = PostCardStyle(),
    val chrome: ChromeStyle = ChromeStyle(),
    val photo: PhotoStyle = PhotoStyle(),
    val postDetail: PostDetailStyle = PostDetailStyle(),
    val discover: DiscoverStyle = DiscoverStyle(),
    val surface: SurfaceStyle = SurfaceStyle(),
    /** F-132: zen publishes under the constant anonymous identity instead of the active one. */
    val useAnonymousIdentity: Boolean = false,
    /** F-132: per-preset hard-to-decide toggles remembered across applies and backups. */
    val presetTweaks: Map<StylePreset, PresetTweaks> = emptyMap(),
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

    // F-103: chrome/navigation style keys (additive; absent keys keep defaults).
    private const val CHROME_TABS = "ch.tabs"
    private const val CHROME_HOME_SEARCH = "ch.home_search"
    private const val CHROME_HOME_TITLE = "ch.home_title"
    private const val CHROME_HOME_QUICK_MENU = "ch.home_quick_menu"
    private const val CHROME_HOME_MORE_MENU = "ch.home_more"
    private const val CHROME_TITLE_MODE = "ch.title_mode"
    private const val CHROME_TITLE_CUSTOM = "ch.title_custom"
    private const val CHROME_SHOW_PHOTO_TAB = "ch.photo_tab"
    private const val CHROME_SHOW_DISCOVER_TAB = "ch.discover_tab"

    // F-108: photo page style keys (additive; absent keys keep defaults).
    private const val PHOTO_LAYOUT = "ph.layout"
    private const val PHOTO_SHOW_AUTHOR = "ph.author"
    private const val PHOTO_SHOW_TIME = "ph.time"
    private const val PHOTO_SHOW_CAPTION = "ph.caption"
    private const val PHOTO_SHOW_COUNT = "ph.image_count"

    // F-109: post detail style keys (additive; absent keys keep defaults).
    private const val DETAIL_SHOW_AVATAR = "pd.avatar"
    private const val DETAIL_SHOW_AUTHOR = "pd.author"
    private const val DETAIL_SHOW_TIME = "pd.time"
    private const val DETAIL_SHOW_REMIND = "pd.remind"
    private const val DETAIL_SHOW_SHARE = "pd.share"
    private const val DETAIL_ACTION_STYLE = "pd.action_style"
    private const val DETAIL_MENU_STYLE = "pd.menu_style"
    private const val DETAIL_COMMENT_CTA = "pd.comment_cta"
    private const val DETAIL_COMMENT_HEADER = "pd.comment_header"
    private const val DETAIL_REMIND_POSITION = "pd.remind_position"
    private const val DETAIL_MENU_POSITION = "pd.menu_position"
    private const val DETAIL_MENU_COPY_POST = "pd.menu_copy_post"
    private const val DETAIL_MENU_COPY_ALL_COMMENTS = "pd.menu_copy_all_comments"
    private const val DETAIL_MENU_EXPORT_PDF = "pd.menu_export_pdf"
    private const val DETAIL_MENU_EXPORT_PNG = "pd.menu_export_png"
    private const val DETAIL_MENU_PRINT = "pd.menu_print"

    // F-132: shared style keys (additive; absent keys keep defaults).
    private const val ANONYMOUS_POSTING = "sh.anonymous"
    private const val PRESET_TWEAK_TIME = "time"
    private const val PRESET_TWEAK_AUTHOR = "author"
    private const val PRESET_TWEAK_AVATAR = "avatar"

    // F-110: discover page style keys (additive; absent keys keep defaults).
    private const val DISCOVER_DENSITY = "dv.density"
    private const val DISCOVER_TOPIC_META = "dv.topic_meta"
    private const val DISCOVER_TOPIC_SPAN = "dv.topic_span"
    private const val DISCOVER_TODO_DOT = "dv.todo_dot"
    private const val DISCOVER_TODO_REASON = "dv.todo_reason"
    private const val DISCOVER_TODO_FOOTER = "dv.todo_footer"
    private const val DISCOVER_YEAR_HEADERS = "dv.year_headers"

    // F-111: surface tint keys.
    private const val SURFACE_LIST = "sf.list"
    private const val SURFACE_DETAIL = "sf.detail"
    private const val SURFACE_COMMENT = "sf.comment"

    fun encode(style: UiStyle): String {
        val card = style.postCard
        val chrome = style.chrome
        return (listOf(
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
            "$CHROME_TABS=${chrome.tabBarItemStyle.storageValue}",
            bool(CHROME_HOME_SEARCH, chrome.showHomeSearch),
            bool(CHROME_HOME_TITLE, chrome.showHomeTitle),
            bool(CHROME_HOME_QUICK_MENU, chrome.showHomeQuickAccessMenu),
            bool(CHROME_HOME_MORE_MENU, chrome.showHomeMoreMenu),
            "$CHROME_TITLE_MODE=${chrome.homeTitleMode.storageValue}",
            "$CHROME_TITLE_CUSTOM=${encodeComponent(chrome.homeCustomTitle)}",
            bool(CHROME_SHOW_PHOTO_TAB, chrome.showPhotoTab),
            bool(CHROME_SHOW_DISCOVER_TAB, chrome.showDiscoverTab),
            "$PHOTO_LAYOUT=${style.photo.layout.storageValue}",
            bool(PHOTO_SHOW_AUTHOR, style.photo.showAuthor),
            bool(PHOTO_SHOW_TIME, style.photo.showTime),
            bool(PHOTO_SHOW_CAPTION, style.photo.showCaption),
            bool(PHOTO_SHOW_COUNT, style.photo.showImageCount),
            bool(DETAIL_SHOW_AVATAR, style.postDetail.showAvatar),
            bool(DETAIL_SHOW_AUTHOR, style.postDetail.showAuthor),
            bool(DETAIL_SHOW_TIME, style.postDetail.showTimestamp),
            bool(DETAIL_SHOW_REMIND, style.postDetail.showRemindAction),
            bool(DETAIL_SHOW_SHARE, style.postDetail.showShareAction),
            "$DETAIL_ACTION_STYLE=${style.postDetail.actionButtonStyle.storageValue}",
            "$DETAIL_MENU_STYLE=${style.postDetail.menuStyle.storageValue}",
            "$DETAIL_COMMENT_CTA=${style.postDetail.commentCtaStyle.storageValue}",
            "$DETAIL_COMMENT_HEADER=${style.postDetail.commentHeaderStyle.storageValue}",
            "$DETAIL_REMIND_POSITION=${style.postDetail.remindActionPosition.storageValue}",
            "$DETAIL_MENU_POSITION=${style.postDetail.menuPosition.storageValue}",
            bool(DETAIL_MENU_COPY_POST, style.postDetail.showMenuCopyPost),
            bool(DETAIL_MENU_COPY_ALL_COMMENTS, style.postDetail.showMenuCopyAllComments),
            bool(DETAIL_MENU_EXPORT_PDF, style.postDetail.showMenuExportPdf),
            bool(DETAIL_MENU_EXPORT_PNG, style.postDetail.showMenuExportPng),
            bool(DETAIL_MENU_PRINT, style.postDetail.showMenuPrint),
            bool(ANONYMOUS_POSTING, style.useAnonymousIdentity),
            "$DISCOVER_DENSITY=${style.discover.density.storageValue}",
            bool(DISCOVER_TOPIC_META, style.discover.showTopicMeta),
            bool(DISCOVER_TOPIC_SPAN, style.discover.showTopicYearSpan),
            bool(DISCOVER_TODO_DOT, style.discover.showTodoStatusDot),
            bool(DISCOVER_TODO_REASON, style.discover.showTodoReason),
            bool(DISCOVER_TODO_FOOTER, style.discover.showTodoFooter),
            bool(DISCOVER_YEAR_HEADERS, style.discover.showTimelineYearHeaders),
            "$SURFACE_LIST=${style.surface.postList.storageValue}",
            "$SURFACE_DETAIL=${style.surface.postDetail.storageValue}",
            "$SURFACE_COMMENT=${style.surface.comment.storageValue}",
        ) + encodePresetTweaks(style.presetTweaks)).joinToString(";")
    }

    private fun presetTweakKey(preset: StylePreset, field: String): String =
        "pr.${preset.storageValue}.$field"

    private fun encodePresetTweaks(tweaks: Map<StylePreset, PresetTweaks>): List<String> =
        buildList {
            StylePreset.entries.forEach { preset ->
                val item = tweaks[preset] ?: return@forEach
                item.showTimestamp?.let { add(bool(presetTweakKey(preset, PRESET_TWEAK_TIME), it)) }
                item.showAuthor?.let { add(bool(presetTweakKey(preset, PRESET_TWEAK_AUTHOR), it)) }
                item.showAvatar?.let { add(bool(presetTweakKey(preset, PRESET_TWEAK_AVATAR), it)) }
            }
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
        val chromeDefaults = ChromeStyle()
        val photoDefaults = PhotoStyle()
        val detailDefaults = PostDetailStyle()
        val discoverDefaults = DiscoverStyle()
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
            ),
            chrome = ChromeStyle(
                tabBarItemStyle = TabBarItemStyle.fromStorage(values[CHROME_TABS]),
                showHomeSearch = values.bool(CHROME_HOME_SEARCH, chromeDefaults.showHomeSearch),
                showHomeTitle = values.bool(CHROME_HOME_TITLE, chromeDefaults.showHomeTitle),
                showHomeQuickAccessMenu = values.bool(
                    CHROME_HOME_QUICK_MENU,
                    chromeDefaults.showHomeQuickAccessMenu
                ),
                showHomeMoreMenu = values.bool(CHROME_HOME_MORE_MENU, chromeDefaults.showHomeMoreMenu),
                homeTitleMode = HomeTitleMode.fromStorage(values[CHROME_TITLE_MODE]),
                homeCustomTitle = decodeComponent(values[CHROME_TITLE_CUSTOM])
                    .orEmpty()
                    .let(ChromeStyle::normalizeCustomTitle),
                showPhotoTab = values.bool(CHROME_SHOW_PHOTO_TAB, chromeDefaults.showPhotoTab),
                showDiscoverTab = values.bool(CHROME_SHOW_DISCOVER_TAB, chromeDefaults.showDiscoverTab),
            ),
            photo = PhotoStyle(
                layout = PhotoLayoutStyle.fromStorage(values[PHOTO_LAYOUT]),
                showAuthor = values.bool(PHOTO_SHOW_AUTHOR, photoDefaults.showAuthor),
                showTime = values.bool(PHOTO_SHOW_TIME, photoDefaults.showTime),
                showCaption = values.bool(PHOTO_SHOW_CAPTION, photoDefaults.showCaption),
                showImageCount = values.bool(PHOTO_SHOW_COUNT, photoDefaults.showImageCount),
            ),
            postDetail = PostDetailStyle(
                showAvatar = values.bool(DETAIL_SHOW_AVATAR, detailDefaults.showAvatar),
                showAuthor = values.bool(DETAIL_SHOW_AUTHOR, detailDefaults.showAuthor),
                showTimestamp = values.bool(DETAIL_SHOW_TIME, detailDefaults.showTimestamp),
                showRemindAction = values.bool(DETAIL_SHOW_REMIND, detailDefaults.showRemindAction),
                showShareAction = values.bool(DETAIL_SHOW_SHARE, detailDefaults.showShareAction),
                actionButtonStyle = IconTextMode.fromStorage(values[DETAIL_ACTION_STYLE]),
                menuStyle = IconTextMode.fromStorage(values[DETAIL_MENU_STYLE]),
                commentCtaStyle = CommentCtaStyle.fromStorage(values[DETAIL_COMMENT_CTA]),
                commentHeaderStyle = values[DETAIL_COMMENT_HEADER]
                    ?.let { stored -> IconTextMode.entries.firstOrNull { it.storageValue == stored } }
                    ?: detailDefaults.commentHeaderStyle,
                remindActionPosition = RemindActionPosition.fromStorage(values[DETAIL_REMIND_POSITION]),
                menuPosition = PostDetailMenuPosition.fromStorage(values[DETAIL_MENU_POSITION]),
                showMenuCopyPost = values.bool(DETAIL_MENU_COPY_POST, detailDefaults.showMenuCopyPost),
                showMenuCopyAllComments = values.bool(
                    DETAIL_MENU_COPY_ALL_COMMENTS,
                    detailDefaults.showMenuCopyAllComments
                ),
                showMenuExportPdf = values.bool(DETAIL_MENU_EXPORT_PDF, detailDefaults.showMenuExportPdf),
                showMenuExportPng = values.bool(DETAIL_MENU_EXPORT_PNG, detailDefaults.showMenuExportPng),
                showMenuPrint = values.bool(DETAIL_MENU_PRINT, detailDefaults.showMenuPrint),
            ),
            discover = DiscoverStyle(
                density = DiscoverDensity.fromStorage(values[DISCOVER_DENSITY]),
                showTopicMeta = values.bool(DISCOVER_TOPIC_META, discoverDefaults.showTopicMeta),
                showTopicYearSpan = values.bool(DISCOVER_TOPIC_SPAN, discoverDefaults.showTopicYearSpan),
                showTodoStatusDot = values.bool(DISCOVER_TODO_DOT, discoverDefaults.showTodoStatusDot),
                showTodoReason = values.bool(DISCOVER_TODO_REASON, discoverDefaults.showTodoReason),
                showTodoFooter = values.bool(DISCOVER_TODO_FOOTER, discoverDefaults.showTodoFooter),
                showTimelineYearHeaders = values.bool(
                    DISCOVER_YEAR_HEADERS,
                    discoverDefaults.showTimelineYearHeaders
                ),
            ),
            surface = SurfaceStyle(
                postList = SurfaceTone.fromStorage(values[SURFACE_LIST]),
                postDetail = SurfaceTone.fromStorage(values[SURFACE_DETAIL]),
                comment = SurfaceTone.fromStorage(values[SURFACE_COMMENT]),
            ),
            useAnonymousIdentity = values.bool(ANONYMOUS_POSTING, UiStyle.Default.useAnonymousIdentity),
            presetTweaks = decodePresetTweaks(values),
        )
    }

    private fun decodePresetTweaks(values: Map<String, String>): Map<StylePreset, PresetTweaks> {
        val result = linkedMapOf<StylePreset, PresetTweaks>()
        StylePreset.entries.forEach { preset ->
            fun tri(field: String): Boolean? = when (
                values[presetTweakKey(preset, field)]?.lowercase()
            ) {
                "1", "true", "yes", "on" -> true
                "0", "false", "no", "off" -> false
                else -> null
            }
            val tweaks = PresetTweaks(
                showTimestamp = tri(PRESET_TWEAK_TIME),
                showAuthor = tri(PRESET_TWEAK_AUTHOR),
                showAvatar = tri(PRESET_TWEAK_AVATAR),
            )
            if (!tweaks.isEmpty) result[preset] = tweaks
        }
        return result
    }

    fun toPostCardStyle(style: UiStyle): PostCardStyle = style.postCard

    fun withPostCard(style: UiStyle, card: PostCardStyle): UiStyle = style.copy(postCard = card)

    fun toChromeStyle(style: UiStyle): ChromeStyle = style.chrome

    fun withChrome(style: UiStyle, chrome: ChromeStyle): UiStyle = style.copy(chrome = chrome)

    fun toPhotoStyle(style: UiStyle): PhotoStyle = style.photo

    fun withPhoto(style: UiStyle, photo: PhotoStyle): UiStyle = style.copy(photo = photo)

    fun toPostDetailStyle(style: UiStyle): PostDetailStyle = style.postDetail

    fun withPostDetail(style: UiStyle, detail: PostDetailStyle): UiStyle = style.copy(postDetail = detail)

    fun toDiscoverStyle(style: UiStyle): DiscoverStyle = style.discover

    fun withDiscover(style: UiStyle, discover: DiscoverStyle): UiStyle = style.copy(discover = discover)

    fun toSurfaceStyle(style: UiStyle): SurfaceStyle = style.surface

    fun withSurface(style: UiStyle, surface: SurfaceStyle): UiStyle = style.copy(surface = surface)

    private fun bool(key: String, value: Boolean): String = "$key=${if (value) 1 else 0}"

    private fun Map<String, String>.bool(key: String, default: Boolean): Boolean =
        when (this[key]?.lowercase()) {
            "1", "true", "yes", "on" -> true
            "0", "false", "no", "off" -> false
            else -> default
        }

    private fun encodeComponent(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun decodeComponent(value: String?): String? {
        if (value == null) return null
        return runCatching { URLDecoder.decode(value, Charsets.UTF_8.name()) }.getOrNull()
    }
}
