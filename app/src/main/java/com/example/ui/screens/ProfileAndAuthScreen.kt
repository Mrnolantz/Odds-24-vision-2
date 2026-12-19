package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.LanguageTogglePill
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BubbleBorder
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedBubble
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.OddsMonoStyle
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldContainer
import com.example.ui.viewmodel.Odds24UiState

private val SuggestedClubs = listOf(
    "Arsenal", "Manchester City", "Liverpool", "Chelsea",
    "Real Madrid", "Barcelona", "Bayern Munich", "Inter Milan",
    "Simba SC", "Young Africans"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileAndAuthScreen(
    state: Odds24UiState,
    onToggleLanguage: () -> Unit,
    onToggleFavoriteTeam: (String) -> Unit,
    onUpdateProfile: (displayName: String, bio: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = stringsFor(state.appLanguage)
    var showEditDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = PitchEmerald
                    )
                    Text(
                        text = strings.profileTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Local Member Profile Card (No login required)
            item {
                val activeName = state.localDisplayName.ifBlank { "ODDS 24 Fan" }
                val bioText = state.localBio.ifBlank { strings.tagline }
                val picksCount = state.localUserPicks.size
                val pointsCount = picksCount * 10

                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = ElevatedBubble,
                    border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(PitchEmeraldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = activeName.take(2).uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PitchEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = bioText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan
                                )
                                Text(
                                    text = strings.cloudSynced,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PitchEmerald
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatMiniCard(
                                label = strings.pointsLabel,
                                value = pointsCount.toString(),
                                accent = AmberGold,
                                modifier = Modifier.weight(1f)
                            )
                            StatMiniCard(
                                label = strings.picksCountLabel,
                                value = picksCount.toString(),
                                accent = PitchEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            StatMiniCard(
                                label = strings.favoriteTeamsTitle,
                                value = state.favoriteTeams.size.toString(),
                                accent = ElectricCyan,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, PitchEmerald),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                tint = PitchEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (state.appLanguage == AppLanguage.SW) " Hariri Wasifu" else " Edit Profile",
                                color = PitchEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (showEditDialog) {
                    EditLocalProfileDialog(
                        initialName = activeName,
                        initialBio = bioText,
                        isSwahili = state.appLanguage == AppLanguage.SW,
                        onDismiss = { showEditDialog = false },
                        onSave = { name, bio ->
                            onUpdateProfile(name, bio)
                            showEditDialog = false
                        }
                    )
                }
            }

            // App Language Switcher Card (EN / SW)
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = null,
                                tint = ElectricCyan
                            )
                            Column {
                                Text(
                                    text = strings.languageLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (state.appLanguage == AppLanguage.SW) "Kiswahili" else "English",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PitchEmerald
                                )
                            }
                        }
                        LanguageTogglePill(
                            language = state.appLanguage,
                            onToggle = onToggleLanguage
                        )
                    }
                }
            }

            // Favorite Clubs Selector
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = ElevatedBubble,
                    border = BorderStroke(1.dp, BubbleBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = AmberGold
                            )
                            Text(
                                text = strings.favoriteTeamsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val allClubs = (SuggestedClubs + state.favoriteTeams).distinct()
                            allClubs.forEach { club ->
                                val selected = state.isFavoriteTeam(club)
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onToggleFavoriteTeam(club) },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) AmberGold.copy(alpha = 0.22f) else MidnightSurface,
                                    border = BorderStroke(1.dp, if (selected) AmberGold else BubbleBorder)
                                ) {
                                    Text(
                                        text = if (selected) "★ $club" else club,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) AmberGold else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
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

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MidnightSurface,
        border = BorderStroke(1.dp, BubbleBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = OddsMonoStyle, color = accent)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EditLocalProfileDialog(
    initialName: String,
    initialBio: String,
    isSwahili: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var bio by remember { mutableStateOf(initialBio) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedBubble,
        title = { Text(if (isSwahili) "Hariri Wasifu" else "Edit Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) name = it },
                    label = { Text(if (isSwahili) "Jina Lako" else "Display Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PitchEmerald)
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 240) bio = it },
                    label = { Text(if (isSwahili) "Maelezo mafupi" else "Bio") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PitchEmerald)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, bio) },
                colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald)
            ) {
                Text(if (isSwahili) "Hifadhi" else "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isSwahili) "Ghairi" else "Cancel")
            }
        }
    )
}
