package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MatchStatus {
    LIVE,
    UPCOMING,
    FINISHED
}

data class MatchEvent(
    val minute: String,
    val teamSide: String, // "HOME" or "AWAY"
    val type: String,     // "GOAL", "YELLOW", "RED", "SUB"
    val player: String,
    val detail: String
)

data class MatchStats(
    val possessionHome: Int = 50,
    val shotsHome: Int = 0,
    val shotsAway: Int = 0,
    val shotsOnTargetHome: Int = 0,
    val shotsOnTargetAway: Int = 0,
    val cornersHome: Int = 0,
    val cornersAway: Int = 0,
    val xGHome: String = "0.00",
    val xGAway: String = "0.00"
)

data class StandingEntry(
    val id: String,
    val league: String,
    val rank: Int,
    val teamName: String,
    val badgeUrl: String = "",
    val played: Int,
    val win: Int,
    val draw: Int,
    val loss: Int,
    val goalsFor: Int,
    val goalsAgainst: Int,
    val goalDiff: Int,
    val points: Int,
    val form: String = ""
)

data class LocalUserPick(
    val matchId: Int,
    val league: String,
    val homeTeam: String,
    val awayTeam: String,
    val pick: String, // "HOME", "DRAW", "AWAY"
    val predictedHomeScore: Int,
    val predictedAwayScore: Int,
    val status: String = "PENDING",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class LocalLeaderboardEntry(
    val id: String,
    val displayName: String,
    val favoriteTeam: String,
    val points: Int,
    val predictionsCount: Int,
    val isCurrentUser: Boolean = false
)

@Entity(tableName = "matches")
data class MatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val league: String,
    val leagueCountry: String,
    val homeTeam: String,
    val homeShort: String,
    val awayTeam: String,
    val awayShort: String,
    val homeScore: Int,
    val awayScore: Int,
    val status: String, // LIVE, UPCOMING, FINISHED
    val minuteDisplay: String,
    val kickoffDate: String,
    val kickoffTime: String,
    val venue: String,
    val isFeatured: Boolean = false,
    val isSimulatedData: Boolean = true,
    val homeColorHex: Long = 0xFF10B981,
    val awayColorHex: Long = 0xFF38BDF8,
    val homeBadgeUrl: String = "",
    val awayBadgeUrl: String = "",
    val leagueBadgeUrl: String = "",
    val possessionHome: Int = 52,
    val shotsHome: Int = 8,
    val shotsAway: Int = 6,
    val shotsOnTargetHome: Int = 4,
    val shotsOnTargetAway: Int = 2,
    val cornersHome: Int = 5,
    val cornersAway: Int = 3,
    val xGHome: String = "1.42",
    val xGAway: String = "0.88",
    val eventsSummary: String = "" // Pipe-delimited lightweight event log for Room simplicity
) {
    fun matchStatusEnum(): MatchStatus =
        MatchStatus.entries.firstOrNull { it.name == status } ?: MatchStatus.UPCOMING

    fun parsedEvents(): List<MatchEvent> {
        if (eventsSummary.isBlank()) return emptyList()
        return eventsSummary.split(";;").mapNotNull { raw ->
            val parts = raw.split("|")
            if (parts.size >= 5) {
                MatchEvent(
                    minute = parts[0],
                    teamSide = parts[1],
                    type = parts[2],
                    player = parts[3],
                    detail = parts[4]
                )
            } else null
        }
    }

    fun toStats(): MatchStats = MatchStats(
        possessionHome = possessionHome,
        shotsHome = shotsHome,
        shotsAway = shotsAway,
        shotsOnTargetHome = shotsOnTargetHome,
        shotsOnTargetAway = shotsOnTargetAway,
        cornersHome = cornersHome,
        cornersAway = cornersAway,
        xGHome = xGHome,
        xGAway = xGAway
    )
}

@Entity(tableName = "predictions")
data class PredictionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val matchId: Int = 0,
    val league: String,
    val homeTeam: String,
    val awayTeam: String,
    val kickoffLabel: String,
    val pickedOutcome: String,
    val confidencePercent: Int,
    val oddsHome: String,
    val oddsDraw: String,
    val oddsAway: String,
    val analysisSummary: String,
    val keyFactors: String, // ";;"-separated tactical bullet points
    val statusLabel: String = "ACTIVE", // ACTIVE, WON, PENDING
    val isSimulatedData: Boolean = true
) {
    fun parsedFactors(): List<String> =
        if (keyFactors.isBlank()) emptyList() else keyFactors.split(";;").filter { it.isNotBlank() }
}

@Entity(tableName = "news_updates")
data class NewsUpdateEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val category: String,
    val summary: String,
    val publishedAgo: String,
    val leagueTag: String,
    val isSimulatedData: Boolean = true
)
