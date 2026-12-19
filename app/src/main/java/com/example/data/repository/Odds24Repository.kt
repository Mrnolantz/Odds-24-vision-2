package com.example.data.repository

import com.example.data.local.Odds24Database
import com.example.data.local.SessionManager
import com.example.data.model.CommunityPostEntity
import com.example.data.model.LocalUserPick
import com.example.data.model.MatchEntity
import com.example.data.model.NewsUpdateEntity
import com.example.data.model.PostCommentEntity
import com.example.data.model.PredictionEntity
import com.example.data.model.StandingEntry
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.data.remote.FootballDataSource
import com.example.data.remote.TheSportsDbClient
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

class Odds24Repository(
    private val database: Odds24Database,
    private val dataSource: FootballDataSource,
    private val sessionManager: SessionManager,
    private val sportsDbClient: TheSportsDbClient = TheSportsDbClient()
) {
    private val matchDao = database.matchDao()
    private val predictionDao = database.predictionDao()
    private val newsDao = database.newsDao()
    private val userDao = database.userDao()
    private val communityDao = database.communityDao()

    val isSimulatedMode: Boolean get() = dataSource.isSimulatedMode
    val providerLabel: String get() = "Live: Simulated Demo • Fixtures/Results: TheSportsDB"

    val matches: Flow<List<MatchEntity>> = matchDao.observeAllMatches()
    val predictions: Flow<List<PredictionEntity>> = predictionDao.observeAllPredictions()
    val newsUpdates: Flow<List<NewsUpdateEntity>> = newsDao.observeAllNews()
    val allUsers: Flow<List<UserEntity>> = userDao.observeAllUsers()
    val communityPosts: Flow<List<CommunityPostEntity>> = communityDao.observeAllPosts()
    val postComments: Flow<List<PostCommentEntity>> = communityDao.observeAllComments()
    val autoLiveTicker: Flow<Boolean> = sessionManager.autoLiveTicker
    val appLanguage: Flow<String> = sessionManager.appLanguage
    val favoriteTeams: Flow<Set<String>> = sessionManager.favoriteTeams
    val localDisplayName: Flow<String> = sessionManager.localDisplayName
    val localBio: Flow<String> = sessionManager.localBio
    val localUserPicks: Flow<List<LocalUserPick>> = sessionManager.localUserPicks

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUser: Flow<UserEntity?> = sessionManager.loggedInUserId.flatMapLatest { id ->
        if (id == null) flowOf(null) else userDao.observeUserById(id)
    }

    suspend fun ensureSeededIfEmpty() {
        if (matchDao.getAllMatchesOnce().isEmpty()) {
            Odds24Database.seedDatabase(database)
        }
    }

    suspend fun syncRealFixturesAndResults(): Result<Int> {
        return try {
            val remoteMatches = sportsDbClient.fetchFixturesAndResults()
            if (remoteMatches.isNotEmpty()) {
                matchDao.deleteRemoteApiMatches()
                matchDao.insertAll(remoteMatches)
            }
            Result.success(remoteMatches.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun refreshSimulatedLiveClock() {
        val current = matchDao.getAllMatchesOnce()
        val updated = dataSource.fetchRefreshedMatches(current)
        matchDao.insertAll(updated)
    }

    suspend fun fetchLeagueStandings(leagueName: String): Result<List<StandingEntry>> {
        return try {
            val table = sportsDbClient.fetchLeagueStandings(leagueName)
            Result.success(table)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setAutoLiveTicker(enabled: Boolean) {
        sessionManager.setAutoLiveTicker(enabled)
    }

    suspend fun setAppLanguage(languageCode: String) {
        sessionManager.setAppLanguage(languageCode)
    }

    suspend fun toggleFavoriteTeam(teamName: String) {
        sessionManager.toggleFavoriteTeam(teamName)
    }

    suspend fun replaceFavoriteTeams(teams: Set<String>) {
        sessionManager.replaceFavoriteTeams(teams)
    }

    suspend fun setLocalProfile(displayName: String, bio: String) {
        sessionManager.setLocalProfile(displayName, bio)
    }

    suspend fun saveLocalUserPick(pick: LocalUserPick) {
        sessionManager.saveLocalUserPick(pick)
    }

    suspend fun createLocalPost(authorId: Int, authorName: String, content: String, leagueTag: String): Result<Unit> {
        val clean = content.trim()
        if (clean.isEmpty()) {
            return Result.failure(IllegalArgumentException("Post cannot be empty."))
        }
        val cleanName = authorName.trim().ifBlank { "ODDS 24 Fan" }.take(60)
        val handle = "@" + cleanName.lowercase().replace(Regex("[^a-z0-9]"), "").take(20).ifBlank { "fan24" }
        communityDao.upsertPost(
            CommunityPostEntity(
                authorId = authorId,
                authorName = cleanName,
                authorHandle = handle,
                authorRole = UserRole.USER.name,
                content = clean,
                leagueTag = leagueTag.ifBlank { "General" },
                createdAtMillis = System.currentTimeMillis(),
                createdAgoLabel = "Just now"
            )
        )
        return Result.success(Unit)
    }

    suspend fun addLocalComment(post: CommunityPostEntity, authorId: Int, authorName: String, text: String): Result<Unit> {
        val clean = text.trim()
        if (clean.isEmpty()) {
            return Result.failure(IllegalArgumentException("Comment cannot be empty."))
        }
        communityDao.insertComment(
            PostCommentEntity(
                postId = post.id,
                authorId = authorId,
                authorName = authorName.trim().ifBlank { "ODDS 24 Fan" }.take(60),
                content = clean,
                createdAtMillis = System.currentTimeMillis()
            )
        )
        communityDao.upsertPost(post.copy(commentsCount = post.commentsCount + 1))
        return Result.success(Unit)
    }

    // --- Authentication & Profile ---

    suspend fun login(emailOrUsername: String, password: String): Result<UserEntity> {
        val cleanInput = emailOrUsername.trim()
        if (cleanInput.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your credentials."))
        }
        val user = userDao.findByEmail(cleanInput) ?: userDao.findByUsername(cleanInput)
            ?: return Result.failure(IllegalArgumentException("No account found for \"$cleanInput\"."))
        if (user.isSuspended) {
            return Result.failure(IllegalStateException("This account has been suspended by an administrator."))
        }
        val expectedHash = Odds24Database.hashPassword(password)
        if (user.passwordHash != expectedHash) {
            return Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
        }
        sessionManager.setLoggedInUserId(user.id)
        return Result.success(user)
    }

    suspend fun register(
        displayName: String,
        username: String,
        email: String,
        password: String,
        favoriteTeam: String
    ): Result<UserEntity> {
        val cleanName = displayName.trim()
        val cleanUsername = username.trim().lowercase().removePrefix("@")
        val cleanEmail = email.trim().lowercase()

        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Display name must be at least 2 characters."))
        }
        if (cleanUsername.length < 3 || cleanUsername.contains(" ")) {
            return Result.failure(IllegalArgumentException("Username must be at least 3 characters without spaces."))
        }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }
        if (userDao.findByEmail(cleanEmail) != null) {
            return Result.failure(IllegalStateException("An account with this email already exists."))
        }
        if (userDao.findByUsername(cleanUsername) != null) {
            return Result.failure(IllegalStateException("That username is already taken."))
        }

        val newUser = UserEntity(
            username = cleanUsername,
            displayName = cleanName,
            email = cleanEmail,
            passwordHash = Odds24Database.hashPassword(password),
            role = UserRole.USER.name,
            favoriteTeam = favoriteTeam.trim().ifBlank { "Arsenal" },
            bio = "ODDS 24 Member • Football Never Stops",
            joinedDate = "Dec 2026"
        )
        val insertedId = userDao.insertUser(newUser).toInt()
        val created = newUser.copy(id = insertedId)
        sessionManager.setLoggedInUserId(insertedId)
        return Result.success(created)
    }

    suspend fun logout() {
        sessionManager.setLoggedInUserId(null)
    }

    suspend fun updateProfile(user: UserEntity, newDisplayName: String, newFavTeam: String, newBio: String) {
        userDao.updateUser(
            user.copy(
                displayName = newDisplayName.trim().ifBlank { user.displayName },
                favoriteTeam = newFavTeam.trim().ifBlank { user.favoriteTeam },
                bio = newBio.trim().ifBlank { user.bio }
            )
        )
    }

    // --- Community Actions ---

    suspend fun createPost(author: UserEntity, content: String, leagueTag: String): Result<Unit> {
        val clean = content.trim()
        if (clean.isEmpty()) {
            return Result.failure(IllegalArgumentException("Post cannot be empty."))
        }
        if (author.isSuspended) {
            return Result.failure(IllegalStateException("Suspended accounts cannot publish posts."))
        }
        communityDao.upsertPost(
            CommunityPostEntity(
                authorId = author.id,
                authorName = author.displayName,
                authorHandle = "@${author.username}",
                authorRole = author.role,
                content = clean,
                leagueTag = leagueTag.ifBlank { "General" },
                createdAtMillis = System.currentTimeMillis(),
                createdAgoLabel = "Just now"
            )
        )
        return Result.success(Unit)
    }

    suspend fun toggleLike(post: CommunityPostEntity, userId: Int) {
        val currentLikes = post.likedUserIds().toMutableSet()
        if (currentLikes.contains(userId)) {
            currentLikes.remove(userId)
        } else {
            currentLikes.add(userId)
        }
        communityDao.upsertPost(
            post.copy(likedByUserIdsCsv = currentLikes.joinToString(","))
        )
    }

    suspend fun addComment(post: CommunityPostEntity, author: UserEntity, text: String): Result<Unit> {
        val clean = text.trim()
        if (clean.isEmpty()) {
            return Result.failure(IllegalArgumentException("Comment cannot be empty."))
        }
        communityDao.insertComment(
            PostCommentEntity(
                postId = post.id,
                authorId = author.id,
                authorName = author.displayName,
                content = clean,
                createdAtMillis = System.currentTimeMillis()
            )
        )
        communityDao.upsertPost(post.copy(commentsCount = post.commentsCount + 1))
        return Result.success(Unit)
    }

    suspend fun deletePost(postId: Int) {
        communityDao.deleteCommentsForPost(postId)
        communityDao.deletePostById(postId)
    }

    // --- Admin Management ---

    suspend fun toggleUserSuspended(user: UserEntity) {
        userDao.updateUser(user.copy(isSuspended = !user.isSuspended))
    }

    suspend fun toggleUserRole(user: UserEntity) {
        val nextRole = if (user.role == UserRole.ADMIN.name) UserRole.USER.name else UserRole.ADMIN.name
        userDao.updateUser(user.copy(role = nextRole))
    }

    suspend fun upsertMatch(match: MatchEntity) {
        matchDao.upsertMatch(match)
    }

    suspend fun deleteMatch(matchId: Int) {
        matchDao.deleteMatchById(matchId)
    }

    suspend fun upsertPrediction(prediction: PredictionEntity) {
        predictionDao.upsertPrediction(prediction)
    }

    suspend fun deletePrediction(predictionId: Int) {
        predictionDao.deletePredictionById(predictionId)
    }

    suspend fun resetSimulatedFeed() {
        val bundle = dataSource.fetchInitialBundle()
        matchDao.clearAll()
        matchDao.insertAll(bundle.matches)
        predictionDao.clearAll()
        predictionDao.insertAll(bundle.predictions)
        newsDao.clearAll()
        newsDao.insertAll(bundle.newsUpdates)
    }
}
