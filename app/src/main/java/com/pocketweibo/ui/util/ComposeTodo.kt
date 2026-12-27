package com.pocketweibo.ui.util

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/** Prefix inserted by the composer's quick TODO shortcut; matches the TODO marker parser. */
const val COMPOSE_TODO_PREFIX = "TODO: "

/**
 * Inserts [COMPOSE_TODO_PREFIX] at the very start of the draft while keeping the cursor (or
 * selection) at the same position relative to the original text. If the draft already starts with
 * the prefix, returns [content] unchanged. Respects [COMPOSE_MAX_CHARS].
 */
fun insertComposeTodoPrefix(content: TextFieldValue): TextFieldValue {
    if (content.text.startsWith(COMPOSE_TODO_PREFIX)) return content
    val newText = clipComposeText(COMPOSE_TODO_PREFIX + content.text)
    val shift = COMPOSE_TODO_PREFIX.length
    val start = (content.selection.start + shift).coerceIn(0, newText.length)
    val end = (content.selection.end + shift).coerceIn(0, newText.length)
    return TextFieldValue(
        text = newText,
        selection = TextRange(minOf(start, end), maxOf(start, end))
    )
}
