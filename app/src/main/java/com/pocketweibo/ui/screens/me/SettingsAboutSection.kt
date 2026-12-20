package com.pocketweibo.ui.screens.me

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Copyright
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.ui.settings.SettingsGroupCard
import com.pocketweibo.ui.settings.SettingsIconTile
import com.pocketweibo.ui.settings.SettingsItem
import com.pocketweibo.ui.settings.SettingsSectionLabel
import com.pocketweibo.ui.theme.PocketTheme

@Composable
internal fun AboutHomeSection() {
    val context = LocalContext.current
    val colors = PocketTheme.colors
    val versionLabel = rememberAppVersionLabel(context)

    SettingsSectionLabel(stringResource(R.string.settings_section_about))
    SettingsGroupCard(
        listOf(
            SettingsItem.Custom("about_info") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    SettingsIconTile(icon = Icons.Default.Info)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.about_app_line),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = versionLabel,
                            fontSize = 12.sp,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Text(
                            text = stringResource(R.string.about_desc),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        Text(
                            text = stringResource(R.string.about_authors),
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = colors.textTertiary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            },
            SettingsItem.Nav(
                key = "repo",
                title = stringResource(R.string.about_links_title),
                summary = "github.com/johntheprime/pocket_weibo",
                icon = Icons.Default.Public,
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RepoUrl)))
                }
            ),
            SettingsItem.Nav(
                key = "avatar_credit",
                title = stringResource(R.string.about_avatars_title),
                summary = stringResource(R.string.about_avatars_credit),
                icon = Icons.Default.Face,
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AvatarCreditUrl)))
                }
            ),
            SettingsItem.Nav(
                key = "license",
                title = stringResource(R.string.about_license_title),
                icon = Icons.Default.Copyright,
                value = stringResource(R.string.about_license_value),
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RepoLicenseUrl)))
                }
            )
        )
    )
}
