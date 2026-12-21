package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.data.remote.MikekaRepository
import com.example.ui.auth.signOutGoogle
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AiHubScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatHubScreen
import com.example.ui.screens.CreateSlipDialog
import com.example.ui.screens.GroupDetailScreen
import com.example.ui.screens.GroupsListScreen
import com.example.ui.screens.JoinGroupByCodeDialog
import com.example.ui.screens.MikekaBottomNavBar
import com.example.ui.screens.MikekaFeedScreen
import com.example.ui.screens.MikekaProfileScreen
import com.example.ui.screens.SlipCommentsSheet
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.Odds24Theme
import com.example.ui.viewmodel.FeedTab
import com.example.ui.viewmodel.MikekaAiViewModel
import com.example.ui.viewmodel.MikekaTab
import com.example.ui.viewmodel.MikekaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private val pendingInviteToken = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        pendingInviteToken.value = extractInviteToken(intent)
        enableEdgeToEdge()
        setContent {
            Odds24Theme {
                Odds24Root(
                    pendingInviteToken = pendingInviteToken.value,
                    onConsumeInviteToken = { pendingInviteToken.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractInviteToken(intent)?.let { token ->
            pendingInviteToken.value = token
        }
    }

    private fun extractInviteToken(intent: Intent?): String? {
        val data: Uri = intent?.data ?: return null
        val path = data.path.orEmpty()
        return when {
            data.scheme == "odds24" && data.host == "join" ->
                path.trimStart('/').substringBefore('?').takeIf { it.isNotBlank() }
            data.host == "odds24.app" && path.startsWith("/join/") ->
                path.removePrefix("/join/").substringBefore('?').takeIf { it.isNotBlank() }
            else -> null
        }
    }
}

@Composable
private fun Odds24Root(
    pendingInviteToken: String?,
    onConsumeInviteToken: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            MikekaAppShell(
                uid = user.uid,
                displayName = user.displayName ?: "Mdau wa Mikeka",
                email = user.email ?: "",
                pendingInviteToken = pendingInviteToken,
                onConsumeInviteToken = onConsumeInviteToken
            )
        }
    }
}

