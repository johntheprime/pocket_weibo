package com.pocketweibo.ui.screens.identity

import androidx.compose.foundation.lazy.LazyListScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.data.local.entity.Gender
import com.pocketweibo.data.local.entity.IdentityEntity
import com.pocketweibo.ui.components.Avatar
import com.pocketweibo.ui.components.PocketDropdownMenu
import com.pocketweibo.ui.components.PocketMenuItem
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.theme.Background
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.GrayLight
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.WeiboOrange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun LazyListScope.identityDetailInfoItems(
    i: IdentityEntity,
    onEdit: () -> Unit
) {
        item {
            DetailItem(label = stringResource(R.string.identity_label_name), value = i.name)
        }
        if (i.nationality.isNotEmpty()) {
            item {
                DetailItem(
                    label = stringResource(R.string.identity_label_region),
                    value = i.nationality
                )
            }
        }
        item {
            DetailItem(
                label = stringResource(R.string.identity_label_gender),
                value = genderLabel(i.gender)
            )
        }
        if (i.occupation.isNotEmpty()) {
            item {
                DetailItem(
                    label = stringResource(R.string.identity_label_job),
                    value = i.occupation
                )
            }
        }
        if (i.birthYear != null) {
            val years = if (i.deathYear != null) {
                "${i.birthYear} - ${i.deathYear}"
            } else {
                "${i.birthYear} - "
            }
            item {
                DetailItem(
                    label = stringResource(R.string.identity_label_years),
                    value = years
                )
            }
        }
        if (i.motto.isNotEmpty()) {
            item {
                DetailItem(
                    label = stringResource(R.string.identity_label_motto),
                    value = i.motto
                )
            }
        }
        if (i.famousWork.isNotEmpty()) {
            item {
                DetailItem(
                    label = stringResource(R.string.identity_label_work),
                    value = i.famousWork
                )
            }
        }
        if (i.bio.isNotEmpty()) {
            item {
                DetailItem(
                    label = stringResource(R.string.identity_label_bio),
                    value = i.bio
                )
            }
        }
        
        item {
            Button(
                onClick = { onEdit() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WeiboOrange
                )
            ) {
                Text(stringResource(R.string.identity_edit))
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
internal fun EditField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    minLines: Int = 1
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = GrayMiddle,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = GrayLight) },
            modifier = Modifier.fillMaxWidth(),
            minLines = minLines,
            shape = RoundedCornerShape(8.dp)
        )
    }
}

@Composable
private fun DetailItem(label: String, value: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = com.pocketweibo.ui.theme.PocketTheme.colors.surface
    ) {
        Column(
            modifier = Modifier.padding(16.dp, 12.dp)
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                color = GrayMiddle
            )
            Text(
                text = value,
                fontSize = 15.sp,
                color = GrayDark,
                modifier = Modifier.padding(top = 4.dp)
            )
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
