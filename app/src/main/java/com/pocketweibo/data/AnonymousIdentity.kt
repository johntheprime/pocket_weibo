package com.pocketweibo.data

import com.pocketweibo.data.backup.AvatarCatalog
import com.pocketweibo.data.local.entity.IdentityEntity

/**
 * F-132: the single constant account used by zen mode. The stored name is a sentinel so the
 * visible label stays localized in every surface (posts, comments, exports and backups).
 */
object AnonymousIdentity {
    const val NAME_KEY = "__pocket_weibo_anonymous__"

    fun entity(): IdentityEntity = IdentityEntity(
        name = NAME_KEY,
        avatarResName = AvatarCatalog.UNKNOWN_RES,
        isActive = false,
    )

    fun isAnonymous(name: String?): Boolean = name == NAME_KEY

    /** User-managed identities only; the zen posting sentinel is never a selectable profile. */
    fun visibleUserIdentities(all: List<IdentityEntity>): List<IdentityEntity> =
        all.filterNot { isAnonymous(it.name) }
}
