package com.pocketweibo.data.media

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import java.util.Locale
import kotlin.math.sqrt

/** Audio longer than this shows the waveform seek bar instead of the plain voice row. */
const val AUDIO_WAVEFORM_MIN_DURATION_MS = 10_000L

/** Number of amplitude bars rendered across the waveform seek bar. */
const val AUDIO_WAVEFORM_BAR_COUNT = 56

internal const val AUDIO_WAVEFORM_MIN_BAR_AMPLITUDE = 0.12f

fun shouldShowAudioWaveform(durationMs: Long): Boolean =
    durationMs > AUDIO_WAVEFORM_MIN_DURATION_MS

/** Formats a playback clock as m:ss (or h:mm:ss past an hour). */
fun formatAudioClock(millis: Long): String {
    val totalSeconds = millis.coerceAtLeast(0L) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

/**
 * Downsamples decoded RMS windows into [barCount] normalized bars (0.12..1.0) using the peak
 * within each slice and a square-root curve so quiet speech stays visible. Silence falls back to
 * the minimum bar height.
 */
internal fun waveformBarsFromBuckets(rawBuckets: List<Float>, barCount: Int): List<Float> {
    if (rawBuckets.isEmpty() || barCount <= 0) return emptyList()
    val peaks = FloatArray(barCount)
    for (i in 0 until barCount) {
        val start = (i.toLong() * rawBuckets.size / barCount).toInt()
            .coerceIn(0, rawBuckets.lastIndex)
        val endExclusive = (((i + 1).toLong() * rawBuckets.size / barCount).toInt())
            .coerceIn(start + 1, rawBuckets.size)
        var peak = 0f
        for (j in start until endExclusive) {
            val value = rawBuckets[j]
            if (value.isFinite() && value > peak) peak = value
        }
        peaks[i] = peak
    }
    val maxPeak = peaks.maxOrNull()?.takeIf { it > 0f }
        ?: return List(barCount) { AUDIO_WAVEFORM_MIN_BAR_AMPLITUDE }
    return peaks.map { peak ->
        val normalized = (peak / maxPeak).coerceIn(0f, 1f)
        AUDIO_WAVEFORM_MIN_BAR_AMPLITUDE +
            (1f - AUDIO_WAVEFORM_MIN_BAR_AMPLITUDE) * sqrt(normalized)
    }
}

/**
 * Decodes a local audio file (AAC/M4A recordings) to PCM off the main thread and reduces it to
 * a cached amplitude envelope for the waveform seek bar.
 */
object AudioWaveformAnalyzer {

    private const val WINDOW_MS = 40
    private const val MAX_CACHE_ENTRIES = 16
    private const val MAX_LOOP_ITERATIONS = 250_000

    private val cache = object : LinkedHashMap<String, List<Float>>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Float>>?): Boolean =
            size > MAX_CACHE_ENTRIES
    }

    /** Returns normalized waveform bars, or `null` when the file cannot be decoded. */
    fun analyze(path: String): List<Float>? {
        val file = File(path)
        if (!file.isFile) return null
        val key = "$path|${file.length()}|${file.lastModified()}"
        synchronized(cache) { cache[key]?.let { return it } }
        val bars = runCatching { decodeAmplitudes(path) }.getOrNull()
        if (bars.isNullOrEmpty()) return null
        synchronized(cache) { cache[key] = bars }
        return bars
    }

    private fun decodeAmplitudes(path: String): List<Float>? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(path)
            var trackIndex = -1
            var mime: String? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val candidate = format.getString(MediaFormat.KEY_MIME)
                if (candidate?.startsWith("audio/") == true) {
                    trackIndex = i
                    mime = candidate
                    break
                }
            }
            if (trackIndex < 0 || mime == null) return null
            extractor.selectTrack(trackIndex)
            val decoder = MediaCodec.createDecoderByType(mime)
            codec = decoder
            decoder.configure(extractor.getTrackFormat(trackIndex), null, null, 0)
            decoder.start()

            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var windowSampleTarget = 0
            var windowSumSquares = 0.0
            var windowSampleCount = 0
            var sampleRate = 44_100
            var channels = 1
            val windows = ArrayList<Float>()

            fun finishWindow() {
                if (windowSampleCount > 0) {
                    windows.add(sqrt(windowSumSquares / windowSampleCount).toFloat())
                    windowSumSquares = 0.0
                    windowSampleCount = 0
                }
            }

            var iterations = 0
            while (!outputDone && iterations++ < MAX_LOOP_ITERATIONS) {
                if (!inputDone) {
                    val inputIndex = decoder.dequeueInputBuffer(10_000L)
                    if (inputIndex >= 0) {
                        val inputBuffer = decoder.getInputBuffer(inputIndex)
                        if (inputBuffer == null) {
                            inputDone = true
                        } else {
                            val sampleSize = extractor.readSampleData(inputBuffer, 0)
                            if (sampleSize < 0) {
                                decoder.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    0,
                                    0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                decoder.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    sampleSize,
                                    extractor.sampleTime,
                                    0
                                )
                                extractor.advance()
                            }
                        }
                    }
                }
                when (val outputIndex = decoder.dequeueOutputBuffer(info, 10_000L)) {
                    MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outputFormat = decoder.outputFormat
                        sampleRate = outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            .coerceAtLeast(1)
                        channels = if (outputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        } else {
                            1
                        }
                        windowSampleTarget = (
                            sampleRate.toLong() * channels * WINDOW_MS / 1000L
                            ).toInt().coerceAtLeast(1)
                    }
                    else -> if (outputIndex >= 0) {
                        if (info.size > 0) {
                            val outputBuffer = decoder.getOutputBuffer(outputIndex)
                            if (outputBuffer != null) {
                                if (windowSampleTarget <= 0) {
                                    windowSampleTarget = (
                                        sampleRate.toLong() * channels * WINDOW_MS / 1000L
                                        ).toInt().coerceAtLeast(1)
                                }
                                outputBuffer.position(info.offset)
                                outputBuffer.limit(info.offset + info.size)
                                while (outputBuffer.remaining() >= 2) {
                                    val low = outputBuffer.get().toInt() and 0xFF
                                    val high = outputBuffer.get().toInt() shl 8
                                    val sample = ((high or low).toShort().toFloat()) / 32_768f
                                    windowSumSquares += (sample * sample).toDouble()
                                    windowSampleCount++
                                    if (windowSampleCount >= windowSampleTarget) finishWindow()
                                }
                            }
                        }
                        val eos = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                        decoder.releaseOutputBuffer(outputIndex, false)
                        if (eos) outputDone = true
                    }
                }
            }
            finishWindow()
            if (windows.isEmpty()) return null
            return waveformBarsFromBuckets(windows, AUDIO_WAVEFORM_BAR_COUNT)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
