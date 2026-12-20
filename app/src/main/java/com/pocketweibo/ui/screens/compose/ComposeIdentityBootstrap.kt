package com.pocketweibo.ui.screens.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.data.AnonymousIdentity
import com.pocketweibo.data.local.entity.IdentityEntity
import kotlinx.coroutines.launch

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
    LaunchedEffect(zenAnonymous, anonymousIdentity) {
        if (zenAnonymous && anonymousIdentity == null) {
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
