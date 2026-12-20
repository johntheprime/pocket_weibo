package com.pocketweibo.ui.screens.me

import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketweibo.R
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.ui.settings.SettingsGroupCard
import com.pocketweibo.ui.settings.SettingsItem
import com.pocketweibo.ui.settings.SettingsNote
import com.pocketweibo.ui.settings.SettingsResetButton
import com.pocketweibo.ui.settings.SettingsSubpage
import kotlinx.coroutines.launch

/** F-129: defaults to publishing as soon as a compose reminder time is picked. */
@Composable
internal fun ComposeReminderSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val autoPublish by UiPreferences.composeReminderAutoPublishFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = true)

    SettingsSubpage(
        title = stringResource(R.string.settings_compose_reminder_section_title),
        onBack = onBack
    ) {
        SettingsNote(stringResource(R.string.settings_compose_reminder_page_desc))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Toggle(
                    key = "compose_reminder_auto_publish",
                    title = stringResource(R.string.settings_compose_reminder_auto_title),
                    summary = stringResource(
                        if (autoPublish) R.string.settings_compose_reminder_auto_desc_on
                        else R.string.settings_compose_reminder_auto_desc_off
                    ),
                    icon = Icons.Default.Alarm,
                    checked = autoPublish,
                    onCheckedChange = { value ->
                        scope.launch {
                            UiPreferences.setComposeReminderAutoPublish(appCtx, value)
                        }
                    }
                )
            ),
            modifier = Modifier.padding(top = 16.dp)
        )
        SettingsResetButton(
            label = stringResource(R.string.settings_reset_group),
            enabled = !autoPublish,
            onClick = {
                scope.launch {
                    UiPreferences.setComposeReminderAutoPublish(appCtx, true)
                    Toast.makeText(
                        context,
                        context.getString(R.string.settings_style_reset_done),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }
}
