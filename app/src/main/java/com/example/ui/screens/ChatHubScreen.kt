package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.Odds24Strings
import com.example.ui.theme.BubbleBorder
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedBubble
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PitchEmerald
import com.example.ui.viewmodel.MikekaUiState

@Composable
fun ChatHubScreen(
    state: MikekaUiState,
    strings: Odds24Strings,
    onSelectChatRoom: (String?) -> Unit,
    onSendLoungeMessage: (String, () -> Unit) -> Unit,
    onSendGroupMessage: (groupId: String, text: String, onDone: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var msgDraft by remember { mutableStateOf("") }
    val activeGroupId = state.selectedChatGroupId
    val activeGroup = activeGroupId?.let { id -> state.groups.firstOrNull { it.id == id } }
    val listState = rememberLazyListState()

    val messageCount = if (activeGroup == null) state.loungeMessages.size else state.groupMessages.size

    LaunchedEffect(messageCount, activeGroupId) {
        if (messageCount > 0) {
            listState.animateScrollToItem(messageCount - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(bottom = 86.dp)
    ) {
        // Header + Room Switcher
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Forum,
                    contentDescription = null,
                    tint = ElectricCyan
                )
                Column {
                    Text(
                        text = strings.chatHubTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = activeGroup?.name ?: strings.loungeSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = PitchEmerald
                    )
                }
            }

            // Room pills: Ukumbi Mkuu + user's groups
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val loungeSelected = activeGroupId == null
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("chat_room_lounge")
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelectChatRoom(null) },
                    shape = RoundedCornerShape(50),
                    color = if (loungeSelected) PitchEmerald else ElevatedBubble,
                    border = BorderStroke(1.dp, if (loungeSelected) PitchEmerald else BubbleBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChatBubble,
                            contentDescription = null,
                            tint = if (loungeSelected) ObsidianBg else ElectricCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = strings.loungeTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (loungeSelected) ObsidianBg else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                state.myGroups.forEach { group ->
                    val selected = activeGroupId == group.id
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectChatRoom(group.id) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) PitchEmerald else ElevatedBubble,
                        border = BorderStroke(1.dp, if (selected) PitchEmerald else BubbleBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                tint = if (selected) ObsidianBg else PitchEmerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = group.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) ObsidianBg else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (activeGroup == null) {
                if (state.loungeMessages.isEmpty()) {
                    item {
                        EmptyCommunityCard(
                            icon = Icons.Filled.ChatBubble,
                            title = strings.emptyChatTitle,
                            subtitle = strings.emptyChatSubtitle
                        )
                    }
                } else {
                    items(state.loungeMessages, key = { it.id }) { msg ->
                        ChatMessageBubble(
                            authorName = msg.authorName,
                            text = msg.text,
                            timestamp = msg.createdAt,
                            isMine = msg.userId == state.uid
                        )
                    }
                }
            } else {
                if (state.groupMessages.isEmpty()) {
                    item {
                        EmptyCommunityCard(
                            icon = Icons.Filled.Groups,
                            title = strings.emptyChatTitle,
                            subtitle = strings.emptyChatSubtitle
                        )
                    }
                } else {
                    items(state.groupMessages, key = { it.id }) { msg ->
                        ChatMessageBubble(
                            authorName = msg.authorName,
                            text = msg.text,
                            timestamp = msg.createdAt,
                            isMine = msg.userId == state.uid,
                            slipRefTitle = msg.slipRefTitle
                        )
                    }
                }
            }
        }

        // Input Composer
        Surface(
            color = MidnightSurface,
            border = BorderStroke(1.dp, BubbleBorder),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                        .testTag("lounge_chat_input")
                )
                IconButton(
                    onClick = {
                        val toSend = msgDraft
                        if (activeGroup == null) {
                            onSendLoungeMessage(toSend) { msgDraft = "" }
                        } else {
                            onSendGroupMessage(activeGroup.id, toSend) { msgDraft = "" }
                        }
                    },
                    enabled = msgDraft.isNotBlank(),
                    modifier = Modifier.testTag("lounge_chat_send_btn")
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
