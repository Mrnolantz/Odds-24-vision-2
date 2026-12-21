package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.BettingGroup
import com.example.data.remote.BettingSlip
import com.example.data.remote.DirectoryUser
import com.example.data.remote.GroupMessage
import com.example.data.remote.GroupPoll
import com.example.data.remote.SlipStatus
import com.example.ui.i18n.Odds24Strings
import com.example.ui.media.MAX_VOICE_DURATION_SEC
import com.example.ui.media.VoiceNotePlayer
import com.example.ui.media.VoiceNoteRecorder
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
import com.example.ui.viewmodel.MikekaUiState

@Composable
fun GroupsListScreen(
    state: MikekaUiState,
    strings: Odds24Strings,
    onToggleMyGroups: (Boolean) -> Unit,
    onCreateGroup: (name: String, description: String, category: String) -> Unit,
    onOpenJoinByCode: () -> Unit,
    onToggleMembership: (BettingGroup) -> Unit,
    onOpenGroup: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    val displayGroups = if (state.showMyGroupsOnly) state.myGroups else state.groups

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Social-style compact Top Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MidnightSurface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.groupsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onOpenJoinByCode,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BubbleBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("join_by_code_open_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Link,
                            contentDescription = strings.joinByCodeTitle,
                            tint = ElectricCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = strings.storiesJoinCode,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PitchEmerald,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("create_group_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(strings.createGroupBtn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Underline tabs: All | Mine
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                listOf(
                    false to "${strings.allGroupsTab} (${state.groups.size})",
                    true to "${strings.myGroupsTab} (${state.myGroups.size})"
                ).forEach { (mineOnly, label) ->
                    val selected = state.showMyGroupsOnly == mineOnly
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clickable { onToggleMyGroups(mineOnly) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 11.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(2.dp)
                                .background(if (selected) PitchEmerald else Color.Transparent)
                        )
                    }
                }
            }
            HorizontalDivider(color = BubbleBorder, thickness = 1.dp)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(bottom = 104.dp)
        ) {
            if (displayGroups.isEmpty()) {
                item {
                    EmptyCommunityCard(
                        icon = Icons.Filled.Groups,
                        title = strings.emptyGroupsTitle,
                        subtitle = strings.emptyGroupsSubtitle,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                items(displayGroups, key = { it.id }) { group ->
                    val isMember = group.hasMember(state.uid)
                    val slipCount = state.slips.count { it.groupId == group.id }
                    GroupRowItem(
                        group = group,
                        isMember = isMember,
                        slipCount = slipCount,
                        strings = strings,
                        onOpen = { onOpenGroup(group.id) },
                        onToggleJoin = { onToggleMembership(group) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateGroupDialog(
            strings = strings,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, desc, category ->
                showCreateDialog = false
                onCreateGroup(name, desc, category)
            }
        )
    }
}

@Composable
private fun GroupRowItem(
    group: BettingGroup,
    isMember: Boolean,
    slipCount: Int,
    strings: Odds24Strings,
    onOpen: () -> Unit,
    onToggleJoin: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianBg)
            .testTag("group_card_${group.id}")
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isMember) PitchEmeraldContainer else ElectricCyanContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = group.name.take(2).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isMember) PitchEmerald else ElectricCyan,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${group.category} • ${group.membersCount} ${strings.membersLabel} • $slipCount ${strings.navMikeka.lowercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (group.description.isNotBlank()) {
                    Text(
                        text = group.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isMember) {
                OutlinedButton(
                    onClick = onToggleJoin,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, BubbleBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = strings.leaveGroup,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Button(
                    onClick = onToggleJoin,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PitchEmerald,
                        contentColor = ObsidianBg
                    )
                ) {
                    Text(
                        text = strings.joinGroup,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        HorizontalDivider(color = BubbleBorder, thickness = 1.dp)
    }
}

@Composable
fun GroupDetailScreen(
    group: BettingGroup,
    groupSlips: List<BettingSlip>,
    allSlips: List<BettingSlip>,
    messages: List<GroupMessage>,
    groupPolls: List<GroupPoll>,
    directoryUsers: List<DirectoryUser>,
    currentUid: String,
    strings: Odds24Strings,
    onBack: () -> Unit,
    onToggleMembership: () -> Unit,
    onAddMember: (targetUserId: String, targetName: String) -> Unit,
    onRegenerateInviteCode: () -> Unit,
    onUpdatePinnedNote: (String) -> Unit,
    onPinSlip: (BettingSlip) -> Unit,
    onClearPin: () -> Unit,
    onDeleteGroup: () -> Unit,
    onOpenCreateSlipInGroup: () -> Unit,
    onToggleLike: (BettingSlip) -> Unit,
    onOpenComments: (String) -> Unit,
    onUpdateStatus: (String, SlipStatus) -> Unit,
    onDeleteSlip: (String) -> Unit,
    onSendMessage: (
        text: String,
        replyToMessageId: String,
        replyToAuthor: String,
        replyToText: String,
        tipTag: String,
        onDone: () -> Unit
    ) -> Unit,
    onSendSlipMessage: (
        slip: BettingSlip,
        commentText: String,
        tipTag: String,
        onDone: () -> Unit
    ) -> Unit,
    onToggleReaction: (messageId: String, emoji: String) -> Unit,
    onDeleteMessage: (messageId: String) -> Unit,
    onSendVoiceMessage: (
        audioBase64: String,
        durationSec: Int,
        replyToMessageId: String,
        replyToAuthor: String,
        replyToText: String,
        onDone: () -> Unit
    ) -> Unit,
    onCreatePoll: (question: String, options: List<String>, onDone: () -> Unit) -> Unit,
    onVotePoll: (pollId: String, optionIndex: Int) -> Unit,
    onDeletePoll: (pollId: String) -> Unit,
    onCopyCodeFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Gumzo (WhatsApp-first), 1 = Mikeka, 2 = Kura
    var msgDraft by remember { mutableStateOf("") }
    var confirmDeleteGroup by remember { mutableStateOf(false) }
    var showAddInviteSheet by remember { mutableStateOf(false) }
    var showEditPinDialog by remember { mutableStateOf(false) }
    var showCreatePollDialog by remember { mutableStateOf(false) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showShareSlipSheet by remember { mutableStateOf(false) }
    var replyTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) } // id, author, text
    var selectedMsgForActions by remember { mutableStateOf<GroupMessage?>(null) }

    val slipsById = remember(allSlips, groupSlips) {
        buildMap {
            allSlips.forEach { put(it.id, it) }
            groupSlips.forEach { put(it.id, it) }
        }
    }
    val shareableSlips = remember(groupSlips, allSlips) {
        (groupSlips + allSlips.filter { s -> groupSlips.none { it.id == s.id } }).take(30)
    }

    // Voice note recorder & player
    val voiceRecorder = remember(context) { VoiceNoteRecorder(context.applicationContext) }
    val voicePlayer = remember(context) { VoiceNotePlayer(context.applicationContext) }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSec by remember { mutableIntStateOf(0) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }

    DisposableEffect(voiceRecorder, voicePlayer) {
        onDispose {
            voiceRecorder.cancel()
            voicePlayer.stop()
        }
    }

    val stopAndSendVoice: () -> Unit = {
        if (isRecording) {
            isRecording = false
            val reply = replyTarget
            voiceRecorder.stopAndEncode()
                .onSuccess { recorded ->
                    onSendVoiceMessage(
                        recorded.base64,
                        recorded.durationSec,
                        reply?.first ?: "",
                        reply?.second ?: "",
                        reply?.third ?: ""
                    ) {
                        recordingSec = 0
                        replyTarget = null
                    }
                }
                .onFailure { err ->
                    recordingSec = 0
                    onCopyCodeFeedback(err.localizedMessage ?: "Imeshindwa kurekodi voice note.")
                }
        }
    }

    val startVoiceRecording: () -> Unit = {
        voicePlayer.stop()
        playingMessageId = null
        voiceRecorder.start()
            .onSuccess {
                recordingSec = 0
                isRecording = true
            }
            .onFailure { err ->
                isRecording = false
                onCopyCodeFeedback(err.localizedMessage ?: "Imeshindwa kuanza kurekodi sauti.")
            }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceRecording()
        } else {
            onCopyCodeFeedback(strings.micPermissionDenied)
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSec = 0
            while (isRecording && recordingSec < MAX_VOICE_DURATION_SEC) {
                delay(1000L)
                if (isRecording) {
                    recordingSec += 1
                }
            }
            if (isRecording && recordingSec >= MAX_VOICE_DURATION_SEC) {
                stopAndSendVoice()
            }
        }
    }

    LaunchedEffect(subTab) {
        if (subTab != 0 && isRecording) {
            voiceRecorder.cancel()
            isRecording = false
            recordingSec = 0
        }
        if (subTab != 0 && playingMessageId != null) {
            voicePlayer.stop()
            playingMessageId = null
        }
    }

    val isMember = group.hasMember(currentUid)
    val isCreator = group.creatorId == currentUid
    val canPin = isMember || isCreator
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, subTab) {
        if (subTab == 0 && messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header with prominent + (Add Member / Invite Link) button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MidnightSurface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = group.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${group.category} • ${group.membersCount} ${strings.membersLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showAddInviteSheet = true },
                        modifier = Modifier.testTag("group_add_member_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PersonAdd,
                            contentDescription = strings.addMemberTitle,
                            tint = PitchEmerald
                        )
                    }
                    if (!isMember) {
                        Button(
                            onClick = onToggleMembership,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PitchEmerald,
                                contentColor = ObsidianBg
                            ),
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Text(strings.joinGroup, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    } else if (!isCreator) {
                        OutlinedButton(
                            onClick = onToggleMembership,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, BubbleBorder),
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Text(strings.leaveGroup, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (isCreator) {
                        IconButton(onClick = { confirmDeleteGroup = true }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = strings.deleteBtn,
                                tint = LivePulseCoral
                            )
                        }
                    }
                }
            }

            // WhatsApp-first Underline tabs: Gumzo | Mikeka | Kura
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf(
                    0 to "${strings.groupTabChat} (${messages.size})",
                    1 to "${strings.groupTabSlips} (${groupSlips.size})",
                    2 to "${strings.groupTabPolls} (${groupPolls.size})"
                ).forEach { (idx, label) ->
                    val selected = subTab == idx
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("group_subtab_$idx")
                            .clickable { subTab = idx },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(vertical = 11.dp, horizontal = 4.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(2.dp)
                                .background(if (selected) PitchEmerald else Color.Transparent)
                        )
                    }
                }
            }
            HorizontalDivider(color = BubbleBorder, thickness = 1.dp)

            // WhatsApp-style pinned slip / tip header banner (always visible while discussing)
            GroupPinnedHeaderBar(
                group = group,
                canPin = canPin,
                strings = strings,
                onClickDiscuss = {
                    if (group.hasPinnedSlip()) {
                        subTab = 0
                        replyTarget = Triple(
                            group.pinnedSlipId,
                            group.pinnedByName.ifBlank { strings.pinnedSlipLabel },
                            "${group.pinnedSlipTitle}${group.pinnedSlipOdds.takeIf { it.isNotBlank() }?.let { " (${it}x)" } ?: ""}"
                        )
                    } else if (group.pinnedNote.isNotBlank()) {
                        subTab = 0
                        replyTarget = Triple(
                            "pin_note",
                            group.pinnedByName.ifBlank { strings.pinnedNoteLabel },
                            group.pinnedNote
                        )
                    }
                },
                onClearPin = onClearPin
            )
        }

        when (subTab) {
            0 -> {
                // WhatsApp-style betting tips chat room
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .align(Alignment.CenterHorizontally),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "wa_info_pill") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MidnightSurface,
                                border = BorderStroke(1.dp, BubbleBorder)
                            ) {
                                Text(
                                    text = strings.groupChatTipBanner,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    if (messages.isEmpty()) {
                        item {
                            EmptyCommunityCard(
                                icon = Icons.Filled.ChatBubble,
                                title = strings.emptyChatTitle,
                                subtitle = strings.emptyChatSubtitle
                            )
                        }
                    } else {
                        items(messages, key = { it.id }) { msg ->
                            val isPlaying = playingMessageId == msg.id
                            val linkedSlip = msg.slipRefId.takeIf { it.isNotBlank() }?.let { slipsById[it] }
                            val replySnippet = when {
                                msg.isSlipMessage() -> msg.slipRefTitle
                                msg.isVoiceNote() -> "Voice Note (${msg.audioDurationSec}s)"
                                else -> msg.text.take(120)
                            }
                            WhatsAppMessageBubble(
                                msg = msg,
                                linkedSlip = linkedSlip,
                                currentUid = currentUid,
                                canPin = canPin,
                                isPlayingVoice = isPlaying,
                                strings = strings,
                                onTogglePlayVoice = {
                                    if (isPlaying) {
                                        voicePlayer.stop()
                                        playingMessageId = null
                                    } else {
                                        playingMessageId = msg.id
                                        voicePlayer.play(
                                            audioBase64 = msg.audioBase64,
                                            onError = { errMsg ->
                                                playingMessageId = null
                                                onCopyCodeFeedback(errMsg)
                                            },
                                            onCompletion = {
                                                playingMessageId = null
                                            }
                                        )
                                    }
                                },
                                onOpenActions = { selectedMsgForActions = msg },
                                onToggleReaction = { emoji -> onToggleReaction(msg.id, emoji) },
                                onPinSlip = { slip -> onPinSlip(slip) },
                                onReply = {
                                    replyTarget = Triple(msg.id, msg.authorName, replySnippet)
                                },
                                onOpenSlipComments = onOpenComments,
                                onCopyCodeFeedback = onCopyCodeFeedback
                            )
                        }
                    }
                }

                // WhatsApp-style bottom composer with Reply quote strip, + Attach, Mic & Send
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MidnightSurface)
                ) {
                    HorizontalDivider(color = BubbleBorder, thickness = 1.dp)
                    val activeReply = replyTarget
                    if (activeReply != null && !isRecording) {
                        ReplyPreviewBar(
                            replyAuthor = activeReply.second,
                            replyText = activeReply.third,
                            strings = strings,
                            onCancel = { replyTarget = null }
                        )
                    }
                    if (isRecording) {
                        VoiceRecordBar(
                            elapsedSec = recordingSec,
                            maxSec = MAX_VOICE_DURATION_SEC,
                            strings = strings,
                            onCancel = {
                                voiceRecorder.cancel()
                                isRecording = false
                                recordingSec = 0
                            },
                            onStopAndSend = stopAndSendVoice
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = { showAttachSheet = true },
                                modifier = Modifier.testTag("group_attach_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = strings.attachTitle,
                                    tint = PitchEmerald
                                )
                            }
                            OutlinedTextField(
                                value = msgDraft,
                                onValueChange = { if (it.length <= 500) msgDraft = it },
                                placeholder = { Text(strings.typeMessageHint) },
                                maxLines = 3,
                                shape = RoundedCornerShape(20.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PitchEmerald,
                                    unfocusedBorderColor = BubbleBorder,
                                    focusedContainerColor = ElevatedBubble,
                                    unfocusedContainerColor = ElevatedBubble
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("group_chat_input")
                            )
                            if (msgDraft.isBlank()) {
                                IconButton(
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            startVoiceRecording()
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    modifier = Modifier.testTag("group_voice_record_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Mic,
                                        contentDescription = strings.recordVoiceDesc,
                                        tint = ElectricCyan
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        val toSend = msgDraft
                                        val reply = replyTarget
                                        onSendMessage(
                                            toSend,
                                            reply?.first ?: "",
                                            reply?.second ?: "",
                                            reply?.third ?: "",
                                            ""
                                        ) {
                                            msgDraft = ""
                                            replyTarget = null
                                        }
                                    },
                                    modifier = Modifier.testTag("group_chat_send_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send",
                                        tint = PitchEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                            .align(Alignment.TopCenter),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        if (group.description.isNotBlank() || group.inviteCode.isNotBlank()) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MidnightSurface.copy(alpha = 0.55f))
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (group.description.isNotBlank()) {
                                        Text(
                                            text = group.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${strings.codeLabel}: ${group.inviteCode.ifBlank { group.id.take(8) }}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = PitchEmerald
                                        )
                                        TextButton(
                                            onClick = { showAddInviteSheet = true },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PersonAdd,
                                                contentDescription = null,
                                                tint = PitchEmerald,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text(
                                                text = strings.addMemberTitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PitchEmerald
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = BubbleBorder, thickness = 1.dp)
                            }
                        }

                        if (groupSlips.isNotEmpty()) {
                            item(key = "leaderboard") {
                                GroupLeaderboardStrip(
                                    groupSlips = groupSlips,
                                    strings = strings
                                )
                                HorizontalDivider(
                                    color = BubbleBorder,
                                    thickness = 1.dp,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }

                        if (groupSlips.isEmpty()) {
                            item {
                                EmptyCommunityCard(
                                    icon = Icons.Filled.ReceiptLong,
                                    title = strings.emptySlipsTitle,
                                    subtitle = strings.emptySlipsSubtitle,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            items(groupSlips, key = { it.id }) { slip ->
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    BettingSlipCard(
                                        slip = slip,
                                        currentUid = currentUid,
                                        strings = strings,
                                        onToggleLike = { onToggleLike(slip) },
                                        onOpenComments = { onOpenComments(slip.id) },
                                        onUpdateStatus = { st -> onUpdateStatus(slip.id, st) },
                                        onDelete = { onDeleteSlip(slip.id) },
                                        onCopyCodeFeedback = onCopyCodeFeedback
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MidnightSurface.copy(alpha = 0.5f))
                                            .padding(horizontal = 16.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (canPin) {
                                            TextButton(
                                                onClick = {
                                                    onPinSlip(slip)
                                                    subTab = 0
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                modifier = Modifier.testTag("pin_slip_${slip.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.PushPin,
                                                    contentDescription = strings.pinSlipBtn,
                                                    tint = AmberGold,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.size(4.dp))
                                                Text(strings.pinSlipBtn, color = AmberGold, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        TextButton(
                                            onClick = {
                                                onSendSlipMessage(slip, "", "") {
                                                    subTab = 0
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("discuss_slip_${slip.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ChatBubble,
                                                contentDescription = strings.discussBtn,
                                                tint = ElectricCyan,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text(strings.discussBtn, color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    HorizontalDivider(color = BubbleBorder, thickness = 1.dp)
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onOpenCreateSlipInGroup,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PitchEmerald,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                            .testTag("group_post_mkeka_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(strings.postMkeka, fontWeight = FontWeight.Bold)
                    }
                }
            }

            else -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                            .align(Alignment.TopCenter),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (groupPolls.isEmpty()) {
                            item {
                                EmptyCommunityCard(
                                    icon = Icons.Filled.Poll,
                                    title = strings.emptyPollsTitle,
                                    subtitle = strings.emptyPollsSubtitle
                                )
                            }
                        } else {
                            items(groupPolls, key = { it.id }) { poll ->
                                GroupPollCard(
                                    poll = poll,
                                    currentUid = currentUid,
                                    strings = strings,
                                    onVote = { optionIndex -> onVotePoll(poll.id, optionIndex) },
                                    onDelete = { onDeletePoll(poll.id) }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { showCreatePollDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PitchEmerald,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                            .testTag("group_create_poll_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(strings.createPollBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    val activeActionMsg = selectedMsgForActions
    if (activeActionMsg != null) {
        val linkedSlip = activeActionMsg.slipRefId.takeIf { it.isNotBlank() }?.let { slipsById[it] }
        val replySnippet = when {
            activeActionMsg.isSlipMessage() -> activeActionMsg.slipRefTitle
            activeActionMsg.isVoiceNote() -> "Voice Note (${activeActionMsg.audioDurationSec}s)"
            else -> activeActionMsg.text.take(120)
        }
        MessageActionsSheet(
            msg = activeActionMsg,
            linkedSlip = linkedSlip,
            currentUid = currentUid,
            canPin = canPin,
            strings = strings,
            onDismiss = { selectedMsgForActions = null },
            onReact = { emoji -> onToggleReaction(activeActionMsg.id, emoji) },
            onReply = { replyTarget = Triple(activeActionMsg.id, activeActionMsg.authorName, replySnippet) },
            onPinSlip = { slip -> onPinSlip(slip) },
            onPinTextTip = { note -> onUpdatePinnedNote(note) },
            onDelete = { onDeleteMessage(activeActionMsg.id) }
        )
    }

    if (showAttachSheet) {
        GroupAttachSheet(
            strings = strings,
            canPin = canPin,
            onDismiss = { showAttachSheet = false },
            onNewSlip = onOpenCreateSlipInGroup,
            onShareExistingSlip = { showShareSlipSheet = true },
            onNewPoll = { showCreatePollDialog = true },
            onPinTip = { showEditPinDialog = true }
        )
    }

    if (showShareSlipSheet) {
        ShareExistingSlipSheet(
            slips = shareableSlips,
            strings = strings,
            onDismiss = { showShareSlipSheet = false },
            onShareSlip = { slip, comment, tag ->
                onSendSlipMessage(slip, comment, tag) {
                    subTab = 0
                }
            }
        )
    }

    if (showEditPinDialog) {
        EditPinnedNoteDialog(
            currentNote = group.pinnedNote,
            strings = strings,
            onDismiss = { showEditPinDialog = false },
            onSave = { newNote ->
                showEditPinDialog = false
                onUpdatePinnedNote(newNote)
            }
        )
    }

    if (showCreatePollDialog) {
        CreatePollDialog(
            strings = strings,
            onDismiss = { showCreatePollDialog = false },
            onCreate = { question, options ->
                onCreatePoll(question, options) {
                    showCreatePollDialog = false
                }
            }
        )
    }

    if (showAddInviteSheet) {
        AddMemberAndInviteSheet(
            group = group,
            directoryUsers = directoryUsers,
            currentUid = currentUid,
            isCreator = isCreator,
            strings = strings,
            onDismiss = { showAddInviteSheet = false },
            onAddMember = onAddMember,
            onRegenerateInviteCode = onRegenerateInviteCode,
            onCopyFeedback = onCopyCodeFeedback
        )
    }

    if (confirmDeleteGroup) {
        AlertDialog(
            onDismissRequest = { confirmDeleteGroup = false },
            containerColor = ElevatedBubble,
            title = { Text(strings.deleteBtn) },
            text = { Text("\"${group.name}\"") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteGroup = false
                        onDeleteGroup()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LivePulseCoral)
                ) {
                    Text(strings.deleteBtn, color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteGroup = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMemberAndInviteSheet(
    group: BettingGroup,
    directoryUsers: List<DirectoryUser>,
    currentUid: String,
    isCreator: Boolean,
    strings: Odds24Strings,
    onDismiss: () -> Unit,
    onAddMember: (targetUserId: String, targetName: String) -> Unit,
    onRegenerateInviteCode: () -> Unit,
    onCopyFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    val inviteUrl = group.shareInviteUrl()
    val displayCode = group.inviteCode.ifBlank { group.id.take(8) }

    val filteredUsers = remember(directoryUsers, searchQuery, currentUid) {
        val q = searchQuery.trim()
        directoryUsers.filter { user ->
            user.userId != currentUid && (
                q.isEmpty() ||
                    user.displayName.contains(q, ignoreCase = true) ||
                    user.handle.contains(q, ignoreCase = true)
                )
        }
    }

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
                text = "${strings.addMemberTitle} • ${group.name}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Invite Link & Code Box
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ElevatedBubble,
                border = BorderStroke(1.dp, BubbleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.inviteLinkLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                        if (isCreator) {
                            TextButton(
                                onClick = onRegenerateInviteCode,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = strings.regenerateCodeBtn,
                                    tint = AmberGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(
                                    text = strings.regenerateCodeBtn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberGold
                                )
                            }
                        }
                    }

                    Text(
                        text = displayCode,
                        style = OddsMonoStyle,
                        fontWeight = FontWeight.Bold,
                        color = PitchEmerald
                    )
                    Text(
                        text = inviteUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("odds24_invite", inviteUrl))
                                onCopyFeedback(strings.linkCopiedMsg)
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, BubbleBorder),
                            modifier = Modifier.weight(1f).testTag("invite_copy_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = strings.copyLinkBtn,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(strings.copyLinkBtn, maxLines = 1)
                        }

                        Button(
                            onClick = {
                                val shareBody = "Jiunge na group langu \"${group.name}\" kwenye ODDS 24!\n" +
                                    "Kodi: $displayCode\n" +
                                    "Link: $inviteUrl"
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareBody)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, strings.shareLinkBtn))
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PitchEmerald,
                                contentColor = ObsidianBg
                            ),
                            modifier = Modifier.weight(1.3f).testTag("invite_share_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = strings.shareLinkBtn,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(strings.shareLinkBtn, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            if (!isCreator) {
                Text(
                    text = strings.creatorOnlyAddHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberGold
                )
            }

            // Registered Users Search + Add List
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchUsersHint) },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PitchEmerald,
                    unfocusedBorderColor = BubbleBorder,
                    focusedContainerColor = ElevatedBubble,
                    unfocusedContainerColor = ElevatedBubble
                ),
                modifier = Modifier.fillMaxWidth().testTag("directory_search_input")
            )

            if (filteredUsers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.emptyDirectorySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                ) {
                    items(filteredUsers, key = { it.userId.ifBlank { it.id } }) { user ->
                        val alreadyIn = group.memberUids.contains(user.userId)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(ElevatedBubble),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = user.displayName.take(2).uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = listOf(user.handle, user.favoriteTeam)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (alreadyIn) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = PitchEmeraldContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = PitchEmerald,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = strings.addedMemberBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PitchEmerald
                                        )
                                    }
                                }
                            } else if (isCreator) {
                                Button(
                                    onClick = { onAddMember(user.userId, user.displayName) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PitchEmerald,
                                        contentColor = ObsidianBg
                                    ),
                                    modifier = Modifier.testTag("add_user_${user.userId}")
                                ) {
                                    Text(
                                        text = "+ ${strings.addMemberBtn}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = BubbleBorder.copy(alpha = 0.6f), thickness = 1.dp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
fun JoinGroupByCodeDialog(
    strings: Odds24Strings,
    onDismiss: () -> Unit,
    onJoin: (String) -> Unit
) {
    var codeOrLink by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedBubble,
        title = { Text(strings.joinByCodeTitle, style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = codeOrLink,
                onValueChange = { codeOrLink = it },
                placeholder = { Text(strings.joinByCodeHint) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PitchEmerald),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("join_code_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onJoin(codeOrLink) },
                enabled = codeOrLink.isNotBlank(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PitchEmerald,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier.testTag("join_code_confirm_btn")
            ) {
                Text(strings.joinByCodeBtn, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelBtn)
            }
        }
    )
}

@Composable
private fun CreateGroupDialog(
    strings: Odds24Strings,
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String, category: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Premier League") }
    val categories = listOf("Premier League", "Ligi Kuu", "Weekend Mikeka", "Over 2.5", "Champions League", "Jumla")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedBubble,
        title = { Text(strings.createGroupBtn, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) name = it },
                    label = { Text(strings.groupNameHint) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PitchEmerald),
                    modifier = Modifier.fillMaxWidth().testTag("group_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 300) description = it },
                    label = { Text(strings.groupDescHint) },
                    minLines = 2,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PitchEmerald),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = strings.groupCategoryLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = category == cat
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { category = cat },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) PitchEmeraldContainer else MidnightSurface,
                            border = BorderStroke(1.dp, if (selected) PitchEmerald else BubbleBorder)
                        ) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, description, category) },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PitchEmerald,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier.testTag("create_group_confirm_btn")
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
