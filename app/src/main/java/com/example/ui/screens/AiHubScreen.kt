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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.Odds24Strings
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BubbleBorder
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanContainer
import com.example.ui.theme.ElevatedBubble
import com.example.ui.theme.LiveCoralContainer
import com.example.ui.theme.LivePulseCoral
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldContainer
import com.example.ui.viewmodel.AiChatMessage
import com.example.ui.viewmodel.AiChatUiState
import com.example.ui.viewmodel.MikekaAiViewModel
import com.example.ui.viewmodel.MikekaUiState
import com.example.ui.viewmodel.NewsDraftUiState
import com.example.ui.viewmodel.NewsImageUiState

@Composable
fun AiHubScreen(
    state: MikekaUiState,
    aiViewModel: MikekaAiViewModel,
    strings: Odds24Strings,
    initialSubTab: Int = 0,
    onPublishNews: (
        title: String,
        league: String,
        summary: String,
        eventType: String,
        imageBase64: String,
        onDone: () -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    val messages by aiViewModel.messages.collectAsStateWithLifecycle()
    val chatState by aiViewModel.chatState.collectAsStateWithLifecycle()
    val newsDraftState by aiViewModel.newsDraftState.collectAsStateWithLifecycle()
    val newsImageState by aiViewModel.newsImageState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(bottom = 80.dp)
    ) {
        // Crisp social-style top bar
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(PitchEmeraldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = PitchEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = strings.aiTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (subTab == 0 && messages.isNotEmpty()) {
                    IconButton(
                        onClick = { aiViewModel.clearChat() },
                        modifier = Modifier.testTag("ai_clear_chat_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = strings.aiClearChat,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Underline tabs (modern social style)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                listOf(
                    0 to strings.aiTabChat,
                    1 to strings.aiTabNews
                ).forEach { (idx, label) ->
                    val selected = subTab == idx
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("ai_subtab_$idx")
                            .clickable { subTab = idx },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (idx == 0) Icons.Filled.AutoAwesome else Icons.Filled.Newspaper,
                                contentDescription = null,
                                tint = if (selected) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(2.dp)
                                .background(if (selected) PitchEmerald else MidnightSurface)
                        )
                    }
                }
            }
            HorizontalDivider(color = BubbleBorder, thickness = 1.dp)
        }

        if (subTab == 0) {
            AiChatPane(
                messages = messages,
                chatState = chatState,
                language = state.appLanguage,
                strings = strings,
                onSend = { text ->
                    aiViewModel.sendChatMessage(
                        userPrompt = text,
                        language = state.appLanguage,
                        slipsCount = state.slips.size,
                        groupsCount = state.groups.size,
                        favoriteTeams = state.favoriteTeams
                    )
                },
                onDismissError = { aiViewModel.clearChatError() },
                modifier = Modifier.weight(1f)
            )
        } else {
            AiNewsStudioPane(
                draftState = newsDraftState,
                imageState = newsImageState,
                language = state.appLanguage,
                strings = strings,
                onGenerateDraft = { topic ->
                    aiViewModel.generateNewsDraft(topic, state.appLanguage)
                },
                onGenerateImage = { prompt ->
                    aiViewModel.generateNewsImage(prompt, state.appLanguage)
                },
                onReset = { aiViewModel.resetNewsStudio() },
                onPublish = { title, league, summary, eventType, imageBase64 ->
                    onPublishNews(title, league, summary, eventType, imageBase64) {
                        aiViewModel.resetNewsStudio()
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AiChatPane(
    messages: List<AiChatMessage>,
    chatState: AiChatUiState,
    language: AppLanguage,
    strings: Odds24Strings,
    onSend: (String) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isBusy = chatState is AiChatUiState.Loading || chatState is AiChatUiState.Streaming

    val starterPrompts = remember(language) {
        if (language == AppLanguage.SW) {
            listOf(
                "Tofauti ya BTTS (GG) na Over 2.5 ni ipi?",
                "Nipe vidokezo vya kupunguza hatari kwenye mkeka wa timu 5",
                "Mawazo ya mjadala wa wiki hii kwa group langu la soka",
                "Njia bora ya kupanga bajeti ya mikeka"
            )
        } else {
            listOf(
                "Explain BTTS vs Over 2.5 simply",
                "How do I reduce risk in a 5-match accumulator?",
                "Fun discussion topics for my football group",
                "Smart bankroll discipline tips for fans"
            )
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(PitchEmeraldContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = PitchEmerald,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = strings.aiChatWelcomeTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.aiChatWelcomeSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            starterPrompts.forEach { prompt ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = !isBusy) { onSend(prompt) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = ElevatedBubble,
                                    border = BorderStroke(1.dp, BubbleBorder)
                                ) {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
                    ) {
                        Surface(
                            modifier = Modifier.widthIn(max = 320.dp),
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (msg.isUser) 16.dp else 4.dp,
                                bottomEnd = if (msg.isUser) 4.dp else 16.dp
                            ),
                            color = if (msg.isUser) PitchEmeraldContainer else ElevatedBubble,
                            border = BorderStroke(
                                1.dp,
                                if (msg.isUser) PitchEmerald.copy(alpha = 0.4f) else BubbleBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (!msg.isUser) {
                                    Text(
                                        text = strings.aiTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PitchEmerald,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (msg.text.isEmpty() && msg.isStreaming) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = PitchEmerald
                                        )
                                        Text(
                                            text = if (language == AppLanguage.SW) "Inafikiri..." else "Thinking...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (chatState is AiChatUiState.Error) {
                item {
                    AiErrorCard(message = chatState.message, onDismiss = onDismissError)
                }
            }
        }

        // Composer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MidnightSurface)
        ) {
            HorizontalDivider(color = BubbleBorder, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 600) draft = it },
                    placeholder = { Text(strings.aiChatHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PitchEmerald,
                        unfocusedBorderColor = BubbleBorder,
                        focusedContainerColor = ElevatedBubble,
                        unfocusedContainerColor = ElevatedBubble
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input")
                )
                IconButton(
                    onClick = {
                        val toSend = draft
                        draft = ""
                        onSend(toSend)
                    },
                    enabled = draft.isNotBlank() && !isBusy,
                    modifier = Modifier.testTag("ai_chat_send_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = strings.aiTabChat,
                        tint = if (draft.isNotBlank() && !isBusy) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AiNewsStudioPane(
    draftState: NewsDraftUiState,
    imageState: NewsImageUiState,
    language: AppLanguage,
    strings: Odds24Strings,
    onGenerateDraft: (String) -> Unit,
    onGenerateImage: (String) -> Unit,
    onReset: () -> Unit,
    onPublish: (title: String, league: String, summary: String, eventType: String, imageBase64: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var topic by remember { mutableStateOf("") }
    val presets = remember(language) {
        if (language == AppLanguage.SW) {
            listOf(
                "Kariakoo Derby: Simba vs Yanga maandalizi ya wikiendi",
                "Premier League: Mbio za ubingwa Arsenal na Man City",
                "Champions League: Usiku wa robo fainali Ulaya",
                "Tetesi za usajili mpya msimu huu"
            )
        } else {
            listOf(
                "Weekend Derby buildup: tactical keys to watch",
                "Premier League title race turning points",
                "Champions League knockout night preview",
                "Top transfer rumors shaping the window"
            )
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (language == AppLanguage.SW) {
                        "Tengeneza tangazo la tukio la mpira (na picha yake) liingie moja kwa moja kwenye Feed."
                    } else {
                        "Generate a football event post (with AI artwork) ready to publish to the Feed."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    topic = preset
                                    onGenerateDraft(preset)
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = ElevatedBubble,
                            border = BorderStroke(1.dp, BubbleBorder)
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .widthIn(max = 220.dp)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = topic,
                    onValueChange = { if (it.length <= 240) topic = it },
                    placeholder = { Text(strings.aiNewsTopicHint) },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PitchEmerald,
                        unfocusedBorderColor = BubbleBorder,
                        focusedContainerColor = ElevatedBubble,
                        unfocusedContainerColor = ElevatedBubble
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_news_topic_input")
                )

                Button(
                    onClick = { onGenerateDraft(topic) },
                    enabled = topic.isNotBlank() && draftState !is NewsDraftUiState.Loading,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PitchEmerald,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_generate_news_btn")
                ) {
                    if (draftState is NewsDraftUiState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = ObsidianBg
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                    }
                    Text(strings.aiGenerateNewsBtn, fontWeight = FontWeight.Bold)
                }
            }
        }

        when (draftState) {
            is NewsDraftUiState.Idle -> Unit
            is NewsDraftUiState.Loading -> Unit
            is NewsDraftUiState.Error -> {
                item {
                    AiErrorCard(message = draftState.message, onDismiss = onReset)
                }
            }

            is NewsDraftUiState.Ready -> {
                val draft = draftState.draft
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ElevatedBubble,
                        border = BorderStroke(1.dp, BubbleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Artwork Preview Area
                            when (imageState) {
                                is NewsImageUiState.Success -> {
                                    Image(
                                        bitmap = imageState.bitmap.asImageBitmap(),
                                        contentDescription = draft.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                            .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                                    )
                                }

                                is NewsImageUiState.Loading -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                            .background(MidnightSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(color = PitchEmerald)
                                            Text(
                                                text = strings.aiGeneratingImageNote,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                is NewsImageUiState.Error -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AiErrorCard(
                                            message = imageState.message,
                                            onDismiss = null
                                        )
                                    }
                                }

                                is NewsImageUiState.Idle -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 14.dp, top = 14.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onGenerateImage(draft.imagePrompt) },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("ai_generate_image_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Image,
                                                contentDescription = null,
                                                tint = ElectricCyan,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.size(8.dp))
                                            Text(
                                                text = strings.aiGenerateImageBtn,
                                                color = ElectricCyan,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = AmberContainer
                                    ) {
                                        Text(
                                            text = draft.eventType.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberGold,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = ElectricCyanContainer
                                    ) {
                                        Text(
                                            text = draft.league,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricCyan,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = PitchEmeraldContainer
                                    ) {
                                        Text(
                                            text = strings.aiBadgeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PitchEmerald,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = draft.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = draft.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp, bottom = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (imageState is NewsImageUiState.Success || imageState is NewsImageUiState.Error) {
                                        OutlinedButton(
                                            onClick = { onGenerateImage(draft.imagePrompt) },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, BubbleBorder),
                                            modifier = Modifier.weight(0.9f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text(
                                                text = if (language == AppLanguage.SW) "Picha Mpya" else "Retry Art",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            val encoded = (imageState as? NewsImageUiState.Success)?.base64 ?: ""
                                            onPublish(
                                                draft.title,
                                                draft.league,
                                                draft.summary,
                                                draft.eventType,
                                                encoded
                                            )
                                        },
                                        enabled = imageState !is NewsImageUiState.Loading,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = PitchEmerald,
                                            contentColor = ObsidianBg
                                        ),
                                        modifier = Modifier
                                            .weight(1.3f)
                                            .testTag("ai_publish_news_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Publish,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(
                                            text = strings.aiPublishNewsBtn,
                                            fontWeight = FontWeight.Bold,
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
        }
    }
}

@Composable
private fun AiErrorCard(
    message: String,
    onDismiss: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = LiveCoralContainer,
        border = BorderStroke(1.dp, LivePulseCoral.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = LivePulseCoral,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (onDismiss != null) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "×",
                        color = LivePulseCoral,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}
