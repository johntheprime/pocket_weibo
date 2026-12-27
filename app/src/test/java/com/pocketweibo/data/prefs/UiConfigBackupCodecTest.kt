package com.pocketweibo.data.prefs

import android.app.Application
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class UiConfigBackupCodecTest {

    private fun richSnapshot(): UiConfigSnapshot = UiConfigSnapshot(
        themeId = ThemeIds.INK,
        appearanceMode = AppearanceMode.DARK,
        dynamicColor = true,
        feedThumbnails = false,
        uiFontScalePercent = 130,
        postFontScalePercent = 85,
        orientationMode = UiPreferences.ORIENTATION_LANDSCAPE,
        composeBackAction = UiPreferences.COMPOSE_BACK_SAVE_DRAFT,
        composeReminderAutoPublish = false,
        composeRecentTopicsEnabled = true,
        composeTodoShortcutEnabled = false,
        shakeEveningHour = 21,
        shakeEveningMinute = 30,
        shakeMorningHour = 7,
        shakeMorningMinute = 15,
        uiStyle = UiStyle(
            postCard = PostCardStyle(
                showAvatar = false,
                actionButtonStyle = ActionButtonStyle.ICON_WITH_LABEL,
            ),
            chrome = ChromeStyle(
                tabBarItemStyle = TabBarItemStyle.ICON_ONLY,
                showHomeSearch = false,
                showHomeTitle = true,
                showHomeQuickAccessMenu = false,
                showHomeMoreMenu = false,
                homeTitleMode = HomeTitleMode.CUSTOM,
                homeCustomTitle = "My;Webo=Note",
                showPhotoTab = false,
                showDiscoverTab = false,
            ),
            photo = PhotoStyle(
                layout = PhotoLayoutStyle.IMMERSIVE,
                showAuthor = false,
                showTime = false,
                showCaption = false,
                showImageCount = false,
            ),
            postDetail = PostDetailStyle(
                showAvatar = false,
                showTimestamp = false,
                showShareAction = false,
                actionButtonStyle = IconTextMode.TEXT_ONLY,
                menuStyle = IconTextMode.ICON_ONLY,
                commentCtaStyle = CommentCtaStyle.HIDDEN,
                commentHeaderStyle = IconTextMode.ICON_AND_TEXT,
                remindActionPosition = RemindActionPosition.TRAILING,
                menuPosition = PostDetailMenuPosition.BOTTOM_RIGHT,
                showMenuCopyAllComments = false,
                showMenuExportPdf = false,
                showMenuExportPng = false,
                showMenuPrint = false,
            ),
            discover = DiscoverStyle(
                density = DiscoverDensity.COMPACT,
                showTopicMeta = false,
                showTodoReason = false,
                showTimelineYearHeaders = false,
            ),
            surface = SurfaceStyle(
                postList = SurfaceTone.WARM,
                postDetail = SurfaceTone.SKY,
                comment = SurfaceTone.ROSE,
            ),
            useAnonymousIdentity = true,
            presetTweaks = mapOf(
                StylePreset.ZEN to PresetTweaks(showTimestamp = true, showAuthor = false),
                StylePreset.FOCUS to PresetTweaks(showAvatar = true),
            ),
        ),
        languageCode = "en",
        calendarSyncEnabled = true,
        lunarCalendarEnabled = true,
        diagnosticLogCapture = true,
        exportHeaderAppName = false,
        exportFooterAppName = true,
        exportPngResolution = "1620",
        exportShowAuthor = false,
        exportTimeFormat = "date",
    )

    @Test
    fun encodeDecodeRoundTripsEveryPortableField() {
        val snapshot = richSnapshot()
        val json = UiConfigBackupCodec.encode(snapshot)
        assertEquals(UiConfigBackupCodec.VERSION, json.getInt("version"))
        assertEquals("ink", json.getString("themeId"))
        assertTrue(json.has("uiStyle"))

        val decoded = UiConfigBackupCodec.decode(UiConfigSnapshot.Default, json)
        assertEquals(snapshot, decoded)
    }

    @Test
    fun missingBackupObjectKeepsCurrentConfigUnchanged() {
        val current = richSnapshot()
        assertEquals(current, UiConfigBackupCodec.decode(current, null))
    }

    @Test
    fun oldDetailBackupKeepsMenuItemsVisibleByDefault() {
        val current = UiStyle.Default
        val legacy = JSONObject().apply {
            put(
                "uiStyle",
                JSONObject().put(
                    "postDetail",
                    JSONObject().put("showAvatar", false)
                )
            )
        }
        val detail = UiConfigBackupCodec.decode(
            UiConfigSnapshot.Default.copy(uiStyle = current),
            legacy
        ).uiStyle.postDetail
        assertFalse(detail.showAvatar)
        assertTrue(detail.showMenuCopyAllComments)
        assertTrue(detail.showMenuExportPdf)
        assertTrue(detail.showMenuExportPng)
        assertTrue(detail.showMenuPrint)
    }

    @Test
    fun partialAndUnknownFieldsOverlayOntoCurrentConfig() {
        val current = richSnapshot()
        val partial = JSONObject().apply {
            put("themeId", "pine")
            put("appearanceMode", "not-a-mode")
            put("futureFlag", true)
            put(
                "uiStyle",
                JSONObject().apply {
                    put(
                        "chrome",
                        JSONObject().apply {
                            put("tabBarItemStyle", "label")
                            put("futureChrome", 1)
                        }
                    )
                }
            )
        }
        val decoded = UiConfigBackupCodec.decode(current, partial)
        assertEquals(ThemeIds.PINE, decoded.themeId)
        // Invalid appearance falls back to default normalization, not a crash.
        assertEquals(AppearanceMode.SYSTEM, decoded.appearanceMode)
        // Unspecified fields keep the current configuration.
        assertEquals(current.dynamicColor, decoded.dynamicColor)
        assertEquals(current.uiFontScalePercent, decoded.uiFontScalePercent)
        assertEquals(current.composeBackAction, decoded.composeBackAction)
        assertEquals(
            current.composeReminderAutoPublish,
            decoded.composeReminderAutoPublish
        )
        assertEquals(current.composeRecentTopicsEnabled, decoded.composeRecentTopicsEnabled)
        assertEquals(current.composeTodoShortcutEnabled, decoded.composeTodoShortcutEnabled)
        assertEquals(current.shakeEveningHour, decoded.shakeEveningHour)
        // Present style fields overlay while missing nested fields keep current values.
        assertEquals(TabBarItemStyle.LABEL_ONLY, decoded.uiStyle.chrome.tabBarItemStyle)
        assertEquals(current.uiStyle.chrome.showHomeSearch, decoded.uiStyle.chrome.showHomeSearch)
        assertEquals(current.uiStyle.postCard, decoded.uiStyle.postCard)
        assertEquals(current.uiStyle.photo, decoded.uiStyle.photo)
        assertEquals(current.uiStyle.postDetail, decoded.uiStyle.postDetail)
        assertEquals(current.uiStyle.discover, decoded.uiStyle.discover)
    }

    @Test
    fun malformedAndOutOfRangeValuesNormalizeSafely() {
        val current = UiConfigSnapshot.Default
        val bad = JSONObject().apply {
            put("uiFontScalePercent", 999)
            put("postFontScalePercent", "not-a-number")
            put("orientationMode", "diagonal")
            put("composeBackAction", "bogus")
            put("composeReminderAutoPublish", "maybe")
            // Legacy 3.132.0 key: ignored on import now that quick chips share shakeReminder.
            put("reminderQuickTimes", JSONObject().apply {
                put("eveningHour", 11)
                put("morningHour", 5)
            })
            put("shakeReminder", JSONObject().apply {
                put("eveningHour", 99)
                put("eveningMinute", -5)
                put("morningHour", "7")
                put("morningMinute", 200)
            })
            put("uiStyle", JSONObject().apply {
                put("useAnonymousIdentity", "maybe")
                put("postCard", JSONObject().apply {
                    put("showAvatar", "maybe")
                    put("showAuthor", "false")
                    put("actionButtonStyle", "unsupported")
                })
                put("chrome", JSONObject().apply {
                    put("tabBarItemStyle", 42)
                    put("homeTitleMode", "unknown")
                    put("homeCustomTitle", "  " + "y".repeat(60) + "  ")
                })
                put("photo", JSONObject().apply {
                    put("layout", "carousel")
                    put("showAuthor", "nope")
                    put("showCaption", 0)
                })
                put("postDetail", JSONObject().apply {
                    put("actionButtonStyle", "giant")
                    put("menuStyle", 7)
                    put("commentCtaStyle", "loud")
                    put("commentHeaderStyle", "loud")
                    put("remindActionPosition", "nowhere")
                    put("menuPosition", "floating")
                })
                put("discover", JSONObject().apply {
                    put("density", "tiny")
                    put("showTopicMeta", "nope")
                    put("showTodoFooter", 0)
                })
            })
        }
        val decoded = UiConfigBackupCodec.decode(current, bad)
        assertEquals(FontScale.MAX, decoded.uiFontScalePercent)
        assertEquals(FontScale.DEFAULT, decoded.postFontScalePercent)
        assertEquals(UiPreferences.ORIENTATION_SYSTEM, decoded.orientationMode)
        assertEquals(UiPreferences.COMPOSE_BACK_DISCARD, decoded.composeBackAction)
        assertTrue(decoded.composeReminderAutoPublish)
        assertFalse(decoded.composeRecentTopicsEnabled)
        assertTrue(decoded.composeTodoShortcutEnabled)
        assertFalse(UiConfigBackupCodec.encode(decoded).has("reminderQuickTimes"))
        assertEquals(23, decoded.shakeEveningHour)
        assertEquals(0, decoded.shakeEveningMinute)
        assertEquals(7, decoded.shakeMorningHour)
        assertEquals(59, decoded.shakeMorningMinute)
        assertTrue(decoded.uiStyle.postCard.showAvatar)
        assertTrue(decoded.uiStyle.chrome.showPhotoTab)
        assertTrue(decoded.uiStyle.chrome.showDiscoverTab)
        assertFalse(decoded.uiStyle.postCard.showAuthor)
        assertEquals(ActionButtonStyle.ICON_ONLY, decoded.uiStyle.postCard.actionButtonStyle)
        assertEquals(TabBarItemStyle.ICON_AND_LABEL, decoded.uiStyle.chrome.tabBarItemStyle)
        assertEquals(HomeTitleMode.DEFAULT, decoded.uiStyle.chrome.homeTitleMode)
        assertEquals(ChromeStyle.MAX_CUSTOM_TITLE_LENGTH, decoded.uiStyle.chrome.homeCustomTitle.length)
        assertEquals(PhotoLayoutStyle.GALLERY, decoded.uiStyle.photo.layout)
        assertTrue(decoded.uiStyle.photo.showAuthor)
        assertFalse(decoded.uiStyle.photo.showCaption)
        assertEquals(IconTextMode.ICON_AND_TEXT, decoded.uiStyle.postDetail.actionButtonStyle)
        assertEquals(IconTextMode.ICON_AND_TEXT, decoded.uiStyle.postDetail.menuStyle)
        assertEquals(CommentCtaStyle.PROMINENT, decoded.uiStyle.postDetail.commentCtaStyle)
        assertEquals(IconTextMode.ICON_ONLY, decoded.uiStyle.postDetail.commentHeaderStyle)
        assertEquals(RemindActionPosition.LEADING, decoded.uiStyle.postDetail.remindActionPosition)
        assertEquals(PostDetailMenuPosition.TOP_RIGHT, decoded.uiStyle.postDetail.menuPosition)
        assertFalse(decoded.uiStyle.useAnonymousIdentity)
        assertEquals(current.uiStyle.presetTweaks, decoded.uiStyle.presetTweaks)
        assertEquals(DiscoverDensity.COMFORTABLE, decoded.uiStyle.discover.density)
        assertTrue(decoded.uiStyle.discover.showTopicMeta)
        assertFalse(decoded.uiStyle.discover.showTodoFooter)
        assertEquals(SurfaceStyle(), decoded.uiStyle.surface)
        assertEquals("system", decoded.languageCode)
        assertTrue(decoded.exportHeaderAppName)
        assertFalse(decoded.exportFooterAppName)
        assertEquals("2160", decoded.exportPngResolution)
        assertEquals("full", decoded.exportTimeFormat)
    }

    @Test
    fun partialBackupKeepsCurrentNewSettingsWhenAbsent() {
        val current = richSnapshot()
        val decoded = UiConfigBackupCodec.decode(current, JSONObject().put("themeId", "pine"))
        assertEquals("pine", decoded.themeId)
        assertEquals(current.languageCode, decoded.languageCode)
        assertEquals(
            current.composeReminderAutoPublish,
            decoded.composeReminderAutoPublish
        )
        assertEquals(current.composeRecentTopicsEnabled, decoded.composeRecentTopicsEnabled)
        assertEquals(current.composeTodoShortcutEnabled, decoded.composeTodoShortcutEnabled)
        assertEquals(current.shakeMorningHour, decoded.shakeMorningHour)
        assertEquals(current.calendarSyncEnabled, decoded.calendarSyncEnabled)
        assertEquals(current.lunarCalendarEnabled, decoded.lunarCalendarEnabled)
        assertEquals(current.exportPngResolution, decoded.exportPngResolution)
        assertEquals(current.exportTimeFormat, decoded.exportTimeFormat)
        assertEquals(current.uiStyle.surface, decoded.uiStyle.surface)
        assertFalse(decoded.uiStyle.chrome.showPhotoTab)
        assertFalse(decoded.uiStyle.chrome.showDiscoverTab)
    }

    @Test
    fun surfaceTintOverlaysIndependently() {
        val current = richSnapshot()
        val decoded = UiConfigBackupCodec.decode(
            current,
            JSONObject().put(
                "uiStyle",
                JSONObject().put("surface", JSONObject().put("comment", "sage"))
            )
        )
        assertEquals(current.uiStyle.surface.postList, decoded.uiStyle.surface.postList)
        assertEquals(SurfaceTone.SAGE, decoded.uiStyle.surface.comment)
    }
}
