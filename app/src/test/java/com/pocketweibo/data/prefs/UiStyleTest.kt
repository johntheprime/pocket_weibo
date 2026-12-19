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
}
