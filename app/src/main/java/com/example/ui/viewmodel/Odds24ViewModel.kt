package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.Odds24Database
import com.example.data.local.SessionManager
import com.example.data.model.CommunityPostEntity
import com.example.data.model.LocalLeaderboardEntry
import com.example.data.model.LocalUserPick
import com.example.data.model.MatchEntity
import com.example.data.model.NewsUpdateEntity
import com.example.data.model.PostCommentEntity
import com.example.data.model.PredictionEntity
import com.example.data.model.StandingEntry
import com.example.data.model.UserEntity
import com.example.data.remote.DemoFootballDataSource
import com.example.data.repository.Odds24Repository
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class Odds24Tab(val label: String) {
    HOME("Home"),
    LIVE("Live"),
    FIXTURES("Fixtures"),
    PREDICTIONS("Predictions"),
    COMMUNITY("Community"),
    PROFILE("Profile")
}

enum class ScheduleFilter {
    FIXTURES,
    RESULTS,
    STANDINGS
}

data class Odds24UiState(
    val selectedTab: Odds24Tab = Odds24Tab.HOME,
    val selectedLeague: String = "All",
    val selectedStandingsLeague: String = "Premier League",
    val scheduleFilter: ScheduleFilter = ScheduleFilter.FIXTURES,
    val favoritesOnly: Boolean = false,
    val searchQuery: String = "",
    val selectedMatchId: Int? = null,
    val showAdminDashboard: Boolean = false,
    val matches: List<MatchEntity> = emptyList(),
    val standings: List<StandingEntry> = emptyList(),
    val isLoadingStandings: Boolean = false,
    val predictions: List<PredictionEntity> = emptyList(),
    val newsUpdates: List<NewsUpdateEntity> = emptyList(),
    val communityPosts: List<CommunityPostEntity> = emptyList(),
    val postComments: List<PostCommentEntity> = emptyList(),
    val allUsers: List<UserEntity> = emptyList(),
    val currentUser: UserEntity? = null,
    val autoLiveTicker: Boolean = true,
    val appLanguage: AppLanguage = AppLanguage.EN,
    val favoriteTeams: Set<String> = emptySet(),
    val localDisplayName: String = "ODDS 24 Fan",
    val localBio: String = "Football Never Stops",
    val localUserPicks: List<LocalUserPick> = emptyList(),
    val isSyncingRemote: Boolean = false,
    val isSimulatedMode: Boolean = true,
    val providerLabel: String = "",
    val bannerMessage: String? = null
) {
    val leaderboardEntries: List<LocalLeaderboardEntry>
        get() {
            val primaryClub = favoriteTeams.firstOrNull() ?: "Arsenal"
            val userPts = localUserPicks.size * 10
            return listOf(
                LocalLeaderboardEntry("u_1", "Marcus Vance", "Arsenal", 145, 18),
                LocalLeaderboardEntry("u_2", "Elena Rostova", "Real Madrid", 120, 14),
                LocalLeaderboardEntry("u_3", "David Okafor", "Liverpool", 95, 11),
                LocalLeaderboardEntry("u_local", localDisplayName, primaryClub, userPts, localUserPicks.size, isCurrentUser = true)
            ).sortedWith(compareByDescending<LocalLeaderboardEntry> { it.points }.thenByDescending { it.predictionsCount })
        }
    val liveMatches: List<MatchEntity>
        get() = matches.filter { it.status == "LIVE" }

    val upcomingMatches: List<MatchEntity>
        get() = matches.filter { it.status == "UPCOMING" }

    val finishedMatches: List<MatchEntity>
        get() = matches.filter { it.status == "FINISHED" }

    val featuredMatches: List<MatchEntity>
        get() = matches.filter { it.isFeatured }

    val selectedMatch: MatchEntity?
        get() = selectedMatchId?.let { id -> matches.firstOrNull { it.id == id } }

    val availableLeagues: List<String>
        get() = listOf("All") + matches.map { it.league }.distinct()

    fun isFavoriteTeam(teamName: String): Boolean =
        favoriteTeams.any { it.equals(teamName.trim(), ignoreCase = true) }

    fun involvesFavorite(match: MatchEntity): Boolean =
        isFavoriteTeam(match.homeTeam) || isFavoriteTeam(match.awayTeam)
}

