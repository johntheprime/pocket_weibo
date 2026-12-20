package com.pocketweibo.ui.screens.topics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.prefs.DiscoverDensity
import com.pocketweibo.ui.components.HighlightText
import com.pocketweibo.ui.theme.PocketTheme
import com.pocketweibo.ui.util.RelativeTimePreset
import com.pocketweibo.ui.util.formatRelativeTime
import com.pocketweibo.ui.util.stripTopicPrefix
import java.util.Calendar

/**
 * F-110: segmented section switcher — a single rounded track with a raised pill for the
 * active section, replacing the old flat bar with underline tabs.
 */
@Composable
internal fun TopicsHeader(
    section: TopicsSection,
    topicCount: Int,
    todoCount: Int,
    onSectionChange: (TopicsSection) -> Unit
) {
    val colors = PocketTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .background(colors.surfaceMuted, RoundedCornerShape(24.dp))
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TopicSectionTab(
            label = stringResource(R.string.topics_section_topics, topicCount),
            selected = section == TopicsSection.TOPICS,
            onClick = { onSectionChange(TopicsSection.TOPICS) },
            modifier = Modifier.weight(1f)
        )
        TopicSectionTab(
            label = stringResource(R.string.topics_section_todo, todoCount),
            selected = section == TopicsSection.TODO,
            onClick = { onSectionChange(TopicsSection.TODO) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TopicSectionTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) colors.card else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) colors.accent else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun TopicListContent(
    topics: List<TopicItem>,
    query: String,
    listState: LazyListState,
    onTopicClick: (TopicItem) -> Unit
) {
    val colors = PocketTheme.colors
    val filtered = remember(topics, query) {
        val q = stripTopicPrefix(query)
        if (q.isEmpty()) topics else topics.filter { it.displayName.contains(q, ignoreCase = true) }
    }
    if (filtered.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(colors.accentSoft, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (query.isBlank()) Icons.Default.Tag else Icons.Default.Search,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = stringResource(
                        if (query.isBlank()) R.string.topics_empty_title else R.string.discover_empty_results
                    ),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(top = 14.dp)
                )
                if (query.isBlank()) {
                    Text(
                        text = stringResource(R.string.topics_empty_subtitle),
                        fontSize = 12.sp,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
        return
    }
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        items(filtered) { topic ->
            TopicCard(
                topic = topic,
                onClick = { onTopicClick(topic) }
            )
        }
    }
}

/** F-110: density-aware metrics shared by topic cards and todo rows. */
internal data class DiscoverDensityMetrics(
    val verticalGap: Dp,
    val cardPadding: Dp,
    val tileSize: Dp,
    val corner: Dp,
)

internal fun densityMetrics(density: DiscoverDensity): DiscoverDensityMetrics =
    when (density) {
        DiscoverDensity.COMPACT -> DiscoverDensityMetrics(
            verticalGap = 3.dp,
            cardPadding = 10.dp,
            tileSize = 34.dp,
            corner = 12.dp,
        )
        DiscoverDensity.COMFORTABLE -> DiscoverDensityMetrics(
            verticalGap = 6.dp,
            cardPadding = 14.dp,
            tileSize = 42.dp,
            corner = 14.dp,
        )
    }

@Composable
internal fun TopicCard(
    topic: TopicItem,
    onClick: () -> Unit,
    highlightKeywords: List<String> = emptyList()
) {
    val context = LocalContext.current
    val colors = PocketTheme.colors
    val style = PocketTheme.style.discover
    val metrics = densityMetrics(style.density)
    val compact = style.density == DiscoverDensity.COMPACT
    val lastActivity = context.resources.formatRelativeTime(
        topic.lastAt,
        RelativeTimePreset.FeedCard
    )
    val years = yearOf(topic.lastAt) - yearOf(topic.firstAt) + 1
    val cardCd = stringResource(
        R.string.topics_topic_cd,
        topic.displayName,
        topic.postCount,
        years
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = metrics.verticalGap)
            .clickable(onClick = onClick)
            .semantics { contentDescription = cardCd },
        shape = RoundedCornerShape(metrics.corner),
        color = colors.card
    ) {
        Row(
            modifier = Modifier.padding(metrics.cardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(metrics.tileSize)
                    .background(colors.accentSoft, RoundedCornerShape(metrics.tileSize / 3)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#",
                    color = colors.accent,
                    fontSize = if (compact) 17.sp else 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                HighlightText(
                    text = topic.displayName,
                    keywords = highlightKeywords,
                    style = TextStyle(
                        fontSize = if (compact) 14.sp else 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (style.showTopicMeta) {
                    Text(
                        text = stringResource(
                            R.string.topics_topic_meta,
                            topic.postCount,
                            topic.identityCount,
                            lastActivity
                        ),
                        fontSize = 12.sp,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = if (compact) 2.dp else 4.dp)
                    )
                }
                if (style.showTopicYearSpan && years > 1) {
                    Text(
                        text = stringResource(R.string.topics_topic_span, years),
                        fontSize = 11.sp,
                        color = colors.accent,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}

internal fun yearOf(timestamp: Long): Int =
    Calendar.getInstance().apply { timeInMillis = timestamp }.get(Calendar.YEAR)
