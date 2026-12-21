package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.BettingSlip
import com.example.data.remote.FootballNewsPost
import com.example.data.remote.SlipStatus
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.Odds24Strings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BubbleBorder
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedBubble
import com.example.ui.theme.LivePulseCoral
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldContainer
import com.example.ui.viewmodel.FeedTab
import com.example.ui.viewmodel.MikekaUiState
import com.example.ui.viewmodel.SlipFilter

private sealed class TimelineEntry(val key: String, val sortSeconds: Long) {
    data class Slip(val slip: BettingSlip) :
        TimelineEntry("slip_${slip.id}", slip.createdAt?.seconds ?: 0L)
    data class News(val post: FootballNewsPost) :
        TimelineEntry("news_${post.id}", post.createdAt?.seconds ?: 0L)
}

@Composable
fun MikekaFeedScreen(
    state: MikekaUiState,
    strings: Odds24Strings,
    onToggleLanguage: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectFeedTab: (FeedTab) -> Unit,
    onSelectFilter: (SlipFilter) -> Unit,
    onOpenCreateSlip: () -> Unit,
    onOpenAiChat: () -> Unit,
    onOpenAiNewsStudio: () -> Unit,
    onOpenJoinByCode: () -> Unit,
    onToggleLike: (BettingSlip) -> Unit,
    onOpenComments: (String) -> Unit,
    onUpdateStatus: (String, SlipStatus) -> Unit,
    onDeleteSlip: (String) -> Unit,
    onToggleNewsLike: (FootballNewsPost) -> Unit,
    onDeleteNews: (String) -> Unit,
    onCopyCodeFeedback: (String) -> Unit,
    onOpenGroup: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSearch by remember { mutableStateOf(state.slipSearchQuery.isNotEmpty()) }

    val timelineItems = remember(state.selectedFeedTab, state.filteredSlips, state.filteredNews) {
        when (state.selectedFeedTab) {
            FeedTab.ALL -> {
                (state.filteredSlips.map { TimelineEntry.Slip(it) } +
                    state.filteredNews.map { TimelineEntry.News(it) })
                    .sortedByDescending { it.sortSeconds }
            }
            FeedTab.MIKEKA -> state.filteredSlips.map { TimelineEntry.Slip(it) }
            FeedTab.NEWS -> state.filteredNews.map { TimelineEntry.News(it) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Compact editorial social Top App Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MidnightSurface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "ODDS 24",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(PitchEmerald)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showSearch = !showSearch },
                        modifier = Modifier.testTag("feed_search_toggle")
                    ) {
                        Icon(
                            imageVector = if (showSearch) Icons.Filled.Close else Icons.Filled.Search,
                            contentDescription = strings.searchSlipsPlaceholder,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onOpenCreateSlip,
                        modifier = Modifier.testTag("fab_post_mkeka")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = strings.postMkeka,
                            tint = PitchEmerald
                        )
                    }
                    MikekaLanguagePill(
                        language = state.appLanguage,
                        onToggle = onToggleLanguage,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
            }

            AnimatedVisibility(visible = showSearch) {
                OutlinedTextField(
                    value = state.slipSearchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(strings.searchSlipsPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                    trailingIcon = {
                        if (state.slipSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PitchEmerald,
                        unfocusedBorderColor = BubbleBorder,
                        focusedContainerColor = ElevatedBubble,
                        unfocusedContainerColor = ElevatedBubble
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("slip_search_input")
                )
            }

            // Crisp underline tabs: Zote | Mikeka | Habari
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                listOf(
                    FeedTab.ALL to strings.feedAll,
                    FeedTab.MIKEKA to strings.navMikeka,
                    FeedTab.NEWS to strings.feedNews
                ).forEach { (tab, label) ->
                    val selected = state.selectedFeedTab == tab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("feed_tab_${tab.name.lowercase()}")
                            .clickable { onSelectFeedTab(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 11.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(2.dp)
                                .background(if (selected) PitchEmerald else Color.Transparent)
                        )
                    }
                }
            }
            HorizontalDivider(color = BubbleBorder, thickness = 1.dp)
        }

        // Flat timeline feed
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(bottom = 104.dp)
        ) {
            // Stories / Quick Actions horizontal strip
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        StoryActionCircle(
                            icon = Icons.Filled.Add,
                            label = strings.storiesPostSlip,
                            accent = PitchEmerald,
                            onClick = onOpenCreateSlip,
                            tag = "story_post_slip"
                        )
                        StoryActionCircle(
                            icon = Icons.Filled.Newspaper,
                            label = strings.storiesAiNews,
                            accent = AmberGold,
                            onClick = onOpenAiNewsStudio,
                            tag = "story_ai_news"
                        )
                        StoryActionCircle(
                            icon = Icons.Filled.AutoAwesome,
                            label = strings.storiesAskAi,
                            accent = ElectricCyan,
                            onClick = onOpenAiChat,
                            tag = "story_ask_ai"
                        )
                        StoryActionCircle(
                            icon = Icons.Filled.Link,
                            label = strings.storiesJoinCode,
                            accent = MaterialTheme.colorScheme.onSurface,
                            onClick = onOpenJoinByCode,
                            tag = "story_join_code"
                        )
                        state.myGroups.take(4).forEach { group ->
                            StoryGroupCircle(
                                name = group.name,
                                onClick = { onOpenGroup(group.id) }
                            )
                        }
                    }
                    HorizontalDivider(color = BubbleBorder, thickness = 1.dp)
                }
            }

            // Slip status filter row (only when viewing slips)
            if (state.selectedFeedTab == FeedTab.MIKEKA || state.selectedFeedTab == FeedTab.ALL) {
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple(SlipFilter.ALL, strings.filterAll, PitchEmerald),
                                Triple(SlipFilter.PENDING, strings.filterPending, AmberGold),
                                Triple(SlipFilter.WON, strings.filterWon, PitchEmerald),
                                Triple(SlipFilter.LOST, strings.filterLost, LivePulseCoral)
                            ).forEach { (filter, label, accent) ->
                                val selected = state.slipFilter == filter
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("slip_filter_${filter.name.lowercase()}")
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSelectFilter(filter) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) accent.copy(alpha = 0.18f) else ElevatedBubble,
                                    border = BorderStroke(1.dp, if (selected) accent else BubbleBorder)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = BubbleBorder, thickness = 1.dp)
                    }
                }
            }

            if (state.isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PitchEmerald)
                    }
                }
            } else if (timelineItems.isEmpty()) {
                item {
                    EmptyCommunityCard(
                        icon = if (state.selectedFeedTab == FeedTab.NEWS) Icons.Filled.Newspaper else Icons.Filled.ReceiptLong,
                        title = if (state.selectedFeedTab == FeedTab.NEWS) strings.emptyNewsTitle else strings.emptySlipsTitle,
                        subtitle = if (state.selectedFeedTab == FeedTab.NEWS) strings.emptyNewsSubtitle else strings.emptySlipsSubtitle,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                items(timelineItems, key = { it.key }) { entry ->
                    when (entry) {
                        is TimelineEntry.Slip -> BettingSlipCard(
                            slip = entry.slip,
                            currentUid = state.uid,
                            strings = strings,
                            onToggleLike = { onToggleLike(entry.slip) },
                            onOpenComments = { onOpenComments(entry.slip.id) },
                            onUpdateStatus = { status -> onUpdateStatus(entry.slip.id, status) },
                            onDelete = { onDeleteSlip(entry.slip.id) },
                            onCopyCodeFeedback = onCopyCodeFeedback,
                            onOpenGroup = onOpenGroup
                        )
                        is TimelineEntry.News -> FootballNewsCard(
                            post = entry.post,
                            currentUid = state.uid,
                            strings = strings,
                            onToggleLike = { onToggleNewsLike(entry.post) },
                            onDelete = { onDeleteNews(entry.post.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryActionCircle(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    tag: String
) {
    Column(
        modifier = Modifier
            .width(64.dp)
            .minimumInteractiveComponentSize()
            .testTag(tag)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(ElevatedBubble)
                .border(1.5.dp, accent.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StoryGroupCircle(
    name: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(64.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(PitchEmeraldContainer)
                .border(1.5.dp, PitchEmerald.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = name.take(2).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = PitchEmerald
            )
        }
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MikekaLanguagePill(
    language: AppLanguage,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("language_toggle_pill")
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(8.dp),
        color = ElevatedBubble,
        border = BorderStroke(1.dp, BubbleBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "SW",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (language == AppLanguage.SW) FontWeight.Bold else FontWeight.Normal,
                color = if (language == AppLanguage.SW) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(text = "/", style = MaterialTheme.typography.labelSmall, color = BubbleBorder)
            Text(
                text = "EN",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (language == AppLanguage.EN) FontWeight.Bold else FontWeight.Normal,
                color = if (language == AppLanguage.EN) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun EmptyCommunityCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = ElevatedBubble,
        border = BorderStroke(1.dp, BubbleBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PitchEmerald.copy(alpha = 0.7f),
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
