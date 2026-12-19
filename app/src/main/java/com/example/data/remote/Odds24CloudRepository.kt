package com.example.data.remote

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class Odds24CloudRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun handleStreamError(error: Throwable, uid: String, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    fun observeProfile(uid: String): Flow<CloudUserProfile?> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeUserPredictions(uid: String): Flow<List<CloudUserPrediction>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/predictions"
        emitAll(
            db.collection("users").document(uid).collection("predictions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudUserPrediction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observePublicPosts(uid: String): Flow<List<CloudPost>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "posts"
        emitAll(
            db.collection("posts")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeComments(uid: String, postId: String): Flow<List<CloudComment>> = flow {
        if (uid.isBlank() || postId.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.copy(postId = postId) }
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeLeaderboard(uid: String): Flow<List<CloudLeaderboardEntry>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudLeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<CloudLeaderboardEntry> { it.points }.thenByDescending { it.predictionsCount })
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(displayName: String, language: String, favoriteTeams: List<String>): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().ifBlank { "ODDS 24 Fan" }.take(60)
            val safeFavs = favoriteTeams.map { it.trim().take(60) }.filter { it.isNotBlank() }.distinct().take(20)
            val primaryFav = safeFavs.firstOrNull() ?: "Arsenal"
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "favoriteTeam" to primaryFav,
                    "favoriteTeams" to safeFavs,
                    "bio" to "ODDS 24 Member",
                    "language" to if (language == "SW") "SW" else "EN",
                    "points" to 0L,
                    "predictionsCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                val lbRef = db.collection("leaderboard").document(uid)
                lbRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "favoriteTeam" to primaryFav,
                        "points" to 0L,
                        "predictionsCount" to 0L,
                        "visibility" to "PUBLIC",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        favoriteTeam: String,
        favoriteTeams: List<String>,
        bio: String,
        language: String
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().ifBlank { "ODDS 24 Fan" }.take(60)
            val cleanFav = favoriteTeam.trim().ifBlank { "Arsenal" }.take(60)
            val safeFavs = favoriteTeams.map { it.trim().take(60) }.filter { it.isNotBlank() }.distinct().take(20)
            val cleanBio = bio.trim().take(240)
            val cleanLang = if (language == "SW") "SW" else "EN"
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "favoriteTeam" to cleanFav,
                        "favoriteTeams" to safeFavs,
                        "bio" to cleanBio,
                        "language" to cleanLang,
                        "points" to 0L,
                        "predictionsCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "favoriteTeam" to cleanFav,
                        "favoriteTeams" to safeFavs,
                        "bio" to cleanBio,
                        "language" to cleanLang,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val lbRef = db.collection("leaderboard").document(uid)
            val lbSnap = lbRef.get().await()
            if (lbSnap.exists()) {
                lbRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "favoriteTeam" to cleanFav,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun savePrediction(
        matchId: Int,
        league: String,
        homeTeam: String,
        awayTeam: String,
        pick: String,
        homeScore: Int,
        awayScore: Int,
        displayName: String,
        favoriteTeam: String
    ): Result<Unit> {
        var path = "users/unknown/predictions"
        return try {
            val uid = requireUserId()
            val docId = "match_$matchId"
            val docRef = db.collection("users").document(uid).collection("predictions").document(docId)
            path = docRef.path
            val safePick = if (pick in listOf("HOME", "DRAW", "AWAY")) pick else "HOME"
            val safeHome = homeScore.coerceIn(0, 20).toLong()
            val safeAway = awayScore.coerceIn(0, 20).toLong()
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "pick" to safePick,
                        "predictedHomeScore" to safeHome,
                        "predictedAwayScore" to safeAway,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "matchId" to matchId.toLong().coerceAtLeast(1L),
                        "league" to league.take(80).ifBlank { "Football" },
                        "homeTeam" to homeTeam.take(80).ifBlank { "Home" },
                        "awayTeam" to awayTeam.take(80).ifBlank { "Away" },
                        "pick" to safePick,
                        "predictedHomeScore" to safeHome,
                        "predictedAwayScore" to safeAway,
                        "status" to "PENDING",
                        "pointsAwarded" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                // Increment user's prediction counter and mirror to non-PII leaderboard.
                val userRef = db.collection("users").document(uid)
                val userSnap = userRef.get().await()
                val newCount = ((userSnap.getLong("predictionsCount") ?: 0L) + 1L).coerceAtMost(10000L)
                val currentPts = (userSnap.getLong("points") ?: 0L).coerceIn(0L, 100000L)
                if (userSnap.exists()) {
                    userRef.update(
                        mapOf(
                            "predictionsCount" to newCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                val lbRef = db.collection("leaderboard").document(uid)
                val lbSnap = lbRef.get().await()
                val cleanName = displayName.trim().ifBlank { "ODDS 24 Fan" }.take(60)
                val cleanFav = favoriteTeam.trim().ifBlank { "Arsenal" }.take(60)
                if (lbSnap.exists()) {
                    lbRef.update(
                        mapOf(
                            "displayName" to cleanName,
                            "favoriteTeam" to cleanFav,
                            "points" to currentPts,
                            "predictionsCount" to newCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    lbRef.set(
                        mapOf(
                            "userId" to uid,
                            "displayName" to cleanName,
                            "favoriteTeam" to cleanFav,
                            "points" to currentPts,
                            "predictionsCount" to newCount,
                            "visibility" to "PUBLIC",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createPost(
        authorName: String,
        content: String,
        leagueTag: String
    ): Result<Unit> {
        var path = "posts"
        return try {
            val uid = requireUserId()
            val cleanContent = content.trim()
            require(cleanContent.isNotEmpty() && cleanContent.length <= 500) {
                "Post must be between 1 and 500 characters."
            }
            val cleanName = authorName.trim().ifBlank { "ODDS 24 Fan" }.take(60)
            val handle = "@" + cleanName.lowercase().replace(Regex("[^a-z0-9]"), "").take(20).ifBlank { "fan24" }
            val docRef = db.collection("posts").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "authorName" to cleanName,
                    "authorHandle" to handle.take(40),
                    "authorRole" to "USER",
                    "content" to cleanContent,
                    "leagueTag" to leagueTag.trim().ifBlank { "General" }.take(40),
                    "visibility" to "PUBLIC",
                    "likedByUserIds" to emptyList<String>(),
                    "commentsCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(post: CloudPost): Result<Unit> {
        var path = "posts/${post.id}"
        return try {
            val uid = requireUserId()
            require(post.id.isNotBlank()) { "Post ID missing" }
            val current = post.likedByUserIds.toMutableList()
            val wasLiked = current.contains(uid)
            if (wasLiked) {
                current.remove(uid)
            } else if (current.size < 200) {
                current.add(uid)
            } else {
                return Result.success(Unit)
            }
            db.collection("posts").document(post.id).update(
                mapOf(
                    "likedByUserIds" to current,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(post: CloudPost, authorName: String, content: String): Result<Unit> {
        var path = "posts/${post.id}/comments"
        return try {
            val uid = requireUserId()
            val clean = content.trim()
            require(clean.isNotEmpty() && clean.length <= 300) { "Comment must be 1-300 characters." }
            val commentRef = db.collection("posts").document(post.id).collection("comments").document()
            path = commentRef.path
            commentRef.set(
                mapOf(
                    "userId" to uid,
                    "authorName" to authorName.trim().ifBlank { "ODDS 24 Fan" }.take(60),
                    "content" to clean,
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("posts").document(post.id).update(
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank())
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
