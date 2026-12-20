package com.pocketweibo.ui.util

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pocketweibo.R
import com.pocketweibo.data.AnonymousIdentity

fun Context.identityDisplayName(name: String?): String = when {
    AnonymousIdentity.isAnonymous(name) -> getString(R.string.anonymous_identity_name)
    name.isNullOrBlank() -> getString(R.string.deleted_identity_label)
    else -> name
}

@Composable
fun identityDisplayName(name: String?): String = when {
    AnonymousIdentity.isAnonymous(name) -> stringResource(R.string.anonymous_identity_name)
    name.isNullOrBlank() -> stringResource(R.string.deleted_identity_label)
    else -> name
}
