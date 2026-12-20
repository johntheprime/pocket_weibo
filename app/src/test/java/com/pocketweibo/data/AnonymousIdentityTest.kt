package com.pocketweibo.data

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
}
