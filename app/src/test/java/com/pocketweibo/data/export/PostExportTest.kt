package com.pocketweibo.data.export

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.pocketweibo.R
import com.pocketweibo.ui.util.formatExportCommentTime
import com.pocketweibo.ui.util.formatExportPostTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** F-089 / F-090: a single post can be rendered as PDF and PNG, with optional branding. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class PostExportTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    private fun samplePost(body: String = "这是一条微博正文，用于测试导出。") = PostExportData(
        author = "苏轼",
        time = "2026-12-16 20:00:00",
        body = body,
        images = emptyList(),
        comments = listOf(
            PostExportComment("李白", "2026-12-16 20:05:00", "好诗！"),
        ),
    )

    // PdfDocument is backed by native code and cannot be exercised under Robolectric;
    // PDF/print output is verified on a device. The PNG path shares the same layout ops.
    @Test
    fun labels_respectBrandingOptions() {
        val none = PostExport.labels(context, PostExportOptions(false, false))
        assertTrue(none.headerAppName == null)
        assertTrue(none.footerAppName == null)

        val both = PostExport.labels(context, PostExportOptions(true, true))
        assertTrue(both.headerAppName != null)
        assertTrue(both.footerAppName!!.contains(context.getString(R.string.app_name)))
    }

    @Test
    fun renderPng_writesPngSignature() {
        val labels = PostExport.labels(context, PostExportOptions(true, false))
        val bytes = PostExport.renderPng(labels, samplePost())
        val signature = byteArrayOf(
            0x89.toByte(), 0x50.toByte(), 0x4E.toByte(), 0x47.toByte(),
            0x0D.toByte(), 0x0A.toByte(), 0x1A.toByte(), 0x0A.toByte(),
        )
        assertTrue(bytes.size > signature.size)
        assertTrue(signature.contentEquals(bytes.copyOf(signature.size)))
    }

    @Test
    fun renderPng_honorsConfiguredResolution() {
        val labels = PostExport.labels(context, PostExportOptions(true, false))
        val standard = PostExport.renderPng(labels, samplePost(), PngResolution.STANDARD)
        val ultra = PostExport.renderPng(labels, samplePost(), PngResolution.ULTRA)
        assertEquals(1080, pngWidth(standard))
        assertEquals(2160, pngWidth(ultra))
    }

    @Test
    fun exportFileName_includesTimestampAndExtension() {
        val pdf = PostExport.exportFileName("pdf", 1_700_000_000_000L)
        val png = PostExport.exportFileName("png", 1_700_000_000_000L)
        assertTrue(Regex("pocket_weibo_post_\\d{8}_\\d{6}\\.pdf").matches(pdf))
        assertTrue(png.endsWith(".png"))
    }

    @Test
    fun pngResolution_parsesStorageAndDefaultsToUltra() {
        assertEquals(PngResolution.ULTRA, PngResolution.fromStorage(null))
        assertEquals(PngResolution.STANDARD, PngResolution.fromStorage("1080"))
        assertEquals(PngResolution.HIGH, PngResolution.fromStorage("1620"))
        assertEquals(PngResolution.ULTRA, PngResolution.fromStorage("bogus"))
    }

    @Test
    fun renderPng_hidingAuthorAndTimeShrinksLayout() {
        val labels = PostExport.labels(context, PostExportOptions(true, false))
        val full = PostExport.renderPng(labels, samplePost(), PngResolution.STANDARD)
        val hidden = PostExport.renderPng(
            labels,
            samplePost().copy(
                author = "",
                time = "",
                comments = listOf(PostExportComment("李白", "", "好诗！")),
            ),
            PngResolution.STANDARD,
        )
        assertTrue(pngHeight(hidden) < pngHeight(full))
    }

    @Test
    fun exportTimeFormat_parsesStorageAndDefaultsToFull() {
        assertEquals(ExportTimeFormat.FULL, ExportTimeFormat.fromStorage(null))
        assertEquals(ExportTimeFormat.FULL, ExportTimeFormat.fromStorage("bogus"))
        assertEquals(ExportTimeFormat.DATE_ONLY, ExportTimeFormat.fromStorage("date"))
        assertEquals(ExportTimeFormat.TIME_ONLY, ExportTimeFormat.fromStorage("time"))
        assertEquals(ExportTimeFormat.HIDDEN, ExportTimeFormat.fromStorage("hidden"))
    }

    @Test
    fun formatExportTime_respectsConfiguredFormat() {
        val ts = 1_700_000_000_000L
        val resources = context.resources
        assertEquals("", resources.formatExportPostTime(ts, ExportTimeFormat.HIDDEN))
        assertEquals("", resources.formatExportCommentTime(ts, ExportTimeFormat.HIDDEN))
        val dateOnly = resources.formatExportPostTime(ts, ExportTimeFormat.DATE_ONLY)
        val timeOnly = resources.formatExportPostTime(ts, ExportTimeFormat.TIME_ONLY)
        assertTrue(dateOnly.isNotBlank())
        assertTrue(timeOnly.isNotBlank())
        assertTrue(dateOnly != timeOnly)
    }

    private fun pngHeight(bytes: ByteArray): Int =
        ((bytes[20].toInt() and 0xFF) shl 24) or
            ((bytes[21].toInt() and 0xFF) shl 16) or
            ((bytes[22].toInt() and 0xFF) shl 8) or
            (bytes[23].toInt() and 0xFF)

    private fun pngWidth(bytes: ByteArray): Int =
        ((bytes[16].toInt() and 0xFF) shl 24) or
            ((bytes[17].toInt() and 0xFF) shl 16) or
            ((bytes[18].toInt() and 0xFF) shl 8) or
            (bytes[19].toInt() and 0xFF)
}
