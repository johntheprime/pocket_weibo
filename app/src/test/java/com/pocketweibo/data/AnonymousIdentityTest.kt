package com.pocketweibo.data

import com.pocketweibo.data.local.entity.IdentityEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnonymousIdentityTest {

    @Test
    fun constantIdentityUsesSentinelNameAndUnknownAvatar() {
        val identity = AnonymousIdentity.entity()
        assertEquals(AnonymousIdentity.NAME_KEY, identity.name)
        assertEquals("avatar_unknown", identity.avatarResName)
        assertEquals(0L, identity.id)
        assertFalse(identity.isActive)
    }

    @Test
    fun sentinelRecognitionIsStrict() {
        assertTrue(AnonymousIdentity.isAnonymous(AnonymousIdentity.NAME_KEY))
        assertFalse(AnonymousIdentity.isAnonymous("Anonymous"))
        assertFalse(AnonymousIdentity.isAnonymous(null))
        assertFalse(AnonymousIdentity.isAnonymous(""))
    }

    @Test
    fun visibleUserIdentitiesExcludesOnlyTheSentinel() {
        val anon = AnonymousIdentity.entity().copy(id = 47L, isActive = true)
        val alice = IdentityEntity(id = 1L, name = "Alice")
        val bob = IdentityEntity(id = 2L, name = "Bob")
        assertEquals(listOf(alice, bob), AnonymousIdentity.visibleUserIdentities(listOf(anon, alice, bob)))
        assertEquals(emptyList<IdentityEntity>(), AnonymousIdentity.visibleUserIdentities(listOf(anon)))
    }
}
