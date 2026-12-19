package com.pocketweibo.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class AvatarMappingTest {

    @Test
    fun neutralPresetsAreTwelveDistinctNames() {
        assertEquals(12, neutralAvatarPresets.size)
        assertEquals(12, neutralAvatarPresets.distinct().size)
        assertEquals("avatar_neutral_01", neutralAvatarPresets.first())
        assertEquals("avatar_neutral_12", neutralAvatarPresets.last())
    }

    @Test
    fun historicalPresetsCoverSeededFigures() {
        assertEquals(10, historicalFigureAvatarPresets.size)
        assertEquals(10, historicalFigureAvatarPresets.distinct().size)
        assertEquals("avatar_figure_confucius", historicalFigureAvatarPresets.first())
    }

    @Test
    fun legacyGenericAvatarResolvesToFigureSketchByName() {
        assertEquals(
            "avatar_figure_confucius",
            resolveAvatarResourceName("avatar_chinese_scholar", "孔子")
        )
        assertEquals(
            "avatar_figure_curie",
            resolveAvatarResourceName("avatar_female_scholar", "居里夫人")
        )
        // Non-figure names keep their stored avatar; unknown names stay generic.
        assertEquals(
            "avatar_chinese_scholar",
            resolveAvatarResourceName("avatar_chinese_scholar", "无名氏")
        )
        assertEquals(
            "avatar_neutral_03",
            resolveAvatarResourceName("avatar_neutral_03", "孔子")
        )
        assertEquals("avatar_default", resolveAvatarResourceName("avatar_default", "A"))
        assertEquals(null, resolveAvatarResourceName(null, "A"))
    }
}
