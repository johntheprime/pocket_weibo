package com.pocketweibo.ui.screens.me

import android.text.format.DateFormat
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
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
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.theme.WeiboOrange
import kotlinx.coroutines.launch

/** No editor open. */
internal const val NO_SCHEDULE_EDITOR = 0L
/** New-schedule editor sentinel; real schedule ids start at 1. */
internal const val NEW_SCHEDULE_EDITOR = -1L

private val CardShape = RoundedCornerShape(18.dp)

@Composable
internal fun IdentityScheduleEditorDialog(
    identities: List<IdentityEntity>,
    activeIdentityId: Long?,
    editingSchedule: IdentityScheduleWithIdentityName?,
    onDismiss: () -> Unit,
    onSave: (identityId: Long, hour: Int, minute: Int, daysOfWeek: String, enabled: Boolean) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            ScheduleEditorContent(
                identities = identities,
                activeIdentityId = activeIdentityId,
                editingSchedule = editingSchedule,
                onDismiss = onDismiss,
                onSave = onSave
            )
        }
    }
}

@Composable
private fun ScheduleEditorContent(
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
        ScheduleTimePickerDialog(
            initialHour = hour,
            initialMinute = minute,
            onDismissRequest = { showTimePicker = false },
            onConfirm = { newHour, newMinute ->
                hour = newHour
                minute = newMinute
                showTimePicker = false
            }
        )
    }
}

@Composable
private fun ScheduleEditorCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
private fun SectionLabel(
    text: String,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

@Composable
private fun DayPresetChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (selected) WeiboOrange.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
            )
            .border(
                width = 1.dp,
                color = if (selected) WeiboOrange
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                shape = shape
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) WeiboOrange else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

/**
 * Full list of identities with a visible total count, search for long lists and scroll that starts
 * at the current selection, so choosing one never hides the fact that more identities exist.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
private fun IdentityPickerSheet(
    identities: List<IdentityEntity>,
    selectedIdentityId: Long,
    activeIdentityId: Long?,
    onDismissRequest: () -> Unit,
    onSelect: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(identities, query) { filterScheduleIdentities(identities, query) }
    val initialIndex = remember {
        identities.indexOfFirst { it.id == selectedIdentityId }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    // Keep the sheet header, search field and bottom action inside small screens and large font scales.
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val listMaxHeight = (screenHeight * 0.55f).coerceIn(220.dp, 460.dp)
    var previousQuery by remember { mutableStateOf(query) }
    LaunchedEffect(query) {
        if (query != previousQuery) {
            previousQuery = query
            listState.scrollToItem(0)
        }
    }
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)

    fun selectAndDismiss(identityId: Long) {
        keyboard?.hide()
        onSelect(identityId)
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) onDismissRequest()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.schedule_pick_identity),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = WeiboOrange.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = pluralStringResource(
                                    R.plurals.schedule_identity_count,
                                    identities.size,
                                    identities.size
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = WeiboOrange,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.schedule_picker_subtitle),
                        fontSize = 13.sp,
                        color = secondaryText,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
                TextButton(onClick = onDismissRequest) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = secondaryText
                    )
                }
            }

            if (identities.size >= 6) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.schedule_picker_search_hint),
                            fontSize = 14.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.schedule_picker_clear_search),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() })
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.schedule_picker_no_match),
                        fontSize = 14.sp,
                        color = secondaryText
                    )
                    TextButton(onClick = { query = "" }) {
                        Text(
                            text = stringResource(R.string.schedule_picker_clear_search),
                            color = WeiboOrange
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = listMaxHeight),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    items(filtered, key = { it.id }) { identity ->
                        val selected = identity.id == selectedIdentityId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) WeiboOrange.copy(alpha = 0.10f)
                                    else Color.Transparent
                                )
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = { selectAndDismiss(identity.id) }
                                )
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Avatar(
                                name = identity.name,
                                color = Color(0xFF4A90D9),
                                size = 44.dp,
                                avatarResName = identity.avatarResName,
                                customAvatarUri = identity.customAvatarUri
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 12.dp, end = 8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = identity.name,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (identity.id == activeIdentityId) {
                                        Spacer(modifier = Modifier.size(6.dp))
                                        CurrentIdentityBadge()
                                    }
                                }
                                val meta = identityMetaLine(identity)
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
                            RadioButton(
                                selected = selected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = WeiboOrange,
                                    unselectedColor = MaterialTheme.colorScheme.outline
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismissRequest: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit
) {
    val context = LocalContext.current
    val pickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = DateFormat.is24HourFormat(context)
    )
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.schedule_time_header),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    TimePicker(state = pickerState)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismissRequest) {
                            Text(
                                text = stringResource(R.string.cancel),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.size(8.dp))
                        Button(
                            onClick = { onConfirm(pickerState.hour, pickerState.minute) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WeiboOrange,
                                contentColor = Color.White
                            )
                        ) {
                            Text(text = stringResource(R.string.schedule_time_confirm))
                        }
                    }
                }
            }
        }
    }
}
