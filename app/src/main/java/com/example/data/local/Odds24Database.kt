package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.CommunityPostEntity
import com.example.data.model.MatchEntity
import com.example.data.model.NewsUpdateEntity
import com.example.data.model.PostCommentEntity
import com.example.data.model.PredictionEntity
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.data.remote.DemoFootballDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.security.MessageDigest

@Database(
    entities = [
        MatchEntity::class,
        PredictionEntity::class,
        NewsUpdateEntity::class,
        UserEntity::class,
        CommunityPostEntity::class,
        PostCommentEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class Odds24Database : RoomDatabase() {
    abstract fun matchDao(): MatchDao
    abstract fun predictionDao(): PredictionDao
    abstract fun newsDao(): NewsDao
    abstract fun userDao(): UserDao
    abstract fun communityDao(): CommunityDao

    companion object {
        @Volatile
        private var INSTANCE: Odds24Database? = null

        fun hashPassword(raw: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun getInstance(context: Context): Odds24Database {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    Odds24Database::class.java,
                    "odds24_database.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .addCallback(SeedCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class SeedCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        seedDatabase(database)
                    }
                }
            }
        }

        suspend fun seedDatabase(database: Odds24Database) {
            val now = System.currentTimeMillis()
            database.matchDao().insertAll(DemoFootballDataSource.initialMatches())
            database.predictionDao().insertAll(DemoFootballDataSource.initialPredictions())
            database.newsDao().insertAll(DemoFootballDataSource.initialNews())

            val demoUsers = listOf(
                UserEntity(
                    id = 1,
                    username = "admin24",
                    displayName = "Marcus Vance",
                    email = "admin@odds24.app",
                    passwordHash = hashPassword("admin123"),
                    role = UserRole.ADMIN.name,
                    favoriteTeam = "Arsenal",
                    bio = "ODDS 24 Chief Analyst & Platform Moderator",
                    joinedDate = "Jan 2026"
                ),
                UserEntity(
                    id = 2,
                    username = "pitchpulse",
                    displayName = "Elena Rostova",
                    email = "elena@odds24.app",
                    passwordHash = hashPassword("demo123"),
                    role = UserRole.USER.name,
                    favoriteTeam = "Real Madrid",
                    bio = "xG tracker & Champions League tactical nerd",
                    joinedDate = "Mar 2026"
                ),
                UserEntity(
                    id = 3,
                    username = "klopp_legacy",
                    displayName = "David Okafor",
                    email = "david@odds24.app",
                    passwordHash = hashPassword("demo123"),
                    role = UserRole.USER.name,
                    favoriteTeam = "Liverpool",
                    bio = "Anfield season ticket holder. Football Never Stops!",
                    joinedDate = "May 2026"
                )
            )
            database.userDao().insertAll(demoUsers)

            val starterPosts = listOf(
                CommunityPostEntity(
                    id = 1,
                    authorId = 2,
                    authorName = "Elena Rostova",
                    authorHandle = "@pitchpulse",
                    authorRole = UserRole.USER.name,
                    content = "That Arsenal vs Man City midfield battle is unreal. Odegaard finding half-spaces every single transition—who takes the 3 points before FT?",
                    leagueTag = "Premier League",
                    likedByUserIdsCsv = "1,3",
                    commentsCount = 2,
                    createdAtMillis = now - 1_800_000L,
                    createdAgoLabel = "30m ago"
                ),
                CommunityPostEntity(
                    id = 2,
                    authorId = 3,
                    authorName = "David Okafor",
                    authorHandle = "@klopp_legacy",
                    authorRole = UserRole.USER.name,
                    content = "Backed Liverpool Win & Over 2.5 in tomorrow's clash against Chelsea. Anfield under floodlights hits different.",
                    leagueTag = "Predictions",
                    likedByUserIdsCsv = "1,2",
                    commentsCount = 1,
                    createdAtMillis = now - 5_400_000L,
                    createdAgoLabel = "1h ago"
                ),
                CommunityPostEntity(
                    id = 3,
                    authorId = 1,
                    authorName = "Marcus Vance",
                    authorHandle = "@admin24",
                    authorRole = UserRole.ADMIN.name,
                    content = "Welcome to ODDS 24 Club Hub! Drop your weekend matchday picks, tactical reads, and live reactions below.",
                    leagueTag = "ODDS 24 Official",
                    likedByUserIdsCsv = "2,3",
                    commentsCount = 1,
                    createdAtMillis = now - 10_800_000L,
                    createdAgoLabel = "3h ago"
                )
            )
            database.communityDao().insertPosts(starterPosts)

            val starterComments = listOf(
                PostCommentEntity(
                    id = 1,
                    postId = 1,
                    authorId = 3,
                    authorName = "David Okafor",
                    content = "2-2 at 74' feels like a classic stoppage-time winner coming!",
                    createdAtMillis = now - 1_200_000L
                ),
                PostCommentEntity(
                    id = 2,
                    postId = 1,
                    authorId = 1,
                    authorName = "Marcus Vance",
                    content = "Saka vs Foden duel has been top class today.",
                    createdAtMillis = now - 900_000L
                ),
                PostCommentEntity(
                    id = 3,
                    postId = 2,
                    authorId = 2,
                    authorName = "Elena Rostova",
                    content = "Agreed! Over 2.5 looks super solid with both attacks in form.",
                    createdAtMillis = now - 3_600_000L
                ),
                PostCommentEntity(
                    id = 4,
                    postId = 3,
                    authorId = 2,
                    authorName = "Elena Rostova",
                    content = "Glad to be here! Love the dark bubble UI.",
                    createdAtMillis = now - 7_200_000L
                )
            )
            database.communityDao().insertComments(starterComments)
        }
    }
}
