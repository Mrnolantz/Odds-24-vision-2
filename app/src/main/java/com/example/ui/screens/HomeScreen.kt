package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.MatchEntity
import com.example.data.model.NewsUpdateEntity
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.LivePulsePill
import com.example.ui.components.MatchBubbleCard
import com.example.ui.components.TeamCrestBubble
import com.example.ui.i18n.Odds24Strings
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BubbleBorder
import com.example.ui.theme.BubbleSurfaceHigh
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedBubble
import com.example.ui.theme.LivePulseCoral
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldContainer
import com.example.ui.theme.ScoreMonoStyle
import com.example.ui.viewmodel.Odds24Tab
import com.example.ui.viewmodel.Odds24UiState

@Composable
fun HomeDashboardScreen(
    state: Odds24UiState,
    onNavigateTab: (Odds24Tab) -> Unit,
    onOpenResults: () -> Unit,
    onOpenStandings: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onMatchClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = stringsFor(state.appLanguage)
    val spotlightMatch = state.liveMatches.firstOrNull { state.involvesFavorite(it) }
        ?: state.liveMatches.firstOrNull()
        ?: state.upcomingMatches.firstOrNull()

    val displayedUpcoming = state.upcomingMatches
        .let { list -> if (state.favoritesOnly) list.filter { state.involvesFavorite(it) } else list }
        .sortedByDescending { state.involvesFavorite(it) }
        .take(5)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Broadcast Hero with Live Match Spotlight & Language Switch
            item {
                HeroLiveSpotlightBanner(
                    state = state,
                    strings = strings,
                    spotlightMatch = spotlightMatch,
                    onToggleLanguage = onToggleLanguage,
                    onMatchClick = onMatchClick
                )
            }

            // 2. Quick Stat Bubbles + Standings Shortcut
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickStatBubble(
                        label = strings.quickStatsLive,
                        count = state.liveMatches.size.toString(),
                        accent = LivePulseCoral,
                        icon = Icons.Filled.Bolt,
                        onClick = { onNavigateTab(Odds24Tab.LIVE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_stat_live")
                    )
                    QuickStatBubble(
                        label = strings.quickStatsFixtures,
                        count = state.upcomingMatches.size.toString(),
                        accent = ElectricCyan,
                        icon = Icons.Filled.CalendarMonth,
                        onClick = { onNavigateTab(Odds24Tab.FIXTURES) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_stat_fixtures")
                    )
                    QuickStatBubble(
                        label = strings.quickStatsResults,
                        count = state.finishedMatches.size.toString(),
                        accent = PitchEmerald,
                        icon = Icons.Filled.EmojiEvents,
                        onClick = onOpenResults,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_stat_results")
                    )
                    QuickStatBubble(
                        label = strings.standingsTab,
                        count = if (state.standings.isNotEmpty()) state.standings.size.toString() else "5",
                        accent = AmberGold,
                        icon = Icons.Filled.Leaderboard,
                        onClick = onOpenStandings,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_stat_standings")
                    )
                }
            }

            // 3. Favorite Teams Quick Filter Strip
            if (state.favoriteTeams.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = AmberGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${strings.favoriteTeamsTitle}: ${state.favoriteTeams.take(2).joinToString(", ")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_favorites_toggle")
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onToggleFavoritesOnly),
                            shape = RoundedCornerShape(50),
                            color = if (state.favoritesOnly) AmberGold.copy(alpha = 0.22f) else ElevatedBubble,
                            border = BorderStroke(
                                1.dp,
                                if (state.favoritesOnly) AmberGold else BubbleBorder
                            )
                        ) {
                            Text(
                                text = strings.favoritesOnly,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.favoritesOnly) AmberGold else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // 4. Live Match Carousel
            item {
                SectionHeaderRow(
                    title = strings.liveNowHeading,
                    actionLabel = strings.seeAll,
                    icon = Icons.Filled.Bolt,
                    accent = LivePulseCoral,
                    onActionClick = { onNavigateTab(Odds24Tab.LIVE) }
                )
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    items(state.liveMatches.sortedByDescending { state.involvesFavorite(it) }, key = { it.id }) { match ->
                        FeaturedLiveBubbleCard(
                            match = match,
                            isFavorite = state.involvesFavorite(match),
                            onClick = { onMatchClick(match.id) }
                        )
                    }
                }
            }

            // 5. Upcoming Highlights
            item {
                SectionHeaderRow(
                    title = strings.upcomingHeading,
                    actionLabel = strings.seeAll,
                    icon = Icons.Filled.CalendarMonth,
                    accent = ElectricCyan,
                    onActionClick = { onNavigateTab(Odds24Tab.FIXTURES) }
                )
            }

            items(displayedUpcoming, key = { "home_up_${it.id}" }) { match ->
                MatchBubbleCard(
                    match = match,
                    isFavorite = state.involvesFavorite(match),
                    strings = strings,
                    onClick = { onMatchClick(match.id) }
                )
            }

            // 6. Top Prediction Promo Banner
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_tips_promo")
                        .clip(RoundedCornerShape(26.dp))
                        .clickable { onNavigateTab(Odds24Tab.PREDICTIONS) },
                    shape = RoundedCornerShape(26.dp),
                    color = PitchEmeraldContainer,
                    border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TipsAndUpdates,
                                contentDescription = null,
                                tint = AmberGold,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = strings.predictionsTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = strings.predictionsSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 7. Football News Bubbles
            item {
                SectionHeaderRow(
                    title = strings.newsHeading,
                    actionLabel = strings.navClub,
                    icon = Icons.Filled.Newspaper,
                    accent = PitchEmerald,
                    onActionClick = { onNavigateTab(Odds24Tab.COMMUNITY) }
                )
            }

            items(state.newsUpdates, key = { it.id }) { item ->
                NewsBubbleCard(item = item)
            }
        }
    }
}

