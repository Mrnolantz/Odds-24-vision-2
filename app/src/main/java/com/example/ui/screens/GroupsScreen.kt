package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldContainer
import com.example.ui.viewmodel.MikekaUiState

@Composable
fun GroupsListScreen(
    state: MikekaUiState,
    strings: Odds24Strings,
    onToggleMyGroups: (Boolean) -> Unit,
    onCreateGroup: (name: String, description: String, category: String) -> Unit,
    onToggleMembership: (BettingGroup) -> Unit,
    onOpenGroup: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    val displayGroups = if (state.showMyGroupsOnly) state.myGroups else state.groups

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                tint = AmberGold
                            )
                            Text(
                                text = strings.groupsTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = strings.groupsSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PitchEmerald,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("create_group_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(strings.createGroupBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Segmented Filter: All | Mine
            item {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MidnightSurface,
                    border = BorderStroke(1.dp, BubbleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            false to "${strings.allGroupsTab} (${state.groups.size})",
                            true to "${strings.myGroupsTab} (${state.myGroups.size})"
                        ).forEach { (mineOnly, label) ->
                            val selected = state.showMyGroupsOnly == mineOnly
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onToggleMyGroups(mineOnly) },
                                shape = RoundedCornerShape(50),
                                color = if (selected) PitchEmerald else MidnightSurface
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) ObsidianBg else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (displayGroups.isEmpty()) {
                item {
                    EmptyCommunityCard(
                        icon = Icons.Filled.Groups,
                        title = strings.emptyGroupsTitle,
                        subtitle = strings.emptyGroupsSubtitle
                    )
                }
            } else {
                items(displayGroups, key = { it.id }) { group ->
                    val isMember = group.hasMember(state.uid)
                    val slipCount = state.slips.count { it.groupId == group.id }
                    GroupCard(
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
private fun GroupCard(
    group: BettingGroup,
    isMember: Boolean,
    slipCount: Int,
    strings: Odds24Strings,
    onOpen: () -> Unit,
    onToggleJoin: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("group_card_${group.id}")
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(26.dp),
        color = ElevatedBubble,
        border = BorderStroke(1.dp, if (isMember) PitchEmerald.copy(alpha = 0.5f) else BubbleBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ElectricCyanContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = group.name.take(2).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = ElectricCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = group.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGold
                        )
                        Text(
                            text = "• ${group.membersCount} ${strings.membersLabel} • $slipCount ${strings.navMikeka.lowercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (group.description.isNotBlank()) {
                Text(
                    text = group.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MidnightSurface
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = PitchEmerald,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = strings.groupTabSlips,
                                style = MaterialTheme.typography.labelSmall,
                                color = PitchEmerald
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MidnightSurface
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ChatBubble,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = strings.groupTabChat,
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                        }
                    }
                }

                if (isMember) {
                    OutlinedButton(
                        onClick = onToggleJoin,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, BubbleBorder)
                    ) {
                        Text(
                            text = strings.leaveGroup,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Button(
                        onClick = onToggleJoin,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PitchEmerald,
                            contentColor = ObsidianBg
                        )
                    ) {
                        Text(
                            text = strings.joinGroup,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GroupDetailScreen(
    group: BettingGroup,
    groupSlips: List<BettingSlip>,
    messages: List<GroupMessage>,
    currentUid: String,
    strings: Odds24Strings,
    onBack: () -> Unit,
    onToggleMembership: () -> Unit,
    onDeleteGroup: () -> Unit,
    onOpenCreateSlipInGroup: () -> Unit,
    onToggleLike: (BettingSlip) -> Unit,
    onOpenComments: (String) -> Unit,
    onUpdateStatus: (String, SlipStatus) -> Unit,
    onDeleteSlip: (String) -> Unit,
    onSendMessage: (String, () -> Unit) -> Unit,
    onCopyCodeFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var subTab by remember { mutableIntStateOf(0) } // 0 = Mikeka, 1 = Gumzo
    var msgDraft by remember { mutableStateOf("") }
    var confirmDeleteGroup by remember { mutableStateOf(false) }
    val isMember = group.hasMember(currentUid)
    val isCreator = group.creatorId == currentUid
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, subTab) {
        if (subTab == 1 && messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header
        Surface(
            color = MidnightSurface,
            border = BorderStroke(1.dp, BubbleBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                                style = MaterialTheme.typography.titleLarge,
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
                        if (isMember) {
                            OutlinedButton(
                                onClick = onToggleMembership,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, BubbleBorder)
                            ) {
                                Text(strings.leaveGroup, style = MaterialTheme.typography.labelSmall)
                            }
                        } else {
                            Button(
                                onClick = onToggleMembership,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PitchEmerald,
                                    contentColor = ObsidianBg
                                )
                            ) {
                                Text(strings.joinGroup, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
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

                // 2-Tab switcher: Mikeka | Gumzo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        0 to "${strings.groupTabSlips} (${groupSlips.size})",
                        1 to "${strings.groupTabChat} (${messages.size})"
                    ).forEach { (idx, label) ->
                        val selected = subTab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("group_subtab_$idx")
                                .clip(RoundedCornerShape(50))
                                .clickable { subTab = idx },
                            shape = RoundedCornerShape(50),
                            color = if (selected) PitchEmerald else ElevatedBubble,
                            border = BorderStroke(1.dp, if (selected) PitchEmerald else BubbleBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) ObsidianBg else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        if (subTab == 0) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .align(Alignment.TopCenter),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (group.description.isNotBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ElevatedBubble,
                                border = BorderStroke(1.dp, BubbleBorder)
                            ) {
                                Text(
                                    text = group.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                                )
                            }
                        }
                    }

                    if (groupSlips.isEmpty()) {
                        item {
                            EmptyCommunityCard(
                                icon = Icons.Filled.ReceiptLong,
                                title = strings.emptySlipsTitle,
                                subtitle = strings.emptySlipsSubtitle
                            )
                        }
                    } else {
                        items(groupSlips, key = { it.id }) { slip ->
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
                        }
                    }
                }

                Button(
                    onClick = onOpenCreateSlipInGroup,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PitchEmerald,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(18.dp)
                        .testTag("group_post_mkeka_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(strings.postMkeka, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            // Group Chat Tab
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                        ChatMessageBubble(
                            authorName = msg.authorName,
                            text = msg.text,
                            timestamp = msg.createdAt,
                            isMine = msg.userId == currentUid,
                            slipRefTitle = msg.slipRefTitle
                        )
                    }
                }
            }

            Surface(
                color = MidnightSurface,
                border = BorderStroke(1.dp, BubbleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = msgDraft,
                        onValueChange = { if (it.length <= 500) msgDraft = it },
                        placeholder = { Text(strings.typeMessageHint) },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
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
                    IconButton(
                        onClick = {
                            val toSend = msgDraft
                            onSendMessage(toSend) { msgDraft = "" }
                        },
                        enabled = msgDraft.isNotBlank(),
                        modifier = Modifier.testTag("group_chat_send_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            tint = if (msgDraft.isNotBlank()) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (confirmDeleteGroup) {
        AlertDialog(
            onDismissRequest = { confirmDeleteGroup = false },
            containerColor = ElevatedBubble,
            title = { Text(strings.deleteBtn) },
            text = { Text("Una uhakika unataka kufuta group \"${group.name}\"?") },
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
                                .clip(RoundedCornerShape(50))
                                .clickable { category = cat },
                            shape = RoundedCornerShape(50),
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
