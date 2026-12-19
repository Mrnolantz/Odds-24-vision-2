package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.LeagueFilterBubbleRow
import com.example.ui.components.MatchBubbleCard
import com.example.ui.components.RealApiBadge
import com.example.ui.components.SimulatedDataBadge
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.BubbleBorder
import com.example.ui.theme.BubbleSurfaceHigh
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedBubble
import com.example.ui.theme.LivePulseCoral
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.PitchEmerald
import com.example.ui.viewmodel.Odds24UiState
import com.example.ui.viewmodel.ScheduleFilter

@Composable
fun LiveScoresScreen(
    state: Odds24UiState,
    onSelectLeague: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefreshClock: () -> Unit,
    onToggleAutoTicker: (Boolean) -> Unit,
    onMatchClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = stringsFor(state.appLanguage)
    val filteredLive = state.liveMatches.filter { match ->
        val leagueOk = state.selectedLeague == "All" || match.league == state.selectedLeague
        val query = state.searchQuery.trim()
        val searchOk = query.isEmpty() ||
            match.homeTeam.contains(query, ignoreCase = true) ||
            match.awayTeam.contains(query, ignoreCase = true) ||
            match.league.contains(query, ignoreCase = true)
        leagueOk && searchOk
    }.sortedByDescending { state.involvesFavorite(it) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = LivePulseCoral
                                )
                                Text(
                                    text = strings.liveCenterTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            SimulatedDataBadge(labelOverride = strings.demoBadge)
                        }

                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("refresh_live_button")
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onRefreshClock),
                            shape = RoundedCornerShape(50),
                            color = ElevatedBubble,
                            border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = strings.tickPlusOne,
                                    tint = PitchEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = strings.tickPlusOne,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PitchEmerald
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MidnightSurface,
                        border = BorderStroke(1.dp, BubbleBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.autoSimulateClock,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = strings.autoSimulateSub,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.autoLiveTicker,
                                onCheckedChange = onToggleAutoTicker,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = PitchEmerald
                                )
                            )
                        }
                    }

                    MatchSearchBar(
                        query = state.searchQuery,
                        placeholder = strings.searchPlaceholder,
                        onQueryChange = onSearchChange
                    )

                    LeagueFilterBubbleRow(
                        leagues = state.availableLeagues,
                        selectedLeague = state.selectedLeague,
                        allLabel = strings.allLeagues,
                        onSelectLeague = onSelectLeague
                    )
                }
            }

            if (filteredLive.isEmpty()) {
                item {
                    EmptyMatchStateBubble(
                        title = strings.noLiveTitle,
                        subtitle = strings.noLiveSubtitle
                    )
                }
            } else {
                items(filteredLive, key = { it.id }) { match ->
                    MatchBubbleCard(
                        match = match,
                        isFavorite = state.involvesFavorite(match),
                        strings = strings,
                        onClick = { onMatchClick(match.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun FixturesAndResultsScreen(
    state: Odds24UiState,
    onSelectScheduleFilter: (ScheduleFilter) -> Unit,
    onSelectLeague: (String) -> Unit,
    onSelectStandingsLeague: (String) -> Unit,
    onToggleFavoriteTeam: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onSyncRemote: () -> Unit,
    onMatchClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = stringsFor(state.appLanguage)
    val sourceList = if (state.scheduleFilter == ScheduleFilter.FIXTURES) {
        state.upcomingMatches
    } else {
        state.finishedMatches
    }

    val hasRealMatches = sourceList.any { !it.isSimulatedData }

    val filtered = sourceList.filter { match ->
        val leagueOk = state.selectedLeague == "All" || match.league == state.selectedLeague
        val query = state.searchQuery.trim()
        val searchOk = query.isEmpty() ||
            match.homeTeam.contains(query, ignoreCase = true) ||
            match.awayTeam.contains(query, ignoreCase = true) ||
            match.league.contains(query, ignoreCase = true)
        leagueOk && searchOk
    }.sortedByDescending { state.involvesFavorite(it) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = when (state.scheduleFilter) {
                                        ScheduleFilter.FIXTURES -> Icons.Filled.CalendarMonth
                                        ScheduleFilter.RESULTS -> Icons.Filled.EmojiEvents
                                        ScheduleFilter.STANDINGS -> Icons.Filled.Leaderboard
                                    },
                                    contentDescription = null,
                                    tint = PitchEmerald
                                )
                                Text(
                                    text = strings.fixturesTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (hasRealMatches || state.scheduleFilter == ScheduleFilter.STANDINGS) {
                                RealApiBadge(compact = true, labelOverride = strings.realApiBadge)
                            } else {
                                SimulatedDataBadge(compact = true, labelOverride = strings.demoBadge)
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sync_real_api_button")
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = !state.isSyncingRemote) {
                                    if (state.scheduleFilter == ScheduleFilter.STANDINGS) {
                                        onSelectStandingsLeague(state.selectedStandingsLeague)
                                    } else {
                                        onSyncRemote()
                                    }
                                },
                            shape = RoundedCornerShape(50),
                            color = ElevatedBubble,
                            border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (state.isSyncingRemote || (state.scheduleFilter == ScheduleFilter.STANDINGS && state.isLoadingStandings)) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = PitchEmerald
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = strings.syncApiButton,
                                        tint = PitchEmerald,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Text(
                                    text = if (state.isSyncingRemote) strings.syncingLabel else strings.syncApiButton,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PitchEmerald
                                )
                            }
                        }
                    }

                    // 3-Way Segmented Switcher: Fixtures | Results | Standings Table
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MidnightSurface,
                        border = BorderStroke(1.dp, BubbleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ScheduleSegmentPill(
                                title = strings.fixturesTab,
                                selected = state.scheduleFilter == ScheduleFilter.FIXTURES,
                                onClick = { onSelectScheduleFilter(ScheduleFilter.FIXTURES) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("segment_fixtures")
                            )
                            ScheduleSegmentPill(
                                title = strings.resultsTab,
                                selected = state.scheduleFilter == ScheduleFilter.RESULTS,
                                onClick = { onSelectScheduleFilter(ScheduleFilter.RESULTS) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("segment_results")
                            )
                            ScheduleSegmentPill(
                                title = strings.standingsTab,
                                selected = state.scheduleFilter == ScheduleFilter.STANDINGS,
                                onClick = { onSelectScheduleFilter(ScheduleFilter.STANDINGS) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("segment_standings")
                            )
                        }
                    }

                    if (state.scheduleFilter != ScheduleFilter.STANDINGS) {
                        MatchSearchBar(
                            query = state.searchQuery,
                            placeholder = strings.searchPlaceholder,
                            onQueryChange = onSearchChange
                        )

                        LeagueFilterBubbleRow(
                            leagues = state.availableLeagues,
                            selectedLeague = state.selectedLeague,
                            allLabel = strings.allLeagues,
                            onSelectLeague = onSelectLeague
                        )
                    }
                }
            }

            if (state.scheduleFilter == ScheduleFilter.STANDINGS) {
                item {
                    StandingsTableCard(
                        selectedLeague = state.selectedStandingsLeague,
                        standings = state.standings,
                        isLoading = state.isLoadingStandings,
                        favoriteTeams = state.favoriteTeams,
                        strings = strings,
                        onSelectLeague = onSelectStandingsLeague,
                        onToggleFavorite = onToggleFavoriteTeam
                    )
                }
            } else if (filtered.isEmpty()) {
                item {
                    EmptyMatchStateBubble(
                        title = strings.noLiveTitle,
                        subtitle = strings.noLiveSubtitle
                    )
                }
            } else {
                items(filtered, key = { it.id }) { match ->
                    MatchBubbleCard(
                        match = match,
                        isFavorite = state.involvesFavorite(match),
                        strings = strings,
                        onClick = { onMatchClick(match.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduleSegmentPill(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) PitchEmerald else MidnightSurface
    ) {
        Box(
            modifier = Modifier.padding(vertical = 11.dp, horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MatchSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "Search team or league..."
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant)
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = "Search matches",
                tint = ElectricCyan
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(24.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PitchEmerald,
            unfocusedBorderColor = BubbleBorder,
            focusedContainerColor = ElevatedBubble,
            unfocusedContainerColor = ElevatedBubble
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("match_search_input")
    )
}

@Composable
fun EmptyMatchStateBubble(
    title: String,
    subtitle: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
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
                imageVector = Icons.Filled.SportsSoccer,
                contentDescription = null,
                tint = BubbleSurfaceHigh,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
