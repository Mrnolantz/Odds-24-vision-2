package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LocalLeaderboardEntry
import com.example.data.model.LocalUserPick
import com.example.data.model.PredictionEntity
import com.example.ui.components.OddsPill
import com.example.ui.components.SimulatedDataBadge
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
import com.example.ui.theme.OddsMonoStyle
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldContainer
import com.example.ui.viewmodel.AiChatMessage
import com.example.ui.viewmodel.AiUiState
import com.example.ui.viewmodel.Odds24UiState

@Composable
fun PredictionsScreen(
    state: Odds24UiState,
    chatMessages: List<AiChatMessage>,
    chatState: AiUiState,
    onSendAiPrompt: (String) -> Unit,
    onClearAiChat: () -> Unit,
    onMatchClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = stringsFor(state.appLanguage)
    var sectionTab by remember { mutableIntStateOf(0) } // 0=All Picks, 1=My Picks, 2=Leaderboard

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
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, BubbleBorder),
                    color = MidnightSurface
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(156.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_tactical_pitch),
                            contentDescription = "Tactical pitch model",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            ObsidianBg.copy(alpha = 0.55f),
                                            MidnightSurface.copy(alpha = 0.94f)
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
                                        tint = AmberGold
                                    )
                                    Text(
                                        text = strings.predictionsTitle,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                SimulatedDataBadge(compact = true, labelOverride = strings.demoBadge)
                            }
                            Text(
                                text = strings.predictionsSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // ODDS 24 AI Analyst Chat Bubble
            item {
                AiAnalystBubbleCard(
                    strings = strings,
                    chatMessages = chatMessages,
                    chatState = chatState,
                    onSendPrompt = onSendAiPrompt,
                    onClearChat = onClearAiChat
                )
            }

            // 3-Way Section Switcher: All Picks | My Picks | Leaderboard
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0 to strings.picksTab, 1 to strings.myPicksTab, 2 to strings.leaderboardTab).forEach { (idx, label) ->
                        val selected = sectionTab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("prediction_section_$idx")
                                .clip(RoundedCornerShape(50))
                                .clickable { sectionTab = idx },
                            shape = RoundedCornerShape(50),
                            color = if (selected) PitchEmerald else ElevatedBubble,
                            border = BorderStroke(1.dp, if (selected) PitchEmerald else BubbleBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            when (sectionTab) {
                0 -> {
                    items(state.predictions, key = { it.id }) { prediction ->
                        PredictionBubbleCard(
                            prediction = prediction,
                            onOpenMatch = {
                                if (prediction.matchId > 0) onMatchClick(prediction.matchId)
                            }
                        )
                    }
                }

                1 -> {
                    val picks = state.localUserPicks
                    if (picks.isEmpty()) {
                        item {
                            EmptyMatchStateBubble(
                                title = strings.myPicksTab,
                                subtitle = strings.localOnlyNotice
                            )
                        }
                    } else {
                        items(picks, key = { "p_${it.matchId}" }) { pick ->
                            UserPickRowCard(
                                pick = pick,
                                onOpenMatch = { onMatchClick(pick.matchId) }
                            )
                        }
                    }
                }

                2 -> {
                    val entries = state.leaderboardEntries
                    items(entries.withIndex().toList(), key = { it.value.id }) { (index, entry) ->
                        LeaderboardRowCard(rank = index + 1, entry = entry, strings = strings)
                    }
                }
            }
        }
    }
}

