package com.pocketweibo.ui.screens.identity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.local.entity.Gender

internal fun LazyListScope.identityEditFormItems(
    name: String,
    onNameChange: (String) -> Unit,
    nameError: Boolean,
    onNameBlur: () -> Unit,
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
        IdentitySectionHeader(stringResource(R.string.identity_section_basic))
    }

    item {
        val cardShape = RoundedCornerShape(16.dp)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IdentityTextField(
                    label = stringResource(R.string.identity_label_name_required),
                    value = name,
                    onValueChange = onNameChange,
                    placeholder = stringResource(R.string.identity_ph_name),
                    isError = nameError,
                    supportingText = if (nameError) {
                        stringResource(R.string.identity_name_required_error)
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    onFocusLost = onNameBlur
                )

                Column {
                    Text(
                        text = stringResource(R.string.identity_label_gender),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Gender.entries.forEach { option ->
                            val selected = gender == option
                            val shape = RoundedCornerShape(12.dp)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(shape)
                                    .selectable(
                                        selected = selected,
                                        role = Role.RadioButton,
                                        onClick = { onGenderChange(option) }
                                    ),
                                shape = shape,
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                contentColor = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = genderLabel(option),
                                        fontSize = 14.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold
                                        else FontWeight.Normal,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                IdentityTextField(
                    label = stringResource(R.string.identity_label_region),
                    value = nationality,
                    onValueChange = onNationalityChange,
                    placeholder = stringResource(R.string.identity_ph_region),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )

                IdentityTextField(
                    label = stringResource(R.string.identity_label_job),
                    value = occupation,
                    onValueChange = onOccupationChange,
                    placeholder = stringResource(R.string.identity_ph_job),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IdentityTextField(
                        label = stringResource(R.string.identity_label_birth),
                        value = birthYear,
                        onValueChange = onBirthYearChange,
                        placeholder = stringResource(R.string.identity_ph_birth),
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                    )
                    IdentityTextField(
                        label = stringResource(R.string.identity_label_death),
                        value = deathYear,
                        onValueChange = onDeathYearChange,
                        placeholder = stringResource(R.string.identity_ph_death),
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                    )
                }
            }
        }
    }

    item {
        IdentitySectionHeader(stringResource(R.string.identity_section_about))
    }

    item {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IdentityTextField(
                    label = stringResource(R.string.identity_label_motto),
                    value = motto,
                    onValueChange = onMottoChange,
                    placeholder = stringResource(R.string.identity_ph_motto),
                    singleLine = false,
                    maxLines = 3
                )
                IdentityTextField(
                    label = stringResource(R.string.identity_label_work),
                    value = famousWork,
                    onValueChange = onFamousWorkChange,
                    placeholder = stringResource(R.string.identity_ph_work),
                    singleLine = false,
                    maxLines = 3
                )
                IdentityTextField(
                    label = stringResource(R.string.identity_label_bio),
                    value = bio,
                    onValueChange = onBioChange,
                    placeholder = stringResource(R.string.identity_ph_bio),
                    singleLine = false,
                    minLines = 3,
                    maxLines = 8
                )
            }
        }
    }
}

@Composable
private fun IdentitySectionHeader(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

@Composable
private fun IdentityTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    isError: Boolean = false,
    supportingText: String? = null,
    onFocusLost: (() -> Unit)? = null
) {
    var hadFocus by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { state ->
                if (state.isFocused) {
                    hadFocus = true
                } else if (hadFocus) {
                    hadFocus = false
                    onFocusLost?.invoke()
                }
            },
        label = { Text(text = label) },
        placeholder = { Text(text = placeholder) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else minLines,
        maxLines = if (singleLine) 1 else maxLines,
        isError = isError,
        supportingText = supportingText?.let { { Text(text = it) } },
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = keyboardOptions
    )
}
