package com.pocketweibo.ui.util

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/** Default number of recent hashtag chips shown in the post composer. */
const val RECENT_HASHTAGS_LIMIT = 10

/** Two blank lines between existing body text and the inserted hashtag: `\n\n\n`. */
private const val TWO_BLANK_LINES = "\n\n\n"

/**
 * Derives recently used hashtags from existing post bodies (`createdAt` to `content` pairs).
 * Most recent usage wins regardless of the input list order (so pinned posts never outrank newer
 * ones). Duplicate spellings / merged aliases collapse to one canonical [TopicTag] whose
 * `displayName` is the spelling used most recently.
 */
fun deriveRecentHashtags(
    posts: List<Pair<Long, String>>,
    aliases: Map<String, String> = emptyMap(),
    limit: Int = RECENT_HASHTAGS_LIMIT
): List<TopicTag> {
    if (limit <= 0 || posts.isEmpty()) return emptyList()
    val seenKeys = mutableSetOf<String>()
    val result = mutableListOf<TopicTag>()
    for ((_, content) in posts.sortedByDescending { it.first }) {
        for (tag in extractTopicTags(content)) {
            val canonicalKey = resolveTopicKey(tag.key, aliases)
            if (isReservedTopicKey(canonicalKey) || !seenKeys.add(canonicalKey)) continue
            result.add(TopicTag(displayName = tag.displayName, key = canonicalKey))
            if (result.size >= limit) return result
        }
    }
    return result
}

/**
 * Inserts a picked hashtag into the composer draft using the project's `#Name ` syntax:
 * - When the cursor is at the post's ending position, 2 empty lines are added after the current
 *   input and the hashtag follows them.
 * - When the cursor is inside the text (not the post ending position), 2 empty lines are added at
 *   the end of the whole post and the hashtag follows them, so a tag never splits a sentence.
 * - When the draft already ends with a hashtag, the new hashtag is appended after a single space
 *   so picking several tags in a row keeps them grouped on one line without blank lines between.
 * A blank draft gets just the hashtag with no leading blank lines. The cursor lands after a
 * trailing space so typing or picking another tag never merges into this tag. Respects
 * [COMPOSE_MAX_CHARS].
 */
fun insertComposeHashtag(content: TextFieldValue, tagDisplayName: String): TextFieldValue {
    val name = stripTopicPrefix(tagDisplayName)
    if (name.isBlank()) return content
    val token = "#$name "
    val body = content.text.trimEnd('\n').trimEnd()
    val endsWithHashtag = extractTopicLinks(body).lastOrNull()?.end == body.length
    val prefix = when {
        body.isEmpty() -> ""
        endsWithHashtag -> "$body "
        else -> body + TWO_BLANK_LINES
    }
    val newText = clipComposeText(prefix + token)
    val cursor = (prefix.length + token.length).coerceAtMost(newText.length)
    return TextFieldValue(text = newText, selection = TextRange(cursor))
}
