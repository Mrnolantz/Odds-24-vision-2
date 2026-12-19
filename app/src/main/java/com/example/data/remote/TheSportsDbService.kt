package com.example.data.remote

import com.example.data.model.MatchEntity
import com.example.data.model.StandingEntry
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import kotlin.math.abs

interface TheSportsDbApi {
    @GET("eventsnextleague.php")
    suspend fun getNextLeagueEvents(@Query("id") leagueId: String): SportsDbEventsResponse

    @GET("eventspastleague.php")
    suspend fun getPastLeagueEvents(@Query("id") leagueId: String): SportsDbEventsResponse

    @GET("lookuptable.php")
    suspend fun getLeagueTable(
        @Query("l") leagueId: String,
        @Query("s") season: String = "2024-2025"
    ): SportsDbTableResponse
}

@JsonClass(generateAdapter = true)
data class SportsDbEventsResponse(
    val events: List<SportsDbEventDto>? = null
)

@JsonClass(generateAdapter = true)
data class SportsDbEventDto(
    val idEvent: String? = null,
    val strEvent: String? = null,
    val strLeague: String? = null,
    val strCountry: String? = null,
    val strHomeTeam: String? = null,
    val strAwayTeam: String? = null,
    val strHomeTeamBadge: String? = null,
    val strAwayTeamBadge: String? = null,
    val strLeagueBadge: String? = null,
    val intHomeScore: String? = null,
    val intAwayScore: String? = null,
    val dateEvent: String? = null,
    val strTime: String? = null,
    val strVenue: String? = null,
    val strStatus: String? = null
)

@JsonClass(generateAdapter = true)
data class SportsDbTableResponse(
    val table: List<SportsDbTableRowDto>? = null
)

@JsonClass(generateAdapter = true)
data class SportsDbTableRowDto(
    val idStanding: String? = null,
    val intRank: String? = null,
    val strTeam: String? = null,
    val strTeamBadge: String? = null,
    val intPlayed: String? = null,
    val intWin: String? = null,
    val intDraw: String? = null,
    val intLoss: String? = null,
    val intGoalsFor: String? = null,
    val intGoalsAgainst: String? = null,
    val intGoalDifference: String? = null,
    val intPoints: String? = null,
    val strForm: String? = null
)

data class LeagueTarget(
    val id: String,
    val displayName: String,
    val country: String
)

