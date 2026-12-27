package com.pocketweibo.ui.util

import kotlin.math.abs
import kotlin.math.round

/** Playback speeds offered by the voice player, in cycle order. */
val AUDIO_PLAYBACK_SPEEDS: List<Float> = listOf(1f, 1.5f, 2f, 3f)

/** Next speed after [current] in [speeds], wrapping back to the first. */
fun nextAudioPlaybackSpeed(
    current: Float,
    speeds: List<Float> = AUDIO_PLAYBACK_SPEEDS
): Float {
    if (speeds.isEmpty()) return 1f
    val index = speeds.indexOfFirst { abs(it - current) < 0.001f }
    return speeds[(index + 1) % speeds.size]
}

/** Compact label such as "1x", "1.5x", "2x", "3x". */
fun audioPlaybackSpeedLabel(speed: Float): String {
    val rounded = round(speed * 100f) / 100f
    val number = if (rounded % 1f == 0f) {
        rounded.toInt().toString()
    } else {
        rounded.toString().trimEnd('0').trimEnd('.')
    }
    return "${number}x"
}
