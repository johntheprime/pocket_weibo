package com.pocketweibo.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiStylePresetsTest {

    @Test
    fun presetsAreStableRoundTrippableBundles() {
        StylePreset.entries.forEach { preset ->
            val style = UiStylePresets.styleFor(preset)
            assertEquals(style, UiStyleCodec.decode(UiStyleCodec.encode(style)))
        }
        assertEquals(StylePreset.LIVING, StylePreset.fromStorage("living"))
        assertEquals(StylePreset.ZEN, StylePreset.fromStorage("zen"))
        assertEquals(StylePreset.FOCUS, StylePreset.fromStorage("focus"))
        assertEquals(null, StylePreset.fromStorage("unknown"))
    }

    @Test
    fun livingZenAndFocusHaveDistinctTastefulTraits() {
        val living = UiStylePresets.styleFor(StylePreset.LIVING)
        assertEquals(SurfaceTone.WARM, living.surface.postList)
        assertEquals(SurfaceTone.SAGE, living.surface.comment)
        assertEquals(ActionButtonStyle.ICON_WITH_LABEL, living.postCard.actionButtonStyle)
        assertEquals(CommentCtaStyle.PROMINENT, living.postDetail.commentCtaStyle)
        assertTrue(living.chrome.showPhotoTab && living.chrome.showDiscoverTab)

        val zen = UiStylePresets.styleFor(StylePreset.ZEN)
        assertFalse(zen.postCard.showAvatar)
        assertEquals(ActionButtonStyle.ICON_ONLY, zen.postCard.actionButtonStyle)
        assertEquals(IconTextMode.ICON_ONLY, zen.postDetail.menuStyle)
        assertEquals(PhotoLayoutStyle.IMMERSIVE, zen.photo.layout)
        assertEquals(DiscoverDensity.COMPACT, zen.discover.density)

        val focus = UiStylePresets.styleFor(StylePreset.FOCUS)
        assertFalse(focus.postCard.showActionRow)
        assertFalse(focus.chrome.showPhotoTab)
        assertTrue(focus.chrome.showDiscoverTab)
        assertEquals(IconTextMode.ICON_ONLY, focus.postDetail.menuStyle)
    }
}