@Composable
private fun HeroLiveSpotlightBanner(
    state: Odds24UiState,
    strings: Odds24Strings,
    spotlightMatch: MatchEntity?,
    onToggleLanguage: () -> Unit,
    onMatchClick: (Int) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .clickable(enabled = spotlightMatch != null) {
                spotlightMatch?.let { onMatchClick(it.id) }
            },
        shape = RoundedCornerShape(30.dp),
        color = MidnightSurface,
        border = BorderStroke(1.dp, BubbleBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(238.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_stadium_hero),
                contentDescription = "Floodlit football stadium hero",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.45f),
                                MidnightSurface.copy(alpha = 0.86f),
                                ObsidianBg.copy(alpha = 0.97f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Brand top bar + EN/SW switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ODDS 24",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.tagline,
                            style = MaterialTheme.typography.labelMedium,
                            color = PitchEmerald
                        )
                    }
                    LanguageTogglePill(
                        language = state.appLanguage,
                        onToggle = onToggleLanguage
                    )
                }

                // Live Match Spotlight Panel
                if (spotlightMatch != null) {
                    val isLive = spotlightMatch.status == "LIVE"
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MidnightSurface.copy(alpha = 0.78f),
                        border = BorderStroke(
                            1.dp,
                            if (isLive) LivePulseCoral.copy(alpha = 0.48f) else PitchEmerald.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = spotlightMatch.league,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan
                                )
                                if (isLive) {
                                    LivePulsePill(minuteDisplay = spotlightMatch.minuteDisplay)
                                } else {
                                    Text(
                                        text = "${spotlightMatch.kickoffDate} • ${spotlightMatch.kickoffTime}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PitchEmerald
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TeamCrestBubble(
                                        shortName = spotlightMatch.homeShort,
                                        accentHex = spotlightMatch.homeColorHex,
                                        badgeUrl = spotlightMatch.homeBadgeUrl,
                                        size = 38.dp
                                    )
                                    Text(
                                        text = spotlightMatch.homeTeam,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = if (spotlightMatch.status == "UPCOMING") "VS" else "${spotlightMatch.homeScore} : ${spotlightMatch.awayScore}",
                                    style = ScoreMonoStyle.copy(fontSize = 22.sp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Text(
                                        text = spotlightMatch.awayTeam,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    TeamCrestBubble(
                                        shortName = spotlightMatch.awayShort,
                                        accentHex = spotlightMatch.awayColorHex,
                                        badgeUrl = spotlightMatch.awayBadgeUrl,
                                        size = 38.dp
                                    )
                                }
                            }

                            // Mini Possession Bar
                            if (isLive) {
                                val homePos = spotlightMatch.possessionHome.coerceIn(10, 90)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    LinearProgressIndicator(
                                        progress = { homePos / 100f },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = PitchEmerald,
                                        trackColor = ElectricCyan.copy(alpha = 0.45f)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "xG ${spotlightMatch.xGHome} • $homePos%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PitchEmerald
                                        )
                                        Text(
                                            text = "${100 - homePos}% • xG ${spotlightMatch.xGAway}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricCyan
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStatBubble(
    label: String,
    count: String,
    accent: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = ElevatedBubble,
        border = BorderStroke(1.dp, BubbleBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = count,
                style = ScoreMonoStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    icon: ImageVector,
    accent: Color,
    onActionClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Surface(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onActionClick),
            shape = RoundedCornerShape(50),
            color = BubbleSurfaceHigh
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = PitchEmerald,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun FeaturedLiveBubbleCard(
    match: MatchEntity,
    isFavorite: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(268.dp)
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(26.dp),
        color = ElevatedBubble,
        border = BorderStroke(
            1.dp,
            if (isFavorite) AmberGold.copy(alpha = 0.55f) else LivePulseCoral.copy(alpha = 0.42f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isFavorite) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Favorite",
                            tint = AmberGold,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = match.league,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                LivePulsePill(minuteDisplay = match.minuteDisplay)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    TeamCrestBubble(
                        shortName = match.homeShort,
                        accentHex = match.homeColorHex,
                        badgeUrl = match.homeBadgeUrl,
                        size = 34.dp
                    )
                    Text(
                        text = match.homeTeam,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = match.homeScore.toString(),
                    style = ScoreMonoStyle,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    TeamCrestBubble(
                        shortName = match.awayShort,
                        accentHex = match.awayColorHex,
                        badgeUrl = match.awayBadgeUrl,
                        size = 34.dp
                    )
                    Text(
                        text = match.awayTeam,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = match.awayScore.toString(),
                    style = ScoreMonoStyle,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun NewsBubbleCard(item: NewsUpdateEntity) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = ElevatedBubble,
        border = BorderStroke(1.dp, BubbleBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BubbleSurfaceHigh
                ) {
                    Text(
                        text = "${item.category} • ${item.leagueTag}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = item.publishedAgo,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = item.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
