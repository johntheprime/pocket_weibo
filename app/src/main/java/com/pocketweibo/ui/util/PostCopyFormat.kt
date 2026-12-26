package com.pocketweibo.ui.util

/**
 * Formats the post body followed by its comments for a clipboard copy:
 * post text first, then numbered comment bodies (`1. ...`) separated by blank lines.
 * Blank parts are omitted so an image-only post does not start with an empty gap.
 */
fun formatPostAndCommentsForCopy(postBody: String, comments: List<String>): String {
    val numbered = comments
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapIndexed { index, line -> "${index + 1}. $line" }
        .joinToString(separator = "\n\n")
    return listOf(postBody.trim(), numbered)
        .filter { it.isNotEmpty() }
        .joinToString(separator = "\n\n")
}