@Composable
private fun MikekaAppShell(
    uid: String,
    displayName: String,
    email: String,
    pendingInviteToken: String?,
    onConsumeInviteToken: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MikekaViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                MikekaViewModel(
                    repository = MikekaRepository(context.applicationContext),
                    uid = uid,
                    initialDisplayName = displayName,
                    initialEmail = email
                )
            }
        }
    )

    val aiViewModel: MikekaAiViewModel = viewModel(
        key = "ai_$uid",
        factory = viewModelFactory {
            initializer { MikekaAiViewModel() }
        }
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = stringsFor(state.appLanguage)
    val snackbarHostState = remember { SnackbarHostState() }

    var showCreateSlipDialog by remember { mutableStateOf(false) }
    var showJoinByCodeDialog by remember { mutableStateOf(false) }
    var targetGroupForSlip by remember { mutableStateOf<Pair<String, String>?>(null) }
    var aiInitialSubTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(pendingInviteToken) {
        if (!pendingInviteToken.isNullOrBlank()) {
            viewModel.joinGroupByInvite(pendingInviteToken)
            onConsumeInviteToken()
        }
    }

    LaunchedEffect(state.bannerMessage) {
        val msg = state.bannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    LaunchedEffect(state.errorMessage) {
        val err = state.errorMessage
        if (err != null) {
            snackbarHostState.showSnackbar(err)
            viewModel.clearError()
        }
    }

    val openGroup = state.selectedGroup

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = if (openGroup == null) 84.dp else 16.dp)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .padding(innerPadding)
                .statusBarsPadding()
        ) {
            if (openGroup != null) {
                val groupSlips = state.slips.filter { it.groupId == openGroup.id }
                GroupDetailScreen(
                    group = openGroup,
                    groupSlips = groupSlips,
                    allSlips = state.slips,
                    messages = state.groupMessages,
                    groupPolls = state.groupPolls,
                    directoryUsers = state.directoryUsers,
                    currentUid = state.uid,
                    strings = strings,
                    onBack = { viewModel.closeGroup() },
                    onToggleMembership = { viewModel.toggleGroupMembership(openGroup) },
                    onAddMember = { targetUid, targetName ->
                        viewModel.addMemberToGroup(openGroup.id, targetUid, targetName)
                    },
                    onRegenerateInviteCode = { viewModel.regenerateInviteCode(openGroup.id) },
                    onUpdatePinnedNote = { note -> viewModel.updateGroupPinnedNote(openGroup.id, note) },
                    onPinSlip = { slip -> viewModel.pinSlipInGroup(openGroup.id, slip) },
                    onClearPin = { viewModel.clearGroupPin(openGroup.id) },
                    onDeleteGroup = { viewModel.deleteGroup(openGroup.id) },
                    onOpenCreateSlipInGroup = {
                        targetGroupForSlip = openGroup.id to openGroup.name
                        showCreateSlipDialog = true
                    },
                    onToggleLike = { viewModel.toggleSlipLike(it) },
                    onOpenComments = { viewModel.openSlipComments(it) },
                    onUpdateStatus = { id, st -> viewModel.updateSlipStatus(id, st) },
                    onDeleteSlip = { viewModel.deleteSlip(it) },
                    onSendMessage = { text, replyId, replyAuthor, replyText, tipTag, done ->
                        viewModel.sendGroupMessage(
                            groupId = openGroup.id,
                            text = text,
                            replyToMessageId = replyId,
                            replyToAuthor = replyAuthor,
                            replyToText = replyText,
                            tipTag = tipTag,
                            onDone = done
                        )
                    },
                    onSendSlipMessage = { slip, comment, tipTag, done ->
                        viewModel.sendGroupSlipMessage(
                            groupId = openGroup.id,
                            slip = slip,
                            commentText = comment,
                            tipTag = tipTag,
                            onDone = done
                        )
                    },
                    onToggleReaction = { messageId, emoji ->
                        viewModel.toggleGroupMessageReaction(openGroup.id, messageId, emoji)
                    },
                    onDeleteMessage = { messageId ->
                        viewModel.deleteGroupMessage(openGroup.id, messageId)
                    },
                    onSendVoiceMessage = { base64, duration, replyId, replyAuthor, replyText, done ->
                        viewModel.sendGroupVoiceMessage(
                            groupId = openGroup.id,
                            audioBase64 = base64,
                            durationSec = duration,
                            replyToMessageId = replyId,
                            replyToAuthor = replyAuthor,
                            replyToText = replyText,
                            onDone = done
                        )
                    },
                    onCreatePoll = { question, options, done ->
                        viewModel.createGroupPoll(openGroup.id, question, options, done)
                    },
                    onVotePoll = { pollId, optionIndex ->
                        viewModel.voteGroupPoll(openGroup.id, pollId, optionIndex)
                    },
                    onDeletePoll = { pollId ->
                        viewModel.deleteGroupPoll(openGroup.id, pollId)
                    },
                    onCopyCodeFeedback = { msg -> viewModel.showBanner(msg) }
                )
            } else {
                AnimatedContent(
                    targetState = state.selectedTab,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(180)) togetherWith
                            fadeOut(animationSpec = tween(140))
                    },
                    label = "mikeka_tab_transition"
                ) { tab ->
                    when (tab) {
                        MikekaTab.MIKEKA -> MikekaFeedScreen(
                            state = state,
                            strings = strings,
                            onToggleLanguage = { viewModel.toggleLanguage() },
                            onSearchChange = { viewModel.setSlipSearchQuery(it) },
                            onSelectFeedTab = { viewModel.selectFeedTab(it) },
                            onSelectFilter = { viewModel.setSlipFilter(it) },
                            onOpenCreateSlip = {
                                targetGroupForSlip = null
                                showCreateSlipDialog = true
                            },
                            onOpenAiChat = {
                                aiInitialSubTab = 0
                                viewModel.selectTab(MikekaTab.AI)
                            },
                            onOpenAiNewsStudio = {
                                aiInitialSubTab = 1
                                viewModel.selectTab(MikekaTab.AI)
                            },
                            onOpenJoinByCode = { showJoinByCodeDialog = true },
                            onToggleLike = { viewModel.toggleSlipLike(it) },
                            onOpenComments = { viewModel.openSlipComments(it) },
                            onUpdateStatus = { id, st -> viewModel.updateSlipStatus(id, st) },
                            onDeleteSlip = { viewModel.deleteSlip(it) },
                            onToggleNewsLike = { viewModel.toggleNewsLike(it) },
                            onDeleteNews = { viewModel.deleteNewsPost(it) },
                            onCopyCodeFeedback = { msg -> viewModel.showBanner(msg) },
                            onOpenGroup = { gid -> viewModel.openGroup(gid) }
                        )

                        MikekaTab.GROUPS -> GroupsListScreen(
                            state = state,
                            strings = strings,
                            onToggleMyGroups = { viewModel.setShowMyGroupsOnly(it) },
                            onCreateGroup = { name, desc, cat ->
                                viewModel.createGroup(name, desc, cat) { newId ->
                                    viewModel.openGroup(newId)
                                }
                            },
                            onOpenJoinByCode = { showJoinByCodeDialog = true },
                            onToggleMembership = { viewModel.toggleGroupMembership(it) },
                            onOpenGroup = { gid -> viewModel.openGroup(gid) }
                        )

                        MikekaTab.AI -> AiHubScreen(
                            state = state,
                            aiViewModel = aiViewModel,
                            strings = strings,
                            initialSubTab = aiInitialSubTab,
                            onPublishNews = { title, league, summary, eventType, imageBase64, done ->
                                viewModel.publishNewsPost(
                                    title = title,
                                    league = league,
                                    summary = summary,
                                    eventType = eventType,
                                    imageBase64 = imageBase64,
                                    aiGenerated = true,
                                    onDone = {
                                        done()
                                        viewModel.selectFeedTab(FeedTab.NEWS)
                                        viewModel.selectTab(MikekaTab.MIKEKA)
                                    }
                                )
                            }
                        )

                        MikekaTab.CHAT -> ChatHubScreen(
                            state = state,
                            strings = strings,
                            onSelectChatRoom = { viewModel.selectChatRoom(it) },
                            onSendLoungeMessage = { text, done -> viewModel.sendLoungeMessage(text, done) },
                            onSendGroupMessage = { gid, text, done ->
                                viewModel.sendGroupMessage(groupId = gid, text = text, onDone = done)
                            }
                        )

                        MikekaTab.PROFILE -> MikekaProfileScreen(
                            state = state,
                            strings = strings,
                            onToggleLanguage = { viewModel.toggleLanguage() },
                            onToggleFavoriteTeam = { viewModel.toggleFavoriteTeam(it) },
                            onUpdateProfile = { name, bio -> viewModel.updateProfile(name, bio) },
                            onSignOut = { signOutGoogle(credentialManager, scope) }
                        )
                    }
                }

                MikekaBottomNavBar(
                    selectedTab = state.selectedTab,
                    strings = strings,
                    onSelectTab = { viewModel.selectTab(it) },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }

    if (showCreateSlipDialog) {
        val groupTarget = targetGroupForSlip
        CreateSlipDialog(
            strings = strings,
            groupName = groupTarget?.second ?: "",
            onDismiss = {
                showCreateSlipDialog = false
                targetGroupForSlip = null
            },
            onPublish = { title, bookieName, bookieCode, totalOdds, note, picks ->
                viewModel.publishSlip(
                    title = title,
                    bookieName = bookieName,
                    bookieCode = bookieCode,
                    totalOdds = totalOdds,
                    note = note,
                    picks = picks,
                    groupId = groupTarget?.first ?: "",
                    groupName = groupTarget?.second ?: "",
                    onDone = {
                        showCreateSlipDialog = false
                        targetGroupForSlip = null
                    }
                )
            }
        )
    }

    if (showJoinByCodeDialog) {
        JoinGroupByCodeDialog(
            strings = strings,
            onDismiss = { showJoinByCodeDialog = false },
            onJoin = { code ->
                showJoinByCodeDialog = false
                viewModel.joinGroupByInvite(code)
            }
        )
    }

    val activeSlip = state.activeSlipForComments
    if (activeSlip != null) {
        SlipCommentsSheet(
            slip = activeSlip,
            comments = state.slipComments,
            strings = strings,
            onDismiss = { viewModel.closeSlipComments() },
            onSendComment = { text, done ->
                viewModel.addSlipComment(activeSlip.id, text, done)
            }
        )
    }
}
