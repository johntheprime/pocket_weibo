package com.pocketweibo.ui.screens.me

import android.content.Context
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.GrayLight
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.WeiboOrange
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LanguagePreferenceSection(onApplied: () -> Unit) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf("system") }

    LaunchedEffect(Unit) {
        selected = UiPreferences.getLanguageCode(appCtx)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_language_section),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = GrayMiddle
            )
            val chooseLanguage: (String) -> Unit = { code ->
                scope.launch {
                    UiPreferences.setLanguageCode(appCtx, code)
                    UiPreferences.applyLanguageCode(code)
                    selected = code
                    onApplied()
                }
            }
            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LanguageChoiceChip(
                        code = "system",
                        label = stringResource(R.string.settings_language_system),
                        selected = selected,
                        onClick = chooseLanguage,
                        modifier = Modifier.weight(1f)
                    )
                    LanguageChoiceChip(
                        code = "zh",
                        label = stringResource(R.string.settings_language_zh),
                        selected = selected,
                        onClick = chooseLanguage,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LanguageChoiceChip(
                        code = "zh-TW",
                        label = stringResource(R.string.settings_language_zh_tw),
                        selected = selected,
                        onClick = chooseLanguage,
                        modifier = Modifier.weight(1f)
                    )
                    LanguageChoiceChip(
                        code = "en",
                        label = stringResource(R.string.settings_language_en),
                        selected = selected,
                        onClick = chooseLanguage,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageChoiceChip(
    code: String,
    label: String,
    selected: String,
    onClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected == code,
        onClick = { onClick(code) },
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 12.sp
            )
        },
        modifier = modifier.heightIn(min = 36.dp)
    )
}

@Composable
internal fun rememberAppVersionLabel(context: android.content.Context): String {
    return remember(context) {
        runCatching {
            @Suppress("DEPRECATION")
            val pinfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val name = pinfo.versionName ?: ""
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pinfo.longVersionCode.toString()
            } else {
                @Suppress("DEPRECATION")
                pinfo.versionCode.toString()
            }
            context.getString(R.string.about_version_format, name, code)
        }.getOrElse { context.getString(R.string.about_version_unknown) }
    }
}

@Composable
internal fun AboutSection(
    versionLabel: String,
    onOpenRepo: () -> Unit,
    onOpenLicense: () -> Unit
) {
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
                text = stringResource(R.string.about_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = GrayDark
            )
            Text(
                text = stringResource(R.string.about_app_line),
                fontSize = 15.sp,
                color = GrayDark,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                text = versionLabel,
                fontSize = 14.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                text = stringResource(R.string.about_desc),
                fontSize = 13.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 10.dp)
            )
            Text(
                text = stringResource(R.string.about_authors),
                fontSize = 13.sp,
                color = GrayMiddle,
                modifier = Modifier.padding(top = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .clickable(onClick = onOpenRepo),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.about_links_title),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = GrayDark
                    )
                    Text(
                        text = RepoUrl,
                        fontSize = 12.sp,
                        color = WeiboOrange,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = GrayLight
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clickable(onClick = onOpenLicense),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.about_license_title),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = GrayDark
                    )
                    Text(
                        text = stringResource(R.string.about_license_value),
                        fontSize = 12.sp,
                        color = WeiboOrange,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = GrayLight
                )
            }
        }
    }
}
