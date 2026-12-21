package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.BettingGroup
import com.example.data.remote.BettingSlip
import com.example.data.remote.GroupMessage
import com.example.data.remote.SlipStatus
import com.example.ui.i18n.Odds24Strings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BubbleBorder
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanContainer
import com.example.ui.theme.ElevatedBubble
import com.example.ui.theme.LivePulseCoral
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OddsMonoStyle
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldContainer
import kotlin.math.abs
import kotlin.math.sin

val QUICK_CHAT_REACTIONS = listOf("🔥", "👍", "🎯", "✅", "😂", "🙏")

private val SLIP_WAVE_WEIGHTS = listOf(
    0.35f, 0.72f, 0.50f, 0.90f, 0.62f, 0.40f, 0.85f,
    0.95f, 0.55f, 0.78f, 0.45f, 0.68f, 0.82f, 0.38f
)

private fun formatVoiceDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return "${safe / 60}:${(safe % 60).toString().padStart(2, '0')}"
}

@Composable
fun GroupPinnedHeaderBar(
    group: BettingGroup,
    canPin: Boolean,
    strings: Odds24Strings,
    onClickDiscuss: () -> Unit,
    onClearPin: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!group.hasAnyPin()) return
    val isSlip = group.hasPinnedSlip()
    val accent = if (isSlip) PitchEmerald else AmberGold

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("group_whatsapp_pin_bar")
            .clickable(onClick = onClickDiscuss),
        color = MidnightSurface,
        border = BorderStroke(0.dp, Color.Transparent)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .padding(start = 12.dp, end = if (canPin) 2.dp else 12.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(accent)
                )
                Icon(
                    imageVector = Icons.Filled.PushPin,
                    contentDescription = strings.pinnedSlipLabel,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isSlip) strings.pinnedSlipLabel else strings.pinnedNoteLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1
                        )
                        if (isSlip && group.pinnedSlipOdds.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = PitchEmeraldContainer
                            ) {
                                Text(
                                    text = "${group.pinnedSlipOdds}x",
                                    style = OddsMonoStyle.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = PitchEmerald,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (group.pinnedByName.isNotBlank()) {
                            Text(
                                text = "• ${group.pinnedByName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = if (isSlip) {
                            listOf(group.pinnedSlipTitle, group.pinnedSlipCode.takeIf { it.isNotBlank() }?.let { "($it)" })
                                .filterNotNull()
                                .joinToString(" ")
                        } else {
                            group.pinnedNote
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (canPin) {
                    IconButton(
                        onClick = onClearPin,
                        modifier = Modifier.testTag("group_unpin_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = strings.unpinBtn,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = BubbleBorder, thickness = 1.dp)
        }
    }
}

@Composable
fun ReplyPreviewBar(
    replyAuthor: String,
    replyText: String,
    strings: Odds24Strings,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("group_reply_preview_bar"),
        shape = RoundedCornerShape(10.dp),
        color = ElevatedBubble,
        border = BorderStroke(1.dp, BubbleBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(PitchEmerald)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${strings.replyingToLabel} $replyAuthor",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = PitchEmerald,
                    maxLines = 1
                )
                Text(
                    text = replyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onCancel,
                modifier = Modifier.testTag("group_reply_cancel_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = strings.cancelBtn,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun WhatsAppMessageBubble(
    msg: GroupMessage,
    linkedSlip: BettingSlip?,
    currentUid: String,
    canPin: Boolean,
    isPlayingVoice: Boolean,
    strings: Odds24Strings,
    onTogglePlayVoice: () -> Unit,
    onOpenActions: () -> Unit,
    onToggleReaction: (String) -> Unit,
    onPinSlip: (BettingSlip) -> Unit,
    onReply: () -> Unit,
    onOpenSlipComments: (String) -> Unit,
    onCopyCodeFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isMine = msg.userId == currentUid
    val reactions = remember(msg.reactionsByUser) { msg.groupedReactions() }
    val myReaction = msg.myReaction(currentUid)
    val bubbleShape = RoundedCornerShape(
        topStart = 16.dp,
        topEnd = 16.dp,
        bottomStart = if (isMine) 16.dp else 4.dp,
        bottomEnd = if (isMine) 4.dp else 16.dp
    )
    val bubbleBg = if (isMine) PitchEmeraldContainer else ElevatedBubble
    val bubbleBorder = if (isMine) PitchEmerald.copy(alpha = 0.4f) else BubbleBorder

    val wavePhase = if (isPlayingVoice && msg.isVoiceNote()) {
        val transition = rememberInfiniteTransition(label = "wa_voice_wave")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.28318f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wa_wave_phase"
        ).value
    } else {
        0f
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = if (msg.isVoiceNote() || msg.isSlipMessage()) 230.dp else 100.dp, max = 315.dp)
                .clip(bubbleShape)
                .testTag("wa_msg_${msg.id}")
                .combinedClickable(
                    onClick = onOpenActions,
                    onLongClick = onOpenActions
                ),
            shape = bubbleShape,
            color = bubbleBg,
            border = BorderStroke(1.dp, bubbleBorder)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Header: sender name + optional TipTag badge
                if (!isMine || msg.tipTag.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isMine) {
                            Text(
                                text = msg.authorName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ElectricCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }
                        if (msg.tipTag.isNotBlank()) {
                            val tagColor = when {
                                msg.tipTag.contains("Moto", true) || msg.tipTag.contains("Hot", true) -> LivePulseCoral
                                msg.tipTag.contains("Salama", true) || msg.tipTag.contains("Safe", true) -> PitchEmerald
                                msg.tipTag.contains("Hatari", true) || msg.tipTag.contains("High", true) -> AmberGold
                                else -> ElectricCyan
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = tagColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, tagColor.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = msg.tipTag,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = tagColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }

                // Quoted Reply block (like WhatsApp)
                if (msg.hasReply()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MidnightSurface.copy(alpha = 0.78f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(ElectricCyan)
                            )
                            Column {
                                Text(
                                    text = msg.replyToAuthor,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = ElectricCyan,
                                    maxLines = 1
                                )
                                Text(
                                    text = msg.replyToText,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Message Content by type
                when {
                    msg.isVoiceNote() -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = onTogglePlayVoice,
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
                                        imageVector = if (isPlayingVoice) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (isPlayingVoice) strings.voicePauseDesc else strings.voicePlayDesc,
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
                                SLIP_WAVE_WEIGHTS.forEachIndexed { idx, baseWeight ->
                                    val animScale = if (isPlayingVoice) {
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
                                                if (isPlayingVoice) {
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
                                text = "${strings.voiceNoteLabel} • ${formatVoiceDuration(msg.audioDurationSec.toInt().coerceAtLeast(1))}",
                                style = OddsMonoStyle.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    msg.isSlipMessage() || msg.slipRefId.isNotBlank() -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MidnightSurface,
                            border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                        Icon(
                                            imageVector = Icons.Filled.ReceiptLong,
                                            contentDescription = null,
                                            tint = PitchEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = linkedSlip?.title ?: msg.slipRefTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (linkedSlip != null && linkedSlip.totalOdds.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = PitchEmeraldContainer
                                        ) {
                                            Text(
                                                text = "${linkedSlip.totalOdds}x",
                                                style = OddsMonoStyle.copy(fontSize = 11.sp),
                                                fontWeight = FontWeight.Bold,
                                                color = PitchEmerald,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                if (linkedSlip != null) {
                                    val statusColor = when (linkedSlip.parsedStatus()) {
                                        SlipStatus.WON -> PitchEmerald
                                        SlipStatus.LOST -> LivePulseCoral
                                        SlipStatus.PENDING -> AmberGold
                                    }
                                    val statusText = when (linkedSlip.parsedStatus()) {
                                        SlipStatus.WON -> strings.statusWon
                                        SlipStatus.LOST -> strings.statusLost
                                        SlipStatus.PENDING -> strings.statusPending
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor
                                        )
                                        if (linkedSlip.bookieName.isNotBlank()) {
                                            Text(
                                                text = "• ${linkedSlip.bookieName}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    if (linkedSlip.picks.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            linkedSlip.picks.take(3).forEach { pick ->
                                                Text(
                                                    text = "• $pick",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (linkedSlip.picks.size > 3) {
                                                Text(
                                                    text = "+${linkedSlip.picks.size - 3} zaidi...",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = ElectricCyan
                                                )
                                            }
                                        }
                                    }

                                    if (linkedSlip.bookieCode.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = ElevatedBubble,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    cm?.setPrimaryClip(ClipData.newPlainText("odds24_code", linkedSlip.bookieCode))
                                                    onCopyCodeFeedback(strings.copiedMsg)
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = "${strings.codeLabel}: ${linkedSlip.bookieCode}",
                                                    style = OddsMonoStyle.copy(fontSize = 11.sp),
                                                    fontWeight = FontWeight.Bold,
                                                    color = AmberGold
                                                )
                                                Icon(
                                                    imageVector = Icons.Filled.ContentCopy,
                                                    contentDescription = strings.copyLinkBtn,
                                                    tint = AmberGold,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Inline WhatsApp-style tip actions: Pin, Reply, Comments
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (canPin) {
                                            CompactSlipActionChip(
                                                icon = Icons.Filled.PushPin,
                                                label = strings.pinSlipBtn,
                                                tint = AmberGold,
                                                onClick = { onPinSlip(linkedSlip) }
                                            )
                                        }
                                        CompactSlipActionChip(
                                            icon = Icons.AutoMirrored.Filled.Reply,
                                            label = strings.replyBtn,
                                            tint = ElectricCyan,
                                            onClick = onReply
                                        )
                                        CompactSlipActionChip(
                                            icon = Icons.Filled.ChatBubbleOutline,
                                            label = if (linkedSlip.commentsCount > 0) "${linkedSlip.commentsCount}" else strings.discussBtn,
                                            tint = PitchEmerald,
                                            onClick = { onOpenSlipComments(linkedSlip.id) }
                                        )
                                    }
                                }
                            }
                        }

                        if (msg.text.isNotBlank()) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    else -> {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Text(
                    text = formatTimeOnly(msg.createdAt).ifBlank { "Sasa hivi" },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }

        // Reaction pills directly under the bubble (like WhatsApp)
        if (reactions.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                reactions.forEach { (emoji, count) ->
                    val selected = myReaction == emoji
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) PitchEmeraldContainer else MidnightSurface,
                        border = BorderStroke(1.dp, if (selected) PitchEmerald else BubbleBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onToggleReaction(emoji) }
                    ) {
                        Text(
                            text = "$emoji $count",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactSlipActionChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ElevatedBubble,
        border = BorderStroke(1.dp, BubbleBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageActionsSheet(
    msg: GroupMessage,
    linkedSlip: BettingSlip?,
    currentUid: String,
    canPin: Boolean,
    strings: Odds24Strings,
    onDismiss: () -> Unit,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onPinSlip: (BettingSlip) -> Unit,
    onPinTextTip: (String) -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val myReaction = msg.myReaction(currentUid)
    val isMine = msg.userId == currentUid

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MidnightSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // WhatsApp quick emoji reaction bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                QUICK_CHAT_REACTIONS.forEach { emoji ->
                    val active = myReaction == emoji
                    Surface(
                        shape = CircleShape,
                        color = if (active) PitchEmeraldContainer else ElevatedBubble,
                        border = BorderStroke(1.dp, if (active) PitchEmerald else BubbleBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .testTag("react_emoji_$emoji")
                            .clickable {
                                onReact(emoji)
                                onDismiss()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = emoji, fontSize = 20.sp)
                        }
                    }
                }
            }

            HorizontalDivider(color = BubbleBorder, thickness = 1.dp)

            ActionSheetRow(
                icon = Icons.AutoMirrored.Filled.Reply,
                label = strings.replyBtn,
                tint = ElectricCyan,
                onClick = {
                    onReply()
                    onDismiss()
                }
            )

            if (canPin && linkedSlip != null) {
                ActionSheetRow(
                    icon = Icons.Filled.PushPin,
                    label = "${strings.pinSlipBtn}: ${linkedSlip.title}",
                    tint = AmberGold,
                    onClick = {
                        onPinSlip(linkedSlip)
                        onDismiss()
                    }
                )
            } else if (canPin && msg.text.isNotBlank()) {
                ActionSheetRow(
                    icon = Icons.Filled.PushPin,
                    label = strings.pinMessageBtn,
                    tint = AmberGold,
                    onClick = {
                        onPinTextTip(msg.text.take(240))
                        onDismiss()
                    }
                )
            }

            if (isMine) {
                ActionSheetRow(
                    icon = Icons.Filled.DeleteOutline,
                    label = strings.deleteBtn,
                    tint = LivePulseCoral,
                    onClick = {
                        onDelete()
                        onDismiss()
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ActionSheetRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupAttachSheet(
    strings: Odds24Strings,
    canPin: Boolean,
    onDismiss: () -> Unit,
    onNewSlip: () -> Unit,
    onShareExistingSlip: () -> Unit,
    onNewPoll: () -> Unit,
    onPinTip: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MidnightSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.attachTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AttachOptionTile(
                    icon = Icons.Filled.AddCircleOutline,
                    label = strings.attachNewSlip,
                    tint = PitchEmerald,
                    modifier = Modifier.weight(1f).testTag("attach_new_slip_btn"),
                    onClick = {
                        onDismiss()
                        onNewSlip()
                    }
                )
                AttachOptionTile(
                    icon = Icons.Filled.Share,
                    label = strings.attachExistingSlip,
                    tint = ElectricCyan,
                    modifier = Modifier.weight(1f).testTag("attach_existing_slip_btn"),
                    onClick = {
                        onDismiss()
                        onShareExistingSlip()
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AttachOptionTile(
                    icon = Icons.Filled.Poll,
                    label = strings.attachPoll,
                    tint = AmberGold,
                    modifier = Modifier.weight(1f).testTag("attach_poll_btn"),
                    onClick = {
                        onDismiss()
                        onNewPoll()
                    }
                )
                if (canPin) {
                    AttachOptionTile(
                        icon = Icons.Filled.PushPin,
                        label = strings.attachPinTip,
                        tint = LivePulseCoral,
                        modifier = Modifier.weight(1f).testTag("attach_pin_tip_btn"),
                        onClick = {
                            onDismiss()
                            onPinTip()
                        }
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun AttachOptionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 84.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = ElevatedBubble,
        border = BorderStroke(1.dp, BubbleBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareExistingSlipSheet(
    slips: List<BettingSlip>,
    strings: Odds24Strings,
    onDismiss: () -> Unit,
    onShareSlip: (slip: BettingSlip, comment: String, tipTag: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTag by remember { mutableStateOf("") }
    var commentDraft by remember { mutableStateOf("") }
    val tagChoices = listOf(
        "" to strings.tipTagNone,
        strings.tipTagHot to strings.tipTagHot,
        strings.tipTagSafe to strings.tipTagSafe,
        strings.tipTagRisky to strings.tipTagRisky
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MidnightSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = strings.pickSlipToShareTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tagChoices.forEach { (value, label) ->
                    FilterChip(
                        selected = selectedTag == value,
                        onClick = { selectedTag = value },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PitchEmeraldContainer,
                            selectedLabelColor = PitchEmerald
                        )
                    )
                }
            }

            OutlinedTextField(
                value = commentDraft,
                onValueChange = { if (it.length <= 240) commentDraft = it },
                placeholder = { Text(strings.noteHint) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PitchEmerald,
                    unfocusedBorderColor = BubbleBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (slips.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.noSlipsToShare,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(slips, key = { it.id }) { slip ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ElevatedBubble,
                            border = BorderStroke(1.dp, BubbleBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onShareSlip(slip, commentDraft, selectedTag)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ReceiptLong,
                                    contentDescription = null,
                                    tint = PitchEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = slip.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = listOf(slip.authorName, slip.bookieName, slip.totalOdds.takeIf { it.isNotBlank() }?.let { "${it}x" })
                                            .filterNotNull()
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = {
                                        onShareSlip(slip, commentDraft, selectedTag)
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PitchEmerald,
                                        contentColor = ObsidianBg
                                    )
                                ) {
                                    Text(strings.shareBtn, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
