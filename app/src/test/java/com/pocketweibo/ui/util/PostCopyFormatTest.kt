package com.pocketweibo.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test

class PostCopyFormatTest {

    @Test
    fun `post body is followed by numbered comments`() {
        val text = formatPostAndCommentsForCopy("正文内容", listOf("第一条", "第二条"))
        assertEquals("正文内容\n\n1. 第一条\n\n2. 第二条", text)
    }

    @Test
    fun `blank comment lines are skipped without numbering gaps`() {
        val text = formatPostAndCommentsForCopy("  正文\n", listOf(" 甲 ", "   ", "乙"))
        assertEquals("正文\n\n1. 甲\n\n2. 乙", text)
    }

    @Test
    fun `image only post without body copies just the comments`() {
        val text = formatPostAndCommentsForCopy("   ", listOf("甲", "乙"))
        assertEquals("1. 甲\n\n2. 乙", text)
    }
}
