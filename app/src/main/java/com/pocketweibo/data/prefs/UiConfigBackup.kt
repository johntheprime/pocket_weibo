package com.pocketweibo.data.prefs

import com.pocketweibo.data.export.ExportTimeFormat
import com.pocketweibo.data.export.PngResolution
import org.json.JSONObject

/**
 * F-103: portable snapshot of every appearance and UI customization preference.
 *
 * Backup contract (docs/RULES.md §5): every new appearance/UI customization field must be added
 * here, encoded by [UiConfigBackupCodec], written by BOTH full export and automatic text backup,
 * and decoded tolerantly (missing/invalid fields keep the current/default value) so older backups
 * keep importing across versions.
 */
data class UiConfigSnapshot(
    val themeId: String = ThemeIds.PAPER,
    val appearanceMode: String = AppearanceMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val feedThumbnails: Boolean = true,
    val uiFontScalePercent: Int = FontScale.DEFAULT,
    val postFontScalePercent: Int = FontScale.DEFAULT,
    val orientationMode: String = UiPreferences.ORIENTATION_SYSTEM,
    val composeBackAction: String = UiPreferences.COMPOSE_BACK_DISCARD,
    val composeReminderAutoPublish: Boolean = true,
    // F-138: optional recent-hashtag quick-insert strip in the composer (default off).
    val composeRecentTopicsEnabled: Boolean = false,
    val shakeEveningHour: Int = 20,
    val shakeEveningMinute: Int = 0,
    val shakeMorningHour: Int = 9,
    val shakeMorningMinute: Int = 0,
    // F-140: configurable quick reminder times (evening today / morning tomorrow).
    val reminderQuickTimes: ReminderQuickTimes = ReminderQuickTimes.Default,
    val uiStyle: UiStyle = UiStyle.Default,
    // F-111: remaining app settings live in the same portable snapshot.
    val languageCode: String = "system",
    val calendarSyncEnabled: Boolean = false,
    val lunarCalendarEnabled: Boolean = false,
    val diagnosticLogCapture: Boolean = false,
    val exportHeaderAppName: Boolean = true,
    val exportFooterAppName: Boolean = false,
    val exportPngResolution: String = PngResolution.DEFAULT.storageValue,
    val exportShowAuthor: Boolean = true,
    val exportTimeFormat: String = ExportTimeFormat.DEFAULT.storageValue,
) {
    companion object {
        val Default = UiConfigSnapshot()
    }
}

/** Versioned, tolerant JSON codec for [UiConfigSnapshot] inside backup files. */
object UiConfigBackupCodec {
    const val JSON_KEY = "uiPreferences"
    /** v2 (F-111): adds surface tints, hidden tabs, export settings, language and sync flags. */
    const val VERSION = 2
    private const val STYLE_VERSION = 1

