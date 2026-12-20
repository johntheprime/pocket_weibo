package com.pocketweibo.data.backup

/** F-111: single source for preset avatar names and their numeric batch-file ids. */
object AvatarCatalog {
    const val DEFAULT_AVATAR_RES = "avatar_default"

    val neutralPresets: List<String> = (1..12).map { "avatar_neutral_%02d".format(it) }

    val historicalFigurePresets: List<String> = listOf(
        "avatar_figure_confucius",
        "avatar_figure_socrates",
        "avatar_figure_davinci",
        "avatar_figure_lishizhen",
        "avatar_figure_newton",
        "avatar_figure_sushi",
        "avatar_figure_curie",
        "avatar_figure_wangyangming",
        "avatar_figure_shakespeare",
        "avatar_figure_caoxueqin",
    )

    /** 1–12 neutral presets, 13–22 historical figures, 0/unknown = default monogram avatar. */
    fun avatarIdForResName(resName: String?): Int {
        val neutralIndex = neutralPresets.indexOf(resName)
        if (neutralIndex >= 0) return neutralIndex + 1
        val figureIndex = historicalFigurePresets.indexOf(resName)
        if (figureIndex >= 0) return neutralPresets.size + figureIndex + 1
        return 0
    }

    fun resNameForAvatarId(id: Int?): String {
        if (id == null || id <= 0) return DEFAULT_AVATAR_RES
        val neutralIndex = id - 1
        if (neutralIndex in neutralPresets.indices) return neutralPresets[neutralIndex]
        val figureIndex = id - neutralPresets.size - 1
        if (figureIndex in historicalFigurePresets.indices) return historicalFigurePresets[figureIndex]
        return DEFAULT_AVATAR_RES
    }

    fun normalizeResName(name: String?): String {
        val trimmed = name?.trim().orEmpty()
        return if (trimmed in neutralPresets || trimmed in historicalFigurePresets) {
            trimmed
        } else {
            DEFAULT_AVATAR_RES
        }
    }
}
