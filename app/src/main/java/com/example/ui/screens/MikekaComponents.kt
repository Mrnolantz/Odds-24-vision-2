package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.BettingSlip
import com.example.data.remote.SlipComment
import com.example.data.remote.SlipStatus
import com.example.ui.i18n.Odds24Strings
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BubbleBorder
import com.example.ui.theme.BubbleSurfaceHigh
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanContainer
import com.example.ui.theme.ElevatedBubble
import com.example.ui.theme.LiveCoralContainer
import com.example.ui.theme.LivePulseCoral
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OddsMonoStyle
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldContainer
import com.example.ui.viewmodel.MikekaTab
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

fun formatTimestampShort(timestamp: Timestamp?): String {
    if (timestamp == null) return "Sasa hivi"
    val now = System.currentTimeMillis()
    val millis = timestamp.toDate().time
    val diffMin = ((now - millis) / 60_000L).coerceAtLeast(0L)
    return when {
        diffMin < 1 -> "Sasa hivi"
        diffMin < 60 -> "Dak $diffMin"
        diffMin < 24 * 60 -> "Saa ${diffMin / 60}"
        else -> SimpleDateFormat("dd MMM", Locale.getDefault()).format(timestamp.toDate())
    }
}

fun formatTimeOnly(timestamp: Timestamp?): String {
    if (timestamp == null) return ""
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(timestamp.toDate())
}

