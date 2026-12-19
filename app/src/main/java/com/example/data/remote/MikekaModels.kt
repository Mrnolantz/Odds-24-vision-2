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
    val memberUids: List<String> = emptyList(),
    val membersCount: Long = 0L,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasMember(uid: String?): Boolean = !uid.isNullOrBlank() && memberUids.contains(uid)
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
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null
)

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
