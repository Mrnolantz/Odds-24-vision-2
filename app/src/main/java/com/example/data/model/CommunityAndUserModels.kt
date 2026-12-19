package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class UserRole {
    USER,
    ADMIN
}

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val username: String,
    val displayName: String,
    val email: String,
    val passwordHash: String,
    val role: String = UserRole.USER.name,
    val favoriteTeam: String = "Arsenal FC",
    val bio: String = "Football Never Stops.",
    val joinedDate: String = "Dec 2026",
    val isSuspended: Boolean = false
) {
    fun isAdmin(): Boolean = role == UserRole.ADMIN.name
}

@Entity(tableName = "community_posts")
data class CommunityPostEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val authorId: Int,
    val authorName: String,
    val authorHandle: String,
    val authorRole: String,
    val content: String,
    val leagueTag: String,
    val likedByUserIdsCsv: String = "",
    val commentsCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val createdAgoLabel: String = "Just now"
) {
    fun likedUserIds(): Set<Int> =
        likedByUserIdsCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()

    fun likesCount(): Int = likedUserIds().size

    fun isLikedBy(userId: Int?): Boolean = userId != null && likedUserIds().contains(userId)
}

@Entity(tableName = "post_comments")
data class PostCommentEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val postId: Int,
    val authorId: Int,
    val authorName: String,
    val content: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)
