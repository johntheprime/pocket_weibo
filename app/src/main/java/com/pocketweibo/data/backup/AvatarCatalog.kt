package com.pocketweibo.data.backup

/** F-127: single source for the 3 neutral warm-yellow preset avatars and batch-file ids. */
object AvatarCatalog {
    const val MALE_RES = "avatar_male"
    const val FEMALE_RES = "avatar_female"
    const val UNKNOWN_RES = "avatar_unknown"
    const val DEFAULT_AVATAR_RES = UNKNOWN_RES

    /** Picker order: male, female, unknown. */
    val presets: List<String> = listOf(MALE_RES, FEMALE_RES, UNKNOWN_RES)

    /** Old drawable names that clearly represented a male preset. */
    private val legacyMaleResNames = setOf(
        "avatar_figure_confucius",
        "avatar_figure_socrates",
        "avatar_figure_davinci",
        "avatar_figure_lishizhen",
        "avatar_figure_newton",
        "avatar_figure_sushi",
        "avatar_figure_wangyangming",
        "avatar_figure_shakespeare",
        "avatar_figure_caoxueqin",
        "avatar_boy_formal",
        "avatar_boy_hoodie",
        "avatar_boy_shades",
        "avatar_boy_sport",
    )

    /** Old drawable names that clearly represented a female preset. */
    private val legacyFemaleResNames = setOf(
        "avatar_figure_curie",
        "avatar_female_scholar",
    )

    /**
     * Maps any stored/legacy avatar name onto one of the 3 current presets.
     * Unknown, neutral, generic and missing names all become [UNKNOWN_RES].
     */
    fun normalizeResName(name: String?): String {
        val trimmed = name?.trim().orEmpty()
        return when {
            trimmed == MALE_RES || trimmed in legacyMaleResNames -> MALE_RES
            trimmed == FEMALE_RES || trimmed in legacyFemaleResNames -> FEMALE_RES
            else -> UNKNOWN_RES
        }
    }

    /** New batch-file ids: 1 male, 2 female, 3 unknown/default. */
    fun avatarIdForResName(resName: String?): Int = when (normalizeResName(resName)) {
        MALE_RES -> 1
        FEMALE_RES -> 2
        else -> 3
    }

    fun resNameForAvatarId(id: Int?): String = when (id) {
        1 -> MALE_RES
        2 -> FEMALE_RES
        else -> UNKNOWN_RES
    }

    /**
     * Batch files without an explicit version (bare arrays or untagged objects, including the
     * documented example) use the current ids 1/2/3, while still accepting legacy historical
     * figure ids 13–22. Missing, 0 and unrecognised ids fall back to the unknown preset.
     */
    fun resNameForUntaggedAvatarId(id: Int?): String = when (id) {
        1 -> MALE_RES
        2 -> FEMALE_RES
        3 -> UNKNOWN_RES
        in 13..22 -> resNameForLegacyAvatarId(id)
        else -> UNKNOWN_RES
    }

    /**
     * Legacy batch files (version 1) used 1–12 for the old neutral line-art presets,
     * 13–22 for historical figures (19 = Marie Curie) and 0 for the default monogram.
     */
    fun resNameForLegacyAvatarId(id: Int?): String = when (id) {
        in 13..22 -> if (id == 19) FEMALE_RES else MALE_RES
        else -> UNKNOWN_RES
    }
}