@Composable
fun MikekaBottomNavBar(
    selectedTab: MikekaTab,
    strings: Odds24Strings,
    onSelectTab: (MikekaTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .testTag("mikeka_bottom_nav"),
            shape = RoundedCornerShape(30.dp),
            color = MidnightSurface.copy(alpha = 0.97f),
            border = BorderStroke(1.dp, BubbleBorder),
            shadowElevation = 14.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MikekaTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) PitchEmeraldContainer else Color.Transparent,
                        animationSpec = spring(),
                        label = "nav_bg"
                    )
                    val fgColor by animateColorAsState(
                        targetValue = if (isSelected) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = spring(),
                        label = "nav_fg"
                    )
                    val icon = when (tab) {
                        MikekaTab.MIKEKA -> if (isSelected) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong
                        MikekaTab.GROUPS -> if (isSelected) Icons.Filled.Groups else Icons.Outlined.Groups
                        MikekaTab.CHAT -> if (isSelected) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline
                        MikekaTab.PROFILE -> if (isSelected) Icons.Filled.Person else Icons.Outlined.Person
                    }
                    val label = when (tab) {
                        MikekaTab.MIKEKA -> strings.navMikeka
                        MikekaTab.GROUPS -> strings.navGroups
                        MikekaTab.CHAT -> strings.navChat
                        MikekaTab.PROFILE -> strings.navProfile
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("nav_${tab.name.lowercase()}")
                            .clip(RoundedCornerShape(22.dp))
                            .background(bgColor)
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = fgColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                color = fgColor,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SlipStatusBadge(
    status: SlipStatus,
    strings: Odds24Strings,
    modifier: Modifier = Modifier
) {
    val (bg, fg, label, icon) = when (status) {
        SlipStatus.PENDING -> Quad(AmberContainer, AmberGold, strings.statusPending, Icons.Filled.Schedule)
        SlipStatus.WON -> Quad(PitchEmeraldContainer, PitchEmerald, strings.statusWon, Icons.Filled.CheckCircle)
        SlipStatus.LOST -> Quad(LiveCoralContainer, LivePulseCoral, strings.statusLost, Icons.Filled.Cancel)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun BettingSlipCard(
    slip: BettingSlip,
    currentUid: String,
    strings: Odds24Strings,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onUpdateStatus: (SlipStatus) -> Unit,
    onDelete: () -> Unit,
    onCopyCodeFeedback: (String) -> Unit,
    onOpenGroup: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isLiked = slip.likedBy(currentUid)
    val isOwner = slip.userId == currentUid
    val status = slip.parsedStatus()
    var picksExpanded by remember(slip.id) { mutableStateOf(slip.picks.size <= 3) }
    var confirmDelete by remember { mutableStateOf(false) }

    val borderColor = when (status) {
        SlipStatus.WON -> PitchEmerald.copy(alpha = 0.55f)
        SlipStatus.LOST -> LivePulseCoral.copy(alpha = 0.4f)
        SlipStatus.PENDING -> BubbleBorder
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("slip_card_${slip.id}"),
        shape = RoundedCornerShape(26.dp),
        color = ElevatedBubble,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row: Author + Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(PitchEmeraldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = slip.authorName.take(2).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = PitchEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = slip.authorName.ifBlank { "Mdau" },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${slip.authorHandle} • ${formatTimestampShort(slip.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                SlipStatusBadge(status = status, strings = strings)
            }

            // Optional Group badge
            if (slip.groupName.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ElectricCyanContainer,
                    modifier = if (onOpenGroup != null && slip.groupId.isNotBlank()) {
                        Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { onOpenGroup(slip.groupId) }
                    } else {
                        Modifier
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = slip.groupName,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }
            }

            // Title & Note
            Text(
                text = slip.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (slip.note.isNotBlank()) {
                Text(
                    text = slip.note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Odds & Booking Code Strip
            if (slip.totalOdds.isNotBlank() || slip.bookieCode.isNotBlank() || slip.bookieName.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (slip.totalOdds.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PitchEmeraldContainer,
                            border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = strings.oddsLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = PitchEmerald
                                )
                                Text(
                                    text = slip.totalOdds,
                                    style = OddsMonoStyle,
                                    color = PitchEmerald
                                )
                            }
                        }
                    }

                    if (slip.bookieName.isNotBlank() || slip.bookieCode.isNotBlank()) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = slip.bookieCode.isNotBlank()) {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("booking_code", slip.bookieCode))
                                    onCopyCodeFeedback(strings.copiedMsg)
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = MidnightSurface,
                            border = BorderStroke(1.dp, BubbleBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = slip.bookieName.ifBlank { strings.codeLabel },
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = AmberGold
                                    )
                                    Text(
                                        text = slip.bookieCode.ifBlank { "-" },
                                        style = OddsMonoStyle,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (slip.bookieCode.isNotBlank()) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = strings.copiedMsg,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Match Selections (Picks)
            if (slip.picks.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MidnightSurface,
                    border = BorderStroke(1.dp, BubbleBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { picksExpanded = !picksExpanded }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${strings.picksLabel} (${slip.picks.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan
                            )
                            Icon(
                                imageVector = if (picksExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AnimatedVisibility(visible = picksExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                slip.picks.forEachIndexed { idx, pick ->
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "${idx + 1}.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PitchEmerald
                                        )
                                        Text(
                                            text = pick,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Owner Status Switcher
            if (isOwner) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = strings.updateStatusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(
                        SlipStatus.PENDING to strings.statusPending,
                        SlipStatus.WON to strings.statusWon,
                        SlipStatus.LOST to strings.statusLost
                    ).forEach { (st, lbl) ->
                        val active = status == st
                        val accent = when (st) {
                            SlipStatus.PENDING -> AmberGold
                            SlipStatus.WON -> PitchEmerald
                            SlipStatus.LOST -> LivePulseCoral
                        }
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable { if (!active) onUpdateStatus(st) },
                            shape = RoundedCornerShape(50),
                            color = if (active) accent.copy(alpha = 0.22f) else MidnightSurface,
                            border = BorderStroke(1.dp, if (active) accent else BubbleBorder)
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Footer Actions: Like, Comment, Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onToggleLike),
                        shape = RoundedCornerShape(50),
                        color = if (isLiked) LivePulseCoral.copy(alpha = 0.16f) else BubbleSurfaceHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "Like",
                                tint = if (isLiked) LivePulseCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = slip.likedByUserIds.size.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isLiked) LivePulseCoral else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("slip_comments_btn_${slip.id}")
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenComments),
                        shape = RoundedCornerShape(50),
                        color = BubbleSurfaceHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ChatBubbleOutline,
                                contentDescription = strings.commentsTitle,
                                tint = ElectricCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${slip.commentsCount} ${strings.commentsTitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                        }
                    }
                }

                if (isOwner) {
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = strings.deleteBtn,
                            tint = LivePulseCoral
                        )
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = ElevatedBubble,
            title = { Text(strings.deleteBtn) },
            text = { Text("Una uhakika unataka kufuta mkeka huu: \"${slip.title}\"?") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LivePulseCoral)
                ) {
                    Text(strings.deleteBtn, color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }
}

@Composable
fun CreateSlipDialog(
    strings: Odds24Strings,
    groupName: String = "",
    onDismiss: () -> Unit,
    onPublish: (
        title: String,
        bookieName: String,
        bookieCode: String,
        totalOdds: String,
        note: String,
        picks: List<String>
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var bookieName by remember { mutableStateOf("") }
    var bookieCode by remember { mutableStateOf("") }
    var totalOdds by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var pickDraft by remember { mutableStateOf("") }
    val picks = remember { mutableStateListOf<String>() }

    val bookiePresets = listOf("BetPawa", "SportPesa", "Betway", "Sokabet", "Meridian")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedBubble,
        title = {
            Column {
                Text(strings.postMkeka, style = MaterialTheme.typography.titleLarge)
                if (groupName.isNotBlank()) {
                    Text(
                        text = groupName,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 100) title = it },
                    label = { Text(strings.postTitleHint) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PitchEmerald),
                    modifier = Modifier.fillMaxWidth().testTag("slip_title_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    bookiePresets.forEach { preset ->
                        val selected = bookieName == preset
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable { bookieName = preset },
                            shape = RoundedCornerShape(50),
                            color = if (selected) AmberContainer else MidnightSurface,
                            border = BorderStroke(1.dp, if (selected) AmberGold else BubbleBorder)
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = bookieCode,
                        onValueChange = { if (it.length <= 60) bookieCode = it },
                        label = { Text(strings.bookieCodeHint) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PitchEmerald),
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = totalOdds,
                        onValueChange = { if (it.length <= 20) totalOdds = it },
                        label = { Text(strings.oddsLabel) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PitchEmerald),
                        modifier = Modifier.weight(0.9f)
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 600) note = it },
                    label = { Text(strings.noteHint) },
                    minLines = 2,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PitchEmerald),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "${strings.picksLabel} (${picks.size}/25)",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = pickDraft,
                        onValueChange = { if (it.length <= 120) pickDraft = it },
                        placeholder = { Text(strings.addPickHint, maxLines = 1) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val clean = pickDraft.trim()
                            if (clean.isNotEmpty() && picks.size < 25) {
                                picks.add(clean)
                                pickDraft = ""
                            }
                        },
                        enabled = pickDraft.isNotBlank() && picks.size < 25
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = strings.addPickBtn,
                            tint = PitchEmerald
                        )
                    }
                }

                picks.forEachIndexed { index, item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MidnightSurface,
                        border = BorderStroke(1.dp, BubbleBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${index + 1}. $item",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { picks.removeAt(index) }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = strings.deleteBtn,
                                    tint = LivePulseCoral,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalPicks = picks.toMutableList()
                    if (pickDraft.isNotBlank() && finalPicks.size < 25) {
                        finalPicks.add(pickDraft.trim())
                    }
                    onPublish(title, bookieName, bookieCode, totalOdds, note, finalPicks)
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PitchEmerald,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier.testTag("publish_slip_confirm_btn")
            ) {
                Text(strings.publishBtn, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelBtn)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlipCommentsSheet(
    slip: BettingSlip,
    comments: List<SlipComment>,
    strings: Odds24Strings,
    onDismiss: () -> Unit,
    onSendComment: (String, () -> Unit) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var commentDraft by remember(slip.id) { mutableStateOf("") }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "${strings.commentsTitle} • ${slip.title}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (comments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.noCommentsYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(comments, key = { it.id }) { comment ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ElevatedBubble,
                            border = BorderStroke(1.dp, BubbleBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = comment.authorName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PitchEmerald
                                    )
                                    Text(
                                        text = formatTimestampShort(comment.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = comment.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = commentDraft,
                    onValueChange = { if (it.length <= 300) commentDraft = it },
                    placeholder = { Text(strings.writeCommentHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PitchEmerald,
                        unfocusedBorderColor = BubbleBorder,
                        focusedContainerColor = ElevatedBubble,
                        unfocusedContainerColor = ElevatedBubble
                    ),
                    modifier = Modifier.weight(1f).testTag("comment_input_field")
                )
                IconButton(
                    onClick = {
                        val toSend = commentDraft
                        onSendComment(toSend) { commentDraft = "" }
                    },
                    enabled = commentDraft.isNotBlank(),
                    modifier = Modifier.testTag("comment_send_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = strings.commentsTitle,
                        tint = if (commentDraft.isNotBlank()) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
fun ChatMessageBubble(
    authorName: String,
    text: String,
    timestamp: Timestamp?,
    isMine: Boolean,
    slipRefTitle: String = "",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isMine) 20.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 20.dp
            ),
            color = if (isMine) PitchEmeraldContainer else ElevatedBubble,
            border = BorderStroke(
                1.dp,
                if (isMine) PitchEmerald.copy(alpha = 0.5f) else BubbleBorder
            )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (!isMine) {
                    Text(
                        text = authorName,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
                if (slipRefTitle.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MidnightSurface
                    ) {
                        Text(
                            text = "Mkeka: $slipRefTitle",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = formatTimeOnly(timestamp).ifBlank { "Sasa hivi" },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}
