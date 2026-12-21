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
                syncDirectoryEntry(uid, cleanName, "Simba SC")
            } else {
                val existingName = snap.getString("displayName")?.ifBlank { cleanName } ?: cleanName
                val existingFav = snap.getString("favoriteTeam")?.ifBlank { "Simba SC" } ?: "Simba SC"
                syncDirectoryEntry(uid, existingName, existingFav)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncDirectoryEntry(uid: String, displayName: String, favoriteTeam: String) {
        val dirRef = db.collection("directory").document(uid)
        val cleanName = displayName.trim().ifBlank { "Mdau wa Mikeka" }.take(60)
        val cleanFav = favoriteTeam.trim().ifBlank { "Simba SC" }.take(60)
        try {
            dirRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "handle" to buildHandle(cleanName),
                    "favoriteTeam" to cleanFav,
                    "visibility" to "PUBLIC",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, dirRef.path)
        }
    }

    fun observeDirectory(uid: String): Flow<List<DirectoryUser>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "directory"
        emitAll(
            db.collection("directory")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectoryUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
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
            syncDirectoryEntry(uid, cleanName, cleanFav)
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
    ): Result<String> {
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
            Result.success(docRef.id)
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

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (1..4).map { chars.random() }.joinToString("")
        val prefix = (1..2).map { chars.random() }.joinToString("")
        return "ODDS-$prefix$suffix".take(12)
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
                    "inviteCode" to generateInviteCode(),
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

    suspend fun regenerateGroupInviteCode(groupId: String): Result<String> {
        val path = "groups/$groupId"
        return try {
            requireUserId()
            require(groupId.isNotBlank())
            val code = generateInviteCode()
            db.collection("groups").document(groupId).update(
                mapOf(
                    "inviteCode" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMemberToGroup(groupId: String, targetUserId: String): Result<Boolean> {
        val path = "groups/$groupId"
        return try {
            requireUserId()
            require(groupId.isNotBlank() && targetUserId.isNotBlank())
            val docRef = db.collection("groups").document(groupId)
            var added = false
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val existingList = (snap.get("memberUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.toMutableList()
                    ?: mutableListOf()
                if (existingList.contains(targetUserId) || existingList.size >= 200) {
                    return@runTransaction
                }
                existingList.add(targetUserId)
                tx.update(
                    docRef,
                    mapOf(
                        "memberUids" to existingList,
                        "membersCount" to existingList.size.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                added = true
            }.await()
            Result.success(added)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinGroupByInviteCode(rawInput: String): Result<BettingGroup> {
        val path = "groups"
        return try {
            val uid = requireUserId()
            val cleanedToken = rawInput.trim()
                .substringAfterLast("/join/", missingDelimiterValue = rawInput.trim())
                .substringBefore("?")
                .trim()
            require(cleanedToken.isNotEmpty()) { "Weka kodi au link ya mwaliko." }

            val snapshot = db.collection("groups")
                .whereEqualTo("visibility", "PUBLIC")
                .get()
                .await()
            val allGroups = snapshot.toObjects(
                BettingGroup::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val target = allGroups.firstOrNull {
                it.inviteCode.equals(cleanedToken, ignoreCase = true) ||
                    it.id.equals(cleanedToken, ignoreCase = false)
            } ?: throw IllegalArgumentException("Hakuna group lenye kodi au link hiyo.")

            if (!target.hasMember(uid)) {
                val docRef = db.collection("groups").document(target.id)
                db.runTransaction { tx ->
                    val snap = tx.get(docRef)
                    val existingList = (snap.get("memberUids") as? List<*>)
                        ?.mapNotNull { it as? String }
                        ?.toMutableList()
                        ?: mutableListOf()
                    if (!existingList.contains(uid) && existingList.size < 200) {
                        existingList.add(uid)
                        tx.update(
                            docRef,
                            mapOf(
                                "memberUids" to existingList,
                                "membersCount" to existingList.size.toLong(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }.await()
            }
            Result.success(target)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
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
        slipRefTitle: String = "",
        replyToMessageId: String = "",
        replyToAuthor: String = "",
        replyToText: String = "",
        tipTag: String = ""
    ): Result<Unit> {
        var path = "groups/$groupId/messages"
        return try {
            val uid = requireUserId()
            val clean = text.trim().take(500)
            require(groupId.isNotBlank() && clean.isNotEmpty())
            val msgRef = db.collection("groups").document(groupId).collection("messages").document()
            path = msgRef.path
            val payload = mutableMapOf<String, Any>(
                "groupId" to groupId,
                "userId" to uid,
                "authorName" to authorName.trim().ifBlank { "Mdau" }.take(60),
                "text" to clean,
                "slipRefId" to slipRefId.take(128),
                "slipRefTitle" to slipRefTitle.take(100),
                "messageType" to "TEXT",
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (replyToAuthor.isNotBlank() && replyToText.isNotBlank()) {
                payload["replyToMessageId"] = replyToMessageId.take(128)
                payload["replyToAuthor"] = replyToAuthor.trim().take(60)
                payload["replyToText"] = replyToText.trim().take(160)
            }
            if (tipTag.isNotBlank()) {
                payload["tipTag"] = tipTag.trim().take(30)
            }
            msgRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendGroupSlipMessage(
        groupId: String,
        authorName: String,
        slipId: String,
        slipTitle: String,
        commentText: String = "",
        tipTag: String = "",
        replyToMessageId: String = "",
        replyToAuthor: String = "",
        replyToText: String = ""
    ): Result<Unit> {
        var path = "groups/$groupId/messages"
        return try {
            val uid = requireUserId()
            val cleanSlipTitle = slipTitle.trim().take(100)
            require(groupId.isNotBlank() && slipId.isNotBlank() && cleanSlipTitle.isNotEmpty())
            val msgRef = db.collection("groups").document(groupId).collection("messages").document()
            path = msgRef.path
            val payload = mutableMapOf<String, Any>(
                "groupId" to groupId,
                "userId" to uid,
                "authorName" to authorName.trim().ifBlank { "Mdau" }.take(60),
                "text" to commentText.trim().take(500),
                "slipRefId" to slipId.trim().take(128),
                "slipRefTitle" to cleanSlipTitle,
                "messageType" to "SLIP",
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (replyToAuthor.isNotBlank() && replyToText.isNotBlank()) {
                payload["replyToMessageId"] = replyToMessageId.take(128)
                payload["replyToAuthor"] = replyToAuthor.trim().take(60)
                payload["replyToText"] = replyToText.trim().take(160)
            }
            if (tipTag.isNotBlank()) {
                payload["tipTag"] = tipTag.trim().take(30)
            }
            msgRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleGroupMessageReaction(
        groupId: String,
        messageId: String,
        emoji: String
    ): Result<Unit> {
        val path = "groups/$groupId/messages/$messageId"
        return try {
            val uid = requireUserId()
            val cleanEmoji = emoji.trim().take(8)
            require(groupId.isNotBlank() && messageId.isNotBlank() && cleanEmoji.isNotEmpty())
            val docRef = db.collection("groups").document(groupId).collection("messages").document(messageId)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val existingReactions = (snap.get("reactionsByUser") as? Map<*, *>)
                    ?.mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val value = v as? String ?: return@mapNotNull null
                        key to value
                    }
                    ?.toMap()
                    ?.toMutableMap()
                    ?: mutableMapOf()
                if (existingReactions[uid] == cleanEmoji) {
                    existingReactions.remove(uid)
                } else {
                    existingReactions[uid] = cleanEmoji
                }
                tx.update(docRef, mapOf("reactionsByUser" to existingReactions))
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGroupMessage(groupId: String, messageId: String): Result<Unit> {
        val path = "groups/$groupId/messages/$messageId"
        return try {
            requireUserId()
            require(groupId.isNotBlank() && messageId.isNotBlank())
            db.collection("groups").document(groupId).collection("messages").document(messageId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendGroupVoiceMessage(
        groupId: String,
        authorName: String,
        audioBase64: String,
        durationSec: Int,
        replyToMessageId: String = "",
        replyToAuthor: String = "",
        replyToText: String = ""
    ): Result<Unit> {
        var path = "groups/$groupId/messages"
        return try {
            val uid = requireUserId()
            require(groupId.isNotBlank() && audioBase64.isNotBlank()) { "Hakuna sauti iliyorekodiwa." }
            require(audioBase64.length <= 180_000) { "Voice note ni ndefu sana. Rekodi sekunde zisizozidi 20." }
            val safeDuration = durationSec.coerceIn(1, 60).toLong()
            val msgRef = db.collection("groups").document(groupId).collection("messages").document()
            path = msgRef.path
            val payload = mutableMapOf<String, Any>(
                "groupId" to groupId,
                "userId" to uid,
                "authorName" to authorName.trim().ifBlank { "Mdau" }.take(60),
                "text" to "",
                "slipRefId" to "",
                "slipRefTitle" to "",
                "messageType" to "VOICE",
                "audioBase64" to audioBase64,
                "audioDurationSec" to safeDuration,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (replyToAuthor.isNotBlank() && replyToText.isNotBlank()) {
                payload["replyToMessageId"] = replyToMessageId.take(128)
                payload["replyToAuthor"] = replyToAuthor.trim().take(60)
                payload["replyToText"] = replyToText.trim().take(160)
            }
            msgRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGroupPinnedNote(
        groupId: String,
        note: String,
        pinnedByName: String = ""
    ): Result<Unit> {
        val path = "groups/$groupId"
        return try {
            requireUserId()
            require(groupId.isNotBlank())
            val cleanNote = note.trim().take(240)
            db.collection("groups").document(groupId).update(
                mapOf(
                    "pinnedNote" to cleanNote,
                    "pinnedSlipId" to "",
                    "pinnedSlipTitle" to "",
                    "pinnedSlipOdds" to "",
                    "pinnedSlipCode" to "",
                    "pinnedByName" to if (cleanNote.isNotBlank()) pinnedByName.trim().take(60) else "",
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

    suspend fun pinSlipInGroup(
        groupId: String,
        slip: BettingSlip,
        pinnedByName: String
    ): Result<Unit> {
        val path = "groups/$groupId"
        return try {
            requireUserId()
            require(groupId.isNotBlank() && slip.id.isNotBlank())
            db.collection("groups").document(groupId).update(
                mapOf(
                    "pinnedNote" to "",
                    "pinnedSlipId" to slip.id.take(128),
                    "pinnedSlipTitle" to slip.title.trim().take(100),
                    "pinnedSlipOdds" to slip.totalOdds.trim().take(20),
                    "pinnedSlipCode" to slip.bookieCode.trim().take(60),
                    "pinnedByName" to pinnedByName.trim().take(60),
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

    suspend fun clearGroupPin(groupId: String): Result<Unit> {
        val path = "groups/$groupId"
        return try {
            requireUserId()
            require(groupId.isNotBlank())
            db.collection("groups").document(groupId).update(
                mapOf(
                    "pinnedNote" to "",
                    "pinnedSlipId" to "",
                    "pinnedSlipTitle" to "",
                    "pinnedSlipOdds" to "",
                    "pinnedSlipCode" to "",
                    "pinnedByName" to "",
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

    // --- Group Quick Polls (Kura) ---

    fun observeGroupPolls(uid: String, groupId: String): Flow<List<GroupPoll>> = flow {
        if (uid.isBlank() || groupId.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "groups/$groupId/polls"
        emitAll(
            db.collection("groups").document(groupId).collection("polls")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GroupPoll::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createGroupPoll(
        groupId: String,
        authorName: String,
        question: String,
        options: List<String>
    ): Result<Unit> {
        var path = "groups/$groupId/polls"
        return try {
            val uid = requireUserId()
            val cleanQ = question.trim().take(140)
            val cleanOpts = options.map { it.trim().take(60) }.filter { it.isNotBlank() }.distinct().take(4)
            require(groupId.isNotBlank() && cleanQ.isNotEmpty() && cleanOpts.size >= 2) {
                "Weka swali na angalau machaguo 2."
            }
            val pollRef = db.collection("groups").document(groupId).collection("polls").document()
            path = pollRef.path
            pollRef.set(
                mapOf(
                    "groupId" to groupId,
                    "userId" to uid,
                    "authorName" to authorName.trim().ifBlank { "Mdau" }.take(60),
                    "question" to cleanQ,
                    "options" to cleanOpts,
                    "votesByUser" to emptyMap<String, Long>(),
                    "visibility" to "PUBLIC",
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

    suspend fun voteGroupPoll(groupId: String, pollId: String, optionIndex: Int): Result<Unit> {
        val path = "groups/$groupId/polls/$pollId"
        return try {
            val uid = requireUserId()
            require(groupId.isNotBlank() && pollId.isNotBlank())
            val docRef = db.collection("groups").document(groupId).collection("polls").document(pollId)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val optionsCount = (snap.get("options") as? List<*>)?.size ?: 0
                require(optionIndex in 0 until optionsCount)
                val existingVotes = (snap.get("votesByUser") as? Map<*, *>)
                    ?.mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val value = (v as? Number)?.toLong() ?: return@mapNotNull null
                        key to value
                    }
                    ?.toMap()
                    ?.toMutableMap()
                    ?: mutableMapOf()
                existingVotes[uid] = optionIndex.toLong()
                tx.update(
                    docRef,
                    mapOf(
                        "votesByUser" to existingVotes,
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

    suspend fun deleteGroupPoll(groupId: String, pollId: String): Result<Unit> {
        val path = "groups/$groupId/polls/$pollId"
        return try {
            requireUserId()
            require(groupId.isNotBlank() && pollId.isNotBlank())
            db.collection("groups").document(groupId).collection("polls").document(pollId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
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

    // --- Football News & AI Event Posts ---

    fun observeNewsPosts(uid: String): Flow<List<FootballNewsPost>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "newsPosts"
        emitAll(
            db.collection("newsPosts")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FootballNewsPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun publishNewsPost(
        authorName: String,
        title: String,
        league: String,
        summary: String,
        eventType: String,
        imageBase64: String,
        aiGenerated: Boolean
    ): Result<Unit> {
        var path = "newsPosts"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            val cleanSummary = summary.trim().take(800)
            require(cleanTitle.isNotEmpty() && cleanSummary.isNotEmpty()) {
                "Kichwa na maelezo ya habari vinahitajika."
            }
            val safeBase64 = if (imageBase64.length <= 250_000) imageBase64 else ""
            val docRef = db.collection("newsPosts").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "authorName" to authorName.trim().ifBlank { "ODDS 24 Habari" }.take(60),
                    "title" to cleanTitle,
                    "league" to league.trim().ifBlank { "Soka la Dunia" }.take(60),
                    "summary" to cleanSummary,
                    "eventType" to eventType.trim().ifBlank { "Tukio" }.take(40),
                    "imageBase64" to safeBase64,
                    "aiGenerated" to aiGenerated,
                    "visibility" to "PUBLIC",
                    "likedByUserIds" to emptyList<String>(),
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

    suspend fun toggleNewsLike(post: FootballNewsPost): Result<Unit> {
        val path = "newsPosts/${post.id}"
        return try {
            val uid = requireUserId()
            require(post.id.isNotBlank())
            val updated = post.likedByUserIds.toMutableList()
            if (updated.contains(uid)) {
                updated.remove(uid)
            } else if (updated.size < 200) {
                updated.add(uid)
            } else {
                return Result.success(Unit)
            }
            db.collection("newsPosts").document(post.id).update(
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

    suspend fun deleteNewsPost(postId: String): Result<Unit> {
        val path = "newsPosts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank())
            db.collection("newsPosts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
