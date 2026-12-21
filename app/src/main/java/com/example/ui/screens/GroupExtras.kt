package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.BettingSlip
import com.example.data.remote.GroupPoll
import com.example.data.remote.SlipStatus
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
import com.google.firebase.Timestamp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private val VOICE_WAVE_WEIGHTS = listOf(
    0.35f, 0.72f, 0.50f, 0.90f, 0.62f, 0.40f, 0.85f,
    0.95f, 0.55f, 0.78f, 0.45f, 0.68f, 0.82f, 0.38f
)

private fun formatDurationSec(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}

@Composable
fun VoiceNoteBubble(
    authorName: String,
    durationSec: Int,
    timestamp: Timestamp?,
    isMine: Boolean,
    isPlaying: Boolean,
    strings: Odds24Strings,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wavePhase = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "voice_wave")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.28318f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "voice_wave_phase"
        ).value
    } else {
        0f
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(min = 210.dp, max = 290.dp),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMine) 16.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 16.dp
            ),
            color = if (isMine) PitchEmeraldContainer else ElevatedBubble,
            border = BorderStroke(
                1.dp,
                if (isMine) PitchEmerald.copy(alpha = 0.4f) else BubbleBorder
            )
        ) {
            Column(
                modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (!isMine) {
                    Text(
                        text = authorName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ElectricCyan,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier.testTag("voice_play_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (isMine) PitchEmerald else ElectricCyan),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) strings.voicePauseDesc else strings.voicePlayDesc,
                                tint = ObsidianBg,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VOICE_WAVE_WEIGHTS.forEachIndexed { idx, baseWeight ->
                            val animScale = if (isPlaying) {
                                0.45f + 0.55f * abs(sin(wavePhase + idx * 0.55f))
                            } else {
                                baseWeight
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(animScale.coerceIn(0.22f, 1f))
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        if (isPlaying) {
                                            if (isMine) PitchEmerald else ElectricCyan
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                        }
                                    )
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = null,
                            tint = if (isMine) PitchEmerald else ElectricCyan,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${strings.voiceNoteLabel} • ${formatDurationSec(durationSec)}",
                            style = OddsMonoStyle.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = formatTimeOnly(timestamp).ifBlank { "Sasa hivi" },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun VoiceRecordBar(
    elapsedSec: Int,
    maxSec: Int,
    strings: Odds24Strings,
    onCancel: () -> Unit,
    onStopAndSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "rec_dot")
    val pulseAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rec_dot_alpha"
    )
    val progress = (elapsedSec.toFloat() / maxSec.coerceAtLeast(1)).coerceIn(0f, 1f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IconButton(
            onClick = onCancel,
            modifier = Modifier.testTag("voice_cancel_btn")
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = strings.cancelBtn,
                tint = LivePulseCoral
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .alpha(pulseAlpha)
                        .clip(CircleShape)
                        .background(LivePulseCoral)
                )
                Text(
                    text = "${strings.recordingLabel} ${formatDurationSec(elapsedSec)} / ${formatDurationSec(maxSec)}",
                    style = OddsMonoStyle.copy(fontSize = 12.sp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(BubbleBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(LivePulseCoral)
                )
            }
        }

        Button(
            onClick = onStopAndSend,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PitchEmerald,
                contentColor = ObsidianBg
            ),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("voice_send_btn")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = strings.stopSendBtn,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = strings.stopSendBtn,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun GroupPinnedNoteBanner(
    note: String,
    isCreator: Boolean,
    strings: Odds24Strings,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (note.isBlank() && !isCreator) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("group_pinned_note_banner"),
        shape = RoundedCornerShape(12.dp),
        color = MidnightSurface,
        border = BorderStroke(1.dp, if (note.isNotBlank()) AmberGold.copy(alpha = 0.5f) else BubbleBorder)
    ) {
        if (note.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = if (isCreator) 2.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PushPin,
                    contentDescription = strings.pinnedNoteLabel,
                    tint = AmberGold,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.pinnedNoteLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AmberGold
                    )
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (isCreator) {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier.testTag("group_edit_pin_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = strings.editPinBtn,
                            tint = AmberGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onEditClick)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PushPin,
                    contentDescription = null,
                    tint = AmberGold,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = strings.editPinBtn,
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberGold,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = AmberGold,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun EditPinnedNoteDialog(
    currentNote: String,
    strings: Odds24Strings,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var draft by remember(currentNote) { mutableStateOf(currentNote) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedBubble,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.PushPin, contentDescription = null, tint = AmberGold)
                Text(strings.pinnedNoteLabel)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 240) draft = it },
                    placeholder = { Text(strings.pinHint) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberGold,
                        unfocusedBorderColor = BubbleBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_note_input")
                )
                Text(
                    text = "${draft.length}/240",
                    style = OddsMonoStyle.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = PitchEmerald,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier.testTag("pin_note_save_btn")
            ) {
                Text(strings.saveBtn, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                if (currentNote.isNotBlank()) {
                    TextButton(
                        onClick = { onSave("") },
                        modifier = Modifier.testTag("pin_note_clear_btn")
                    ) {
                        Text(strings.clearPinBtn, color = LivePulseCoral)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(strings.cancelBtn)
                }
            }
        }
    )
}

private data class ContributorStat(
    val userId: String,
    val name: String,
    val totalSlips: Int,
    val wonSlips: Int
)

@Composable
fun GroupLeaderboardStrip(
    groupSlips: List<BettingSlip>,
    strings: Odds24Strings,
    modifier: Modifier = Modifier
) {
    val leaders = remember(groupSlips) {
        groupSlips
            .groupBy { it.userId }
            .map { (uid, list) ->
                ContributorStat(
                    userId = uid,
                    name = list.firstOrNull()?.authorName?.ifBlank { "Mdau" } ?: "Mdau",
                    totalSlips = list.size,
                    wonSlips = list.count { it.parsedStatus() == SlipStatus.WON }
                )
            }
            .sortedWith(compareByDescending<ContributorStat> { it.wonSlips }.thenByDescending { it.totalSlips })
            .take(3)
    }

    if (leaders.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = AmberGold,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = strings.leaderboardTitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            leaders.forEachIndexed { idx, stat ->
                val accent = when (idx) {
                    0 -> AmberGold
                    1 -> ElectricCyan
                    else -> PitchEmerald
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = MidnightSurface,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "#${idx + 1}",
                            style = OddsMonoStyle.copy(fontSize = 11.sp),
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        Text(
                            text = stat.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${stat.wonSlips}✓ / ${stat.totalSlips}",
                            style = OddsMonoStyle.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GroupPollCard(
    poll: GroupPoll,
    currentUid: String,
    strings: Odds24Strings,
    onVote: (Int) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalVotes = poll.totalVotes()
    val myVote = poll.myVote(currentUid)
    val isOwner = poll.userId == currentUid

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("group_poll_card_${poll.id}"),
        shape = RoundedCornerShape(14.dp),
        color = MidnightSurface,
        border = BorderStroke(1.dp, BubbleBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${poll.authorName} • ${formatTimeOnly(poll.createdAt).ifBlank { "Sasa hivi" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                    Text(
                        text = poll.question,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (isOwner) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_poll_${poll.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = strings.deleteBtn,
                            tint = LivePulseCoral,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                poll.options.forEachIndexed { idx, option ->
                    val optionVotes = poll.votesFor(idx)
                    val targetFraction = if (totalVotes > 0) optionVotes.toFloat() / totalVotes else 0f
                    val animatedFraction by animateFloatAsState(
                        targetValue = targetFraction,
                        animationSpec = tween(durationMillis = 320),
                        label = "poll_bar_${poll.id}_$idx"
                    )
                    val pct = (targetFraction * 100f).roundToInt()
                    val selected = myVote == idx

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ElevatedBubble)
                            .testTag("poll_option_${poll.id}_$idx")
                            .clickable { onVote(idx) }
                    ) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(0.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedFraction)
                                    .fillMaxHeight()
                                    .background(
                                        if (selected) PitchEmerald.copy(alpha = 0.28f)
                                        else ElectricCyan.copy(alpha = 0.14f)
                                    )
                            )
                        }
                        Surface(
                            modifier = Modifier.matchParentSize(),
                            shape = RoundedCornerShape(10.dp),
                            color = androidx.compose.ui.graphics.Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                if (selected) PitchEmerald else BubbleBorder
                            )
                        ) {}
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = PitchEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "$pct%",
                                style = OddsMonoStyle.copy(fontSize = 12.sp),
                                fontWeight = FontWeight.Bold,
                                color = if (selected) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Text(
                text = "$totalVotes ${strings.votesLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CreatePollDialog(
    strings: Odds24Strings,
    onDismiss: () -> Unit,
    onCreate: (question: String, options: List<String>) -> Unit
) {
    var question by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "") }
    val validOptions = options.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    val canSubmit = question.isNotBlank() && validOptions.size >= 2

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedBubble,
        title = { Text(strings.createPollBtn) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { if (it.length <= 140) question = it },
                    placeholder = { Text(strings.pollQuestionHint) },
                    maxLines = 2,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PitchEmerald,
                        unfocusedBorderColor = BubbleBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("poll_question_input")
                )

                options.forEachIndexed { idx, value ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedTextField(
                            value = value,
                            onValueChange = { if (it.length <= 60) options[idx] = it },
                            placeholder = { Text("${strings.pollOptionHint} ${idx + 1}") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PitchEmerald,
                                unfocusedBorderColor = BubbleBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("poll_option_input_$idx")
                        )
                        if (options.size > 2) {
                            IconButton(onClick = { options.removeAt(idx) }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = strings.deleteBtn,
                                    tint = LivePulseCoral
                                )
                            }
                        }
                    }
                }

                if (options.size < 4) {
                    TextButton(
                        onClick = { options.add("") },
                        modifier = Modifier.testTag("poll_add_option_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.addOptionBtn, color = ElectricCyan)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(question, validOptions) },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PitchEmerald,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier.testTag("poll_submit_btn")
            ) {
                Text(strings.createBtn, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelBtn)
            }
        }
    )
}