private data class NavState(
    val selectedTab: Odds24Tab = Odds24Tab.HOME,
    val selectedLeague: String = "All",
    val selectedStandingsLeague: String = "Premier League",
    val scheduleFilter: ScheduleFilter = ScheduleFilter.FIXTURES,
    val favoritesOnly: Boolean = false,
    val searchQuery: String = "",
    val selectedMatchId: Int? = null,
    val showAdminDashboard: Boolean = false,
    val isSyncingRemote: Boolean = false,
    val isLoadingStandings: Boolean = false,
    val standings: List<StandingEntry> = emptyList(),
    val bannerMessage: String? = null
)

class Odds24ViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val repository = Odds24Repository(
        database = Odds24Database.getInstance(application),
        dataSource = DemoFootballDataSource(),
        sessionManager = SessionManager(application)
    )

    private val navState = MutableStateFlow(NavState())

    private val dataStreams = combine(
        repository.matches,
        repository.predictions,
        repository.newsUpdates,
        repository.communityPosts,
        repository.postComments
    ) { matches, predictions, news, posts, comments ->
        DataBundle(matches, predictions, news, posts, comments)
    }

    private val prefsStreams = combine(
        repository.allUsers,
        repository.currentUser,
        repository.autoLiveTicker,
        repository.appLanguage,
        repository.favoriteTeams
    ) { users, currentUser, autoTicker, langCode, favs ->
        PrefsBundle(users, currentUser, autoTicker, AppLanguage.fromCode(langCode), favs)
    }

    private val localMemberStreams = combine(
        repository.localDisplayName,
        repository.localBio,
        repository.localUserPicks
    ) { displayName, bio, picks ->
        LocalMemberBundle(displayName, bio, picks)
    }

    val uiState: StateFlow<Odds24UiState> = combine(
        navState,
        dataStreams,
        prefsStreams,
        localMemberStreams
    ) { nav, data, prefs, local ->
        Odds24UiState(
            selectedTab = nav.selectedTab,
            selectedLeague = nav.selectedLeague,
            selectedStandingsLeague = nav.selectedStandingsLeague,
            scheduleFilter = nav.scheduleFilter,
            favoritesOnly = nav.favoritesOnly,
            searchQuery = nav.searchQuery,
            selectedMatchId = nav.selectedMatchId,
            showAdminDashboard = nav.showAdminDashboard,
            matches = data.matches,
            standings = nav.standings,
            isLoadingStandings = nav.isLoadingStandings,
            predictions = data.predictions,
            newsUpdates = data.news,
            communityPosts = data.posts,
            postComments = data.comments,
            allUsers = prefs.users,
            currentUser = prefs.currentUser,
            autoLiveTicker = prefs.autoLiveTicker,
            appLanguage = prefs.appLanguage,
            favoriteTeams = prefs.favoriteTeams,
            localDisplayName = local.displayName,
            localBio = local.bio,
            localUserPicks = local.picks,
            isSyncingRemote = nav.isSyncingRemote,
            isSimulatedMode = repository.isSimulatedMode,
            providerLabel = repository.providerLabel,
            bannerMessage = nav.bannerMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = Odds24UiState(
            isSimulatedMode = repository.isSimulatedMode,
            providerLabel = repository.providerLabel
        )
    )

    init {
        viewModelScope.launch {
            repository.ensureSeededIfEmpty()
            syncRealSchedule(showSuccessBanner = false)
            loadStandings("Premier League", showBannerOnFailure = false)
        }
        viewModelScope.launch {
            while (true) {
                delay(18_000L)
                if (uiState.value.autoLiveTicker) {
                    repository.refreshSimulatedLiveClock()
                }
            }
        }
    }

    fun syncRealSchedule(showSuccessBanner: Boolean = true) {
        if (navState.value.isSyncingRemote) return
        viewModelScope.launch {
            navState.value = navState.value.copy(isSyncingRemote = true)
            repository.syncRealFixturesAndResults()
                .onSuccess { count ->
                    navState.value = navState.value.copy(
                        isSyncingRemote = false,
                        bannerMessage = if (showSuccessBanner && count > 0) {
                            "Synced $count real fixtures & results from TheSportsDB"
                        } else {
                            navState.value.bannerMessage
                        }
                    )
                }
                .onFailure { err ->
                    navState.value = navState.value.copy(
                        isSyncingRemote = false,
                        bannerMessage = if (showSuccessBanner) {
                            "Unable to reach TheSportsDB: ${err.localizedMessage ?: "Check connection"}"
                        } else {
                            navState.value.bannerMessage
                        }
                    )
                }
        }
    }

    fun loadStandings(leagueName: String, showBannerOnFailure: Boolean = true) {
        navState.value = navState.value.copy(
            selectedStandingsLeague = leagueName,
            isLoadingStandings = true
        )
        viewModelScope.launch {
            repository.fetchLeagueStandings(leagueName)
                .onSuccess { table ->
                    navState.value = navState.value.copy(
                        standings = table,
                        isLoadingStandings = false
                    )
                }
                .onFailure { err ->
                    navState.value = navState.value.copy(
                        isLoadingStandings = false,
                        bannerMessage = if (showBannerOnFailure) {
                            "Unable to load standings: ${err.localizedMessage ?: "Check connection"}"
                        } else {
                            navState.value.bannerMessage
                        }
                    )
                }
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setAppLanguage(language.code)
        }
    }

    fun toggleLanguage() {
        val next = if (uiState.value.appLanguage == AppLanguage.EN) AppLanguage.SW else AppLanguage.EN
        setAppLanguage(next)
    }

    fun toggleFavoriteTeam(teamName: String) {
        viewModelScope.launch {
            repository.toggleFavoriteTeam(teamName)
        }
    }

    fun toggleFavoritesOnly() {
        navState.value = navState.value.copy(favoritesOnly = !navState.value.favoritesOnly)
    }

    fun updateLocalProfile(displayName: String, bio: String) {
        viewModelScope.launch {
            repository.setLocalProfile(displayName, bio)
            showMessage(if (uiState.value.appLanguage == AppLanguage.SW) "Wasifu umehifadhiwa!" else "Profile saved!")
        }
    }

    fun saveUserPrediction(match: MatchEntity, pick: String, homeScore: Int, awayScore: Int) {
        viewModelScope.launch {
            repository.saveLocalUserPick(
                LocalUserPick(
                    matchId = match.id,
                    league = match.league,
                    homeTeam = match.homeTeam,
                    awayTeam = match.awayTeam,
                    pick = pick,
                    predictedHomeScore = homeScore.coerceIn(0, 20),
                    predictedAwayScore = awayScore.coerceIn(0, 20),
                    status = if (match.status == "FINISHED") "FINISHED" else "PENDING",
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            showMessage(
                if (uiState.value.appLanguage == AppLanguage.SW) {
                    "Ubashiri wako umehifadhiwa ($homeScore - $awayScore)!"
                } else {
                    "Prediction saved ($homeScore - $awayScore)!"
                }
            )
        }
    }

    fun publishLocalPost(content: String, leagueTag: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.createLocalPost(
                authorId = LOCAL_MEMBER_ID,
                authorName = uiState.value.localDisplayName,
                content = content,
                leagueTag = leagueTag
            ).onSuccess {
                onSuccess()
                showMessage(if (uiState.value.appLanguage == AppLanguage.SW) "Chapisho limeongezwa!" else "Post published!")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Unable to post")
            }
        }
    }

    fun toggleLocalPostLike(post: CommunityPostEntity) {
        viewModelScope.launch {
            repository.toggleLike(post, LOCAL_MEMBER_ID)
        }
    }

    fun addLocalComment(post: CommunityPostEntity, text: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.addLocalComment(
                post = post,
                authorId = LOCAL_MEMBER_ID,
                authorName = uiState.value.localDisplayName,
                text = text
            ).onSuccess {
                onSuccess()
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Unable to comment")
            }
        }
    }

    fun deleteLocalPost(postId: Int) {
        viewModelScope.launch {
            repository.deletePost(postId)
            showMessage(if (uiState.value.appLanguage == AppLanguage.SW) "Chapisho limefutwa." else "Post deleted.")
        }
    }

    fun selectTab(tab: Odds24Tab) {
        navState.value = navState.value.copy(
            selectedTab = tab,
            selectedMatchId = null,
            showAdminDashboard = false
        )
    }

    fun openResultsView() {
        navState.value = navState.value.copy(
            selectedTab = Odds24Tab.FIXTURES,
            scheduleFilter = ScheduleFilter.RESULTS,
            selectedMatchId = null,
            showAdminDashboard = false
        )
    }

    fun openStandingsView() {
        navState.value = navState.value.copy(
            selectedTab = Odds24Tab.FIXTURES,
            scheduleFilter = ScheduleFilter.STANDINGS,
            selectedMatchId = null,
            showAdminDashboard = false
        )
        if (navState.value.standings.isEmpty()) {
            loadStandings(navState.value.selectedStandingsLeague, showBannerOnFailure = false)
        }
    }

    fun selectLeague(league: String) {
        navState.value = navState.value.copy(selectedLeague = league)
    }

    fun setScheduleFilter(filter: ScheduleFilter) {
        navState.value = navState.value.copy(scheduleFilter = filter)
        if (filter == ScheduleFilter.STANDINGS && navState.value.standings.isEmpty()) {
            loadStandings(navState.value.selectedStandingsLeague, showBannerOnFailure = false)
        }
    }

    fun setSearchQuery(query: String) {
        navState.value = navState.value.copy(searchQuery = query)
    }

    fun openMatchDetail(matchId: Int) {
        navState.value = navState.value.copy(selectedMatchId = matchId)
    }

    fun closeMatchDetail() {
        navState.value = navState.value.copy(selectedMatchId = null)
    }

    fun setAdminDashboardOpen(open: Boolean) {
        navState.value = navState.value.copy(showAdminDashboard = open)
    }

    fun dismissBanner() {
        navState.value = navState.value.copy(bannerMessage = null)
    }

    fun showMessage(msg: String) {
        navState.value = navState.value.copy(bannerMessage = msg)
    }

    fun refreshLiveMatchesNow() {
        viewModelScope.launch {
            repository.refreshSimulatedLiveClock()
            showMessage("Simulated live match clock refreshed")
        }
    }

    fun toggleAutoLiveTicker(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoLiveTicker(enabled)
        }
    }

    // --- Local Admin Feed Management ---

    fun toggleUserSuspended(user: UserEntity) {
        if (user.id == uiState.value.currentUser?.id) {
            showMessage("You cannot suspend your own active admin account.")
            return
        }
        viewModelScope.launch {
            repository.toggleUserSuspended(user)
            showMessage("${user.displayName} status updated.")
        }
    }

    fun toggleUserRole(user: UserEntity) {
        if (user.id == uiState.value.currentUser?.id) {
            showMessage("You cannot demote your own active admin session.")
            return
        }
        viewModelScope.launch {
            repository.toggleUserRole(user)
            showMessage("${user.displayName} role updated.")
        }
    }

    fun saveMatch(match: MatchEntity) {
        viewModelScope.launch {
            repository.upsertMatch(match)
            showMessage("Match saved to feed.")
        }
    }

    fun deleteMatch(matchId: Int) {
        viewModelScope.launch {
            repository.deleteMatch(matchId)
            showMessage("Match deleted.")
        }
    }

    fun savePrediction(prediction: PredictionEntity) {
        viewModelScope.launch {
            repository.upsertPrediction(prediction)
            showMessage("Prediction published.")
        }
    }

    fun deletePrediction(predictionId: Int) {
        viewModelScope.launch {
            repository.deletePrediction(predictionId)
            showMessage("Prediction deleted.")
        }
    }

    fun resetSimulatedFeed() {
        viewModelScope.launch {
            repository.resetSimulatedFeed()
            showMessage("Demo football feed restored to defaults.")
        }
    }

    private data class DataBundle(
        val matches: List<MatchEntity>,
        val predictions: List<PredictionEntity>,
        val news: List<NewsUpdateEntity>,
        val posts: List<CommunityPostEntity>,
        val comments: List<PostCommentEntity>
    )

    private data class PrefsBundle(
        val users: List<UserEntity>,
        val currentUser: UserEntity?,
        val autoLiveTicker: Boolean,
        val appLanguage: AppLanguage,
        val favoriteTeams: Set<String>
    )

    private data class LocalMemberBundle(
        val displayName: String,
        val bio: String,
        val picks: List<LocalUserPick>
    )

    companion object {
        const val LOCAL_MEMBER_ID = 100
    }
}
