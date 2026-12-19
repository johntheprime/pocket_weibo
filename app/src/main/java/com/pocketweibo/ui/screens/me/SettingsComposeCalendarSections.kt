package com.pocketweibo.ui.screens.me

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.reminder.PostReminderCalendarSync
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.WeiboOrange
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ComposeBackSettingsSection() {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val selected by UiPreferences.composeBackActionFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = UiPreferences.COMPOSE_BACK_DISCARD)

    val options = listOf(
        UiPreferences.COMPOSE_BACK_DISCARD to stringResource(R.string.settings_compose_back_discard),
        UiPreferences.COMPOSE_BACK_ASK to stringResource(R.string.settings_compose_back_ask),
        UiPreferences.COMPOSE_BACK_SAVE_DRAFT to stringResource(R.string.settings_compose_back_save_draft),
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_compose_section_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = GrayDark
            )
            Text(
                text = stringResource(R.string.settings_compose_back_desc),
                fontSize = 13.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 6.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                options.forEach { (value, label) ->
                    FilterChip(
                        selected = selected == value,
                        onClick = {
                            scope.launch { UiPreferences.setComposeBackAction(appCtx, value) }
                        },
                        label = {
                            Text(
                                text = label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 12.sp
                            )
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 36.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun CalendarSyncSettingsSection() {
    val context = LocalContext.current
    val app = context.applicationContext as PocketWeiboApp
    val scope = rememberCoroutineScope()
    var enabled by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var showHelp by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        enabled = UiPreferences.isCalendarSyncEnabled(app) &&
            PostReminderCalendarSync.hasPermissions(app)
    }

    fun showToast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun enableAndBackfill() {
        scope.launch {
            busy = true
            UiPreferences.setCalendarSyncEnabled(app, true)
            val result = runCatching { app.repository.backfillRemindersToCalendar() }.getOrNull()
            enabled = true
            busy = false
            val message = when {
                result == null -> context.getString(R.string.settings_calendar_sync_permission_denied_toast)
                result.failed > 0 -> context.getString(R.string.settings_calendar_sync_partial_toast, result.failed)
                else -> context.getString(R.string.settings_calendar_sync_enabled_toast)
            }
            showToast(message)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.READ_CALENDAR] == true &&
            grants[Manifest.permission.WRITE_CALENDAR] == true
        if (granted) {
            enableAndBackfill()
        } else {
            enabled = false
            scope.launch { UiPreferences.setCalendarSyncEnabled(app, false) }
            showToast(context.getString(R.string.settings_calendar_sync_permission_denied_toast))
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_calendar_sync_section_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = GrayDark
            )
            Text(
                text = stringResource(R.string.settings_calendar_sync_section_desc),
                fontSize = 13.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 6.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_calendar_sync_toggle_title),
                        fontSize = 15.sp,
                        color = GrayDark
                    )
                    Text(
                        text = stringResource(
                            when {
                                busy -> R.string.settings_calendar_sync_state_busy
                                enabled -> R.string.settings_calendar_sync_state_on
                                else -> R.string.settings_calendar_sync_state_off
                            }
                        ),
                        fontSize = 12.sp,
                        color = if (enabled) WeiboOrange else GrayMiddle,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Switch(
                    checked = enabled,
                    enabled = !busy,
                    onCheckedChange = { want ->
                        if (want) {
                            if (PostReminderCalendarSync.hasPermissions(context)) {
                                enableAndBackfill()
                            } else {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_CALENDAR,
                                        Manifest.permission.WRITE_CALENDAR
                                    )
                                )
                            }
                        } else {
                            scope.launch {
                                busy = true
                                UiPreferences.setCalendarSyncEnabled(app, false)
                                runCatching { app.repository.removeAllCalendarEvents() }
                                enabled = false
                                busy = false
                                showToast(
                                    context.getString(R.string.settings_calendar_sync_disabled_toast)
                                )
                            }
                        }
                    }
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clickable { showHelp = !showHelp }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = GrayMiddle,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = stringResource(
                        if (showHelp) R.string.settings_hint_collapse
                        else R.string.settings_hint_expand
                    ),
                    fontSize = 12.5.sp,
                    color = GrayMiddle,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (showHelp) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = GrayMiddle,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (showHelp) {
                Text(
                    text = stringResource(R.string.settings_calendar_sync_hint),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = GrayMiddle,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
    }
}
