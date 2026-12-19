package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import com.example.data.model.CommunityPostEntity
import com.example.data.model.PostCommentEntity
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.BubbleBorder
import com.example.ui.theme.BubbleSurfaceHigh
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedBubble
import com.example.ui.theme.LivePulseCoral
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldContainer
import com.example.ui.viewmodel.Odds24UiState
import com.example.ui.viewmodel.Odds24ViewModel

@Composable
fun CommunityScreen(
    state: Odds24UiState,
    onPublishPost: (content: String, leagueTag: String, onSuccess: () -> Unit) -> Unit,
    onToggleLike: (CommunityPostEntity) -> Unit,
    onAddComment: (CommunityPostEntity, String, () -> Unit) -> Unit,
    onDeletePost: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = stringsFor(state.appLanguage)
    var postDraft by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf("Premier League") }
    var expandedPostId by remember { mutableStateOf<Int?>(null) }
    val tagOptions = listOf("Premier League", "Champions League", "Predictions", "La Liga", "Serie A", "General")

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Forum,
                        contentDescription = null,
                        tint = PitchEmerald
                    )
                    Column {
                        Text(
                            text = strings.communityTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.communityJoinSub,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Direct Composer Bubble (No login required)
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = ElevatedBubble,
                    border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = state.localDisplayName.ifBlank { "ODDS 24 Fan" },
                            style = MaterialTheme.typography.titleSmall,
                            color = PitchEmerald
                        )
                        OutlinedTextField(
                            value = postDraft,
                            onValueChange = { if (it.length <= 500) postDraft = it },
                            placeholder = { Text(strings.postPlaceholder) },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PitchEmerald,
                                unfocusedBorderColor = BubbleBorder,
                                focusedContainerColor = MidnightSurface,
                                unfocusedContainerColor = MidnightSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("community_post_input")
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            tagOptions.forEach { tag ->
                                val selected = tag == selectedTag
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .clickable { selectedTag = tag },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) PitchEmeraldContainer else MidnightSurface,
                                    border = BorderStroke(1.dp, if (selected) PitchEmerald else BubbleBorder)
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = {
                                    onPublishPost(postDraft, selectedTag) {
                                        postDraft = ""
                                    }
                                },
                                enabled = postDraft.isNotBlank(),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald),
                                modifier = Modifier.testTag("community_publish_button")
                            ) {
                                Text(strings.publishPost, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (state.communityPosts.isEmpty()) {
                item {
                    EmptyMatchStateBubble(
                        title = strings.communityTitle,
                        subtitle = strings.postPlaceholder
                    )
                }
            } else {
                items(state.communityPosts, key = { it.id }) { post ->
                    val commentsForPost = state.postComments.filter { it.postId == post.id }
                    val expanded = expandedPostId == post.id
                    LocalPostCard(
                        post = post,
                        comments = commentsForPost,
                        commentsExpanded = expanded,
                        onToggleLike = { onToggleLike(post) },
                        onToggleComments = {
                            expandedPostId = if (expanded) null else post.id
                        },
                        onAddComment = { text, clear -> onAddComment(post, text, clear) },
                        onDelete = { onDeletePost(post.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalPostCard(
    post: CommunityPostEntity,
    comments: List<PostCommentEntity>,
    commentsExpanded: Boolean,
    onToggleLike: () -> Unit,
    onToggleComments: () -> Unit,
    onAddComment: (String, () -> Unit) -> Unit,
    onDelete: () -> Unit
) {
    val isLiked = post.isLikedBy(Odds24ViewModel.LOCAL_MEMBER_ID)
    val isOwner = post.authorId == Odds24ViewModel.LOCAL_MEMBER_ID
    var replyDraft by remember(post.id) { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(PitchEmeraldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = post.authorName.take(2).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = PitchEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column {
                        Text(
                            text = post.authorName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${post.authorHandle} • ${post.leagueTag} • ${post.createdAgoLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }
                if (isOwner) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete post",
                            tint = LivePulseCoral
                        )
                    }
                }
            }

            Text(
                text = post.content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Like post",
                            tint = if (isLiked) LivePulseCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = post.likesCount().toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLiked) LivePulseCoral else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onToggleComments),
                    shape = RoundedCornerShape(50),
                    color = BubbleSurfaceHigh
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChatBubbleOutline,
                            contentDescription = "Comments",
                            tint = ElectricCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = maxOf(post.commentsCount, comments.size).toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }
            }

            AnimatedVisibility(visible = commentsExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    comments.forEach { c ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MidnightSurface
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = c.authorName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PitchEmerald
                                )
                                Text(
                                    text = c.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = replyDraft,
                            onValueChange = { if (it.length <= 300) replyDraft = it },
                            placeholder = { Text("Reply...") },
                            singleLine = true,
                            shape = RoundedCornerShape(50),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PitchEmerald,
                                unfocusedBorderColor = BubbleBorder,
                                focusedContainerColor = MidnightSurface,
                                unfocusedContainerColor = MidnightSurface
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val toSend = replyDraft
                                onAddComment(toSend) { replyDraft = "" }
                            },
                            enabled = replyDraft.isNotBlank()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send reply",
                                tint = PitchEmerald
                            )
                        }
                    }
                }
            }
        }
    }
}
