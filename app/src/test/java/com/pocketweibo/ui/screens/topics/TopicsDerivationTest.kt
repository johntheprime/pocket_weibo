package com.pocketweibo.ui.screens.topics

import com.pocketweibo.data.local.dao.PostWithIdentity
import org.junit.Assert.assertEquals
import org.junit.Test

/** Topic derivation with manual merges: the merged-away topic disappears, the target survives. */
class TopicsDerivationTest {

    private fun post(id: Long, content: String) = PostWithIdentity(
        id = id,
        identityId = 1L,
        identityName = "A",
        identityAvatarResName = null,
        identityCustomAvatarUri = null,
        content = content,
        imageUris = "",
        audioPath = "",
        extrasJson = "",
        createdAt = id,
        likeCount = 0,
        commentCount = 0,
        isLiked = false
    )

    @Test
    fun mergedTargetKeepsItsOwnNameAndSourceDisappears() {
        val topics = deriveTopics(
            posts = listOf(post(1, "#alpha #gamma"), post(2, "#alpha"), post(3, "#alpha")),
            aliases = mapOf("alpha" to "gamma"),
            exclusions = emptySet()
        )

        assertEquals(1, topics.size)
        val topic = topics.single()
        assertEquals("gamma", topic.key)
        assertEquals("gamma", topic.displayName)
        assertEquals(3, topic.postCount)
        assertEquals(setOf("gamma", "alpha"), topic.sourceKeys)
    }

    @Test
    fun mergedTargetKeepsAuthorCapitalization() {
        val topics = deriveTopics(
            posts = listOf(post(1, "#alpha #Gamma"), post(2, "#alpha")),
            aliases = mapOf("alpha" to "gamma"),
            exclusions = emptySet()
        )

        assertEquals("Gamma", topics.single().displayName)
    }

    @Test
    fun unmergedSpellingsStillUseMostFrequentForm() {
        val topics = deriveTopics(
            posts = listOf(post(1, "#AI"), post(2, "#AI"), post(3, "#ai")),
            aliases = emptyMap(),
            exclusions = emptySet()
        )

        assertEquals(listOf("AI"), topics.map { it.displayName })
    }

    @Test
    fun unmergingSplitsTopicsBackOut() {
        val posts = listOf(post(1, "#alpha #gamma"), post(2, "#alpha"))

        val merged = deriveTopics(posts, mapOf("alpha" to "gamma"), emptySet())
        assertEquals(listOf("gamma"), merged.map { it.key })

        val split = deriveTopics(posts, emptyMap(), emptySet())
        assertEquals(setOf("alpha", "gamma"), split.map { it.key }.toSet())
    }

    @Test
    fun mergedChainResolvesToTheFinalTargetName() {
        val topics = deriveTopics(
            posts = listOf(post(1, "#a #c"), post(2, "#b")),
            aliases = mapOf("a" to "b", "b" to "c"),
            exclusions = emptySet()
        )

        val topic = topics.single()
        assertEquals("c", topic.key)
        assertEquals("c", topic.displayName)
        assertEquals(2, topic.postCount)
    }
}