@Composable
private fun UserPickRowCard(pick: LocalUserPick, onOpenMatch: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpenMatch),
        shape = RoundedCornerShape(22.dp),
        color = ElevatedBubble,
        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(text = pick.league, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                Text(
                    text = "${pick.homeTeam} vs ${pick.awayTeam}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${pick.pick} • ${pick.status}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(shape = RoundedCornerShape(14.dp), color = PitchEmeraldContainer) {
                Text(
                    text = "${pick.predictedHomeScore} - ${pick.predictedAwayScore}",
                    style = OddsMonoStyle,
                    color = PitchEmerald,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun LeaderboardRowCard(rank: Int, entry: LocalLeaderboardEntry, strings: Odds24Strings) {
    val rankColor = when (rank) {
        1 -> AmberGold
        2 -> ElectricCyan
        3 -> PitchEmerald
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = if (entry.isCurrentUser) PitchEmeraldContainer.copy(alpha = 0.35f) else ElevatedBubble,
        border = BorderStroke(
            1.dp,
            when {
                entry.isCurrentUser -> PitchEmerald.copy(alpha = 0.6f)
                rank == 1 -> AmberGold.copy(alpha = 0.55f)
                else -> BubbleBorder
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MidnightSurface),
                contentAlignment = Alignment.Center
            ) {
                if (rank == 1) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = "Rank 1",
                        tint = AmberGold,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(text = "#$rank", style = OddsMonoStyle, color = rankColor)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = entry.displayName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    text = "${entry.favoriteTeam} • ${entry.predictionsCount} ${strings.picksCountLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${entry.points} pts",
                style = OddsMonoStyle,
                color = PitchEmerald
            )
        }
    }
}

@Composable
private fun PredictionBubbleCard(
    prediction: PredictionEntity,
    onOpenMatch: () -> Unit
) {
    val isWon = prediction.statusLabel.equals("WON", ignoreCase = true)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = ElevatedBubble,
        border = BorderStroke(
            1.dp,
            if (isWon) PitchEmerald.copy(alpha = 0.55f) else BubbleBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${prediction.league} • ${prediction.kickoffLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isWon) PitchEmeraldContainer else BubbleSurfaceHigh
                ) {
                    Text(
                        text = prediction.statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isWon) PitchEmerald else AmberGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "${prediction.homeTeam} vs ${prediction.awayTeam}",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PitchEmeraldContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Analytics,
                            contentDescription = null,
                            tint = PitchEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = prediction.pickedOutcome,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PitchEmerald
                        )
                    }
                    Text(
                        text = "${prediction.confidencePercent}% Conf.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (prediction.confidencePercent.coerceIn(0, 100)) / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = PitchEmerald,
                trackColor = MidnightSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OddsPill(label = "HOME (1)", value = prediction.oddsHome, highlighted = true, modifier = Modifier.weight(1f))
                OddsPill(label = "DRAW (X)", value = prediction.oddsDraw, modifier = Modifier.weight(1f))
                OddsPill(label = "AWAY (2)", value = prediction.oddsAway, modifier = Modifier.weight(1f))
            }

            Text(
                text = prediction.analysisSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val factors = prediction.parsedFactors()
            if (factors.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    factors.forEach { factor ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = PitchEmerald,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(14.dp)
                            )
                            Text(
                                text = factor,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (prediction.matchId > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenMatch),
                        shape = RoundedCornerShape(50),
                        color = BubbleSurfaceHigh
                    ) {
                        Text(
                            text = "Open Match Center →",
                            style = MaterialTheme.typography.labelMedium,
                            color = PitchEmerald,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiAnalystBubbleCard(
    strings: Odds24Strings,
    chatMessages: List<AiChatMessage>,
    chatState: AiUiState,
    onSendPrompt: (String) -> Unit,
    onClearChat: () -> Unit
) {
    var promptDraft by remember { mutableStateOf("") }
    val quickPrompts = listOf(
        "Summarize today's live matches",
        "Who has the edge in Liverpool vs Chelsea?",
        "Chambua mechi ya Arsenal vs Man City"
    )
    val isBusy = chatState is AiUiState.Loading || chatState is AiUiState.Streaming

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
                        text = strings.aiAnalystTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = ElectricCyan
                    )
                }
                if (chatMessages.isNotEmpty()) {
                    IconButton(onClick = onClearChat) {
                        Icon(
                            imageVector = Icons.Filled.ClearAll,
                            contentDescription = "Clear AI conversation",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickPrompts.forEach { chip ->
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = !isBusy) { onSendPrompt(chip) },
                        shape = RoundedCornerShape(50),
                        color = MidnightSurface,
                        border = BorderStroke(1.dp, BubbleBorder)
                    ) {
                        Text(
                            text = chip,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            chatMessages.forEach { msg ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (msg.isUser) PitchEmeraldContainer.copy(alpha = 0.7f) else MidnightSurface,
                    border = BorderStroke(1.dp, if (msg.isUser) PitchEmerald.copy(alpha = 0.4f) else BubbleBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (msg.isUser) "You" else "AI Analyst",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (msg.isUser) PitchEmerald else ElectricCyan
                        )
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            when (chatState) {
                is AiUiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = ElectricCyan
                        )
                        Text(
                            text = "Thinking...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ElectricCyan
                        )
                    }
                }
                is AiUiState.Streaming -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MidnightSurface,
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = chatState.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        )
                    }
                }
                is AiUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LivePulseCoral.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = chatState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = LivePulseCoral,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                else -> Unit
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = promptDraft,
                    onValueChange = { promptDraft = it },
                    placeholder = { Text(strings.aiAnalystPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = BubbleBorder,
                        focusedContainerColor = MidnightSurface,
                        unfocusedContainerColor = MidnightSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_analyst_input")
                )
                IconButton(
                    onClick = {
                        val toSend = promptDraft
                        promptDraft = ""
                        onSendPrompt(toSend)
                    },
                    enabled = promptDraft.isNotBlank() && !isBusy,
                    modifier = Modifier.testTag("ai_analyst_send")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = strings.aiAnalystTitle,
                        tint = if (promptDraft.isNotBlank() && !isBusy) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
