package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SlipStatus(val code: String) {
    PENDING("PENDING"),
    WON("WON"),
    LOST("LOST");

    companion object {
        fun fromCode(raw: String?): SlipStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class BettingSlip(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val groupId: String = "",
    val groupName: String = "",
    val title: String = "",
    val bookieCode: String = "",
    val bookieName: String = "",
    val totalOdds: String = "",
    val note: String = "",
    val picks: List<String> = emptyList(),
    val status: String = SlipStatus.PENDING.code,
    val visibility: String = "PUBLIC",
    val likedByUserIds: List<String> = emptyList(),
    val commentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedStatus(): SlipStatus = SlipStatus.fromCode(status)
    fun likedBy(uid: String?): Boolean = !uid.isNullOrBlank() && likedByUserIds.contains(uid)
}

@Keep
@IgnoreExtraProperties
data class SlipComment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val content: String = "",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BettingGroup(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "Jumla",
    val inviteCode: String = "",
    val pinnedNote: String = "",
    val pinnedSlipId: String = "",
    val pinnedSlipTitle: String = "",
    val pinnedSlipOdds: String = "",
    val pinnedSlipCode: String = "",
    val pinnedByName: String = "",
    val memberUids: List<String> = emptyList(),
    val membersCount: Long = 0L,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasMember(uid: String?): Boolean = !uid.isNullOrBlank() && memberUids.contains(uid)
    fun hasPinnedSlip(): Boolean = pinnedSlipId.isNotBlank() && pinnedSlipTitle.isNotBlank()
    fun hasAnyPin(): Boolean = hasPinnedSlip() || pinnedNote.isNotBlank()
    fun shareInviteUrl(): String = if (inviteCode.isNotBlank()) {
        "https://odds24.app/join/$inviteCode"
    } else {
        "https://odds24.app/join/$id"
    }
}

@Keep
@IgnoreExtraProperties
data class DirectoryUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val favoriteTeam: String = "",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FootballNewsPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val title: String = "",
    val league: String = "",
    val summary: String = "",
    val eventType: String = "Habari",
    val imageBase64: String = "",
    val aiGenerated: Boolean = true,
    val visibility: String = "PUBLIC",
    val likedByUserIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun likedBy(uid: String?): Boolean = !uid.isNullOrBlank() && likedByUserIds.contains(uid)
}

@Keep
@IgnoreExtraProperties
data class GroupMessage(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val text: String = "",
    val slipRefId: String = "",
    val slipRefTitle: String = "",
    val messageType: String = "TEXT",
    val audioBase64: String = "",
    val audioDurationSec: Long = 0L,
    val replyToMessageId: String = "",
    val replyToAuthor: String = "",
    val replyToText: String = "",
    val tipTag: String = "",
    val reactionsByUser: Map<String, String> = emptyMap(),
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun isVoiceNote(): Boolean = messageType.equals("VOICE", ignoreCase = true) && audioBase64.isNotBlank()
    fun isSlipMessage(): Boolean = messageType.equals("SLIP", ignoreCase = true) && slipRefId.isNotBlank()
    fun hasReply(): Boolean = replyToAuthor.isNotBlank() && replyToText.isNotBlank()
    fun groupedReactions(): List<Pair<String, Int>> = reactionsByUser.values
        .filter { it.isNotBlank() }
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
        .map { it.key to it.value }
    fun myReaction(uid: String?): String? = if (uid.isNullOrBlank()) null else reactionsByUser[uid]?.takeIf { it.isNotBlank() }
}

@Keep
@IgnoreExtraProperties
data class GroupPoll(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val question: String = "",
    val options: List<String> = emptyList(),
    val votesByUser: Map<String, Long> = emptyMap(),
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun totalVotes(): Int = votesByUser.size
    fun votesFor(optionIndex: Int): Int = votesByUser.values.count { it.toInt() == optionIndex }
    fun myVote(uid: String?): Int? = if (uid.isNullOrBlank()) null else votesByUser[uid]?.toInt()
}

@Keep
@IgnoreExtraProperties
data class LoungeMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val text: String = "",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null
)
