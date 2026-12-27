package com.pocketweibo.ui.screens.me

import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Style
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketweibo.R
import com.pocketweibo.data.prefs.CommentCtaStyle
import com.pocketweibo.data.prefs.IconTextMode
import com.pocketweibo.data.prefs.PostDetailStyle
import com.pocketweibo.data.prefs.RemindActionPosition
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.data.prefs.UiStyle
import com.pocketweibo.ui.settings.SettingsChoice
import com.pocketweibo.ui.settings.SettingsGroupCard
import com.pocketweibo.ui.settings.SettingsItem
import com.pocketweibo.ui.settings.SettingsNote
import com.pocketweibo.ui.settings.SettingsResetButton
import com.pocketweibo.ui.settings.SettingsSectionLabel
import com.pocketweibo.ui.settings.SettingsSubpage
import kotlinx.coroutines.launch

/** F-109: post detail card visibility, icon/text style for actions & menu, and first-comment prompt style. */
@Composable
internal fun PostDetailSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    val uiStyle by UiPreferences.uiStyleFlow(appCtx)
        .collectAsStateWithLifecycle(initialValue = UiStyle.Default)
    val detail = uiStyle.postDetail

    fun update(transform: (PostDetailStyle) -> PostDetailStyle) {
        scope.launch {
            UiPreferences.setUiStyle(appCtx, uiStyle.copy(postDetail = transform(uiStyle.postDetail)))
        }
    }

    val modeOptions = listOf(
        SettingsChoice(IconTextMode.ICON_AND_TEXT.storageValue, stringResource(R.string.settings_detail_icon_text_both)),
        SettingsChoice(IconTextMode.ICON_ONLY.storageValue, stringResource(R.string.settings_detail_icon_only)),
        SettingsChoice(IconTextMode.TEXT_ONLY.storageValue, stringResource(R.string.settings_detail_text_only)),
    )

    SettingsSubpage(title = stringResource(R.string.settings_detail_title), onBack = onBack) {
        SettingsNote(stringResource(R.string.settings_detail_page_desc))

        SettingsSectionLabel(stringResource(R.string.settings_detail_header_section))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Toggle(
                    key = "detail_avatar",
                    title = stringResource(R.string.settings_detail_show_avatar),
                    icon = Icons.Default.AccountCircle,
                    checked = detail.showAvatar,
                    onCheckedChange = { value -> update { it.copy(showAvatar = value) } }
                ),
                SettingsItem.Toggle(
                    key = "detail_author",
                    title = stringResource(R.string.settings_detail_show_author),
                    icon = Icons.Default.Badge,
                    checked = detail.showAuthor,
                    onCheckedChange = { value -> update { it.copy(showAuthor = value) } }
                ),
                SettingsItem.Toggle(
                    key = "detail_time",
                    title = stringResource(R.string.settings_detail_show_time),
                    icon = Icons.Default.Schedule,
                    checked = detail.showTimestamp,
                    onCheckedChange = { value -> update { it.copy(showTimestamp = value) } }
                ),
                SettingsItem.Toggle(
                    key = "detail_remind",
                    title = stringResource(R.string.settings_detail_show_remind),
                    icon = Icons.Default.Alarm,
                    checked = detail.showRemindAction,
                    onCheckedChange = { value -> update { it.copy(showRemindAction = value) } }
                ),
                SettingsItem.Toggle(
                    key = "detail_share",
                    title = stringResource(R.string.settings_detail_show_share),
                    icon = Icons.Default.Share,
                    checked = detail.showShareAction,
                    onCheckedChange = { value -> update { it.copy(showShareAction = value) } }
                )
            ),
            modifier = Modifier.padding(top = 16.dp)
        )

        SettingsSectionLabel(stringResource(R.string.settings_detail_actions_section))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Choice(
                    key = "detail_action_style",
                    title = stringResource(R.string.settings_detail_action_style),
                    summary = stringResource(R.string.settings_detail_action_style_desc),
                    icon = Icons.Default.Style,
                    options = modeOptions,
                    selected = detail.actionButtonStyle.storageValue,
                    columns = 0,
                    onSelect = { value ->
                        update { it.copy(actionButtonStyle = IconTextMode.fromStorage(value)) }
                    }
                ),
                SettingsItem.Choice(
                    key = "detail_menu_style",
                    title = stringResource(R.string.settings_detail_menu_style),
                    summary = stringResource(R.string.settings_detail_menu_style_desc),
                    icon = Icons.Default.MoreVert,
                    options = modeOptions,
                    selected = detail.menuStyle.storageValue,
                    columns = 0,
                    onSelect = { value ->
                        update { it.copy(menuStyle = IconTextMode.fromStorage(value)) }
                    }
                ),
                SettingsItem.Choice(
                    key = "detail_comment_header_style",
                    title = stringResource(R.string.settings_detail_comment_header_style),
                    summary = stringResource(R.string.settings_detail_comment_header_style_desc),
                    icon = Icons.Default.ChatBubbleOutline,
                    options = modeOptions,
                    selected = detail.commentHeaderStyle.storageValue,
                    columns = 0,
                    onSelect = { value ->
                        update {
                            it.copy(
                                commentHeaderStyle = IconTextMode.entries
                                    .firstOrNull { mode -> mode.storageValue == value }
                                    ?: IconTextMode.ICON_ONLY
                            )
                        }
                    }
                ),
                SettingsItem.Choice(
                    key = "detail_remind_position",
                    title = stringResource(R.string.settings_detail_remind_position),
                    summary = stringResource(R.string.settings_detail_remind_position_desc),
                    icon = Icons.Default.Alarm,
                    options = listOf(
                        SettingsChoice(
                            RemindActionPosition.LEADING.storageValue,
                            stringResource(R.string.settings_detail_remind_position_leading)
                        ),
                        SettingsChoice(
                            RemindActionPosition.TRAILING.storageValue,
                            stringResource(R.string.settings_detail_remind_position_trailing)
                        ),
                    ),
                    selected = detail.remindActionPosition.storageValue,
                    columns = 0,
                    onSelect = { value ->
                        update { it.copy(remindActionPosition = RemindActionPosition.fromStorage(value)) }
                    }
                )
            )
        )

        SettingsSectionLabel(stringResource(R.string.settings_detail_menu_items_section))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Toggle(
                    key = "detail_menu_copy_post",
                    title = stringResource(R.string.post_detail_menu_copy),
                    icon = Icons.Default.ContentCopy,
                    checked = detail.showMenuCopyPost,
                    onCheckedChange = { value -> update { it.copy(showMenuCopyPost = value) } }
                ),
                SettingsItem.Toggle(
                    key = "detail_menu_copy_all_comments",
                    title = stringResource(R.string.post_detail_menu_copy_post_comments),
                    icon = Icons.Default.Comment,
                    checked = detail.showMenuCopyAllComments,
                    onCheckedChange = { value -> update { it.copy(showMenuCopyAllComments = value) } }
                ),
                SettingsItem.Toggle(
                    key = "detail_menu_export_pdf",
                    title = stringResource(R.string.post_detail_menu_export_pdf),
                    icon = Icons.Default.PictureAsPdf,
                    checked = detail.showMenuExportPdf,
                    onCheckedChange = { value -> update { it.copy(showMenuExportPdf = value) } }
                ),
                SettingsItem.Toggle(
                    key = "detail_menu_export_png",
                    title = stringResource(R.string.post_detail_menu_export_png),
                    icon = Icons.Default.Image,
                    checked = detail.showMenuExportPng,
                    onCheckedChange = { value -> update { it.copy(showMenuExportPng = value) } }
                ),
                SettingsItem.Toggle(
                    key = "detail_menu_print",
                    title = stringResource(R.string.post_detail_menu_print),
                    icon = Icons.Default.Print,
                    checked = detail.showMenuPrint,
                    onCheckedChange = { value -> update { it.copy(showMenuPrint = value) } }
                )
            ),
            modifier = Modifier.padding(top = 16.dp)
        )

        SettingsSectionLabel(stringResource(R.string.settings_detail_comment_cta_section))
        SettingsGroupCard(
            items = listOf(
                SettingsItem.Choice(
                    key = "detail_comment_cta",
                    title = stringResource(R.string.settings_detail_comment_cta),
                    summary = stringResource(R.string.settings_detail_comment_cta_desc),
                    icon = Icons.Default.ChatBubbleOutline,
                    options = listOf(
                        SettingsChoice(
                            CommentCtaStyle.QUIET.storageValue,
                            stringResource(R.string.settings_detail_comment_cta_quiet)
                        ),
                        SettingsChoice(
                            CommentCtaStyle.PROMINENT.storageValue,
                            stringResource(R.string.settings_detail_comment_cta_prominent)
                        ),
                        SettingsChoice(
                            CommentCtaStyle.HIDDEN.storageValue,
                            stringResource(R.string.settings_detail_comment_cta_hidden)
                        ),
                    ),
                    selected = detail.commentCtaStyle.storageValue,
                    columns = 0,
                    onSelect = { value ->
                        update { it.copy(commentCtaStyle = CommentCtaStyle.fromStorage(value)) }
                    }
                )
            )
        )
        SettingsResetButton(
            label = stringResource(R.string.settings_reset_group),
            enabled = detail != PostDetailStyle(),
            onClick = {
                scope.launch {
                    UiPreferences.setUiStyle(appCtx, uiStyle.copy(postDetail = PostDetailStyle()))
                    Toast.makeText(
                        context,
                        context.getString(R.string.settings_style_reset_done),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
        SettingsNote(stringResource(R.string.settings_backup_generic_note))
    }
}
