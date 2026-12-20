package com.pocketweibo.ui.screens.identity

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.local.entity.Gender
import com.pocketweibo.data.local.entity.IdentityEntity

/**
 * Detail-view information card. The identity's name is shown as the hero heading above, so the
 * card lists only the secondary profile fields that are set.
 */
internal fun LazyListScope.identityDetailInfoItems(
    i: IdentityEntity
) {
    item {
        val rows = buildList {
            if (i.nationality.isNotEmpty()) {
                add(stringResource(R.string.identity_label_region) to i.nationality)
            }
            add(stringResource(R.string.identity_label_gender) to genderLabel(i.gender))
            if (i.occupation.isNotEmpty()) {
                add(stringResource(R.string.identity_label_job) to i.occupation)
            }
            if (i.birthYear != null) {
                val years = if (i.deathYear != null) {
                    "${i.birthYear} - ${i.deathYear}"
                } else {
                    "${i.birthYear} - "
                }
                add(stringResource(R.string.identity_label_years) to years)
            }
            if (i.motto.isNotEmpty()) {
                add(stringResource(R.string.identity_label_motto) to i.motto)
            }
            if (i.famousWork.isNotEmpty()) {
                add(stringResource(R.string.identity_label_work) to i.famousWork)
            }
            if (i.bio.isNotEmpty()) {
                add(stringResource(R.string.identity_label_bio) to i.bio)
            }
        }
        if (rows.isNotEmpty()) {
            DetailInfoCard(rows)
        }
    }
}

@Composable
internal fun genderLabel(gender: Gender): String = stringResource(
    when (gender) {
        Gender.MALE -> R.string.gender_male
        Gender.FEMALE -> R.string.gender_female
        Gender.OTHER -> R.string.gender_other
    }
)

@Composable
private fun DetailInfoCard(rows: List<Pair<String, String>>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            rows.forEachIndexed { index, (label, value) ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = value,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
                if (index < rows.lastIndex) {
                    Divider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                        thickness = 0.5.dp
                    )
                }
            }
        }
    }
}

/**
 * BUG-004: year fields accept an optional leading minus (BC years such as -551) plus up to 4 digits.
 * Internal so it can be unit-tested.
 */
internal fun signedYearInput(raw: String): String {
    val trimmed = raw.trim()
    val negative = trimmed.startsWith("-") || trimmed.startsWith("\u2212")
    val digits = trimmed.filter { it.isDigit() }.take(4)
    return if (negative) "-$digits" else digits
}
