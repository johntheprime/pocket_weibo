package com.pocketweibo.ui.screens.compose

import android.widget.Toast
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.local.entity.IdentityEntity
import com.pocketweibo.reminder.ReminderRepeatRule
import com.pocketweibo.ui.components.SwipeBackHandler
import com.pocketweibo.ui.reminder.ReminderPickerDialog
import com.pocketweibo.ui.reminder.isReminderFireTimeValid
import com.pocketweibo.ui.theme.Background
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.WeiboOrange
import com.pocketweibo.ui.util.TopicTag
import java.io.File

@Composable
internal fun ComposeScreenLayout(
    modifier: Modifier,
    privateMode: Boolean,
    isPreparingImages: Boolean,
    isSending: Boolean,
    sendEnabled: Boolean,
    onClose: () -> Unit,
    onSend: () -> Unit,
    onBack: () -> Unit,
    canQuickSend: Boolean,
    onQuickSend: () -> Unit,
    identities: List<IdentityEntity>,
    selectedIdentity: IdentityEntity?,
    identitySelectionEnabled: Boolean,
    showIdentityPicker: Boolean,
    onToggleIdentityPicker: () -> Unit,
    onSelectIdentity: (Long) -> Unit,
    content: TextFieldValue,
    onContentChange: (TextFieldValue) -> Unit,
    recentTopics: List<TopicTag>,
    onSelectRecentTopic: (TopicTag) -> Unit,
    contentFocusRequester: FocusRequester,
    preparedImageFiles: List<File>,
    onRemoveImage: (File) -> Unit,
    onMoveImage: (Int, Int) -> Unit,
    useOriginalForThisPost: Boolean,
    onUseOriginalChange: (Boolean) -> Unit,
    pendingComposeReminder: Pair<Long, String>?,
    onEditReminder: () -> Unit,
    onRemoveReminder: () -> Unit,
    onPickImage: () -> Unit,
    onCameraClick: () -> Unit,
    onRemindClick: () -> Unit,
    showRemindPicker: Boolean,
    reminderAutoPublish: Boolean,
    onDismissRemindPicker: () -> Unit,
    /** Returns true when selecting the reminder started publishing the post immediately. */
    onAttachReminder: (Pair<Long, String>) -> Boolean,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenAppDetailsSettings: () -> Unit,
    showDiscardConfirm: Boolean,
    onDismissDiscardConfirm: () -> Unit,
    onDiscardConfirm: () -> Unit
) {
    val formScrollState = rememberScrollState()
    SwipeBackHandler(onSwipeBack = onBack, enabled = !privateMode) {
        Surface(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        color = Background
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            if (isPreparingImages) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = WeiboOrange
                )
            }
            ComposeTopBar(
                isSending = isSending,
                sendEnabled = sendEnabled,
                onClose = onClose,
                onSend = onSend
            )

            Column(
                modifier = Modifier
                    .weight(1f, fill = true)
                    .fillMaxWidth()
                    .verticalScroll(formScrollState)
            ) {
                val composeDoubleTapBlankCd = stringResource(R.string.compose_double_tap_blank_cd)
                ComposeEditorCard(
                    identities = identities,
                    selectedIdentity = selectedIdentity,
                    identitySelectionEnabled = identitySelectionEnabled,
                    showIdentityPicker = showIdentityPicker,
                    onToggleIdentityPicker = onToggleIdentityPicker,
                    onSelectIdentity = onSelectIdentity,
                    content = content,
                    onContentChange = onContentChange,
                    contentFocusRequester = contentFocusRequester,
                    preparedImageFiles = preparedImageFiles,
                    onRemoveImage = onRemoveImage,
                    onMoveImage = onMoveImage,
                    isPreparingImages = isPreparingImages,
                    useOriginalForThisPost = useOriginalForThisPost,
                    onUseOriginalChange = onUseOriginalChange
                )

                val canQuickSendState by rememberUpdatedState(canQuickSend)
                val performSendAction by rememberUpdatedState(newValue = onQuickSend)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 160.dp)
                        .semantics { contentDescription = composeDoubleTapBlankCd }
                        .pointerInput(canQuickSend) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (canQuickSendState) performSendAction()
                                }
                            )
                        }
                )
            }

            pendingComposeReminder?.let { (fireAt, rule) ->
                PendingReminderChip(
                    fireAtMillis = fireAt,
                    repeatRule = rule,
                    onEdit = onEditReminder,
                    onRemove = onRemoveReminder,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(top = 4.dp)
                )
            }

            ComposeRecentTopicsBar(
                topics = recentTopics,
                onSelectTopic = onSelectRecentTopic
            )

            ComposeActionBar(
                onPickImage = onPickImage,
                onCameraClick = onCameraClick,
                onRemindClick = onRemindClick
            )

            if (identities.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.compose_no_identity_hint),
                        fontSize = 14.sp,
                        color = GrayMiddle
                    )
                }
            }
        }

        if (showRemindPicker) {
            val context = LocalContext.current
            ReminderPickerDialog(
                onDismissRequest = onDismissRemindPicker,
                onScheduleAt = { fireAt, rule ->
                    if (!isReminderFireTimeValid(fireAt, System.currentTimeMillis())) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.post_detail_remind_time_past),
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        // F-129: usually publish right away; blank/busy drafts keep the old attach flow.
                        val publishingNow = onAttachReminder(fireAt to rule)
                        if (!publishingNow) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.compose_reminder_attached_toast),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                onOpenAppDetailsSettings = onOpenAppDetailsSettings,
                titleText = stringResource(R.string.compose_remind_title),
                additionalHint = stringResource(
                    if (reminderAutoPublish) R.string.compose_remind_auto_publish_hint
                    else R.string.compose_remind_after_publish_hint
                ),
                initialRepeatRule = pendingComposeReminder?.second ?: ReminderRepeatRule.NONE,
                initialCustomFireAtMillis = pendingComposeReminder?.first
            )
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = onDismissDiscardConfirm,
            title = { Text(stringResource(R.string.compose_discard_confirm_title)) },
            text = { Text(stringResource(R.string.compose_discard_confirm_message)) },
            confirmButton = {
                Button(onClick = onDiscardConfirm) {
                    Text(stringResource(R.string.compose_discard_confirm_discard))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDiscardConfirm) {
                    Text(stringResource(R.string.compose_discard_confirm_keep))
                }
            }
        )
    }
    }
}