    fun encode(snapshot: UiConfigSnapshot): JSONObject = JSONObject().apply {
        put("version", VERSION)
        put("themeId", ThemeIds.normalize(snapshot.themeId))
        put("appearanceMode", AppearanceMode.normalize(snapshot.appearanceMode))
        put("dynamicColor", snapshot.dynamicColor)
        put("feedThumbnails", snapshot.feedThumbnails)
        put("uiFontScalePercent", FontScale.normalize(snapshot.uiFontScalePercent))
        put("postFontScalePercent", FontScale.normalize(snapshot.postFontScalePercent))
        put("orientationMode", UiPreferences.normalizeOrientationMode(snapshot.orientationMode))
        put("composeBackAction", UiPreferences.normalizeComposeBackAction(snapshot.composeBackAction))
        put("composeReminderAutoPublish", snapshot.composeReminderAutoPublish)
        put("composeRecentTopicsEnabled", snapshot.composeRecentTopicsEnabled)
        put(
            "shakeReminder",
            JSONObject().apply {
                put("eveningHour", snapshot.shakeEveningHour.coerceIn(0, 23))
                put("eveningMinute", snapshot.shakeEveningMinute.coerceIn(0, 59))
                put("morningHour", snapshot.shakeMorningHour.coerceIn(0, 23))
                put("morningMinute", snapshot.shakeMorningMinute.coerceIn(0, 59))
            }
        )
        put(
            "reminderQuickTimes",
            JSONObject().apply {
                put("eveningHour", snapshot.reminderQuickTimes.eveningHour.coerceIn(0, 23))
                put("eveningMinute", snapshot.reminderQuickTimes.eveningMinute.coerceIn(0, 59))
                put("morningHour", snapshot.reminderQuickTimes.morningHour.coerceIn(0, 23))
                put("morningMinute", snapshot.reminderQuickTimes.morningMinute.coerceIn(0, 59))
            }
        )
        put("uiStyle", encodeStyle(snapshot.uiStyle))
        put("languageCode", normalizeLanguageCode(snapshot.languageCode))
        put("calendarSyncEnabled", snapshot.calendarSyncEnabled)
        put("lunarCalendarEnabled", snapshot.lunarCalendarEnabled)
        put("diagnosticLogCapture", snapshot.diagnosticLogCapture)
        put(
            "exportSettings",
            JSONObject().apply {
                put("headerAppName", snapshot.exportHeaderAppName)
                put("footerAppName", snapshot.exportFooterAppName)
                put("pngResolution", PngResolution.fromStorage(snapshot.exportPngResolution).storageValue)
                put("showAuthor", snapshot.exportShowAuthor)
                put("timeFormat", ExportTimeFormat.fromStorage(snapshot.exportTimeFormat).storageValue)
            }
        )
    }

    /**
     * Overlays the known fields present in [json] onto [current]. Missing or malformed fields
     * keep [current]'s value, so old/partial backups never reset unrelated preferences and future
     * fields stay optional. Unknown keys are ignored.
     */
    fun decode(current: UiConfigSnapshot, json: JSONObject?): UiConfigSnapshot {
        if (json == null) return current
        val shake = json.optJSONObject("shakeReminder")
        val quickTimes = json.optJSONObject("reminderQuickTimes")
        val style = json.optJSONObject("uiStyle")
        val export = json.optJSONObject("exportSettings")
        return UiConfigSnapshot(
            themeId = ThemeIds.normalize(json.stringOr("themeId", current.themeId)),
            appearanceMode = AppearanceMode.normalize(
                json.stringOr("appearanceMode", current.appearanceMode)
            ),
            dynamicColor = json.boolOr("dynamicColor", current.dynamicColor),
            feedThumbnails = json.boolOr("feedThumbnails", current.feedThumbnails),
            uiFontScalePercent = FontScale.normalize(
                json.intOr("uiFontScalePercent", current.uiFontScalePercent)
            ),
            postFontScalePercent = FontScale.normalize(
                json.intOr("postFontScalePercent", current.postFontScalePercent)
            ),
            orientationMode = UiPreferences.normalizeOrientationMode(
                json.stringOr("orientationMode", current.orientationMode)
            ),
            composeBackAction = UiPreferences.normalizeComposeBackAction(
                json.stringOr("composeBackAction", current.composeBackAction)
            ),
            composeReminderAutoPublish = json.boolOr(
                "composeReminderAutoPublish",
                current.composeReminderAutoPublish
            ),
            composeRecentTopicsEnabled = json.boolOr(
                "composeRecentTopicsEnabled",
                current.composeRecentTopicsEnabled
            ),
            shakeEveningHour = (shake?.intOr("eveningHour", current.shakeEveningHour)
                ?: current.shakeEveningHour).coerceIn(0, 23),
            shakeEveningMinute = (shake?.intOr("eveningMinute", current.shakeEveningMinute)
                ?: current.shakeEveningMinute).coerceIn(0, 59),
            shakeMorningHour = (shake?.intOr("morningHour", current.shakeMorningHour)
                ?: current.shakeMorningHour).coerceIn(0, 23),
            shakeMorningMinute = (shake?.intOr("morningMinute", current.shakeMorningMinute)
                ?: current.shakeMorningMinute).coerceIn(0, 59),
            reminderQuickTimes = ReminderQuickTimes(
                eveningHour = (quickTimes?.intOr("eveningHour", current.reminderQuickTimes.eveningHour)
                    ?: current.reminderQuickTimes.eveningHour).coerceIn(0, 23),
                eveningMinute = (quickTimes?.intOr("eveningMinute", current.reminderQuickTimes.eveningMinute)
                    ?: current.reminderQuickTimes.eveningMinute).coerceIn(0, 59),
                morningHour = (quickTimes?.intOr("morningHour", current.reminderQuickTimes.morningHour)
                    ?: current.reminderQuickTimes.morningHour).coerceIn(0, 23),
                morningMinute = (quickTimes?.intOr("morningMinute", current.reminderQuickTimes.morningMinute)
                    ?: current.reminderQuickTimes.morningMinute).coerceIn(0, 59),
            ),
            uiStyle = decodeStyle(current.uiStyle, style),
            languageCode = json.stringOr("languageCode", current.languageCode)
                ?.let(::normalizeLanguageCode) ?: current.languageCode,
            calendarSyncEnabled = json.boolOr("calendarSyncEnabled", current.calendarSyncEnabled),
            lunarCalendarEnabled = json.boolOr("lunarCalendarEnabled", current.lunarCalendarEnabled),
            diagnosticLogCapture = json.boolOr("diagnosticLogCapture", current.diagnosticLogCapture),
            exportHeaderAppName = export?.boolOr("headerAppName", current.exportHeaderAppName)
                ?: current.exportHeaderAppName,
            exportFooterAppName = export?.boolOr("footerAppName", current.exportFooterAppName)
                ?: current.exportFooterAppName,
            exportPngResolution = if (export?.has("pngResolution") == true) {
                PngResolution.fromStorage(export.stringOr("pngResolution", current.exportPngResolution))
                    .storageValue
            } else {
                current.exportPngResolution
            },
            exportShowAuthor = export?.boolOr("showAuthor", current.exportShowAuthor)
                ?: current.exportShowAuthor,
            exportTimeFormat = if (export?.has("timeFormat") == true) {
                ExportTimeFormat.fromStorage(export.stringOr("timeFormat", current.exportTimeFormat))
                    .storageValue
            } else {
                current.exportTimeFormat
            },
        )
    }

