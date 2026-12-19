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

class MikekaRepository(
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
            ?: throw IllegalStateException("Ingia na Google kwanza ili kutumia huduma hii.")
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

    private fun buildHandle(displayName: String): String {
        val clean = displayName.lowercase().replace(Regex("[^a-z0-9]"), "").take(20)
        return ("@" + clean.ifBlank { "mdau" }).take(40)
    }

    // --- Profile ---

    fun observeProfile(uid: String): Flow<CloudUserProfile?> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    snap.toObject(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(displayName: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().ifBlank { "Mdau wa Mikeka" }.take(60)
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "favoriteTeam" to "Simba SC",
                        "favoriteTeams" to listOf("Simba SC", "Arsenal"),
                        "bio" to "Post Mikeka • Magroup • Gumzo",
                        "language" to "SW",
                        "points" to 0L,
                        "predictionsCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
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
            val cleanName = displayName.trim().ifBlank { "Mdau wa Mikeka" }.take(60)
            val cleanFav = favoriteTeam.trim().ifBlank { "Simba SC" }.take(60)
            val safeFavs = favoriteTeams.map { it.trim().take(60) }.filter { it.isNotBlank() }.distinct().take(20)
            val cleanBio = bio.trim().take(240)
            val cleanLang = if (language == "EN") "EN" else "SW"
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
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Mikeka (Slips) ---

    fun observeAllSlips(uid: String): Flow<List<BettingSlip>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "slips"
        emitAll(
            db.collection("slips")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BettingSlip::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeSlipComments(uid: String, slipId: String): Flow<List<SlipComment>> = flow {
        if (uid.isBlank() || slipId.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "slips/$slipId/comments"
        emitAll(
            db.collection("slips").document(slipId).collection("comments")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SlipComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createSlip(
        authorName: String,
        title: String,
        bookieName: String,
        bookieCode: String,
        totalOdds: String,
        note: String,
        picks: List<String>,
        groupId: String = "",
        groupName: String = ""
    ): Result<Unit> {
        var path = "slips"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Andika kichwa cha mkeka." }
            val cleanName = authorName.trim().ifBlank { "Mdau wa Mikeka" }.take(60)
            val cleanPicks = picks.map { it.trim().take(120) }.filter { it.isNotBlank() }.take(25)
            val docRef = db.collection("slips").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "authorName" to cleanName,
                    "authorHandle" to buildHandle(cleanName),
                    "groupId" to groupId.trim().take(128),
                    "groupName" to groupName.trim().take(80),
                    "title" to cleanTitle,
                    "bookieCode" to bookieCode.trim().take(60),
                    "bookieName" to bookieName.trim().take(40),
                    "totalOdds" to totalOdds.trim().take(20),
                    "note" to note.trim().take(600),
                    "picks" to cleanPicks,
                    "status" to SlipStatus.PENDING.code,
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

    suspend fun updateSlipStatus(slipId: String, status: SlipStatus): Result<Unit> {
        val path = "slips/$slipId"
        return try {
            requireUserId()
            require(slipId.isNotBlank())
            db.collection("slips").document(slipId).update(
                mapOf(
                    "status" to status.code,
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

    suspend fun toggleSlipLike(slip: BettingSlip): Result<Unit> {
        val path = "slips/${slip.id}"
        return try {
            val uid = requireUserId()
            require(slip.id.isNotBlank())
            val updated = slip.likedByUserIds.toMutableList()
            if (updated.contains(uid)) {
                updated.remove(uid)
            } else if (updated.size < 200) {
                updated.add(uid)
            } else {
                return Result.success(Unit)
            }
            db.collection("slips").document(slip.id).update(
                mapOf(
                    "likedByUserIds" to updated,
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

    suspend fun addSlipComment(slipId: String, authorName: String, content: String): Result<Unit> {
        var path = "slips/$slipId/comments"
        return try {
            val uid = requireUserId()
            val clean = content.trim().take(300)
            require(slipId.isNotBlank() && clean.isNotEmpty()) { "Andika maoni yako kwanza." }
            val commentRef = db.collection("slips").document(slipId).collection("comments").document()
            path = commentRef.path
            commentRef.set(
                mapOf(
                    "userId" to uid,
                    "authorName" to authorName.trim().ifBlank { "Mdau" }.take(60),
                    "content" to clean,
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("slips").document(slipId).update(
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

    suspend fun deleteSlip(slipId: String): Result<Unit> {
        val path = "slips/$slipId"
        return try {
            requireUserId()
            require(slipId.isNotBlank())
            db.collection("slips").document(slipId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Groups (Magroup) ---

    fun observeGroups(uid: String): Flow<List<BettingGroup>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "groups"
        emitAll(
            db.collection("groups")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BettingGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.membersCount }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createGroup(name: String, description: String, category: String): Result<String> {
        var path = "groups"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(60)
            require(cleanName.isNotEmpty()) { "Andika jina la group." }
            val docRef = db.collection("groups").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "creatorId" to uid,
                    "name" to cleanName,
                    "description" to description.trim().take(300),
                    "category" to category.trim().ifBlank { "Jumla" }.take(40),
                    "memberUids" to listOf(uid),
                    "membersCount" to 1L,
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleGroupMembership(group: BettingGroup): Result<Unit> {
        val path = "groups/${group.id}"
        return try {
            val uid = requireUserId()
            require(group.id.isNotBlank())
            val docRef = db.collection("groups").document(group.id)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val existingList = (snap.get("memberUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.toMutableList()
                    ?: mutableListOf()
                if (existingList.contains(uid)) {
                    existingList.remove(uid)
                } else if (existingList.size < 200) {
                    existingList.add(uid)
                } else {
                    return@runTransaction
                }
                tx.update(
                    docRef,
                    mapOf(
                        "memberUids" to existingList,
                        "membersCount" to existingList.size.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGroup(groupId: String): Result<Unit> {
        val path = "groups/$groupId"
        return try {
            requireUserId()
            require(groupId.isNotBlank())
            db.collection("groups").document(groupId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Group Chat Messages ---

    fun observeGroupMessages(uid: String, groupId: String): Flow<List<GroupMessage>> = flow {
        if (uid.isBlank() || groupId.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "groups/$groupId/messages"
        emitAll(
            db.collection("groups").document(groupId).collection("messages")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GroupMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun sendGroupMessage(
        groupId: String,
        authorName: String,
        text: String,
        slipRefId: String = "",
        slipRefTitle: String = ""
    ): Result<Unit> {
        var path = "groups/$groupId/messages"
        return try {
            val uid = requireUserId()
            val clean = text.trim().take(500)
            require(groupId.isNotBlank() && clean.isNotEmpty())
            val msgRef = db.collection("groups").document(groupId).collection("messages").document()
            path = msgRef.path
            msgRef.set(
                mapOf(
                    "groupId" to groupId,
                    "userId" to uid,
                    "authorName" to authorName.trim().ifBlank { "Mdau" }.take(60),
                    "text" to clean,
                    "slipRefId" to slipRefId.take(128),
                    "slipRefTitle" to slipRefTitle.take(100),
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp()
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

    // --- General Community Lounge Chat ---

    fun observeLoungeMessages(uid: String): Flow<List<LoungeMessage>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "loungeMessages"
        emitAll(
            db.collection("loungeMessages")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LoungeMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun sendLoungeMessage(authorName: String, text: String): Result<Unit> {
        var path = "loungeMessages"
        return try {
            val uid = requireUserId()
            val clean = text.trim().take(500)
            require(clean.isNotEmpty())
            val msgRef = db.collection("loungeMessages").document()
            path = msgRef.path
            msgRef.set(
                mapOf(
                    "userId" to uid,
                    "authorName" to authorName.trim().ifBlank { "Mdau" }.take(60),
                    "text" to clean,
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp()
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
}
