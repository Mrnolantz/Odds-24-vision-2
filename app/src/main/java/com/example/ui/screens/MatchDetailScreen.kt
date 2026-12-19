package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Square
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LocalUserPick
import com.example.data.model.MatchEntity
import com.example.data.model.MatchEvent
import com.example.ui.components.LivePulsePill
import com.example.ui.components.RealApiBadge
import com.example.ui.components.SimulatedDataBadge
import com.example.ui.components.TeamCrestBubble
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.Odds24Strings
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BubbleBorder
import com.example.ui.theme.BubbleSurfaceHigh
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedBubble
import com.example.ui.theme.LivePulseCoral
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.OddsMonoStyle
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldContainer
import com.example.ui.theme.ScoreMonoStyle
import com.example.ui.viewmodel.AiUiState

@Composable
fun MatchDetailScreen(
    match: MatchEntity,
    aiInsightState: AiUiState,
    appLanguage: AppLanguage = AppLanguage.EN,
    favoriteTeams: Set<String> = emptySet(),
    existingPrediction: LocalUserPick? = null,
    onToggleFavoriteTeam: (String) -> Unit = {},
    onSavePrediction: (pick: String, homeScore: Int, awayScore: Int) -> Unit = { _, _, _ -> },
    onGenerateAiInsight: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val strings = stringsFor(appLanguage)
    var selectedSubTab by remember { mutableIntStateOf(0) }
    val events = match.parsedEvents()
    val stats = match.toStats()

    val isHomeFav = favoriteTeams.any { it.equals(match.homeTeam, ignoreCase = true) }
    val isAwayFav = favoriteTeams.any { it.equals(match.awayTeam, ignoreCase = true) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column {
                            Text(
                                text = match.league,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = match.leagueCountry,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (match.isSimulatedData) {
                        SimulatedDataBadge(compact = true, labelOverride = strings.demoBadge)
                    } else {
                        RealApiBadge(compact = true, labelOverride = strings.realApiBadge)
                    }
                }
            }

            // Scoreboard Hero Card with Favorite Team Stars
            item {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = ElevatedBubble,
                    border = BorderStroke(1.dp, BubbleBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (match.status) {
                            "LIVE" -> LivePulsePill(minuteDisplay = match.minuteDisplay)
                            "FINISHED" -> Surface(
                                shape = RoundedCornerShape(50),
                                color = BubbleSurfaceHigh
                            ) {
                                Text(
                                    text = "FULL TIME • ${match.kickoffDate}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                            else -> Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${match.kickoffDate} • ${match.kickoffTime}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PitchEmerald,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TeamCrestBubble(
                                    shortName = match.homeShort,
                                    accentHex = match.homeColorHex,
                                    badgeUrl = match.homeBadgeUrl,
                                    size = 60.dp
                                )
                                Text(
                                    text = match.homeTeam,
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center
                                )
                                FollowClubChip(
                                    isFollowing = isHomeFav,
                                    strings = strings,
                                    onClick = { onToggleFavoriteTeam(match.homeTeam) }
                                )
                            }

                            Text(
                                text = if (match.status == "UPCOMING") "VS" else "${match.homeScore} : ${match.awayScore}",
                                style = ScoreMonoStyle.copy(fontSize = 32.sp),
                                color = if (match.status == "UPCOMING") PitchEmerald else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TeamCrestBubble(
                                    shortName = match.awayShort,
                                    accentHex = match.awayColorHex,
                                    badgeUrl = match.awayBadgeUrl,
                                    size = 60.dp
                                )
                                Text(
                                    text = match.awayTeam,
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center
                                )
                                FollowClubChip(
                                    isFollowing = isAwayFav,
                                    strings = strings,
                                    onClick = { onToggleFavoriteTeam(match.awayTeam) }
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = match.venue,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Interactive User Score Prediction Card
            if (match.status != "FINISHED") {
                item {
                    UserPredictionCard(
                        homeTeam = match.homeShort,
                        awayTeam = match.awayShort,
                        strings = strings,
                        existingPrediction = existingPrediction,
                        onSavePrediction = onSavePrediction
                    )
                }
            }

            // Gemini AI Match Scout Bubble
            item {
                AiMatchScoutBubble(
                    aiState = aiInsightState,
                    strings = strings,
                    onGenerate = onGenerateAiInsight
                )
            }

            // Sub-tab switcher
            item {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MidnightSurface,
                    border = BorderStroke(1.dp, BubbleBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Match Timeline", "Team Stats").forEachIndexed { index, title ->
                            val selected = selectedSubTab == index
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedSubTab = index },
                                shape = RoundedCornerShape(50),
                                color = if (selected) PitchEmerald else MidnightSurface
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (selectedSubTab == 0) {
                if (events.isEmpty()) {
                    item {
                        EmptyMatchStateBubble(
                            title = "Kickoff Pending",
                            subtitle = "Live match events and goalscorers will appear here once play begins."
                        )
                    }
                } else {
                    items(events) { event ->
                        MatchEventBubble(
                            event = event,
                            homeShort = match.homeShort,
                            awayShort = match.awayShort
                        )
                    }
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = ElevatedBubble,
                        border = BorderStroke(1.dp, BubbleBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            StatComparisonBar(
                                label = "Possession",
                                homeVal = "${stats.possessionHome}%",
                                awayVal = "${100 - stats.possessionHome}%",
                                homeFraction = stats.possessionHome / 100f
                            )
                            StatComparisonBar(
                                label = "Total Shots",
                                homeVal = stats.shotsHome.toString(),
                                awayVal = stats.shotsAway.toString(),
                                homeFraction = safeFraction(stats.shotsHome, stats.shotsAway)
                            )
                            StatComparisonBar(
                                label = "Shots on Target",
                                homeVal = stats.shotsOnTargetHome.toString(),
                                awayVal = stats.shotsOnTargetAway.toString(),
                                homeFraction = safeFraction(stats.shotsOnTargetHome, stats.shotsOnTargetAway)
                            )
                            StatComparisonBar(
                                label = "Corners",
                                homeVal = stats.cornersHome.toString(),
                                awayVal = stats.cornersAway.toString(),
                                homeFraction = safeFraction(stats.cornersHome, stats.cornersAway)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = stats.xGHome, style = OddsMonoStyle, color = PitchEmerald)
                                Text(text = "Expected Goals (xG)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(text = stats.xGAway, style = OddsMonoStyle, color = ElectricCyan)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FollowClubChip(
    isFollowing: Boolean,
    strings: Odds24Strings,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (isFollowing) AmberGold.copy(alpha = 0.2f) else MidnightSurface,
        border = BorderStroke(1.dp, if (isFollowing) AmberGold else BubbleBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isFollowing) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = if (isFollowing) strings.followingTeam else strings.followTeam,
                tint = if (isFollowing) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isFollowing) strings.followingTeam else strings.followTeam,
                style = MaterialTheme.typography.labelSmall,
                color = if (isFollowing) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun UserPredictionCard(
    homeTeam: String,
    awayTeam: String,
    strings: Odds24Strings,
    existingPrediction: LocalUserPick?,
    onSavePrediction: (pick: String, homeScore: Int, awayScore: Int) -> Unit
) {
    var pick by remember(existingPrediction) { mutableStateOf(existingPrediction?.pick ?: "HOME") }
    var homeScore by remember(existingPrediction) { mutableIntStateOf(existingPrediction?.predictedHomeScore ?: 2) }
    var awayScore by remember(existingPrediction) { mutableIntStateOf(existingPrediction?.predictedAwayScore ?: 1) }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = ElevatedBubble,
        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.TipsAndUpdates,
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = strings.makePrediction,
                        style = MaterialTheme.typography.titleMedium,
                        color = AmberGold
                    )
                }
                if (existingPrediction != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = PitchEmeraldContainer
                    ) {
                        Text(
                            text = "${strings.predictedLabel}: ${existingPrediction.predictedHomeScore}-${existingPrediction.predictedAwayScore}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PitchEmerald,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 1X2 Outcome Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("HOME" to strings.homeWin, "DRAW" to strings.drawPick, "AWAY" to strings.awayWin).forEach { (code, label) ->
                    val selected = pick == code
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                pick = code
                                if (code == "DRAW") {
                                    awayScore = homeScore
                                } else if (code == "HOME" && homeScore <= awayScore) {
                                    homeScore = awayScore + 1
                                } else if (code == "AWAY" && awayScore <= homeScore) {
                                    awayScore = homeScore + 1
                                }
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) PitchEmerald else MidnightSurface,
                        border = BorderStroke(1.dp, if (selected) PitchEmerald else BubbleBorder)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Scoreline Stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScoreStepper(label = homeTeam, value = homeScore) { homeScore = it.coerceIn(0, 15) }
                Text(":", style = ScoreMonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ScoreStepper(label = awayTeam, value = awayScore) { awayScore = it.coerceIn(0, 15) }
            }

            Button(
                onClick = { onSavePrediction(pick, homeScore, awayScore) },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = MidnightSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_user_prediction_button")
            ) {
                Text(
                    text = strings.savePrediction,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ScoreStepper(label: String, value: Int, onChange: (Int) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconButton(onClick = { onChange(value - 1) }) {
                Icon(imageVector = Icons.Filled.Remove, contentDescription = "Decrease $label score", tint = ElectricCyan)
            }
            Text(text = value.toString(), style = ScoreMonoStyle.copy(fontSize = 22.sp), color = MaterialTheme.colorScheme.onSurface)
            IconButton(onClick = { onChange(value + 1) }) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = "Increase $label score", tint = PitchEmerald)
            }
        }
    }
}

private fun safeFraction(home: Int, away: Int): Float {
    val total = home + away
    return if (total == 0) 0.5f else home.toFloat() / total.toFloat()
}

@Composable
private fun MatchEventBubble(
    event: MatchEvent,
    homeShort: String,
    awayShort: String
) {
    val isHome = event.teamSide == "HOME"
    val eventColor = when (event.type) {
        "GOAL" -> PitchEmerald
        "RED" -> LivePulseCoral
        else -> AmberGold
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ElevatedBubble,
        border = BorderStroke(1.dp, BubbleBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MidnightSurface
            ) {
                Text(
                    text = event.minute,
                    style = OddsMonoStyle,
                    color = eventColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            Icon(
                imageVector = if (event.type == "GOAL") Icons.Filled.SportsSoccer else Icons.Filled.Square,
                contentDescription = event.type,
                tint = eventColor,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${event.player} (${if (isHome) homeShort else awayShort})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = event.detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StatComparisonBar(
    label: String,
    homeVal: String,
    awayVal: String,
    homeFraction: Float
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = homeVal, style = OddsMonoStyle, color = PitchEmerald)
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = awayVal, style = OddsMonoStyle, color = ElectricCyan)
        }
        LinearProgressIndicator(
            progress = { homeFraction.coerceIn(0.05f, 0.95f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = PitchEmerald,
            trackColor = ElectricCyan.copy(alpha = 0.55f)
        )
    }
}

@Composable
private fun AiMatchScoutBubble(
    aiState: AiUiState,
    strings: Odds24Strings,
    onGenerate: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = ElevatedBubble,
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = strings.aiScoutTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = ElectricCyan
                    )
                }

                if (aiState is AiUiState.Idle || aiState is AiUiState.Error || aiState is AiUiState.Success) {
                    Button(
                        onClick = onGenerate,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald),
                        modifier = Modifier.testTag("ai_match_scout_button")
                    ) {
                        Text(
                            text = if (aiState is AiUiState.Success) strings.refreshAiBtn else strings.analyzeMatchBtn,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            when (aiState) {
                is AiUiState.Idle -> {
                    Text(
                        text = strings.aiScoutPromptHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                is AiUiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = ElectricCyan
                        )
                        Text(
                            text = "Scouting match momentum...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ElectricCyan
                        )
                    }
                }
                is AiUiState.Streaming -> {
                    Text(
                        text = aiState.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                is AiUiState.Success -> {
                    Text(
                        text = aiState.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                is AiUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LivePulseCoral.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = aiState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = LivePulseCoral,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}
