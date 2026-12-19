package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.OddsMonoStyle
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldContainer
import com.example.ui.viewmodel.MikekaUiState
import com.example.ui.viewmodel.SlipFilter

@Composable
fun MikekaFeedScreen(
    state: MikekaUiState,
    strings: Odds24Strings,
    onToggleLanguage: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectFilter: (SlipFilter) -> Unit,
    onOpenCreateSlip: () -> Unit,
    onToggleLike: (BettingSlip) -> Unit,
    onOpenComments: (String) -> Unit,
    onUpdateStatus: (String, SlipStatus) -> Unit,
    onDeleteSlip: (String) -> Unit,
    onCopyCodeFeedback: (String) -> Unit,
    onOpenGroupsTab: () -> Unit,
    onOpenGroup: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val slips = state.filteredSlips
    val wonCount = state.slips.count { it.parsedStatus() == SlipStatus.WON }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Brand Header + SW/EN Toggle
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = ElevatedBubble,
                    border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ODDS 24",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = PitchEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.feedSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            MikekaLanguagePill(
                                language = state.appLanguage,
                                onToggle = onToggleLanguage
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FeedQuickStat(
                                icon = Icons.Filled.ReceiptLong,
                                value = state.slips.size.toString(),
                                label = strings.navMikeka,
                                accent = PitchEmerald,
                                onClick = { onSelectFilter(SlipFilter.ALL) },
                                modifier = Modifier.weight(1f)
                            )
                            FeedQuickStat(
                                icon = Icons.Filled.CheckCircle,
                                value = wonCount.toString(),
                                label = strings.filterWon,
                                accent = AmberGold,
                                onClick = { onSelectFilter(SlipFilter.WON) },
                                modifier = Modifier.weight(1f)
                            )
                            FeedQuickStat(
                                icon = Icons.Filled.Groups,
                                value = state.groups.size.toString(),
                                label = strings.navGroups,
                                accent = ElectricCyan,
                                onClick = onOpenGroupsTab,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = state.slipSearchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(strings.searchSlipsPlaceholder) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = ElectricCyan
                        )
                    },
                    trailingIcon = {
                        if (state.slipSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear",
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
                        .testTag("slip_search_input")
                )
            }

            // Status filter chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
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
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectFilter(filter) },
                            shape = RoundedCornerShape(50),
                            color = if (selected) accent else ElevatedBubble,
                            border = BorderStroke(1.dp, if (selected) accent else BubbleBorder)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) ObsidianBg else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            if (state.isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PitchEmerald)
                    }
                }
            } else if (slips.isEmpty()) {
                item {
                    EmptyCommunityCard(
                        icon = Icons.Filled.ReceiptLong,
                        title = strings.emptySlipsTitle,
                        subtitle = strings.emptySlipsSubtitle
                    )
                }
            } else {
                items(slips, key = { it.id }) { slip ->
                    BettingSlipCard(
                        slip = slip,
                        currentUid = state.uid,
                        strings = strings,
                        onToggleLike = { onToggleLike(slip) },
                        onOpenComments = { onOpenComments(slip.id) },
                        onUpdateStatus = { status -> onUpdateStatus(slip.id, status) },
                        onDelete = { onDeleteSlip(slip.id) },
                        onCopyCodeFeedback = onCopyCodeFeedback,
                        onOpenGroup = { gid -> onOpenGroup(gid) }
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onOpenCreateSlip,
            containerColor = PitchEmerald,
            contentColor = ObsidianBg,
            shape = RoundedCornerShape(50),
            icon = { Icon(Icons.Filled.Add, contentDescription = strings.postMkeka) },
            text = { Text(strings.postMkeka, fontWeight = FontWeight.Bold) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 94.dp)
                .testTag("fab_post_mkeka")
        )
    }
}

@Composable
private fun FeedQuickStat(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MidnightSurface,
        border = BorderStroke(1.dp, BubbleBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(text = value, style = OddsMonoStyle, color = MaterialTheme.colorScheme.onSurface)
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
fun MikekaLanguagePill(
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
        color = MidnightSurface,
        border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "SW",
                style = MaterialTheme.typography.labelSmall,
                color = if (language == AppLanguage.SW) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(text = "|", style = MaterialTheme.typography.labelSmall, color = BubbleBorder)
            Text(
                text = "EN",
                style = MaterialTheme.typography.labelSmall,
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
        shape = RoundedCornerShape(26.dp),
        color = ElevatedBubble,
        border = BorderStroke(1.dp, BubbleBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PitchEmerald.copy(alpha = 0.65f),
                modifier = Modifier.size(48.dp)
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
