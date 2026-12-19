package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.BettingGroup
import com.example.data.remote.BettingSlip
import com.example.data.remote.CloudUserProfile
import com.example.data.remote.GroupMessage
import com.example.data.remote.LoungeMessage
import com.example.data.remote.MikekaRepository
import com.example.data.remote.SlipComment
import com.example.data.remote.SlipStatus
import com.example.ui.i18n.AppLanguage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MikekaTab {
    MIKEKA,
    GROUPS,
    CHAT,
    PROFILE
}

enum class SlipFilter {
    ALL,
    PENDING,
    WON,
    LOST
}

data class MikekaUiState(
    val uid: String = "",
    val selectedTab: MikekaTab = MikekaTab.MIKEKA,
    val appLanguage: AppLanguage = AppLanguage.SW,
    val profile: CloudUserProfile? = null,
    val fallbackDisplayName: String = "Mdau wa Mikeka",
    val fallbackEmail: String = "",
    val slips: List<BettingSlip> = emptyList(),
    val groups: List<BettingGroup> = emptyList(),
    val loungeMessages: List<LoungeMessage> = emptyList(),
    val slipFilter: SlipFilter = SlipFilter.ALL,
    val slipSearchQuery: String = "",
    val showMyGroupsOnly: Boolean = false,
    val selectedGroupId: String? = null,
    val selectedChatGroupId: String? = null,
    val activeSlipForComments: BettingSlip? = null,
    val slipComments: List<SlipComment> = emptyList(),
    val groupMessages: List<GroupMessage> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val bannerMessage: String? = null
) {
    val displayName: String
        get() = profile?.displayName?.ifBlank { fallbackDisplayName } ?: fallbackDisplayName

    val favoriteTeams: List<String>
        get() = profile?.favoriteTeams ?: listOf("Simba SC", "Arsenal")

    val selectedGroup: BettingGroup?
        get() = selectedGroupId?.let { id -> groups.firstOrNull { it.id == id } }

    val myGroups: List<BettingGroup>
        get() = groups.filter { it.hasMember(uid) }

    val mySlipsCount: Int
        get() = slips.count { it.userId == uid }

    val myWonSlipsCount: Int
        get() = slips.count { it.userId == uid && it.parsedStatus() == SlipStatus.WON }

    val filteredSlips: List<BettingSlip>
        get() {
            val q = slipSearchQuery.trim()
            return slips.filter { slip ->
                val statusOk = when (slipFilter) {
                    SlipFilter.ALL -> true
                    SlipFilter.PENDING -> slip.parsedStatus() == SlipStatus.PENDING
                    SlipFilter.WON -> slip.parsedStatus() == SlipStatus.WON
                    SlipFilter.LOST -> slip.parsedStatus() == SlipStatus.LOST
                }
                val searchOk = q.isEmpty() ||
                    slip.title.contains(q, ignoreCase = true) ||
                    slip.bookieCode.contains(q, ignoreCase = true) ||
                    slip.bookieName.contains(q, ignoreCase = true) ||
                    slip.note.contains(q, ignoreCase = true) ||
                    slip.authorName.contains(q, ignoreCase = true) ||
                    slip.groupName.contains(q, ignoreCase = true) ||
                    slip.picks.any { it.contains(q, ignoreCase = true) }
                statusOk && searchOk
            }
        }
}

