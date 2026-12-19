package com.pocketweibo.ui.screens.identity

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.local.entity.Gender
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.WeiboOrange

internal fun LazyListScope.identityEditFormItems(
    name: String,
    onNameChange: (String) -> Unit,
    nationality: String,
    onNationalityChange: (String) -> Unit,
    occupation: String,
    onOccupationChange: (String) -> Unit,
    gender: Gender,
    onGenderChange: (Gender) -> Unit,
    birthYear: String,
    onBirthYearChange: (String) -> Unit,
    deathYear: String,
    onDeathYearChange: (String) -> Unit,
    motto: String,
    onMottoChange: (String) -> Unit,
    famousWork: String,
    onFamousWorkChange: (String) -> Unit,
    bio: String,
    onBioChange: (String) -> Unit
) {
    item {
        EditField(
            label = stringResource(R.string.identity_label_name),
            value = name,
            onValueChange = onNameChange,
            placeholder = stringResource(R.string.identity_ph_name)
        )
    }

    item {
        EditField(
            label = stringResource(R.string.identity_label_region),
            value = nationality,
            onValueChange = onNationalityChange,
            placeholder = stringResource(R.string.identity_ph_region)
        )
    }

    item {
        EditField(
            label = stringResource(R.string.identity_label_job),
            value = occupation,
            onValueChange = onOccupationChange,
            placeholder = stringResource(R.string.identity_ph_job)
        )
    }

    item {
        Text(
            text = stringResource(R.string.identity_label_gender),
            fontSize = 14.sp,
            color = GrayMiddle,
            modifier = Modifier.padding(16.dp, 16.dp, 16.dp, 8.dp)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            color = com.pocketweibo.ui.theme.PocketTheme.colors.surface,
            shape = RoundedCornerShape(8.dp)
        ) {
            Row(
                modifier = Modifier.padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Gender.entries.forEach { g ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onGenderChange(g) }
                    ) {
                        RadioButton(
                            selected = gender == g,
                            onClick = { onGenderChange(g) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = WeiboOrange
                            )
                        )
                        Text(
                            text = genderLabel(g),
                            fontSize = 14.sp,
                            color = GrayDark
                        )
                    }
                }
            }
        }
    }

    item {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = birthYear,
                onValueChange = onBirthYearChange,
                label = { Text(stringResource(R.string.identity_label_birth)) },
                placeholder = { Text(stringResource(R.string.identity_ph_birth)) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = deathYear,
                onValueChange = onDeathYearChange,
                label = { Text(stringResource(R.string.identity_label_death)) },
                placeholder = { Text(stringResource(R.string.identity_ph_death)) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
    }

    item {
        EditField(
            label = stringResource(R.string.identity_label_motto),
            value = motto,
            onValueChange = onMottoChange,
            placeholder = stringResource(R.string.identity_ph_motto)
        )
    }

    item {
        EditField(
            label = stringResource(R.string.identity_label_work),
            value = famousWork,
            onValueChange = onFamousWorkChange,
            placeholder = stringResource(R.string.identity_ph_work)
        )
    }

    item {
        EditField(
            label = stringResource(R.string.identity_label_bio),
            value = bio,
            onValueChange = onBioChange,
            placeholder = stringResource(R.string.identity_ph_bio),
            minLines = 3
        )
    }
}
