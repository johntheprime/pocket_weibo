package com.pocketweibo.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class AvatarMappingTest {

    @Test
    fun presetsAreThreeDistinctNames() {
        assertEquals(3, avatarPresets.size)
        assertEquals(3, avatarPresets.distinct().size)
        assertEquals(
            listOf("avatar_male", "avatar_female", "avatar_unknown"),
            avatarPresets
        )
    }

    @Test
    fun legacyAvatarNamesResolveToTheThreePresets() {
        assertEquals("avatar_male", resolveAvatarResourceName("avatar_male", "A"))
        assertEquals("avatar_female", resolveAvatarResourceName("avatar_female", "A"))
        assertEquals("avatar_unknown", resolveAvatarResourceName("avatar_unknown", "A"))
        // Historical figures keep a matching gender preset.
        assertEquals("avatar_male", resolveAvatarResourceName("avatar_figure_confucius", "孔子"))
        assertEquals("avatar_female", resolveAvatarResourceName("avatar_figure_curie", "居里夫人"))
        // Legacy generic names use the seeded identity name when it is a known figure.
        assertEquals(
            "avatar_male",
            resolveAvatarResourceName("avatar_chinese_scholar", "孔子")
        )
        assertEquals(
            "avatar_female",
            resolveAvatarResourceName("avatar_chinese_scholar", "居里夫人")
        )
        assertEquals(
            "avatar_unknown",
            resolveAvatarResourceName("avatar_chinese_scholar", "无名氏")
        )
        assertEquals("avatar_male", resolveAvatarResourceName("avatar_boy_hoodie", "A"))
        assertEquals("avatar_female", resolveAvatarResourceName("avatar_female_scholar", "A"))
        // Old neutral line-art names and the default have no direct counterpart.
        assertEquals("avatar_unknown", resolveAvatarResourceName("avatar_neutral_03", "孔子"))
        assertEquals("avatar_unknown", resolveAvatarResourceName("avatar_default", "A"))
        assertEquals(null, resolveAvatarResourceName(null, "A"))
    }
}
