package com.pocketweibo.ui.screens.compose

import com.pocketweibo.data.AnonymousIdentity
import com.pocketweibo.data.local.entity.IdentityEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ComposeIdentityResolutionTest {

    private val anonymous = AnonymousIdentity.entity().copy(id = 47L)
    private val alice = IdentityEntity(id = 1L, name = "Alice", isActive = true)
    private val bob = IdentityEntity(id = 2L, name = "Bob")
    private val all = listOf(alice, bob, anonymous)

    @Test
    fun zenAnonymousUsesSentinelRegardlessOfSelection() {
        assertEquals(
            anonymous,
            resolveComposeAuthorIdentity(
                identities = all,
                zenAnonymous = true,
                selectedIdentityId = alice.id,
                activeIdentity = alice,
            )
        )
    }

    @Test
    fun explicitUserSelectionWinsOverActiveIdentity() {
        assertEquals(
            bob,
            resolveComposeAuthorIdentity(
                identities = all,
                zenAnonymous = false,
                selectedIdentityId = bob.id,
                activeIdentity = alice,
            )
        )
    }

    @Test
    fun activeUserIdentityUsedWhenNothingSelected() {
        assertEquals(
            alice,
            resolveComposeAuthorIdentity(
                identities = all,
                zenAnonymous = false,
                selectedIdentityId = null,
                activeIdentity = alice,
            )
        )
    }

    @Test
    fun fallsBackToAnonymousWhenNoSelectedOrActiveIdentity() {
        assertEquals(
            anonymous,
            resolveComposeAuthorIdentity(
                identities = listOf(anonymous),
                zenAnonymous = false,
                selectedIdentityId = null,
                activeIdentity = null,
            )
        )
    }

    @Test
    fun staleSelectedIdentityFallsBackToAnonymousWhenNoActiveIdentity() {
        assertEquals(
            anonymous,
            resolveComposeAuthorIdentity(
                identities = listOf(anonymous),
                zenAnonymous = false,
                selectedIdentityId = alice.id,
                activeIdentity = null,
            )
        )
    }

    @Test
    fun sentinelIsNeverTreatedAsExplicitUserSelection() {
        assertEquals(
            alice,
            resolveComposeAuthorIdentity(
                identities = all,
                zenAnonymous = false,
                selectedIdentityId = anonymous.id,
                activeIdentity = alice,
            )
        )
        assertEquals(
            anonymous,
            resolveComposeAuthorIdentity(
                identities = all,
                zenAnonymous = false,
                selectedIdentityId = anonymous.id,
                activeIdentity = null,
            )
        )
    }

    @Test
    fun emptyIdentitiesBeforeBootstrapReturnsNull() {
        assertNull(
            resolveComposeAuthorIdentity(
                identities = emptyList(),
                zenAnonymous = false,
                selectedIdentityId = null,
                activeIdentity = null,
            )
        )
    }
}
