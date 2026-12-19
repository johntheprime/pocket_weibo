package com.pocketweibo.ui.screens.me

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.data.prefs.ShakeReminderSettings
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.ui.components.PocketTimePickerDialog
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.GrayLight
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.WeiboOrange
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
internal fun ShakeReminderSettingsSection() {
    val context = LocalContext.current
    val app = context.applicationContext as PocketWeiboApp
    val scope = rememberCoroutineScope()
    val settings by UiPreferences.shakeReminderSettingsFlow(app)
        .collectAsStateWithLifecycle(initialValue = ShakeReminderSettings.Default)
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var pickingSlot by rememberSaveable { mutableStateOf<String?>(null) }

    fun formatLocalTime(hour: Int, minute: Int): String {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return DateFormat.getTimeFormat(context).format(cal.time)
    }

    Column(
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(top = 6.dp, bottom = 8.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_shake_reminder_section_title),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = GrayDark
            )
            Text(
                text = stringResource(R.string.settings_shake_reminder_section_desc),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ShakeReminderTimeRow(
                    title = stringResource(R.string.settings_shake_reminder_evening_title),
                    subtitle = stringResource(R.string.settings_shake_reminder_evening_subtitle),
                    timeText = formatLocalTime(settings.eveningHour, settings.eveningMinute),
                    onClick = { pickingSlot = SLOT_EVENING }
                )
                Divider(thickness = 0.5.dp, color = GrayLight.copy(alpha = 0.5f))
                ShakeReminderTimeRow(
                    title = stringResource(R.string.settings_shake_reminder_morning_title),
                    subtitle = stringResource(R.string.settings_shake_reminder_morning_subtitle),
                    timeText = formatLocalTime(settings.morningHour, settings.morningMinute),
                    onClick = { pickingSlot = SLOT_MORNING }
                )
                Divider(thickness = 0.5.dp, color = GrayLight.copy(alpha = 0.5f))
                SettingsHintDisclosure(
                    expanded = showHelp,
                    onToggle = { showHelp = !showHelp },
                    hint = stringResource(R.string.settings_shake_reminder_help)
                )
            }
        }
    }

    val activeSlot = pickingSlot
    if (activeSlot != null) {
        val isEvening = activeSlot == SLOT_EVENING
        PocketTimePickerDialog(
            title = stringResource(
                if (isEvening) R.string.settings_shake_reminder_evening_title
                else R.string.settings_shake_reminder_morning_title
            ),
            initialHour = if (isEvening) settings.eveningHour else settings.morningHour,
            initialMinute = if (isEvening) settings.eveningMinute else settings.morningMinute,
            confirmLabel = stringResource(R.string.save),
            onDismissRequest = { pickingSlot = null },
            onConfirm = { hour, minute ->
                pickingSlot = null
                scope.launch {
                    if (isEvening) {
                        UiPreferences.setShakeReminderEvening(app, hour, minute)
                    } else {
                        UiPreferences.setShakeReminderMorning(app, hour, minute)
                    }
                }
            }
        )
    }
}

private const val SLOT_EVENING = "evening"
private const val SLOT_MORNING = "morning"

@Composable
private fun ShakeReminderTimeRow(
    title: String,
    subtitle: String,
    timeText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = GrayDark
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Spacer(modifier = Modifier.size(12.dp))
        Text(
            text = timeText,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = WeiboOrange,
            maxLines = 1
        )
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = GrayLight,
            modifier = Modifier.padding(start = 2.dp)
        )
    }
}

/** Quiet, collapsed-by-default explanation row so optional details stay out of the main flow. */
@Composable
private fun SettingsHintDisclosure(
    expanded: Boolean,
    onToggle: () -> Unit,
    hint: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 10.dp),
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
                    if (expanded) R.string.settings_hint_collapse
                    else R.string.settings_hint_expand
                ),
                fontSize = 12.5.sp,
                color = GrayMiddle,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = GrayMiddle,
                modifier = Modifier.size(18.dp)
            )
        }
        if (expanded) {
            Text(
                text = hint,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            )
        }
    }
}
