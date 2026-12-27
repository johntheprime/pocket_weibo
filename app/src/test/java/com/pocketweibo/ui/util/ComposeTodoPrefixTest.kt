package com.pocketweibo.ui.util

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ComposeTodoPrefixTest {

    @Test
    fun emptyDraftGetsPrefixWithCursorAfterIt() {
        val result = insertComposeTodoPrefix(TextFieldValue("", selection = TextRange(0)))
        assertEquals("TODO: ", result.text)
        assertEquals(TextRange(COMPOSE_TODO_PREFIX.length), result.selection)
        assertTrue(isTodoMarked(result.text))
    }

    @Test
    fun cursorStaysAtSameRelativePosition() {
        val input = TextFieldValue("buy milk", selection = TextRange(4))
        val result = insertComposeTodoPrefix(input)
        assertEquals("TODO: buy milk", result.text)
        assertEquals(TextRange(4 + COMPOSE_TODO_PREFIX.length), result.selection)
    }

    @Test
    fun selectionRangeIsPreservedAndShifted() {
        val input = TextFieldValue("buy milk", selection = TextRange(2, 7))
        val result = insertComposeTodoPrefix(input)
        assertEquals("TODO: buy milk", result.text)
        assertEquals(TextRange(2 + COMPOSE_TODO_PREFIX.length, 7 + COMPOSE_TODO_PREFIX.length), result.selection)
    }

    @Test
    fun alreadyPrefixedDraftIsUnchanged() {
        val input = TextFieldValue("TODO: buy milk", selection = TextRange(3, 3))
        val result = insertComposeTodoPrefix(input)
        assertSame(input, result)
    }

    @Test
    fun maxLengthDraftIsClippedAndSelectionClamped() {
        val body = "a".repeat(COMPOSE_MAX_CHARS)
        val input = TextFieldValue(body, selection = TextRange(COMPOSE_MAX_CHARS))
        val result = insertComposeTodoPrefix(input)
        assertEquals(COMPOSE_MAX_CHARS, result.text.length)
        assertTrue(result.text.startsWith(COMPOSE_TODO_PREFIX))
        assertEquals(TextRange(COMPOSE_MAX_CHARS), result.selection)
    }
}
