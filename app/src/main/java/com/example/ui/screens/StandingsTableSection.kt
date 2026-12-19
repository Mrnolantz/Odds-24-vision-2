package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.StandingEntry
import com.example.ui.components.LeagueFilterBubbleRow
import com.example.ui.components.TeamCrestBubble
import com.example.ui.i18n.Odds24Strings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BubbleBorder
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedBubble
import com.example.ui.theme.LivePulseCoral
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.OddsMonoStyle
import com.example.ui.theme.PitchEmerald

val StandingLeagues = listOf("Premier League", "La Liga", "Serie A", "Bundesliga", "Ligue 1")

@Composable
fun StandingsTableCard(
    selectedLeague: String,
    standings: List<StandingEntry>,
    isLoading: Boolean,
    favoriteTeams: Set<String>,
    strings: Odds24Strings,
    onSelectLeague: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LeagueFilterBubbleRow(
            leagues = StandingLeagues,
            selectedLeague = selectedLeague,
            onSelectLeague = onSelectLeague
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("standings_table_card"),
            shape = RoundedCornerShape(26.dp),
            color = ElevatedBubble,
            border = BorderStroke(1.dp, BubbleBorder)
        ) {
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PitchEmerald)
                    }
                }

                standings.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.noStandingsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.noStandingsSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Table Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MidnightSurface)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.standingsColPos,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(24.dp),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = strings.standingsColClub,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            StatColHeader(strings.standingsColP)
                            StatColHeader(strings.standingsColW)
                            StatColHeader(strings.standingsColD)
                            StatColHeader(strings.standingsColL)
                            StatColHeader(strings.standingsColGd, widthDp = 32)
                            Text(
                                text = strings.standingsColPts,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PitchEmerald,
                                modifier = Modifier.width(30.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                        HorizontalDivider(color = BubbleBorder)

                        standings.forEachIndexed { idx, row ->
                            val isFav = favoriteTeams.any { it.equals(row.teamName, ignoreCase = true) }
                            val zoneColor: Color = when {
                                row.rank <= 4 -> PitchEmerald
                                row.rank <= 6 -> ElectricCyan
                                idx >= standings.size - 3 && standings.size >= 16 -> LivePulseCoral
                                else -> Color.Transparent
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isFav) AmberGold.copy(alpha = 0.08f) else Color.Transparent)
                                    .minimumInteractiveComponentSize()
                                    .clickable { onToggleFavorite(row.teamName) }
                                    .padding(end = 12.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(28.dp)
                                        .background(zoneColor)
                                )
                                Text(
                                    text = row.rank.toString(),
                                    style = OddsMonoStyle.copy(fontSize = 12.sp),
                                    color = if (row.rank <= 4) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(28.dp),
                                    textAlign = TextAlign.Center
                                )
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TeamCrestBubble(
                                        shortName = row.teamName.take(3),
                                        accentHex = 0xFF10B981,
                                        badgeUrl = row.badgeUrl,
                                        size = 26.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = row.teamName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isFav) FontWeight.Bold else FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (row.form.isNotBlank()) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                row.form.take(5).forEach { ch ->
                                                    val dotColor = when (ch.uppercaseChar()) {
                                                        'W' -> PitchEmerald
                                                        'D' -> AmberGold
                                                        'L' -> LivePulseCoral
                                                        else -> BubbleBorder
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(dotColor)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Icon(
                                        imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                        contentDescription = if (isFav) strings.followingTeam else strings.followTeam,
                                        tint = if (isFav) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                StatCell(row.played.toString())
                                StatCell(row.win.toString())
                                StatCell(row.draw.toString())
                                StatCell(row.loss.toString())
                                StatCell(
                                    text = if (row.goalDiff > 0) "+${row.goalDiff}" else row.goalDiff.toString(),
                                    widthDp = 32
                                )
                                Text(
                                    text = row.points.toString(),
                                    style = OddsMonoStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    color = PitchEmerald,
                                    modifier = Modifier.width(30.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (idx < standings.lastIndex) {
                                HorizontalDivider(color = BubbleBorder.copy(alpha = 0.55f))
                            }
                        }

                        // Legend
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MidnightSurface)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ZoneLegend("UCL", PitchEmerald)
                            ZoneLegend("UEL", ElectricCyan)
                            ZoneLegend("REL", LivePulseCoral)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatColHeader(text: String, widthDp: Int = 22) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.width(widthDp.dp),
        textAlign = TextAlign.Center
    )
}

@Composable
private fun StatCell(text: String, widthDp: Int = 22) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.width(widthDp.dp),
        textAlign = TextAlign.Center
    )
}

@Composable
private fun ZoneLegend(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
