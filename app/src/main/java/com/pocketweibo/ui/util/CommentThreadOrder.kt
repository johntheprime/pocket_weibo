package com.pocketweibo.ui.util

import com.pocketweibo.data.local.dao.CommentWithIdentity

/**
 * Orders a post's comments as a readable thread: root comments newest first (matching the existing
 * feed/detail order), with each root's replies directly below it in creation order, and replies of
 * replies below their parent so a replied comment is always shown after the comment it answered.
 * All replies under a root are grouped directly below it in creation order, which also keeps
 * inline `@<name>` references pointing to earlier rows. A parent missing from the list (deleted or
 * hidden) makes its children behave as roots.
 */
internal fun orderCommentsAsThread(comments: List<CommentWithIdentity>): List<CommentWithIdentity> {
    val byId = comments.associateBy { it.id }
    val children = mutableMapOf<Long, MutableList<CommentWithIdentity>>()
    val roots = mutableListOf<CommentWithIdentity>()
    comments.forEach { comment ->
        val parentId = comment.replyingToCommentId
        if (parentId != null && byId.containsKey(parentId)) {
            children.getOrPut(parentId) { mutableListOf() }.add(comment)
        } else {
            roots.add(comment)
        }
    }
    val visited = mutableSetOf<Long>()
    fun collectDescendants(parentId: Long, out: MutableList<CommentWithIdentity>) {
        if (!visited.add(parentId)) return
        children[parentId].orEmpty().forEach { child ->
            out.add(child)
            collectDescendants(child.id, out)
        }
    }
    return roots
        .sortedWith(compareByDescending<CommentWithIdentity> { it.createdAt }.thenByDescending { it.id })
        .flatMap { root ->
            val descendants = mutableListOf<CommentWithIdentity>()
            collectDescendants(root.id, descendants)
            listOf(root) + descendants.sortedWith(
                compareBy<CommentWithIdentity> { it.createdAt }.thenBy { it.id }
            )
        }
}
