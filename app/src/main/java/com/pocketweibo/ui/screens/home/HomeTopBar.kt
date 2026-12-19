package com.pocketweibo.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pocketweibo.R
import com.pocketweibo.data.prefs.ChromeStyle
import com.pocketweibo.ui.components.PocketDropdownMenu
import com.pocketweibo.ui.components.PocketMenuItem
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.theme.WeiboOrange

/**
 * F-103: Home top bar extracted from HomeScreen so HomeScreen stays within the file-size budget.
 * Honors [ChromeStyle]: title text/visibility, quick-access dropdown, search button and more menu.
 */
@Composable
internal fun HomeTopBar(
    chrome: ChromeStyle,
    homeTitleText: String,
    search: HomeSearchState,
    onSearchChange: (HomeSearchState) -> Unit,
    onOpenSettings: () -> Unit,
    onNavigateToDiscover: () -> Unit,
    onTitleClick: () -> Unit,
) {
    var moreMenuExpanded by remember { mutableStateOf(false) }
    val showQuickMenu = chrome.showHomeTitle && chrome.showHomeQuickAccessMenu

    val searchIcon: @Composable (() -> Unit)? = if (chrome.showHomeSearch) {
        {
            Box {
                IconButton(onClick = {
                    onSearchChange(
                        if (search.open) search.close()
                        else search.copy(open = true).cursorAtEnd()
                    )
                }) {
                    Icon(
                        imageVector = if (search.isActive) {
                            Icons.Filled.PersonSearch
                        } else {
                            Icons.Outlined.PersonSearch
                        },
                        contentDescription = stringResource(R.string.home_search_cd),
                        tint = WeiboOrange,
                        modifier = Modifier.size(24.dp)
                    )
                }
                // A hidden bar still filters the feed; keep that state visible.
                if (search.isActive && !search.open) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 8.dp)
                            .size(6.dp)
                            .background(WeiboOrange, CircleShape)
                    )
                }
            }
        }
    } else {
        null
    }

    val moreMenuIcon: @Composable (() -> Unit)? = if (chrome.showHomeMoreMenu) {
        {
            Box {
                IconButton(onClick = { moreMenuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.home_more_cd),
                        tint = WeiboOrange,
                        modifier = Modifier.size(24.dp)
                    )
                }
                PocketDropdownMenu(
                    expanded = moreMenuExpanded,
                    onDismissRequest = { moreMenuExpanded = false },
                    header = stringResource(R.string.home_more_header)
                ) {
                    PocketMenuItem(
                        text = stringResource(R.string.home_more_settings),
                        icon = Icons.Default.Settings,
                        onClick = {
                            moreMenuExpanded = false
                            onOpenSettings()
                        }
                    )
                    PocketMenuItem(
                        text = stringResource(R.string.home_more_discover),
                        icon = Icons.Default.Explore,
                        onClick = {
                            moreMenuExpanded = false
                            onNavigateToDiscover()
                        }
                    )
                }
            }
        }
    } else {
        null
    }

    WeiboTitleBar(
        title = if (chrome.showHomeTitle) homeTitleText else "",
        showDropdown = showQuickMenu,
        onTitleClick = { if (showQuickMenu) onTitleClick() },
        titleDropdownContentDescription = if (showQuickMenu) {
            stringResource(R.string.home_title_open_menu_cd)
        } else {
            null
        },
        leftIcon = searchIcon,
        rightIcon = moreMenuIcon
    )
}
