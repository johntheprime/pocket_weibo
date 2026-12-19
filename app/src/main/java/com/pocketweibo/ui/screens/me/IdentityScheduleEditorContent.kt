package com.pocketweibo.ui.screens.me

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pocketweibo.R
import com.pocketweibo.data.local.dao.IdentityScheduleWithIdentityName
import com.pocketweibo.data.local.entity.IdentityEntity
import com.pocketweibo.ui.components.Avatar
import com.pocketweibo.ui.components.PocketTimePickerDialog
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.theme.WeiboOrange
import kotlinx.coroutines.launch

private val CardShape = RoundedCornerShape(18.dp)

@Composable
internal fun ScheduleEditorContent(
    identities: List<IdentityEntity>,
    activeIdentityId: Long?,
    editingSchedule: IdentityScheduleWithIdentityName?,
    onDismiss: () -> Unit,
    onSave: (identityId: Long, hour: Int, minute: Int, daysOfWeek: String, enabled: Boolean) -> Unit
) {
    val context = LocalContext.current
    val isEditing = editingSchedule != null
    var selectedIdentityId by rememberSaveable {
        mutableStateOf(editingSchedule?.identityId ?: activeIdentityId ?: 0L)
    }
    var hour by rememberSaveable { mutableStateOf(editingSchedule?.hour ?: 9) }
    var minute by rememberSaveable { mutableStateOf(editingSchedule?.minute ?: 0) }
    var selectedDaysCsv by rememberSaveable {
        mutableStateOf(encodeScheduleDays(parseScheduleDays(editingSchedule?.daysOfWeek ?: "")))
    }
    var showIdentityPicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    val selectedDays = remember(selectedDaysCsv) { parseScheduleDays(selectedDaysCsv) }
    // Fall back to the active (then first) identity if the stored id is gone or the editor opened without one.
    val selectedIdentity = identities.firstOrNull { it.id == selectedIdentityId }
        ?: identities.firstOrNull { it.id == activeIdentityId }
        ?: identities.firstOrNull()
    val timeText = formatScheduleClock(context, hour, minute)
    val daySummary = formatScheduleDays(context, selectedDays)
    val canChangeIdentity = selectedIdentity != null && identities.size > 1
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    val primaryText = MaterialTheme.colorScheme.onSurface

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        WeiboTitleBar(
            title = stringResource(
                if (isEditing) R.string.schedule_edit_title else R.string.schedule_add_title
            ),
            leftIcon = {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = stringResource(R.string.back_cd),
                        tint = WeiboOrange,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        )
        Divider(thickness = 0.5.dp)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── Identity ────────────────────────────────────────────────────────────────
            val identitySelectorCd = selectedIdentity?.let {
                stringResource(R.string.schedule_identity_selector_cd, it.name, identities.size)
            }
            ScheduleEditorCard(
                modifier = if (canChangeIdentity) {
                    Modifier
                        .clip(CardShape)
                        .clickable { showIdentityPicker = true }
                        .semantics { contentDescription = identitySelectorCd ?: "" }
                } else {
                    Modifier
                }
            ) {
                SectionLabel(text = stringResource(R.string.schedule_switch_to_label)) {
                    if (identities.isNotEmpty()) {
                        Text(
                            text = pluralStringResource(
                                R.plurals.schedule_identity_count,
                                identities.size,
                                identities.size
                            ),
                            fontSize = 12.sp,
                            color = secondaryText
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (selectedIdentity == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = secondaryText,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.schedule_no_identities_title),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryText
                            )
                            Text(
                                text = stringResource(R.string.schedule_no_identities_hint),
                                fontSize = 12.sp,
                                color = secondaryText,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                } else {
                    val isCurrent = selectedIdentity.id == activeIdentityId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Avatar(
                            name = selectedIdentity.name,
                            color = Color(0xFF4A90D9),
                            size = 46.dp,
                            avatarResName = selectedIdentity.avatarResName,
                            customAvatarUri = selectedIdentity.customAvatarUri
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = selectedIdentity.name,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isCurrent) {
                                    Spacer(modifier = Modifier.size(6.dp))
                                    CurrentIdentityBadge()
                                }
                            }
                            val meta = identityMetaLine(selectedIdentity)
                            if (meta.isNotEmpty()) {
                                Text(
                                    text = meta,
                                    fontSize = 12.5.sp,
                                    color = secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                        if (canChangeIdentity) {
                            Spacer(modifier = Modifier.size(8.dp))
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(WeiboOrange.copy(alpha = 0.12f))
                                    .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.schedule_identity_change),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = WeiboOrange
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = WeiboOrange,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // ── Time ───────────────────────────────────────────────────────────────────
            val timeSelectorCd = stringResource(R.string.schedule_time_selector_cd, timeText)
            ScheduleEditorCard(
                modifier = Modifier
                    .clip(CardShape)
                    .clickable { showTimePicker = true }
                    .semantics { contentDescription = timeSelectorCd }
            ) {
                SectionLabel(text = stringResource(R.string.schedule_time_header)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(WeiboOrange.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = WeiboOrange,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = stringResource(R.string.schedule_time_change),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = WeiboOrange
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = timeText,
                    fontSize = 42.sp,
                    lineHeight = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText,
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }

            // ── Repeat ─────────────────────────────────────────────────────────────────
            ScheduleEditorCard {
                SectionLabel(text = stringResource(R.string.schedule_days_label)) {
                    Text(
                        text = daySummary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WeiboOrange,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DayPresetChip(
                        text = stringResource(R.string.schedule_every_day),
                        selected = selectedDays == ALL_SCHEDULE_DAYS,
                        onClick = { selectedDaysCsv = "" },
                        modifier = Modifier.weight(1f)
                    )
                    DayPresetChip(
                        text = stringResource(R.string.schedule_label_weekdays),
                        selected = selectedDays == WEEKDAY_SCHEDULE_DAYS,
                        onClick = { selectedDaysCsv = encodeScheduleDays(WEEKDAY_SCHEDULE_DAYS) },
                        modifier = Modifier.weight(1f)
                    )
                    DayPresetChip(
                        text = stringResource(R.string.schedule_label_weekends),
                        selected = selectedDays == WEEKEND_SCHEDULE_DAYS,
                        onClick = { selectedDaysCsv = encodeScheduleDays(WEEKEND_SCHEDULE_DAYS) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..7).forEach { day ->
                        val selected = day in selectedDays
                        val fullLabel = scheduleDayLabel(context, day)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .background(
                                    if (selected) WeiboOrange
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                                )
                                .semantics { contentDescription = fullLabel }
                                .toggleable(
                                    value = selected,
                                    role = Role.Checkbox,
                                    onValueChange = {
                                        selectedDaysCsv = encodeScheduleDays(
                                            toggleScheduleDay(selectedDays, day)
                                        )
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = scheduleDayShortLabel(context, day),
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp
        ) {
            Button(
                onClick = {
                    val identity = selectedIdentity ?: return@Button
                    onSave(
                        identity.id,
                        hour,
                        minute,
                        encodeScheduleDays(selectedDays),
                        editingSchedule?.enabled ?: true
                    )
                },
                enabled = selectedIdentity != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WeiboOrange,
                    contentColor = Color.White,
                    disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text(
                    text = stringResource(
                        if (isEditing) R.string.save else R.string.schedule_add_confirm
                    ),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (showIdentityPicker && canChangeIdentity) {
        IdentityPickerSheet(
            identities = identities,
            selectedIdentityId = selectedIdentity?.id ?: 0L,
            activeIdentityId = activeIdentityId,
            onDismissRequest = { showIdentityPicker = false },
            onSelect = { selectedIdentityId = it }
        )
    }

    if (showTimePicker) {
        PocketTimePickerDialog(
            title = stringResource(R.string.schedule_time_header),
            initialHour = hour,
            initialMinute = minute,
            confirmLabel = stringResource(R.string.schedule_time_confirm),
            onDismissRequest = { showTimePicker = false },
            onConfirm = { newHour, newMinute ->
                hour = newHour
                minute = newMinute
                showTimePicker = false
            }
        )
    }
}