    fun normalizeLanguageCode(value: String?): String = when (value) {
        "zh", "zh-TW", "en" -> value
        else -> "system"
    }

    private fun encodeStyle(style: UiStyle): JSONObject = JSONObject().apply {
        put("version", STYLE_VERSION)
        put("useAnonymousIdentity", style.useAnonymousIdentity)
        val card = style.postCard
        put(
            "postCard",
            JSONObject().apply {
                put("showAvatar", card.showAvatar)
                put("showAuthor", card.showAuthor)
                put("showTimestamp", card.showTimestamp)
                put("showPinnedBadge", card.showPinnedBadge)
                put("showReminderBadge", card.showReminderBadge)
                put("showImageIndicator", card.showImageIndicator)
                put("showActionRow", card.showActionRow)
                put("showShareAction", card.showShareAction)
                put("showRemindAction", card.showRemindAction)
                put("showCommentAction", card.showCommentAction)
                put("actionButtonStyle", card.actionButtonStyle.storageValue)
            }
        )
        val chrome = style.chrome
        put(
            "chrome",
            JSONObject().apply {
                put("tabBarItemStyle", chrome.tabBarItemStyle.storageValue)
                put("showHomeSearch", chrome.showHomeSearch)
                put("showHomeTitle", chrome.showHomeTitle)
                put("showHomeQuickAccessMenu", chrome.showHomeQuickAccessMenu)
                put("showHomeMoreMenu", chrome.showHomeMoreMenu)
                put("homeTitleMode", chrome.homeTitleMode.storageValue)
                put("homeCustomTitle", ChromeStyle.normalizeCustomTitle(chrome.homeCustomTitle))
                put("showPhotoTab", chrome.showPhotoTab)
                put("showDiscoverTab", chrome.showDiscoverTab)
            }
        )
        val photo = style.photo
        put(
            "photo",
            JSONObject().apply {
                put("layout", photo.layout.storageValue)
                put("showAuthor", photo.showAuthor)
                put("showTime", photo.showTime)
                put("showCaption", photo.showCaption)
                put("showImageCount", photo.showImageCount)
            }
        )
        val detail = style.postDetail
        put(
            "postDetail",
            JSONObject().apply {
                put("showAvatar", detail.showAvatar)
                put("showAuthor", detail.showAuthor)
                put("showTimestamp", detail.showTimestamp)
                put("showRemindAction", detail.showRemindAction)
                put("showShareAction", detail.showShareAction)
                put("actionButtonStyle", detail.actionButtonStyle.storageValue)
                put("menuStyle", detail.menuStyle.storageValue)
                put("commentCtaStyle", detail.commentCtaStyle.storageValue)
                put("commentHeaderStyle", detail.commentHeaderStyle.storageValue)
                put("remindActionPosition", detail.remindActionPosition.storageValue)
                put("menuPosition", detail.menuPosition.storageValue)
            }
        )
        val discover = style.discover
        put(
            "discover",
            JSONObject().apply {
                put("density", discover.density.storageValue)
                put("showTopicMeta", discover.showTopicMeta)
                put("showTopicYearSpan", discover.showTopicYearSpan)
                put("showTodoStatusDot", discover.showTodoStatusDot)
                put("showTodoReason", discover.showTodoReason)
                put("showTodoFooter", discover.showTodoFooter)
                put("showTimelineYearHeaders", discover.showTimelineYearHeaders)
            }
        )
        val surface = style.surface
        put(
            "surface",
            JSONObject().apply {
                put("postList", surface.postList.storageValue)
                put("postDetail", surface.postDetail.storageValue)
                put("comment", surface.comment.storageValue)
            }
        )
        put(
            "presetTweaks",
            JSONObject().apply {
                StylePreset.entries.forEach { preset ->
                    val tweaks = style.presetTweaks[preset] ?: return@forEach
                    if (tweaks.isEmpty) return@forEach
                    put(
                        preset.storageValue,
                        JSONObject().apply {
                            tweaks.showTimestamp?.let { put("showTimestamp", it) }
                            tweaks.showAuthor?.let { put("showAuthor", it) }
                            tweaks.showAvatar?.let { put("showAvatar", it) }
                        }
                    )
                }
            }
        )
    }