class TheSportsDbClient {
    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val api: TheSportsDbApi = Retrofit.Builder()
        .baseUrl("https://www.thesportsdb.com/api/v1/json/3/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(TheSportsDbApi::class.java)

    val leagues = listOf(
        LeagueTarget("4328", "Premier League", "England"),
        LeagueTarget("4335", "La Liga", "Spain"),
        LeagueTarget("4332", "Serie A", "Italy"),
        LeagueTarget("4331", "Bundesliga", "Germany"),
        LeagueTarget("4334", "Ligue 1", "France"),
        LeagueTarget("4480", "Champions League", "Europe")
    )

    suspend fun fetchFixturesAndResults(): List<MatchEntity> = coroutineScope {
        val jobs = leagues.flatMap { league ->
            listOf(
                async {
                    runCatching {
                        api.getNextLeagueEvents(league.id).events.orEmpty()
                            .take(6)
                            .mapNotNull { it.toMatchEntity(league, isFinished = false) }
                    }.getOrDefault(emptyList())
                },
                async {
                    runCatching {
                        api.getPastLeagueEvents(league.id).events.orEmpty()
                            .take(6)
                            .mapNotNull { it.toMatchEntity(league, isFinished = true) }
                    }.getOrDefault(emptyList())
                }
            )
        }
        jobs.awaitAll().flatten()
    }

    suspend fun fetchLeagueStandings(leagueName: String): List<StandingEntry> {
        val target = leagues.firstOrNull { it.displayName.equals(leagueName, ignoreCase = true) }
            ?: leagues.first()
        val seasonsToTry = listOf("2026-2027", "2025-2026", "2024-2025")
        for (season in seasonsToTry) {
            val rows = runCatching {
                api.getLeagueTable(target.id, season).table.orEmpty()
            }.getOrDefault(emptyList())
            if (rows.isNotEmpty()) {
                return rows.mapIndexed { idx, row ->
                    StandingEntry(
                        id = row.idStanding ?: "${target.id}_$idx",
                        league = target.displayName,
                        rank = row.intRank?.toIntOrNull() ?: (idx + 1),
                        teamName = row.strTeam?.trim().orEmpty().ifBlank { "Club ${idx + 1}" },
                        badgeUrl = row.strTeamBadge?.trim().orEmpty(),
                        played = row.intPlayed?.toIntOrNull() ?: 0,
                        win = row.intWin?.toIntOrNull() ?: 0,
                        draw = row.intDraw?.toIntOrNull() ?: 0,
                        loss = row.intLoss?.toIntOrNull() ?: 0,
                        goalsFor = row.intGoalsFor?.toIntOrNull() ?: 0,
                        goalsAgainst = row.intGoalsAgainst?.toIntOrNull() ?: 0,
                        goalDiff = row.intGoalDifference?.toIntOrNull() ?: 0,
                        points = row.intPoints?.toIntOrNull() ?: 0,
                        form = row.strForm?.trim().orEmpty()
                    )
                }.sortedBy { it.rank }
            }
        }
        return emptyList()
    }

    private fun SportsDbEventDto.toMatchEntity(
        league: LeagueTarget,
        isFinished: Boolean
    ): MatchEntity? {
        val home = strHomeTeam?.trim().orEmpty()
        val away = strAwayTeam?.trim().orEmpty()
        if (home.isEmpty() || away.isEmpty()) return null

        val numericId = idEvent?.toIntOrNull()?.let { 100_000 + it }
            ?: (100_000 + abs("${league.id}_${home}_${away}_${dateEvent}".hashCode()) % 900_000)

        val homeScore = intHomeScore?.trim()?.toIntOrNull() ?: 0
        val awayScore = intAwayScore?.trim()?.toIntOrNull() ?: 0
        val formattedTime = strTime?.trim()?.take(5)?.ifBlank { "TBD" } ?: "TBD"
        val formattedDate = dateEvent?.trim()?.ifBlank { "Scheduled" } ?: "Scheduled"
        val statusString = if (isFinished || strStatus?.contains("Finished", ignoreCase = true) == true) {
            "FINISHED"
        } else {
            "UPCOMING"
        }

        return MatchEntity(
            id = numericId,
            league = league.displayName,
            leagueCountry = strCountry?.takeIf { it.isNotBlank() } ?: league.country,
            homeTeam = home,
            homeShort = buildShortCode(home),
            awayTeam = away,
            awayShort = buildShortCode(away),
            homeScore = homeScore,
            awayScore = awayScore,
            status = statusString,
            minuteDisplay = if (statusString == "FINISHED") "FT" else formattedTime,
            kickoffDate = formattedDate,
            kickoffTime = formattedTime,
            venue = strVenue?.takeIf { it.isNotBlank() } ?: "${league.displayName} Arena",
            isFeatured = league.id == "4328" || league.id == "4480",
            isSimulatedData = false,
            homeColorHex = pickColorForTeam(home),
            awayColorHex = pickColorForTeam(away),
            homeBadgeUrl = strHomeTeamBadge?.trim().orEmpty(),
            awayBadgeUrl = strAwayTeamBadge?.trim().orEmpty(),
            leagueBadgeUrl = strLeagueBadge?.trim().orEmpty(),
            possessionHome = 50,
            shotsHome = 0,
            shotsAway = 0,
            shotsOnTargetHome = 0,
            shotsOnTargetAway = 0,
            cornersHome = 0,
            cornersAway = 0,
            xGHome = "—",
            xGAway = "—",
            eventsSummary = ""
        )
    }

    private fun buildShortCode(team: String): String {
        val words = team.split(" ").filter { it.length > 1 }
        return when {
            words.size >= 2 -> (words[0].take(2) + words[1].take(1)).uppercase()
            else -> team.take(3).uppercase()
        }
    }

    private fun pickColorForTeam(team: String): Long {
        val palette = listOf(
            0xFF10B981L,
            0xFF38BDF8L,
            0xFFEF4444L,
            0xFF3B82F6L,
            0xFFF59E0BL,
            0xFFE11D48L,
            0xFFA855F7L
        )
        return palette[abs(team.hashCode()) % palette.size]
    }
}
