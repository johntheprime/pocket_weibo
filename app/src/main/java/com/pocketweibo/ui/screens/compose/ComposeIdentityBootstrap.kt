package com.pocketweibo.ui.screens.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.data.AnonymousIdentity
import com.pocketweibo.data.local.entity.IdentityEntity
import kotlinx.coroutines.launch

/**
 * Resolves the author of a new post. An explicit user selection wins, then the active user
 * identity; when neither exists (or the selected identity was deleted), the constant anonymous
 * account is used so composing is never blocked by a missing identity. Never returns the sentinel
 * as a "selected" user identity — that only happens through [zenAnonymous] or the fallback.
 */
internal fun resolveComposeAuthorIdentity(
    identities: List<IdentityEntity>,
    zenAnonymous: Boolean,
    selectedIdentityId: Long?,
    activeIdentity: IdentityEntity?,
): IdentityEntity? {
    val anonymous = identities.firstOrNull { AnonymousIdentity.isAnonymous(it.name) }
    if (zenAnonymous) return anonymous
    val selected = identities.find { it.id == selectedIdentityId }
        ?.takeIf { !AnonymousIdentity.isAnonymous(it.name) }
    if (selected != null) return selected
    val active = activeIdentity?.takeIf { !AnonymousIdentity.isAnonymous(it.name) }
    if (active != null) return active
    return anonymous
}

/** F-132: keeps zen mode bound to the constant anonymous posting identity. */
@Composable
internal fun ComposeIdentityBootstrap(
    app: PocketWeiboApp,
    zenAnonymous: Boolean,
    identities: List<IdentityEntity>,
    activeIdentity: IdentityEntity?,
    selectedIdentityId: Long?,
    onSelectedIdentityIdChange: (Long) -> Unit,
) {
    val anonymousIdentity = identities.firstOrNull { AnonymousIdentity.isAnonymous(it.name) }
    // The anonymous account is also the fallback author when no user identity exists, so keep it
    // bootstrapped even outside zen mode (idempotent, guarded by a mutex in the repository).
    LaunchedEffect(anonymousIdentity) {
        if (anonymousIdentity == null) {
            launch { app.repository.ensureAnonymousIdentity() }
        }
    }
    LaunchedEffect(zenAnonymous, activeIdentity, identities) {
        if (zenAnonymous) {
            val anon = identities.firstOrNull { AnonymousIdentity.isAnonymous(it.name) }
            if (anon != null && selectedIdentityId != anon.id) {
                onSelectedIdentityIdChange(anon.id)
            }
        } else if (selectedIdentityId == null && activeIdentity != null) {
            onSelectedIdentityIdChange(activeIdentity.id)
        }
    }
}