    private fun decodeStyle(current: UiStyle, json: JSONObject?): UiStyle {
        if (json == null) return current
        val cardJson = json.optJSONObject("postCard")
        val chromeJson = json.optJSONObject("chrome")
        val photoJson = json.optJSONObject("photo")
        val detailJson = json.optJSONObject("postDetail")
        val discoverJson = json.optJSONObject("discover")
        val surfaceJson = json.optJSONObject("surface")
        val cardCur = current.postCard
        val chromeCur = current.chrome
        val photoCur = current.photo
        val detailCur = current.postDetail
        val discoverCur = current.discover
        val surfaceCur = current.surface
        return UiStyle(
            postCard = if (cardJson == null) cardCur else PostCardStyle(
                showAvatar = cardJson.boolOr("showAvatar", cardCur.showAvatar),
                showAuthor = cardJson.boolOr("showAuthor", cardCur.showAuthor),
                showTimestamp = cardJson.boolOr("showTimestamp", cardCur.showTimestamp),
                showPinnedBadge = cardJson.boolOr("showPinnedBadge", cardCur.showPinnedBadge),
                showReminderBadge = cardJson.boolOr("showReminderBadge", cardCur.showReminderBadge),
                showImageIndicator = cardJson.boolOr("showImageIndicator", cardCur.showImageIndicator),
                showActionRow = cardJson.boolOr("showActionRow", cardCur.showActionRow),
                showShareAction = cardJson.boolOr("showShareAction", cardCur.showShareAction),
                showRemindAction = cardJson.boolOr("showRemindAction", cardCur.showRemindAction),
                showCommentAction = cardJson.boolOr("showCommentAction", cardCur.showCommentAction),
                actionButtonStyle = if (cardJson.has("actionButtonStyle")) {
                    ActionButtonStyle.fromStorage(cardJson.stringOr("actionButtonStyle", null))
                } else {
                    cardCur.actionButtonStyle
                },
            ),
            chrome = if (chromeJson == null) chromeCur else ChromeStyle(
                tabBarItemStyle = if (chromeJson.has("tabBarItemStyle")) {
                    TabBarItemStyle.fromStorage(chromeJson.stringOr("tabBarItemStyle", null))
                } else {
                    chromeCur.tabBarItemStyle
                },
                showHomeSearch = chromeJson.boolOr("showHomeSearch", chromeCur.showHomeSearch),
                showHomeTitle = chromeJson.boolOr("showHomeTitle", chromeCur.showHomeTitle),
                showHomeQuickAccessMenu = chromeJson.boolOr(
                    "showHomeQuickAccessMenu",
                    chromeCur.showHomeQuickAccessMenu
                ),
                showHomeMoreMenu = chromeJson.boolOr("showHomeMoreMenu", chromeCur.showHomeMoreMenu),
                homeTitleMode = if (chromeJson.has("homeTitleMode")) {
                    HomeTitleMode.fromStorage(chromeJson.stringOr("homeTitleMode", null))
                } else {
                    chromeCur.homeTitleMode
                },
                homeCustomTitle = if (chromeJson.has("homeCustomTitle")) {
                    ChromeStyle.normalizeCustomTitle(
                        chromeJson.stringOr("homeCustomTitle", chromeCur.homeCustomTitle).orEmpty()
                    )
                } else {
                    chromeCur.homeCustomTitle
                },
                showPhotoTab = chromeJson.boolOr("showPhotoTab", chromeCur.showPhotoTab),
                showDiscoverTab = chromeJson.boolOr("showDiscoverTab", chromeCur.showDiscoverTab),
            ),
            photo = if (photoJson == null) photoCur else PhotoStyle(
                layout = if (photoJson.has("layout")) {
                    PhotoLayoutStyle.fromStorage(photoJson.stringOr("layout", null))
                } else {
                    photoCur.layout
                },
                showAuthor = photoJson.boolOr("showAuthor", photoCur.showAuthor),
                showTime = photoJson.boolOr("showTime", photoCur.showTime),
                showCaption = photoJson.boolOr("showCaption", photoCur.showCaption),
                showImageCount = photoJson.boolOr("showImageCount", photoCur.showImageCount),
            ),
            postDetail = if (detailJson == null) detailCur else PostDetailStyle(
                showAvatar = detailJson.boolOr("showAvatar", detailCur.showAvatar),
                showAuthor = detailJson.boolOr("showAuthor", detailCur.showAuthor),
                showTimestamp = detailJson.boolOr("showTimestamp", detailCur.showTimestamp),
                showRemindAction = detailJson.boolOr("showRemindAction", detailCur.showRemindAction),
                showShareAction = detailJson.boolOr("showShareAction", detailCur.showShareAction),
                actionButtonStyle = if (detailJson.has("actionButtonStyle")) {
                    IconTextMode.fromStorage(detailJson.stringOr("actionButtonStyle", null))
                } else {
                    detailCur.actionButtonStyle
                },
                menuStyle = if (detailJson.has("menuStyle")) {
                    IconTextMode.fromStorage(detailJson.stringOr("menuStyle", null))
                } else {
                    detailCur.menuStyle
                },
                commentCtaStyle = if (detailJson.has("commentCtaStyle")) {
                    CommentCtaStyle.fromStorage(detailJson.stringOr("commentCtaStyle", null))
                } else {
                    detailCur.commentCtaStyle
                },
                commentHeaderStyle = if (detailJson.has("commentHeaderStyle")) {
                    val raw = detailJson.stringOr("commentHeaderStyle", null)
                    IconTextMode.entries.firstOrNull { it.storageValue == raw }
                        ?: detailCur.commentHeaderStyle
                } else {
                    detailCur.commentHeaderStyle
                },
                remindActionPosition = if (detailJson.has("remindActionPosition")) {
                    RemindActionPosition.fromStorage(detailJson.stringOr("remindActionPosition", null))
                } else {
                    detailCur.remindActionPosition
                },
                menuPosition = if (detailJson.has("menuPosition")) {
                    PostDetailMenuPosition.fromStorage(detailJson.stringOr("menuPosition", null))
                } else {
                    detailCur.menuPosition
                },
            ),
            discover = if (discoverJson == null) discoverCur else DiscoverStyle(
                density = if (discoverJson.has("density")) {
                    DiscoverDensity.fromStorage(discoverJson.stringOr("density", null))
                } else {
                    discoverCur.density
                },
                showTopicMeta = discoverJson.boolOr("showTopicMeta", discoverCur.showTopicMeta),
                showTopicYearSpan = discoverJson.boolOr(
                    "showTopicYearSpan",
                    discoverCur.showTopicYearSpan
                ),
                showTodoStatusDot = discoverJson.boolOr(
                    "showTodoStatusDot",
                    discoverCur.showTodoStatusDot
                ),
                showTodoReason = discoverJson.boolOr("showTodoReason", discoverCur.showTodoReason),
                showTodoFooter = discoverJson.boolOr("showTodoFooter", discoverCur.showTodoFooter),
                showTimelineYearHeaders = discoverJson.boolOr(
                    "showTimelineYearHeaders",
                    discoverCur.showTimelineYearHeaders
                ),
            ),
            surface = if (surfaceJson == null) surfaceCur else SurfaceStyle(
                postList = if (surfaceJson.has("postList")) {
                    SurfaceTone.fromStorage(surfaceJson.stringOr("postList", null))
                } else {
                    surfaceCur.postList
                },
                postDetail = if (surfaceJson.has("postDetail")) {
                    SurfaceTone.fromStorage(surfaceJson.stringOr("postDetail", null))
                } else {
                    surfaceCur.postDetail
                },
                comment = if (surfaceJson.has("comment")) {
                    SurfaceTone.fromStorage(surfaceJson.stringOr("comment", null))
                } else {
                    surfaceCur.comment
                },
            ),
            useAnonymousIdentity = json.boolOr("useAnonymousIdentity", current.useAnonymousIdentity),
            presetTweaks = decodePresetTweaks(current.presetTweaks, json.optJSONObject("presetTweaks")),
        )
    }

