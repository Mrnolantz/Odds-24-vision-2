package com.example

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatHubScreen
import com.example.ui.screens.CreateSlipDialog
import com.example.ui.screens.GroupDetailScreen
import com.example.ui.screens.GroupsListScreen
import com.example.ui.screens.MikekaBottomNavBar
import com.example.ui.screens.MikekaFeedScreen
import com.example.ui.screens.MikekaProfileScreen
import com.example.ui.screens.SlipCommentsSheet
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.Odds24Theme
import com.example.ui.viewmodel.MikekaTab
import com.example.ui.viewmodel.MikekaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            Odds24Theme {
                Odds24Root()
            }
        }
    }
}

@Composable
private fun Odds24Root() {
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
                email = user.email ?: ""
            )
        }
    }
}

@Composable
private fun MikekaAppShell(
    uid: String,
    displayName: String,
    email: String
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

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = stringsFor(state.appLanguage)
    val snackbarHostState = remember { SnackbarHostState() }

    var showCreateSlipDialog by remember { mutableStateOf(false) }
    var targetGroupForSlip by remember { mutableStateOf<Pair<String, String>?>(null) }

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
                modifier = Modifier.padding(bottom = if (openGroup == null) 92.dp else 16.dp)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(MidnightSurface.copy(alpha = 0.45f), ObsidianBg)
                    )
                )
                .padding(innerPadding)
                .statusBarsPadding()
        ) {
            if (openGroup != null) {
                val groupSlips = state.slips.filter { it.groupId == openGroup.id }
                GroupDetailScreen(
                    group = openGroup,
                    groupSlips = groupSlips,
                    messages = state.groupMessages,
                    currentUid = state.uid,
                    strings = strings,
                    onBack = { viewModel.closeGroup() },
                    onToggleMembership = { viewModel.toggleGroupMembership(openGroup) },
                    onDeleteGroup = { viewModel.deleteGroup(openGroup.id) },
                    onOpenCreateSlipInGroup = {
                        targetGroupForSlip = openGroup.id to openGroup.name
                        showCreateSlipDialog = true
                    },
                    onToggleLike = { viewModel.toggleSlipLike(it) },
                    onOpenComments = { viewModel.openSlipComments(it) },
                    onUpdateStatus = { id, st -> viewModel.updateSlipStatus(id, st) },
                    onDeleteSlip = { viewModel.deleteSlip(it) },
                    onSendMessage = { text, done -> viewModel.sendGroupMessage(openGroup.id, text, done) },
                    onCopyCodeFeedback = { msg -> viewModel.showBanner(msg) }
                )
            } else {
                AnimatedContent(
                    targetState = state.selectedTab,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(200)) togetherWith
                            fadeOut(animationSpec = tween(160))
                    },
                    label = "mikeka_tab_transition"
                ) { tab ->
                    when (tab) {
                        MikekaTab.MIKEKA -> MikekaFeedScreen(
                            state = state,
                            strings = strings,
                            onToggleLanguage = { viewModel.toggleLanguage() },
                            onSearchChange = { viewModel.setSlipSearchQuery(it) },
                            onSelectFilter = { viewModel.setSlipFilter(it) },
                            onOpenCreateSlip = {
                                targetGroupForSlip = null
                                showCreateSlipDialog = true
                            },
                            onToggleLike = { viewModel.toggleSlipLike(it) },
                            onOpenComments = { viewModel.openSlipComments(it) },
                            onUpdateStatus = { id, st -> viewModel.updateSlipStatus(id, st) },
                            onDeleteSlip = { viewModel.deleteSlip(it) },
                            onCopyCodeFeedback = { msg -> viewModel.showBanner(msg) },
                            onOpenGroupsTab = { viewModel.selectTab(MikekaTab.GROUPS) },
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
                            onToggleMembership = { viewModel.toggleGroupMembership(it) },
                            onOpenGroup = { gid -> viewModel.openGroup(gid) }
                        )

                        MikekaTab.CHAT -> ChatHubScreen(
                            state = state,
                            strings = strings,
                            onSelectChatRoom = { viewModel.selectChatRoom(it) },
                            onSendLoungeMessage = { text, done -> viewModel.sendLoungeMessage(text, done) },
                            onSendGroupMessage = { gid, text, done -> viewModel.sendGroupMessage(gid, text, done) }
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
