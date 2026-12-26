package com.pocketweibo.ui.screens.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.ui.theme.GrayLight
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.Surface
import com.pocketweibo.ui.theme.WeiboOrange
import com.pocketweibo.ui.util.TopicTag

/** Compact recent-hashtag strip docked above the compose action bar, one tap to insert. */
@Composable
internal fun ComposeRecentTopicsBar(
    topics: List<TopicTag>,
    onSelectTopic: (TopicTag) -> Unit,
    modifier: Modifier = Modifier
) {
    if (topics.isEmpty()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Surface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(GrayLight.copy(alpha = 0.6f))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.compose_recent_topics),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = GrayMiddle,
                maxLines = 1
            )
        }
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(topics, key = { it.key }) { topic ->
                val chipCd = stringResource(R.string.compose_recent_topic_chip_cd, topic.displayName)
                val shape = RoundedCornerShape(50)
                Box(
                    modifier = Modifier
                        .clip(shape)
                        .background(WeiboOrange.copy(alpha = 0.08f))
                        .border(1.dp, WeiboOrange.copy(alpha = 0.22f), shape)
                        .semantics { contentDescription = chipCd }
                        .clickable(role = Role.Button, onClick = { onSelectTopic(topic) })
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#${topic.displayName}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = WeiboOrange,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
