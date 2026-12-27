package com.pocketweibo.ui.screens.me

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.R
import com.pocketweibo.data.AnonymousIdentity
import com.pocketweibo.data.local.dao.IdentityScheduleWithIdentityName
import com.pocketweibo.data.local.entity.IdentityEntity
import com.pocketweibo.data.local.entity.IdentityScheduleEntity
import com.pocketweibo.ui.components.Avatar
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.theme.WeiboOrange
import kotlinx.coroutines.launch

@Composable
fun IdentityScheduleScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as PocketWeiboApp
    val scope = rememberCoroutineScope()
    // null = not loaded yet, so remounting the screen never flashes the empty state first.
    val schedulesFlow by app.repository.observeIdentitySchedules()
        .collectAsStateWithLifecycle(initialValue = null)
    val allIdentities by app.repository.allIdentities
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val activeIdentity by app.repository.activeIdentity
        .collectAsStateWithLifecycle(initialValue = null)

    var editorKey by rememberSaveable { mutableStateOf(NO_SCHEDULE_EDITOR) }
    var deleteTargetId by rememberSaveable { mutableStateOf(0L) }
    var canExact by remember { mutableStateOf(canScheduleExactAlarms(context)) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canExact = canScheduleExactAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val schedules = schedulesFlow.orEmpty()
    val editingSchedule = if (editorKey > 0L) schedules.firstOrNull { it.id == editorKey } else null
    val editorOpen = editorKey == NEW_SCHEDULE_EDITOR || editingSchedule != null
    LaunchedEffect(editorKey, schedulesFlow) {
        if (editorKey > 0L && schedulesFlow != null && editingSchedule == null) {
            editorKey = NO_SCHEDULE_EDITOR
        }
    }
    val identitiesById = remember(allIdentities) { allIdentities.associateBy { it.id } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            WeiboTitleBar(
                title = stringResource(R.string.schedule_title),
                leftIcon = {
                    IconButton(onClick = onBack) {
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

            when {
                schedulesFlow == null -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
                schedules.isEmpty() -> {
                    EmptyScheduleState(
                        onAdd = { editorKey = NEW_SCHEDULE_EDITOR },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 104.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "overview") {
                            CurrentIdentityOverview(
                                activeIdentity = activeIdentity,
                                totalCount = schedules.size,
                                enabledCount = schedules.count { it.enabled }
                            )
                        }
                        if (!canExact) {
                            item(key = "exact_alarm") {
                                ExactAlarmBanner(
                                    onOpenSettings = { openExactAlarmSettings(context) }
                                )
                            }
                        }
                        items(schedules, key = { it.id }) { schedule ->
                            ScheduleCard(
                                schedule = schedule,
                                identity = identitiesById[schedule.identityId],
                                isCurrentIdentity = activeIdentity?.id == schedule.identityId,
                                onEdit = { editorKey = schedule.id },
                                onToggle = { enabled ->
                                    scope.launch {
                                        app.repository.setIdentityScheduleEnabled(schedule.id, enabled)
                                    }
                                },
                                onDelete = { deleteTargetId = schedule.id }
                            )
                        }
                    }
                }
            }
        }

        if (schedulesFlow != null && schedules.isNotEmpty()) {
            ExtendedFloatingActionButton(
                onClick = { editorKey = NEW_SCHEDULE_EDITOR },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                containerColor = WeiboOrange,
                contentColor = Color.White
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.schedule_add_fab),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (editorOpen) {
        IdentityScheduleEditorDialog(
            identities = AnonymousIdentity.visibleUserIdentities(allIdentities),
            activeIdentityId = activeIdentity?.id,
            editingSchedule = editingSchedule,
            onDismiss = { editorKey = NO_SCHEDULE_EDITOR },
            onSave = { identityId, hour, minute, daysOfWeek, enabled ->
                val targetId = editingSchedule?.id
                editorKey = NO_SCHEDULE_EDITOR
                scope.launch {
                    if (targetId == null) {
                        app.repository.insertIdentitySchedule(
                            IdentityScheduleEntity(
                                identityId = identityId,
                                hour = hour,
                                minute = minute,
                                daysOfWeek = daysOfWeek,
                                enabled = true
                            )
                        )
                    } else {
                        app.repository.updateIdentitySchedule(
                            IdentityScheduleEntity(
                                id = targetId,
                                identityId = identityId,
                                hour = hour,
                                minute = minute,
                                daysOfWeek = daysOfWeek,
                                enabled = enabled
                            )
                        )
                    }
                }
                Toast.makeText(
                    context,
                    context.getString(
                        if (targetId == null) R.string.schedule_added_toast
                        else R.string.schedule_updated_toast
                    ),
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    val deleteTarget = if (deleteTargetId > 0L) {
        schedules.firstOrNull { it.id == deleteTargetId }
    } else {
        null
    }
    if (deleteTarget != null) {
        val timeText = formatScheduleClock(context, deleteTarget.hour, deleteTarget.minute)
        val dayText = formatScheduleDays(context, deleteTarget.daysOfWeek)
        AlertDialog(
            onDismissRequest = { deleteTargetId = 0L },
            title = { Text(stringResource(R.string.schedule_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.schedule_delete_message,
                        timeText,
                        dayText,
                        deleteTarget.identityName
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTargetId = 0L
                        scope.launch {
                            app.repository.deleteIdentitySchedule(deleteTarget.id)
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetId = 0L }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
