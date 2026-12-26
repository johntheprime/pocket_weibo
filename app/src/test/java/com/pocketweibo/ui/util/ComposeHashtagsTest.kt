package com.pocketweibo.ui.util

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ComposeHashtagsTest {

    @Test
    fun `recent hashtags follow usage time not input or pinned order`() {
        // Input mimics repository order: pinned older post first, then newest.
        val posts = listOf(
            100L to "旧置顶 #Pinned #生活",
            500L to "最新 #AI #生活",
            300L to "中间 #旅行"
        )
        val tags = deriveRecentHashtags(posts)
        assertEquals(listOf("AI", "生活", "旅行", "Pinned"), tags.map { it.displayName })
    }

    @Test
    fun `recent hashtags dedupe aliases case and reserved todo and respect limit`() {
        val posts = listOf(
            10L to "#todo #TODO #Alpha",
            20L to "#AI",
            30L to "#ai #Beta",
            40L to "#Gamma"
        )
        val aliases = mapOf("ai" to "alpha")
        val tags = deriveRecentHashtags(posts, aliases = aliases)
        // Most recent spelling of canonical alpha ("ai" at t=30) beats "AI" at t=20 and "Alpha" at t=10.
        assertEquals(listOf("Gamma", "ai", "Beta"), tags.map { it.displayName })
        assertEquals(listOf("gamma", "alpha", "beta"), tags.map { it.key })
        val limited = deriveRecentHashtags(posts, aliases = aliases, limit = 2)
        assertEquals(listOf("Gamma", "ai"), limited.map { it.displayName })
        assertTrue(deriveRecentHashtags(posts, limit = 0).isEmpty())
    }

    @Test
    fun `cursor at post end appends two blank lines after current input then hashtag`() {
        val result = insertComposeHashtag(
            TextFieldValue("今天去公园", selection = TextRange(5)),
            "日常"
        )
        assertEquals("今天去公园\n\n\n#日常 ", result.text)
        assertEquals(result.text.length, result.selection.end)
    }

    @Test
    fun `consecutive hashtags stay grouped with a single space and no blank lines`() {
        val first = insertComposeHashtag(
            TextFieldValue("今天去公园", selection = TextRange(5)),
            "日常"
        )
        val second = insertComposeHashtag(first, "生活")
        assertEquals("今天去公园\n\n\n#日常 #生活 ", second.text)
        assertEquals(second.text.length, second.selection.end)

        val third = insertComposeHashtag(second, "#旅行")
        assertEquals("今天去公园\n\n\n#日常 #生活 #旅行 ", third.text)
        assertEquals(third.text.length, third.selection.end)

        // Consecutive tags on an otherwise blank draft also use single spaces.
        val blankFirst = insertComposeHashtag(TextFieldValue(""), "日常")
        val blankSecond = insertComposeHashtag(blankFirst, "生活")
        assertEquals("#日常 #生活 ", blankSecond.text)
    }

    @Test
    fun `cursor inside post appends tag at end of whole post instead of mid sentence`() {
        val text = "前半句后半句"
        val result = insertComposeHashtag(
            TextFieldValue(text, selection = TextRange(3)),
            "#话题 "
        )
        assertEquals("前半句后半句\n\n\n#话题 ", result.text)
        assertEquals(result.text.length, result.selection.end)
        // Original text stays contiguous and unbroken.
        assertTrue(result.text.startsWith("前半句后半句\n\n\n"))
    }

    @Test
    fun `empty or newline-only draft gets hashtag without leading blank lines`() {
        assertEquals("#日常 ", insertComposeHashtag(TextFieldValue(""), "日常").text)
        assertEquals("#日常 ", insertComposeHashtag(TextFieldValue("\n\n"), "日常").text)
    }

    @Test
    fun `existing trailing newlines do not stack extra blank lines and result stays within limit`() {
        val withNewlines = insertComposeHashtag(TextFieldValue("正文\n\n"), "标签")
        assertEquals("正文\n\n\n#标签 ", withNewlines.text)

        val longDraft = "字".repeat(COMPOSE_MAX_CHARS - 2)
        val clipped = insertComposeHashtag(TextFieldValue(longDraft, TextRange(longDraft.length)), "超长话题标签")
        assertEquals(COMPOSE_MAX_CHARS, clipped.text.length)
        assertEquals(clipped.text.length, clipped.selection.end)
        assertEquals(longDraft.take(COMPOSE_MAX_CHARS - 2), clipped.text.take(COMPOSE_MAX_CHARS - 2))
    }

    @Test
    fun `blank tag name leaves draft unchanged`() {
        val original = TextFieldValue("正文", TextRange(2))
        assertEquals(original, insertComposeHashtag(original, "  # "))
    }
}
