package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.data.model.MatchEntity
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.Odds24Strings
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BubbleBorder
import com.example.ui.theme.BubbleSurfaceHigh
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedBubble
import com.example.ui.theme.LiveCoralContainer
import com.example.ui.theme.LivePulseCoral
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.OddsMonoStyle
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldContainer
import com.example.ui.theme.ScoreMonoStyle
import com.example.ui.viewmodel.Odds24Tab

@Composable
fun LanguageTogglePill(
    language: AppLanguage,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("language_toggle_pill")
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(50),
        color = MidnightSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "EN",
                style = MaterialTheme.typography.labelSmall,
                color = if (language == AppLanguage.EN) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (language == AppLanguage.EN) FontWeight.Bold else FontWeight.Normal
            )
            Text(
                text = "|",
                style = MaterialTheme.typography.labelSmall,
                color = BubbleBorder
            )
            Text(
                text = "SW",
                style = MaterialTheme.typography.labelSmall,
                color = if (language == AppLanguage.SW) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (language == AppLanguage.SW) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
fun SimulatedDataBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    labelOverride: String? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Science,
                contentDescription = "Simulated demo data",
                tint = ElectricCyan,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = labelOverride ?: if (compact) "DEMO" else "SIMULATED DEMO",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan
            )
        }
    }
}

@Composable
fun RealApiBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    labelOverride: String? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = PitchEmeraldContainer,
        border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Bolt,
                contentDescription = "Real API data",
                tint = PitchEmerald,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = labelOverride ?: if (compact) "LIVE API" else "THESPORTSDB",
                style = MaterialTheme.typography.labelSmall,
                color = PitchEmerald
            )
        }
    }
}

@Composable
fun LivePulsePill(
    minuteDisplay: String,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = LiveCoralContainer,
        border = BorderStroke(1.dp, LivePulseCoral.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(pulseAlpha)
                    .clip(CircleShape)
                    .background(LivePulseCoral)
            )
            Text(
                text = "LIVE $minuteDisplay",
                style = MaterialTheme.typography.labelSmall,
                color = LivePulseCoral
            )
        }
    }
}

@Composable
fun TeamCrestBubble(
    shortName: String,
    accentHex: Long,
    badgeUrl: String = "",
    size: Dp = 44.dp
) {
    val teamColor = Color(accentHex)
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        teamColor.copy(alpha = 0.28f),
                        BubbleSurfaceHigh
                    )
                )
            )
            .border(1.5.dp, teamColor.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (badgeUrl.isNotBlank()) {
            SubcomposeAsyncImage(
                model = badgeUrl,
                contentDescription = "$shortName crest",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp),
                loading = {
                    MonogramLabel(shortName = shortName)
                },
                error = {
                    MonogramLabel(shortName = shortName)
                }
            )
        } else {
            MonogramLabel(shortName = shortName)
        }
    }
}

@Composable
private fun MonogramLabel(shortName: String) {
    Text(
        text = shortName.take(3).uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold
    )
}

