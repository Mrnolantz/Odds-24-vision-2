package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.data.model.MatchEntity
import com.example.data.model.PredictionEntity
import com.example.data.model.UserEntity
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BubbleBorder
import com.example.ui.theme.BubbleSurfaceHigh
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedBubble
import com.example.ui.theme.LivePulseCoral
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldContainer
import com.example.ui.viewmodel.Odds24UiState

@Composable
fun AdminDashboardScreen(
    state: Odds24UiState,
    onBack: () -> Unit,
    onToggleUserSuspended: (UserEntity) -> Unit,
    onToggleUserRole: (UserEntity) -> Unit,
    onSaveMatch: (MatchEntity) -> Unit,
    onDeleteMatch: (Int) -> Unit,
    onSavePrediction: (PredictionEntity) -> Unit,
    onDeletePrediction: (Int) -> Unit,
    onDeletePost: (Int) -> Unit,
    onResetDemoFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedSection by remember { mutableIntStateOf(0) }
    var showAddMatchDialog by remember { mutableStateOf(false) }
    var showAddPredictionDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                contentDescription = "Back to profile",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = AmberGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "Admin Console",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    OutlinedButton(
                        onClick = onResetDemoFeed,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, BubbleBorder)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Reset Demo")
                    }
                }
            }

            // Admin Sections Pill Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Users (${state.allUsers.size})",
                        "Matches (${state.matches.size})",
                        "Predictions (${state.predictions.size})",
                        "Posts (${state.communityPosts.size})"
                    ).forEachIndexed { idx, title ->
                        val selected = selectedSection == idx
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_tab_$idx")
                                .clip(RoundedCornerShape(50))
                                .clickable { selectedSection = idx },
                            shape = RoundedCornerShape(50),
                            color = if (selected) AmberGold else ElevatedBubble,
                            border = BorderStroke(1.dp, if (selected) AmberGold else BubbleBorder)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            when (selectedSection) {
                0 -> {
                    items(state.allUsers, key = { "u_${it.id}" }) { user ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = ElevatedBubble,
                            border = BorderStroke(1.dp, BubbleBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${user.displayName} (@${user.username})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = user.email,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (user.isSuspended) LivePulseCoral.copy(alpha = 0.2f) else PitchEmeraldContainer
                                    ) {
                                        Text(
                                            text = if (user.isSuspended) "SUSPENDED" else user.role,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (user.isSuspended) LivePulseCoral else PitchEmerald,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onToggleUserRole(user) },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (user.isAdmin()) "Make User" else "Make Admin")
                                    }
                                    OutlinedButton(
                                        onClick = { onToggleUserSuspended(user) },
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(
                                            1.dp,
                                            if (user.isSuspended) PitchEmerald else LivePulseCoral
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = if (user.isSuspended) "Activate" else "Suspend",
                                            color = if (user.isSuspended) PitchEmerald else LivePulseCoral
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Button(
                            onClick = { showAddMatchDialog = true },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_add_match_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Add Simulated Match", fontWeight = FontWeight.Bold)
                        }
                    }
                    items(state.matches, key = { "m_${it.id}" }) { match ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = ElevatedBubble,
                            border = BorderStroke(1.dp, BubbleBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${match.homeTeam} ${match.homeScore} - ${match.awayScore} ${match.awayTeam}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${match.league} • ${match.status} (${match.minuteDisplay})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ElectricCyan
                                        )
                                    }
                                    IconButton(onClick = { onDeleteMatch(match.id) }) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete match",
                                            tint = LivePulseCoral
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onSaveMatch(match.copy(homeScore = match.homeScore + 1)) },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("+1 ${match.homeShort}")
                                    }
                                    OutlinedButton(
                                        onClick = { onSaveMatch(match.copy(awayScore = match.awayScore + 1)) },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("+1 ${match.awayShort}")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val nextStatus = when (match.status) {
                                                "UPCOMING" -> "LIVE"
                                                "LIVE" -> "FINISHED"
                                                else -> "UPCOMING"
                                            }
                                            val nextMin = when (nextStatus) {
                                                "LIVE" -> "1'"
                                                "FINISHED" -> "FT"
                                                else -> match.kickoffTime
                                            }
                                            onSaveMatch(match.copy(status = nextStatus, minuteDisplay = nextMin))
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Status")
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Button(
                            onClick = { showAddPredictionDialog = true },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_add_prediction_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Add Match Prediction", fontWeight = FontWeight.Bold)
                        }
                    }
                    items(state.predictions, key = { "p_${it.id}" }) { pred ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${pred.homeTeam} vs ${pred.awayTeam}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${pred.pickedOutcome} (${pred.confidencePercent}%)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = PitchEmerald
                                        )
                                    }
                                    IconButton(onClick = { onDeletePrediction(pred.id) }) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete prediction",
                                            tint = LivePulseCoral
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val next = if (pred.statusLabel == "ACTIVE") "WON" else "ACTIVE"
                                        onSavePrediction(pred.copy(statusLabel = next))
                                    },
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text("Mark as ${if (pred.statusLabel == "ACTIVE") "WON" else "ACTIVE"}")
                                }
                            }
                        }
                    }
                }

                3 -> {
                    items(state.communityPosts, key = { "cp_${it.id}" }) { post ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = ElevatedBubble,
                            border = BorderStroke(1.dp, BubbleBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${post.authorName} • ${post.leagueTag}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ElectricCyan
                                    )
                                    Text(
                                        text = post.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(onClick = { onDeletePost(post.id) }) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove post",
                                        tint = LivePulseCoral
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddMatchDialog) {
        AddMatchDialog(
            onDismiss = { showAddMatchDialog = false },
            onConfirm = { match ->
                onSaveMatch(match)
                showAddMatchDialog = false
            }
        )
    }

    if (showAddPredictionDialog) {
        AddPredictionDialog(
            onDismiss = { showAddPredictionDialog = false },
            onConfirm = { prediction ->
                onSavePrediction(prediction)
                showAddPredictionDialog = false
            }
        )
    }
}

@Composable
private fun AddMatchDialog(
    onDismiss: () -> Unit,
    onConfirm: (MatchEntity) -> Unit
) {
    var league by remember { mutableStateOf("Premier League") }
    var homeTeam by remember { mutableStateOf("") }
    var awayTeam by remember { mutableStateOf("") }
    var venue by remember { mutableStateOf("National Stadium") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedBubble,
        title = { Text("Create Simulated Match") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = league, onValueChange = { league = it }, label = { Text("League") }, singleLine = true)
                OutlinedTextField(value = homeTeam, onValueChange = { homeTeam = it }, label = { Text("Home Team") }, singleLine = true)
                OutlinedTextField(value = awayTeam, onValueChange = { awayTeam = it }, label = { Text("Away Team") }, singleLine = true)
                OutlinedTextField(value = venue, onValueChange = { venue = it }, label = { Text("Stadium / Venue") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val h = homeTeam.trim().ifBlank { "Home FC" }
                    val a = awayTeam.trim().ifBlank { "Away United" }
                    onConfirm(
                        MatchEntity(
                            league = league.trim().ifBlank { "International" },
                            leagueCountry = "Demo",
                            homeTeam = h,
                            homeShort = h.take(3).uppercase(),
                            awayTeam = a,
                            awayShort = a.take(3).uppercase(),
                            homeScore = 0,
                            awayScore = 0,
                            status = "LIVE",
                            minuteDisplay = "1'",
                            kickoffDate = "Today",
                            kickoffTime = "LIVE",
                            venue = venue.trim().ifBlank { "Stadium" },
                            isFeatured = true,
                            isSimulatedData = true
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald)
            ) {
                Text("Add Live")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddPredictionDialog(
    onDismiss: () -> Unit,
    onConfirm: (PredictionEntity) -> Unit
) {
    var league by remember { mutableStateOf("Champions League") }
    var home by remember { mutableStateOf("") }
    var away by remember { mutableStateOf("") }
    var pick by remember { mutableStateOf("Home Win") }
    var analysis by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedBubble,
        title = { Text("Create Prediction Tip") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = league, onValueChange = { league = it }, label = { Text("League") }, singleLine = true)
                OutlinedTextField(value = home, onValueChange = { home = it }, label = { Text("Home Team") }, singleLine = true)
                OutlinedTextField(value = away, onValueChange = { away = it }, label = { Text("Away Team") }, singleLine = true)
                OutlinedTextField(value = pick, onValueChange = { pick = it }, label = { Text("Picked Outcome") }, singleLine = true)
                OutlinedTextField(value = analysis, onValueChange = { analysis = it }, label = { Text("Analysis Summary") }, maxLines = 3)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        PredictionEntity(
                            league = league.trim().ifBlank { "Premier League" },
                            homeTeam = home.trim().ifBlank { "Team A" },
                            awayTeam = away.trim().ifBlank { "Team B" },
                            kickoffLabel = "Upcoming",
                            pickedOutcome = pick.trim().ifBlank { "Over 2.5 Goals" },
                            confidencePercent = 76,
                            oddsHome = "1.90",
                            oddsDraw = "3.60",
                            oddsAway = "3.90",
                            analysisSummary = analysis.trim().ifBlank { "Simulated tactical prediction added via Admin Console." },
                            keyFactors = "Recent scoring momentum;;Strong home xG baseline",
                            statusLabel = "ACTIVE",
                            isSimulatedData = true
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald)
            ) {
                Text("Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
