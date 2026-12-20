package com.pocketweibo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.pocketweibo.R
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.data.prefs.TabBarItemStyle
import com.pocketweibo.ui.theme.PocketTheme
import com.pocketweibo.ui.theme.TabBackground
import com.pocketweibo.ui.theme.TabSelected
import com.pocketweibo.ui.theme.TabUnselected

enum class MainTab {
    HOME,
    PHOTO,
    PLUS,
    DISCOVER,
    ME
}

@Composable
private fun MainTab.tabLabel(): String = stringResource(
    when (this) {
        MainTab.HOME -> R.string.tab_home
        MainTab.PHOTO -> R.string.tab_photo
        MainTab.PLUS -> R.string.tab_compose_cd
        MainTab.DISCOVER -> R.string.tab_discover
        MainTab.ME -> R.string.tab_me
    }
)

@Composable
fun WeiboBottomTabBar(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    /** Home tab only: use for double-tap-to-top handling; single-tap still selects Home. */
    onHomeTabClick: () -> Unit,
    onPlusClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chrome = PocketTheme.style.chrome
    val itemStyle = chrome.tabBarItemStyle
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(TabBackground)
    ) {
        TabItem(
            title = MainTab.HOME.tabLabel(),
            selectedIcon = Icons.Filled.Home,
            unselectedIcon = Icons.Outlined.Home,
            isSelected = selectedTab == MainTab.HOME,
            itemStyle = itemStyle,
            onClick = onHomeTabClick
        )
        if (chrome.showPhotoTab) {
            TabItem(
                title = MainTab.PHOTO.tabLabel(),
                selectedIcon = Icons.Filled.Image,
                unselectedIcon = Icons.Outlined.Image,
                isSelected = selectedTab == MainTab.PHOTO,
                itemStyle = itemStyle,
                onClick = { onTabSelected(MainTab.PHOTO) }
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(56.dp)
                .clickable(onClick = onPlusClick),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(TabSelected, shape = androidx.compose.foundation.shape.CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = MainTab.PLUS.tabLabel(),
                        tint = PocketTheme.colors.onAccent,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        if (chrome.showDiscoverTab) {
            TabItem(
                title = MainTab.DISCOVER.tabLabel(),
                selectedIcon = Icons.Filled.Search,
                unselectedIcon = Icons.Outlined.Search,
                isSelected = selectedTab == MainTab.DISCOVER,
                itemStyle = itemStyle,
                onClick = { onTabSelected(MainTab.DISCOVER) }
            )
        }
        TabItem(
            title = MainTab.ME.tabLabel(),
            selectedIcon = Icons.Filled.Person,
            unselectedIcon = Icons.Outlined.Person,
            isSelected = selectedTab == MainTab.ME,
            itemStyle = itemStyle,
            onClick = { onTabSelected(MainTab.ME) }
        )
    }
}

@Composable
private fun RowScope.TabItem(
    title: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    isSelected: Boolean,
    itemStyle: TabBarItemStyle,
    onClick: () -> Unit
) {
    val tint = if (isSelected) TabSelected else TabUnselected
    Column(
        modifier = Modifier
            .weight(1f)
            .height(56.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when (itemStyle) {
            TabBarItemStyle.ICON_AND_LABEL -> {
                Icon(
                    imageVector = if (isSelected) selectedIcon else unselectedIcon,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = title,
                    fontSize = 10.sp,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TabBarItemStyle.ICON_ONLY -> {
                Icon(
                    imageVector = if (isSelected) selectedIcon else unselectedIcon,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.size(26.dp)
                )
            }
            TabBarItemStyle.LABEL_ONLY -> {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