@Composable
fun MatchBubbleCard(
    match: MatchEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    strings: Odds24Strings = stringsFor(AppLanguage.EN)
) {
    val isLive = match.status == "LIVE"
    val isFinished = match.status == "FINISHED"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("match_card_${match.id}")
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(26.dp),
        color = ElevatedBubble,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isLive -> LivePulseCoral.copy(alpha = 0.45f)
                isFavorite -> AmberGold.copy(alpha = 0.50f)
                else -> BubbleBorder
            }
        )
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            if (isLive) LiveCoralContainer.copy(alpha = 0.22f) else BubbleSurfaceHigh.copy(alpha = 0.48f),
                            MidnightSurface
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isFavorite) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Favorite club match",
                            tint = AmberGold,
                            modifier = Modifier.size(15.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.SportsSoccer,
                            contentDescription = null,
                            tint = PitchEmerald,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "${match.league} • ${match.leagueCountry}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (match.isSimulatedData) {
                        SimulatedDataBadge(compact = true, labelOverride = strings.demoBadge)
                    } else {
                        RealApiBadge(compact = true, labelOverride = strings.realApiBadge)
                    }
                    when {
                        isLive -> LivePulsePill(minuteDisplay = match.minuteDisplay)
                        isFinished -> Surface(
                            shape = RoundedCornerShape(50),
                            color = BubbleSurfaceHigh
                        ) {
                            Text(
                                text = "FT",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        else -> Surface(
                            shape = RoundedCornerShape(50),
                            color = PitchEmeraldContainer
                        ) {
                            Text(
                                text = match.kickoffTime,
                                style = MaterialTheme.typography.labelSmall,
                                color = PitchEmerald,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Home team
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TeamCrestBubble(
                        shortName = match.homeShort,
                        accentHex = match.homeColorHex,
                        badgeUrl = match.homeBadgeUrl
                    )
                    Text(
                        text = match.homeTeam,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Center Score / Kickoff Pill
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MidnightSurface,
                    border = BorderStroke(1.dp, if (isLive) LivePulseCoral.copy(alpha = 0.35f) else BubbleBorder),
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (match.status == "UPCOMING") {
                            Text(
                                text = "VS",
                                style = ScoreMonoStyle.copy(fontSize = 18.sp),
                                color = PitchEmerald
                            )
                            Text(
                                text = match.kickoffDate,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "${match.homeScore} : ${match.awayScore}",
                                style = ScoreMonoStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isLive) "IN PLAY" else match.kickoffDate,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isLive) LivePulseCoral else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Away team
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TeamCrestBubble(
                        shortName = match.awayShort,
                        accentHex = match.awayColorHex,
                        badgeUrl = match.awayBadgeUrl
                    )
                    Text(
                        text = match.awayTeam,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = match.venue,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = strings.matchDetails,
                    style = MaterialTheme.typography.labelMedium,
                    color = PitchEmerald
                )
            }
        }
    }
}

@Composable
fun LeagueFilterBubbleRow(
    leagues: List<String>,
    selectedLeague: String,
    onSelectLeague: (String) -> Unit,
    modifier: Modifier = Modifier,
    allLabel: String = "All"
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        leagues.forEach { league ->
            val selected = league == selectedLeague
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("league_chip_$league")
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelectLeague(league) },
                shape = RoundedCornerShape(50),
                color = if (selected) PitchEmerald else ElevatedBubble,
                border = BorderStroke(
                    1.dp,
                    if (selected) PitchEmerald else BubbleBorder
                )
            ) {
                Text(
                    text = if (league == "All") allLabel else league,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
fun FloatingBottomNavBar(
    selectedTab: Odds24Tab,
    liveCount: Int,
    onSelectTab: (Odds24Tab) -> Unit,
    modifier: Modifier = Modifier,
    strings: Odds24Strings = stringsFor(AppLanguage.EN)
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("floating_bottom_nav"),
            shape = RoundedCornerShape(32.dp),
            color = MidnightSurface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, BubbleBorder),
            shadowElevation = 14.dp,
            tonalElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Odds24Tab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) PitchEmeraldContainer else Color.Transparent,
                        animationSpec = spring(),
                        label = "nav_bg"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = spring(),
                        label = "nav_fg"
                    )
                    val icon = when (tab) {
                        Odds24Tab.HOME -> if (isSelected) Icons.Filled.Home else Icons.Outlined.Home
                        Odds24Tab.LIVE -> if (isSelected) Icons.Filled.Bolt else Icons.Outlined.Bolt
                        Odds24Tab.FIXTURES -> if (isSelected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
                        Odds24Tab.PREDICTIONS -> if (isSelected) Icons.Filled.TipsAndUpdates else Icons.Outlined.TipsAndUpdates
                        Odds24Tab.COMMUNITY -> if (isSelected) Icons.Filled.Forum else Icons.Outlined.Forum
                        Odds24Tab.PROFILE -> if (isSelected) Icons.Filled.Person else Icons.Outlined.Person
                    }
                    val shortLabel = when (tab) {
                        Odds24Tab.HOME -> strings.navHome
                        Odds24Tab.LIVE -> strings.navLive
                        Odds24Tab.FIXTURES -> strings.navFixtures
                        Odds24Tab.PREDICTIONS -> strings.navTips
                        Odds24Tab.COMMUNITY -> strings.navClub
                        Odds24Tab.PROFILE -> strings.navProfile
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("nav_${tab.name.lowercase()}")
                            .clip(RoundedCornerShape(24.dp))
                            .background(bgColor)
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 8.dp, horizontal = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = shortLabel,
                                    tint = contentColor,
                                    modifier = Modifier.size(21.dp)
                                )
                                if (tab == Odds24Tab.LIVE && liveCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(LivePulseCoral)
                                    )
                                }
                            }
                            Text(
                                text = shortLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                                    fontSize = 10.sp
                                ),
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OddsPill(
    label: String,
    value: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) PitchEmeraldContainer else MidnightSurface,
        border = BorderStroke(
            1.dp,
            if (highlighted) PitchEmerald.copy(alpha = 0.6f) else BubbleBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = OddsMonoStyle,
                color = if (highlighted) PitchEmerald else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
