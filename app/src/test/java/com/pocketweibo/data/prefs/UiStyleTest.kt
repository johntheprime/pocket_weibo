package com.pocketweibo.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiStyleTest {

    @Test
    fun decodeNullAndBlankReturnsDefaults() {
        assertEquals(UiStyle.Default, UiStyleCodec.decode(null))
        assertEquals(UiStyle.Default, UiStyleCodec.decode(""))
        assertEquals(UiStyle.Default, UiStyleCodec.decode("   "))
    }

    @Test
    fun encodeDecodeRoundTripsEveryField() {
        val custom = UiStyle(
            postCard = PostCardStyle(
                showAvatar = false,
                showAuthor = false,
                showTimestamp = false,
                showPinnedBadge = false,
                showReminderBadge = false,
                showImageIndicator = false,
                showActionRow = true,
                showShareAction = false,
                showRemindAction = true,
                showCommentAction = false,
                actionButtonStyle = ActionButtonStyle.ICON_WITH_LABEL,
            )
        )
        val decoded = UiStyleCodec.decode(UiStyleCodec.encode(custom))
        assertEquals(custom, decoded)
        assertTrue(UiStyleCodec.encode(custom).contains("pc.button=label"))
    }

    @Test
    fun missingKeysKeepDefaultsAndUnknownKeysAreIgnored() {
        val decoded = UiStyleCodec.decode(
            "v=99;pc.avatar=0;pc.button=label;future.flag=1;garbage"
        ).postCard
        assertFalse(decoded.showAvatar)
        assertEquals(ActionButtonStyle.ICON_WITH_LABEL, decoded.actionButtonStyle)
        // Unspecified fields fall back to defaults.
        assertTrue(decoded.showAuthor)
        assertTrue(decoded.showTimestamp)
        assertTrue(decoded.showActionRow)
        assertTrue(decoded.showCommentAction)
    }

    @Test
    fun invalidValuesFallBackToDefaultsInsteadOfFailing() {
        val decoded = UiStyleCodec.decode(
            "pc.author=maybe;pc.time=false;pc.comment=0;pc.button=unsupported"
        ).postCard
        assertTrue(decoded.showAuthor)
        assertFalse(decoded.showTimestamp)
        assertFalse(decoded.showCommentAction)
        assertEquals(ActionButtonStyle.ICON_ONLY, decoded.actionButtonStyle)
    }

    @Test
    fun actionButtonStyleParsesKnownValuesOnly() {
        assertEquals(ActionButtonStyle.ICON_ONLY, ActionButtonStyle.fromStorage(null))
        assertEquals(ActionButtonStyle.ICON_ONLY, ActionButtonStyle.fromStorage("icon"))
        assertEquals(ActionButtonStyle.ICON_WITH_LABEL, ActionButtonStyle.fromStorage("label"))
        assertEquals(ActionButtonStyle.ICON_ONLY, ActionButtonStyle.fromStorage("bogus"))
    }

    @Test
    fun chromeRoundTripsEveryFieldAndEscapesCustomTitle() {
        val custom = UiStyle(
            chrome = ChromeStyle(
                tabBarItemStyle = TabBarItemStyle.LABEL_ONLY,
                showHomeSearch = false,
                showHomeTitle = false,
                showHomeQuickAccessMenu = false,
                showHomeMoreMenu = false,
                homeTitleMode = HomeTitleMode.CUSTOM,
                homeCustomTitle = "微博;=100% ok",
            )
        )
        val encoded = UiStyleCodec.encode(custom)
        assertTrue(encoded.contains("ch.tabs=label"))
        assertTrue(encoded.contains("ch.title_mode=custom"))
        assertEquals(custom, UiStyleCodec.decode(encoded))
    }

    @Test
    fun oldStylePayloadWithoutChromeKeysKeepsChromeDefaults() {
        val decoded = UiStyleCodec.decode("v=1;pc.avatar=0;pc.button=label")
        assertFalse(decoded.postCard.showAvatar)
        assertEquals(ActionButtonStyle.ICON_WITH_LABEL, decoded.postCard.actionButtonStyle)
        assertEquals(ChromeStyle(), decoded.chrome)
    }

    @Test
    fun invalidChromeValuesFallBackToDefaults() {
        val decoded = UiStyleCodec.decode(
            "v=1;ch.tabs=grid;ch.title_mode=bogus;ch.home_search=maybe;ch.title_custom=%E0%A4%A"
        ).chrome
        assertEquals(TabBarItemStyle.ICON_AND_LABEL, decoded.tabBarItemStyle)
        assertEquals(HomeTitleMode.DEFAULT, decoded.homeTitleMode)
        assertTrue(decoded.showHomeSearch)
        assertEquals("", decoded.homeCustomTitle)
    }

    @Test
    fun homeTitleResolvesDefaultAppNameCustomAndBlankFallback() {
        val defaults = ChromeStyle()
        assertEquals("Home", defaults.resolvedHomeTitle("Home", "PocketWeibo"))
        assertEquals(
            "PocketWeibo",
            defaults.copy(homeTitleMode = HomeTitleMode.APP_NAME)
                .resolvedHomeTitle("Home", "PocketWeibo")
        )
        assertEquals(
            "我的小站",
            ChromeStyle(homeTitleMode = HomeTitleMode.CUSTOM, homeCustomTitle = "  我的小站  ")
                .resolvedHomeTitle("Home", "PocketWeibo")
        )
        assertEquals(
            "Home",
            ChromeStyle(homeTitleMode = HomeTitleMode.CUSTOM, homeCustomTitle = "   ")
                .resolvedHomeTitle("Home", "PocketWeibo")
        )
        assertEquals(
            ChromeStyle.MAX_CUSTOM_TITLE_LENGTH,
            ChromeStyle.normalizeCustomTitle("x".repeat(80)).length
        )
    }

    @Test
    fun photoStyleRoundTripsAndOldPayloadKeepsDefaults() {
        val custom = UiStyle(
            photo = PhotoStyle(
                layout = PhotoLayoutStyle.GRID,
                showAuthor = false,
                showTime = false,
                showCaption = false,
                showImageCount = false,
            )
        )
        assertEquals(custom, UiStyleCodec.decode(UiStyleCodec.encode(custom)))
        assertEquals(PhotoStyle(), UiStyleCodec.decode("v=1;pc.avatar=0").photo)
        assertEquals(
            PhotoLayoutStyle.GALLERY,
            UiStyleCodec.decode("v=1;ph.layout=unknown").photo.layout
        )
    }

    @Test
    fun postDetailStyleRoundTripsAndOldPayloadKeepsDefaults() {
        val custom = UiStyle(
            postDetail = PostDetailStyle(
                showAvatar = false,
                showAuthor = false,
                showTimestamp = false,
                showRemindAction = false,
                showShareAction = false,
                actionButtonStyle = IconTextMode.ICON_ONLY,
                menuStyle = IconTextMode.TEXT_ONLY,
                commentCtaStyle = CommentCtaStyle.HIDDEN,
                commentHeaderStyle = IconTextMode.ICON_AND_TEXT,
                remindActionPosition = RemindActionPosition.TRAILING,
                menuPosition = PostDetailMenuPosition.BOTTOM_RIGHT,
                showMenuCopyPost = false,
                showMenuCopyAllComments = false,
                showMenuExportPdf = false,
                showMenuExportPng = false,
                showMenuPrint = false,
            ),
            useAnonymousIdentity = true,
            presetTweaks = mapOf(
                StylePreset.ZEN to PresetTweaks(showTimestamp = true, showAuthor = false),
            ),
        )
        val encoded = UiStyleCodec.encode(custom)
        assertTrue(encoded.contains("pd.comment_header=both"))
        assertTrue(encoded.contains("pd.remind_position=trailing"))
        assertTrue(encoded.contains("pd.menu_position=bottom_right"))
        assertTrue(encoded.contains("pd.menu_copy_post=0"))
        assertTrue(encoded.contains("pd.menu_copy_all_comments=0"))
        assertTrue(encoded.contains("pd.menu_export_pdf=0"))
        assertTrue(encoded.contains("pd.menu_export_png=0"))
        assertTrue(encoded.contains("pd.menu_print=0"))
        assertTrue(encoded.contains("sh.anonymous=1"))
        assertTrue(encoded.contains("pr.zen.time=1"))
        assertTrue(encoded.contains("pr.zen.author=0"))
        assertEquals(custom, UiStyleCodec.decode(encoded))
        assertEquals(PostDetailStyle(), UiStyleCodec.decode("v=1;pc.avatar=0").postDetail)
        val bad = UiStyleCodec.decode(
            "v=1;pd.action_style=bogus;pd.menu_style=weird;pd.comment_cta=loud;" +
                "pd.comment_header=loud;pd.remind_position=nowhere;pd.menu_position=float"
        ).postDetail
        assertEquals(IconTextMode.ICON_AND_TEXT, bad.actionButtonStyle)
        assertEquals(IconTextMode.ICON_AND_TEXT, bad.menuStyle)
        assertEquals(CommentCtaStyle.PROMINENT, bad.commentCtaStyle)
        assertEquals(IconTextMode.ICON_ONLY, bad.commentHeaderStyle)
        assertEquals(RemindActionPosition.LEADING, bad.remindActionPosition)
        assertEquals(PostDetailMenuPosition.TOP_RIGHT, bad.menuPosition)
        assertTrue(bad.showMenuCopyPost)
        assertTrue(bad.showMenuCopyAllComments)
        assertTrue(bad.showMenuExportPdf)
        assertTrue(bad.showMenuExportPng)
        assertTrue(bad.showMenuPrint)
    }

    @Test
    fun postDetailDefaultsHideShareAndUseSymbolOnlyCommentHeader() {
        val defaults = PostDetailStyle()
        assertFalse(defaults.showShareAction)
        assertEquals(IconTextMode.ICON_ONLY, defaults.commentHeaderStyle)
        assertEquals(RemindActionPosition.LEADING, defaults.remindActionPosition)
        assertEquals(PostDetailMenuPosition.TOP_RIGHT, defaults.menuPosition)
        assertTrue(defaults.showMenuCopyPost)
        assertTrue(defaults.showMenuCopyAllComments)
        assertTrue(defaults.showMenuExportPdf)
        assertTrue(defaults.showMenuExportPng)
        assertTrue(defaults.showMenuPrint)
        assertFalse(UiStyle.Default.useAnonymousIdentity)
        assertTrue(UiStyle.Default.presetTweaks.isEmpty())
        assertTrue(UiStyleCodec.decode("v=1;pr.zen.time=maybe").presetTweaks.isEmpty())
    }

    @Test
    fun discoverStyleRoundTripsAndOldPayloadKeepsDefaults() {
        val custom = UiStyle(
            discover = DiscoverStyle(
                density = DiscoverDensity.COMPACT,
                showTopicMeta = false,
                showTopicYearSpan = false,
                showTodoStatusDot = false,
                showTodoReason = false,
                showTodoFooter = false,
                showTimelineYearHeaders = false,
            )
        )
        assertEquals(custom, UiStyleCodec.decode(UiStyleCodec.encode(custom)))
        assertEquals(DiscoverStyle(), UiStyleCodec.decode("v=1;pc.avatar=0").discover)
        assertEquals(
            DiscoverDensity.COMFORTABLE,
            UiStyleCodec.decode("v=1;dv.density=roomy").discover.density
        )
    }

    @Test
    fun commentCtaDefaultsToProminent() {
        assertEquals(CommentCtaStyle.PROMINENT, PostDetailStyle().commentCtaStyle)
        assertEquals(CommentCtaStyle.PROMINENT, CommentCtaStyle.fromStorage(null))
        assertEquals(CommentCtaStyle.QUIET, CommentCtaStyle.fromStorage("quiet"))
    }

    @Test
    fun chromeTabVisibilityRoundTripsAndDefaultsVisible() {
        val custom = UiStyle(
            chrome = ChromeStyle(showPhotoTab = false, showDiscoverTab = false)
        )
        val encoded = UiStyleCodec.encode(custom)
        assertTrue(encoded.contains("ch.photo_tab=0"))
        assertEquals(custom, UiStyleCodec.decode(encoded))
        val old = UiStyleCodec.decode("v=1;pc.avatar=0").chrome
        assertTrue(old.showPhotoTab)
        assertTrue(old.showDiscoverTab)
    }

    @Test
    fun surfaceStyleRoundTripsAndOldPayloadKeepsDefaults() {
        val custom = UiStyle(
            surface = SurfaceStyle(
                postList = SurfaceTone.WARM,
                postDetail = SurfaceTone.SKY,
                comment = SurfaceTone.ROSE,
            )
        )
        val encoded = UiStyleCodec.encode(custom)
        assertTrue(encoded.contains("sf.comment=rose"))
        assertEquals(custom, UiStyleCodec.decode(encoded))
        assertEquals(SurfaceStyle(), UiStyleCodec.decode("v=1;pc.avatar=0").surface)
        val bad = UiStyleCodec.decode("v=1;sf.list=neon;sf.detail=;sf.comment=paper").surface
        assertEquals(SurfaceTone.AUTO, bad.postList)
        assertEquals(SurfaceTone.AUTO, bad.postDetail)
        assertEquals(SurfaceTone.AUTO, bad.comment)
    }
}