private data class LocalNavState(
    val selectedTab: MikekaTab = MikekaTab.MIKEKA,
    val slipFilter: SlipFilter = SlipFilter.ALL,
    val slipSearchQuery: String = "",
    val showMyGroupsOnly: Boolean = false,
    val selectedGroupId: String? = null,
    val selectedChatGroupId: String? = null,
    val activeSlipIdForComments: String? = null,
    val overrideLanguage: AppLanguage? = null,
    val bannerMessage: String? = null,
    val streamError: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MikekaViewModel(
    private val repository: MikekaRepository,
    private val uid: String,
    private val initialDisplayName: String,
    private val initialEmail: String
) : ViewModel() {

    private val navState = MutableStateFlow(LocalNavState())
    private val activeGroupIdFlow = MutableStateFlow<String?>(null)
    private val activeSlipIdFlow = MutableStateFlow<String?>(null)
    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private fun extractFirestoreErrorMessage(error: Throwable, fallback: String): String {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) {
            throw error
        }
        return firestoreError?.localizedMessage ?: error.localizedMessage ?: fallback
    }

    private val profileFlow = repository.observeProfile(uid)
        .catch { err ->
            val msg = extractFirestoreErrorMessage(err, "Imeshindwa kupata wasifu.")
            navState.value = navState.value.copy(streamError = msg)
            emit(null)
        }

    private val slipsFlow = repository.observeAllSlips(uid)
        .catch { err ->
            val msg = extractFirestoreErrorMessage(err, "Imeshindwa kupakia mikeka.")
            navState.value = navState.value.copy(streamError = msg)
            emit(emptyList())
        }

    private val groupsFlow = repository.observeGroups(uid)
        .catch { err ->
            val msg = extractFirestoreErrorMessage(err, "Imeshindwa kupakia magroup.")
            navState.value = navState.value.copy(streamError = msg)
            emit(emptyList())
        }

    private val loungeMessagesFlow = repository.observeLoungeMessages(uid)
        .catch { err ->
            val msg = extractFirestoreErrorMessage(err, "Imeshindwa kupakia gumzo.")
            navState.value = navState.value.copy(streamError = msg)
            emit(emptyList())
        }

    private val groupMessagesFlow = activeGroupIdFlow.flatMapLatest { gid ->
        if (gid.isNullOrBlank()) {
            flowOf(emptyList())
        } else {
            repository.observeGroupMessages(uid, gid)
                .catch { err ->
                    val msg = extractFirestoreErrorMessage(err, "Imeshindwa kupakia ujumbe wa group.")
                    navState.value = navState.value.copy(streamError = msg)
                    emit(emptyList())
                }
        }
    }

    private val slipCommentsFlow = activeSlipIdFlow.flatMapLatest { sid ->
        if (sid.isNullOrBlank()) {
            flowOf(emptyList())
        } else {
            repository.observeSlipComments(uid, sid)
                .catch { err ->
                    val msg = extractFirestoreErrorMessage(err, "Imeshindwa kupakia maoni.")
                    navState.value = navState.value.copy(streamError = msg)
                    emit(emptyList())
                }
        }
    }

    private val baseDataFlow = combine(
        profileFlow,
        slipsFlow,
        groupsFlow,
        loungeMessagesFlow
    ) { profile, slips, groups, lounge ->
        BaseCloudBundle(profile, slips, groups, lounge)
    }

    private val subDataFlow = combine(
        groupMessagesFlow,
        slipCommentsFlow
    ) { groupMsgs, slipComments ->
        groupMsgs to slipComments
    }

    val uiState: StateFlow<MikekaUiState> = combine(
        navState,
        baseDataFlow,
        subDataFlow
    ) { nav, base, sub ->
        val resolvedLang = nav.overrideLanguage
            ?: AppLanguage.fromCode(base.profile?.language)
        val activeSlip = nav.activeSlipIdForComments?.let { id ->
            base.slips.firstOrNull { it.id == id }
        }
        MikekaUiState(
            uid = uid,
            selectedTab = nav.selectedTab,
            appLanguage = resolvedLang,
            profile = base.profile,
            fallbackDisplayName = initialDisplayName.ifBlank { "Mdau wa Mikeka" },
            fallbackEmail = initialEmail,
            slips = base.slips,
            groups = base.groups,
            loungeMessages = base.lounge,
            slipFilter = nav.slipFilter,
            slipSearchQuery = nav.slipSearchQuery,
            showMyGroupsOnly = nav.showMyGroupsOnly,
            selectedGroupId = nav.selectedGroupId,
            selectedChatGroupId = nav.selectedChatGroupId,
            activeSlipForComments = activeSlip,
            slipComments = sub.second,
            groupMessages = sub.first,
            isLoading = false,
            errorMessage = nav.streamError,
            bannerMessage = nav.bannerMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = MikekaUiState(
            uid = uid,
            fallbackDisplayName = initialDisplayName.ifBlank { "Mdau wa Mikeka" },
            fallbackEmail = initialEmail,
            isLoading = true
        )
    )

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(initialDisplayName)
        }
    }

    fun selectTab(tab: MikekaTab) {
        navState.value = navState.value.copy(
            selectedTab = tab,
            selectedGroupId = null
        )
        if (tab == MikekaTab.CHAT) {
            activeGroupIdFlow.value = navState.value.selectedChatGroupId
        }
    }

    fun setSlipFilter(filter: SlipFilter) {
        navState.value = navState.value.copy(slipFilter = filter)
    }

    fun setSlipSearchQuery(query: String) {
        navState.value = navState.value.copy(slipSearchQuery = query)
    }

    fun setShowMyGroupsOnly(mineOnly: Boolean) {
        navState.value = navState.value.copy(showMyGroupsOnly = mineOnly)
    }

    fun openGroup(groupId: String) {
        navState.value = navState.value.copy(selectedGroupId = groupId)
        activeGroupIdFlow.value = groupId
    }

    fun closeGroup() {
        navState.value = navState.value.copy(selectedGroupId = null)
        if (navState.value.selectedTab != MikekaTab.CHAT) {
            activeGroupIdFlow.value = null
        } else {
            activeGroupIdFlow.value = navState.value.selectedChatGroupId
        }
    }

    fun selectChatRoom(groupId: String?) {
        navState.value = navState.value.copy(selectedChatGroupId = groupId)
        activeGroupIdFlow.value = groupId
    }

    fun openSlipComments(slipId: String) {
        navState.value = navState.value.copy(activeSlipIdForComments = slipId)
        activeSlipIdFlow.value = slipId
    }

    fun closeSlipComments() {
        navState.value = navState.value.copy(activeSlipIdForComments = null)
        activeSlipIdFlow.value = null
    }

    fun dismissBanner() {
        navState.value = navState.value.copy(bannerMessage = null)
    }

    fun clearError() {
        navState.value = navState.value.copy(streamError = null)
    }

    fun showBanner(message: String) {
        navState.value = navState.value.copy(bannerMessage = message)
    }

    fun toggleLanguage() {
        val current = uiState.value.appLanguage
        val next = if (current == AppLanguage.SW) AppLanguage.EN else AppLanguage.SW
        navState.value = navState.value.copy(overrideLanguage = next)
        viewModelScope.launch {
            repository.updateProfile(
                displayName = uiState.value.displayName,
                favoriteTeam = uiState.value.favoriteTeams.firstOrNull() ?: "Simba SC",
                favoriteTeams = uiState.value.favoriteTeams,
                bio = uiState.value.profile?.bio ?: "Post Mikeka • Magroup • Gumzo",
                language = next.code
            )
        }
    }

    fun updateProfile(displayName: String, bio: String) {
        val cleanName = displayName.trim().ifBlank { uiState.value.displayName }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateProfile(
                displayName = cleanName,
                favoriteTeam = uiState.value.favoriteTeams.firstOrNull() ?: "Simba SC",
                favoriteTeams = uiState.value.favoriteTeams,
                bio = bio,
                language = uiState.value.appLanguage.code
            )
            _isBusy.value = false
            result.onSuccess {
                showBanner(if (uiState.value.appLanguage == AppLanguage.SW) "Wasifu umehifadhiwa!" else "Profile saved!")
            }.onFailure { err ->
                showBanner(err.localizedMessage ?: "Imeshindwa kuhifadhi wasifu.")
            }
        }
    }

    fun toggleFavoriteTeam(team: String) {
        val current = uiState.value.favoriteTeams.toMutableList()
        if (current.any { it.equals(team, ignoreCase = true) }) {
            current.removeAll { it.equals(team, ignoreCase = true) }
        } else if (current.size < 20) {
            current.add(team)
        }
        viewModelScope.launch {
            repository.updateProfile(
                displayName = uiState.value.displayName,
                favoriteTeam = current.firstOrNull() ?: "Simba SC",
                favoriteTeams = current,
                bio = uiState.value.profile?.bio ?: "Post Mikeka • Magroup • Gumzo",
                language = uiState.value.appLanguage.code
            )
        }
    }

    fun publishSlip(
        title: String,
        bookieName: String,
        bookieCode: String,
        totalOdds: String,
        note: String,
        picks: List<String>,
        groupId: String = "",
        groupName: String = "",
        onDone: () -> Unit = {}
    ) {
        if (title.isBlank()) {
            showBanner(if (uiState.value.appLanguage == AppLanguage.SW) "Andika kichwa cha mkeka." else "Enter a slip title.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createSlip(
                authorName = uiState.value.displayName,
                title = title,
                bookieName = bookieName,
                bookieCode = bookieCode,
                totalOdds = totalOdds,
                note = note,
                picks = picks,
                groupId = groupId,
                groupName = groupName
            )
            _isBusy.value = false
            result.onSuccess {
                onDone()
                showBanner(if (uiState.value.appLanguage == AppLanguage.SW) "Mkeka umetumwa!" else "Slip published!")
            }.onFailure { err ->
                showBanner(err.localizedMessage ?: "Imeshindwa kutuma mkeka.")
            }
        }
    }

    fun updateSlipStatus(slipId: String, status: SlipStatus) {
        viewModelScope.launch {
            repository.updateSlipStatus(slipId, status)
                .onSuccess {
                    val sw = uiState.value.appLanguage == AppLanguage.SW
                    val label = when (status) {
                        SlipStatus.PENDING -> if (sw) "INAPUMUA" else "ACTIVE"
                        SlipStatus.WON -> if (sw) "IMETIKI" else "WON"
                        SlipStatus.LOST -> if (sw) "IMECHANA" else "LOST"
                    }
                    showBanner(if (sw) "Hali ya mkeka: $label" else "Slip marked: $label")
                }
                .onFailure { err ->
                    showBanner(err.localizedMessage ?: "Imeshindwa kubadilisha hali.")
                }
        }
    }

    fun toggleSlipLike(slip: BettingSlip) {
        viewModelScope.launch {
            repository.toggleSlipLike(slip)
                .onFailure { err ->
                    showBanner(err.localizedMessage ?: "Imeshindwa kupenda mkeka.")
                }
        }
    }

    fun addSlipComment(slipId: String, content: String, onDone: () -> Unit = {}) {
        if (content.isBlank()) return
        viewModelScope.launch {
            repository.addSlipComment(slipId, uiState.value.displayName, content)
                .onSuccess { onDone() }
                .onFailure { err ->
                    showBanner(err.localizedMessage ?: "Imeshindwa kutuma comment.")
                }
        }
    }

    fun deleteSlip(slipId: String) {
        viewModelScope.launch {
            repository.deleteSlip(slipId)
                .onSuccess {
                    if (navState.value.activeSlipIdForComments == slipId) {
                        closeSlipComments()
                    }
                    showBanner(if (uiState.value.appLanguage == AppLanguage.SW) "Mkeka umefutwa." else "Slip deleted.")
                }
                .onFailure { err ->
                    showBanner(err.localizedMessage ?: "Imeshindwa kufuta mkeka.")
                }
        }
    }

    fun createGroup(name: String, description: String, category: String, onDone: (String) -> Unit = {}) {
        if (name.isBlank()) {
            showBanner(if (uiState.value.appLanguage == AppLanguage.SW) "Andika jina la group." else "Enter a group name.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createGroup(name, description, category)
            _isBusy.value = false
            result.onSuccess { newId ->
                showBanner(if (uiState.value.appLanguage == AppLanguage.SW) "Group limeundwa!" else "Group created!")
                onDone(newId)
            }.onFailure { err ->
                showBanner(err.localizedMessage ?: "Imeshindwa kuunda group.")
            }
        }
    }

    fun toggleGroupMembership(group: BettingGroup) {
        viewModelScope.launch {
            val wasMember = group.hasMember(uid)
            repository.toggleGroupMembership(group)
                .onSuccess {
                    val sw = uiState.value.appLanguage == AppLanguage.SW
                    val msg = if (wasMember) {
                        if (sw) "Umejitoa kwenye ${group.name}" else "Left ${group.name}"
                    } else {
                        if (sw) "Umejiunga na ${group.name}!" else "Joined ${group.name}!"
                    }
                    showBanner(msg)
                }
                .onFailure { err ->
                    showBanner(err.localizedMessage ?: "Imeshindwa kusasisha uanachama.")
                }
        }
    }

    fun deleteGroup(groupId: String) {
        viewModelScope.launch {
            repository.deleteGroup(groupId)
                .onSuccess {
                    if (navState.value.selectedGroupId == groupId) {
                        closeGroup()
                    }
                    if (navState.value.selectedChatGroupId == groupId) {
                        selectChatRoom(null)
                    }
                    showBanner(if (uiState.value.appLanguage == AppLanguage.SW) "Group limefutwa." else "Group deleted.")
                }
                .onFailure { err ->
                    showBanner(err.localizedMessage ?: "Imeshindwa kufuta group.")
                }
        }
    }

    fun sendGroupMessage(groupId: String, text: String, onDone: () -> Unit = {}) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.sendGroupMessage(groupId, uiState.value.displayName, text)
                .onSuccess { onDone() }
                .onFailure { err ->
                    showBanner(err.localizedMessage ?: "Imeshindwa kutuma ujumbe.")
                }
        }
    }

    fun sendLoungeMessage(text: String, onDone: () -> Unit = {}) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.sendLoungeMessage(uiState.value.displayName, text)
                .onSuccess { onDone() }
                .onFailure { err ->
                    showBanner(err.localizedMessage ?: "Imeshindwa kutuma ujumbe.")
                }
        }
    }

    private data class BaseCloudBundle(
        val profile: CloudUserProfile?,
        val slips: List<BettingSlip>,
        val groups: List<BettingGroup>,
        val lounge: List<LoungeMessage>
    )
}