    private fun decodePresetTweaks(
        current: Map<StylePreset, PresetTweaks>,
        json: JSONObject?,
    ): Map<StylePreset, PresetTweaks> {
        if (json == null) return current
        val result = linkedMapOf<StylePreset, PresetTweaks>()
        StylePreset.entries.forEach { preset ->
            val base = current[preset] ?: PresetTweaks.None
            val item = json.optJSONObject(preset.storageValue)
            val tweaks = if (item == null) base else PresetTweaks(
                showTimestamp = item.triBoolOr("showTimestamp", base.showTimestamp),
                showAuthor = item.triBoolOr("showAuthor", base.showAuthor),
                showAvatar = item.triBoolOr("showAvatar", base.showAvatar),
            )
            if (!tweaks.isEmpty) result[preset] = tweaks
        }
        return result
    }

    private fun JSONObject.stringOr(key: String, fallback: String?): String? {
        if (!has(key) || isNull(key)) return fallback
        val value = opt(key)
        return when (value) {
            is String -> value
            is Number, is Boolean -> value.toString()
            else -> fallback
        }
    }

    private fun JSONObject.boolOr(key: String, fallback: Boolean): Boolean {
        if (!has(key) || isNull(key)) return fallback
        val value = opt(key)
        return when (value) {
            is Boolean -> value
            is String -> when (value.trim().lowercase()) {
                "true", "1", "yes", "on" -> true
                "false", "0", "no", "off" -> false
                else -> fallback
            }
            is Number -> value.toInt() != 0
            else -> fallback
        }
    }

    private fun JSONObject.triBoolOr(key: String, fallback: Boolean?): Boolean? {
        if (!has(key) || isNull(key)) return fallback
        return when (val value = opt(key)) {
            is Boolean -> value
            is String -> when (value.trim().lowercase()) {
                "true", "1", "yes", "on" -> true
                "false", "0", "no", "off" -> false
                else -> fallback
            }
            is Number -> value.toInt() != 0
            else -> fallback
        }
    }

    private fun JSONObject.intOr(key: String, fallback: Int): Int {
        if (!has(key) || isNull(key)) return fallback
        val value = opt(key)
        return when (value) {
            is Number -> value.toInt()
            is String -> value.trim().toIntOrNull() ?: fallback
            else -> fallback
        }
    }
}
