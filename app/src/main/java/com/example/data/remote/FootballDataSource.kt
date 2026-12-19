package com.example.data.remote

import com.example.data.model.MatchEntity
import com.example.data.model.NewsUpdateEntity
import com.example.data.model.PredictionEntity
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * Future-ready Retrofit API contract for live football data providers (e.g., football-data.org / API-Football).
 * Swap [DemoFootballDataSource] with a Retrofit-backed [RemoteFootballDataSource] implementation
 * without changing ViewModels or UI layers.
 */
interface FootballApiService {
    @GET("v4/matches")
    suspend fun getMatches(): RemoteMatchListResponse

    @GET("v4/matches/{id}")
    suspend fun getMatchDetail(@Path("id") matchId: Int): RemoteMatchDto
}

@JsonClass(generateAdapter = true)
data class RemoteMatchListResponse(
    val count: Int = 0,
    val matches: List<RemoteMatchDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class RemoteMatchDto(
    val id: Int,
    val competitionName: String,
    val status: String,
    val homeTeamName: String,
    val awayTeamName: String,
    val homeScore: Int?,
    val awayScore: Int?,
    val utcDate: String
)

data class SeedBundle(
    val matches: List<MatchEntity>,
    val predictions: List<PredictionEntity>,
    val newsUpdates: List<NewsUpdateEntity>
)

interface FootballDataSource {
    val isSimulatedMode: Boolean
    val providerLabel: String
    suspend fun fetchInitialBundle(): SeedBundle
    suspend fun fetchRefreshedMatches(currentMatches: List<MatchEntity>): List<MatchEntity>
}

class DemoFootballDataSource : FootballDataSource {
    override val isSimulatedMode: Boolean = true
    override val providerLabel: String = "Simulated Demo Feed • API-Ready Architecture"

    override suspend fun fetchInitialBundle(): SeedBundle {
        return SeedBundle(
            matches = initialMatches(),
            predictions = initialPredictions(),
            newsUpdates = initialNews()
        )
    }

    override suspend fun fetchRefreshedMatches(currentMatches: List<MatchEntity>): List<MatchEntity> {
        return currentMatches.map { match ->
            if (match.status == "LIVE") {
                val currentMin = match.minuteDisplay.filter { it.isDigit() }.toIntOrNull() ?: 60
                val nextMin = (currentMin + 1).coerceAtMost(90)
                match.copy(minuteDisplay = "$nextMin'")
            } else {
                match
            }
        }
    }

    companion object {
        fun initialMatches(): List<MatchEntity> = listOf(
            // LIVE MATCHES
            MatchEntity(
                id = 1,
                league = "Premier League",
                leagueCountry = "England",
                homeTeam = "Arsenal",
                homeShort = "ARS",
                awayTeam = "Manchester City",
                awayShort = "MCI",
                homeScore = 2,
                awayScore = 2,
                status = "LIVE",
                minuteDisplay = "74'",
                kickoffDate = "Today",
                kickoffTime = "LIVE",
                venue = "Emirates Stadium",
                isFeatured = true,
                isSimulatedData = true,
                homeColorHex = 0xFFEF4444,
                awayColorHex = 0xFF38BDF8,
                possessionHome = 54,
                shotsHome = 13,
                shotsAway = 11,
                shotsOnTargetHome = 6,
                shotsOnTargetAway = 5,
                cornersHome = 7,
                cornersAway = 4,
                xGHome = "2.14",
                xGAway = "1.87",
                eventsSummary = "18'|HOME|GOAL|Bukayo Saka|Curled top corner from right edge;;34'|AWAY|GOAL|Erling Haaland|First-time volley inside 6-yard box;;52'|HOME|GOAL|Martin Odegaard|Low driven strike off post;;67'|AWAY|GOAL|Phil Foden|Direct free-kick;;71'|HOME|YELLOW|Declan Rice|Tactical foul"
            ),
            MatchEntity(
                id = 2,
                league = "Champions League",
                leagueCountry = "Europe",
                homeTeam = "Real Madrid",
                homeShort = "RMA",
                awayTeam = "Bayern Munich",
                awayShort = "BAY",
                homeScore = 3,
                awayScore = 1,
                status = "LIVE",
                minuteDisplay = "81'",
                kickoffDate = "Today",
                kickoffTime = "LIVE",
                venue = "Santiago Bernabeu",
                isFeatured = true,
                isSimulatedData = true,
                homeColorHex = 0xFFF8FAFC,
                awayColorHex = 0xFFDC2626,
                possessionHome = 49,
                shotsHome = 16,
                shotsAway = 12,
                shotsOnTargetHome = 8,
                shotsOnTargetAway = 4,
                cornersHome = 6,
                cornersAway = 7,
                xGHome = "2.65",
                xGAway = "1.31",
                eventsSummary = "12'|AWAY|GOAL|Harry Kane|Header from corner;;41'|HOME|GOAL|Vinicius Jr|Counter-attack solo run;;63'|HOME|GOAL|Jude Bellingham|Late box arrival;;79'|HOME|GOAL|Kylian Mbappe|Clinical bottom corner finish"
            ),
            MatchEntity(
                id = 3,
                league = "Serie A",
                leagueCountry = "Italy",
                homeTeam = "Inter Milan",
                homeShort = "INT",
                awayTeam = "AC Milan",
                awayShort = "MIL",
                homeScore = 1,
                awayScore = 0,
                status = "LIVE",
                minuteDisplay = "58'",
                kickoffDate = "Today",
                kickoffTime = "LIVE",
                venue = "San Siro",
                isFeatured = false,
                isSimulatedData = true,
                homeColorHex = 0xFF2563EB,
                awayColorHex = 0xFFDC2626,
                possessionHome = 57,
                shotsHome = 10,
                shotsAway = 6,
                shotsOnTargetHome = 5,
                shotsOnTargetAway = 1,
                cornersHome = 5,
                cornersAway = 2,
                xGHome = "1.52",
                xGAway = "0.64",
                eventsSummary = "29'|HOME|GOAL|Lautaro Martinez|Near-post flick from Dimarco cross;;44'|AWAY|YELLOW|Theo Hernandez|Dissent"
            ),
            MatchEntity(
                id = 4,
                league = "La Liga",
                leagueCountry = "Spain",
                homeTeam = "FC Barcelona",
                homeShort = "BAR",
                awayTeam = "Atletico Madrid",
                awayShort = "ATM",
                homeScore = 2,
                awayScore = 1,
                status = "LIVE",
                minuteDisplay = "64'",
                kickoffDate = "Today",
                kickoffTime = "LIVE",
                venue = "Estadi Olimpic",
                isFeatured = false,
                isSimulatedData = true,
                homeColorHex = 0xFF3B82F6,
                awayColorHex = 0xFFE11D48,
                possessionHome = 66,
                shotsHome = 14,
                shotsAway = 7,
                shotsOnTargetHome = 6,
                shotsOnTargetAway = 3,
                cornersHome = 8,
                cornersAway = 2,
                xGHome = "2.05",
                xGAway = "0.94",
                eventsSummary = "19'|HOME|GOAL|Lamine Yamal|Finesse shot from right flank;;38'|AWAY|GOAL|Antoine Griezmann|Tap-in on rebound;;56'|HOME|GOAL|Raphinha|Inside box low finish"
            ),

            // UPCOMING FIXTURES
            MatchEntity(
                id = 5,
                league = "Premier League",
                leagueCountry = "England",
                homeTeam = "Liverpool",
                homeShort = "LIV",
                awayTeam = "Chelsea",
                awayShort = "CHE",
                homeScore = 0,
                awayScore = 0,
                status = "UPCOMING",
                minuteDisplay = "19:45",
                kickoffDate = "Tomorrow",
                kickoffTime = "19:45",
                venue = "Anfield",
                isFeatured = true,
                isSimulatedData = true,
                homeColorHex = 0xFFDC2626,
                awayColorHex = 0xFF2563EB,
                possessionHome = 50,
                shotsHome = 0,
                shotsAway = 0,
                shotsOnTargetHome = 0,
                shotsOnTargetAway = 0,
                cornersHome = 0,
                cornersAway = 0,
                xGHome = "0.00",
                xGAway = "0.00",
                eventsSummary = ""
            ),
            MatchEntity(
                id = 6,
                league = "Bundesliga",
                leagueCountry = "Germany",
                homeTeam = "Bayer Leverkusen",
                homeShort = "B04",
                awayTeam = "Borussia Dortmund",
                awayShort = "BVB",
                homeScore = 0,
                awayScore = 0,
                status = "UPCOMING",
                minuteDisplay = "17:30",
                kickoffDate = "Sat, Dec 19",
                kickoffTime = "17:30",
                venue = "BayArena",
                isFeatured = false,
                isSimulatedData = true,
                homeColorHex = 0xFFEF4444,
                awayColorHex = 0xFFFACC15,
                possessionHome = 50,
                shotsHome = 0,
                shotsAway = 0,
                shotsOnTargetHome = 0,
                shotsOnTargetAway = 0,
                cornersHome = 0,
                cornersAway = 0,
                xGHome = "0.00",
                xGAway = "0.00",
                eventsSummary = ""
            ),
            MatchEntity(
                id = 7,
                league = "Ligue 1",
                leagueCountry = "France",
                homeTeam = "Paris Saint-Germain",
                homeShort = "PSG",
                awayTeam = "Olympique Marseille",
                awayShort = "OM",
                homeScore = 0,
                awayScore = 0,
                status = "UPCOMING",
                minuteDisplay = "20:00",
                kickoffDate = "Sun, Dec 20",
                kickoffTime = "20:00",
                venue = "Parc des Princes",
                isFeatured = false,
                isSimulatedData = true,
                homeColorHex = 0xFF1D4ED8,
                awayColorHex = 0xFF38BDF8,
                possessionHome = 50,
                shotsHome = 0,
                shotsAway = 0,
                shotsOnTargetHome = 0,
                shotsOnTargetAway = 0,
                cornersHome = 0,
                cornersAway = 0,
                xGHome = "0.00",
                xGAway = "0.00",
                eventsSummary = ""
            ),
            MatchEntity(
                id = 8,
                league = "Champions League",
                leagueCountry = "Europe",
                homeTeam = "Juventus",
                homeShort = "JUV",
                awayTeam = "Benfica",
                awayShort = "SLB",
                homeScore = 0,
                awayScore = 0,
                status = "UPCOMING",
                minuteDisplay = "20:00",
                kickoffDate = "Tue, Dec 22",
                kickoffTime = "20:00",
                venue = "Allianz Stadium",
                isFeatured = false,
                isSimulatedData = true,
                homeColorHex = 0xFFE2E8F0,
                awayColorHex = 0xFFEF4444,
                possessionHome = 50,
                shotsHome = 0,
                shotsAway = 0,
                shotsOnTargetHome = 0,
                shotsOnTargetAway = 0,
                cornersHome = 0,
                cornersAway = 0,
                xGHome = "0.00",
                xGAway = "0.00",
                eventsSummary = ""
            ),

            // COMPLETED RESULTS
            MatchEntity(
                id = 9,
                league = "Premier League",
                leagueCountry = "England",
                homeTeam = "Tottenham",
                homeShort = "TOT",
                awayTeam = "Newcastle",
                awayShort = "NEW",
                homeScore = 3,
                awayScore = 2,
                status = "FINISHED",
                minuteDisplay = "FT",
                kickoffDate = "Yesterday",
                kickoffTime = "20:00",
                venue = "Tottenham Hotspur Stadium",
                isFeatured = false,
                isSimulatedData = true,
                homeColorHex = 0xFFF8FAFC,
                awayColorHex = 0xFF64748B,
                possessionHome = 59,
                shotsHome = 17,
                shotsAway = 11,
                shotsOnTargetHome = 8,
                shotsOnTargetAway = 5,
                cornersHome = 9,
                cornersAway = 4,
                xGHome = "2.78",
                xGAway = "1.65",
                eventsSummary = "14'|HOME|GOAL|Son Heung-min|Back-post tap in;;31'|AWAY|GOAL|Alexander Isak|Breakaway finish;;55'|HOME|GOAL|Dejan Kulusevski|Curled left-foot effort;;72'|AWAY|GOAL|Anthony Gordon|Penalty kick;;88'|HOME|GOAL|Dominic Solanke|Stoppage-time header"
            ),
            MatchEntity(
                id = 10,
                league = "La Liga",
                leagueCountry = "Spain",
                homeTeam = "Real Sociedad",
                homeShort = "RSO",
                awayTeam = "Sevilla",
                awayShort = "SEV",
                homeScore = 2,
                awayScore = 0,
                status = "FINISHED",
                minuteDisplay = "FT",
                kickoffDate = "Yesterday",
                kickoffTime = "18:30",
                venue = "Reale Arena",
                isFeatured = false,
                isSimulatedData = true,
                homeColorHex = 0xFF0EA5E9,
                awayColorHex = 0xFFEF4444,
                possessionHome = 61,
                shotsHome = 14,
                shotsAway = 5,
                shotsOnTargetHome = 6,
                shotsOnTargetAway = 1,
                cornersHome = 7,
                cornersAway = 3,
                xGHome = "1.95",
                xGAway = "0.42",
                eventsSummary = "24'|HOME|GOAL|Mikel Oyarzabal|Penalty kick;;77'|HOME|GOAL|Takefusa Kubo|Cut inside top corner"
            ),
            MatchEntity(
                id = 11,
                league = "Bundesliga",
                leagueCountry = "Germany",
                homeTeam = "RB Leipzig",
                homeShort = "RBL",
                awayTeam = "VfB Stuttgart",
                awayShort = "VFB",
                homeScore = 1,
                awayScore = 1,
                status = "FINISHED",
                minuteDisplay = "FT",
                kickoffDate = "Dec 15",
                kickoffTime = "19:30",
                venue = "Red Bull Arena",
                isFeatured = false,
                isSimulatedData = true,
                homeColorHex = 0xFFE11D48,
                awayColorHex = 0xFFF8FAFC,
                possessionHome = 48,
                shotsHome = 11,
                shotsAway = 13,
                shotsOnTargetHome = 4,
                shotsOnTargetAway = 5,
                cornersHome = 4,
                cornersAway = 6,
                xGHome = "1.34",
                xGAway = "1.48",
                eventsSummary = "39'|HOME|GOAL|Benjamin Sesko|Powerful header;;69'|AWAY|GOAL|Deniz Undav|Quick one-two finish"
            )
        )

        fun initialPredictions(): List<PredictionEntity> = listOf(
            PredictionEntity(
                id = 1,
                matchId = 5,
                league = "Premier League",
                homeTeam = "Liverpool",
                awayTeam = "Chelsea",
                kickoffLabel = "Tomorrow • 19:45",
                pickedOutcome = "Liverpool Win & Over 2.5 Goals",
                confidencePercent = 78,
                oddsHome = "1.72",
                oddsDraw = "4.10",
                oddsAway = "4.35",
                analysisSummary = "Liverpool's Anfield pressing intensity meets Chelsea's high-tempo transition attack. Expect open spaces down the wide channels with strong second-half goal volume.",
                keyFactors = "Liverpool unbeaten in last 11 home league outings;;Chelsea created 2.1 xG per away match over last 5 games;;Both teams scored in 4 of the last 5 head-to-head fixtures",
                statusLabel = "ACTIVE",
                isSimulatedData = true
            ),
            PredictionEntity(
                id = 2,
                matchId = 6,
                league = "Bundesliga",
                homeTeam = "Bayer Leverkusen",
                awayTeam = "Borussia Dortmund",
                kickoffLabel = "Sat, Dec 19 • 17:30",
                pickedOutcome = "Both Teams To Score (BTTS - Yes)",
                confidencePercent = 84,
                oddsHome = "1.85",
                oddsDraw = "3.90",
                oddsAway = "3.75",
                analysisSummary = "Two vertical Bundesliga sides with aggressive wing-backs. High expected shot volume from inside the penalty area favors goals at both ends.",
                keyFactors = "Leverkusen averaging 2.4 goals per home fixture;;Dortmund scored in 9 consecutive competitive matches;;High tempo transitions likely after minute 60",
                statusLabel = "ACTIVE",
                isSimulatedData = true
            ),
            PredictionEntity(
                id = 3,
                matchId = 7,
                league = "Ligue 1",
                homeTeam = "Paris Saint-Germain",
                awayTeam = "Olympique Marseille",
                kickoffLabel = "Sun, Dec 20 • 20:00",
                pickedOutcome = "PSG -1.0 Asian Handicap",
                confidencePercent = 74,
                oddsHome = "1.54",
                oddsDraw = "4.50",
                oddsAway = "5.40",
                analysisSummary = "Le Classique under the lights at Parc des Princes. PSG's midfield ball retention should pin Marseille deep and generate sustained set-piece pressure.",
                keyFactors = "PSG hold 64% average home possession;;Marseille missing key central defender through suspension;;PSG won last 4 home Classique meetings",
                statusLabel = "ACTIVE",
                isSimulatedData = true
            ),
            PredictionEntity(
                id = 4,
                matchId = 9,
                league = "Premier League",
                homeTeam = "Tottenham",
                awayTeam = "Newcastle",
                kickoffLabel = "Yesterday • FT 3-2",
                pickedOutcome = "Over 3.5 Total Goals",
                confidencePercent = 81,
                oddsHome = "2.05",
                oddsDraw = "3.80",
                oddsAway = "3.20",
                analysisSummary = "High defensive lines on both sides created constant 1v1 transitions, cashing the Over 3.5 line in the 88th minute.",
                keyFactors = "Combined 4.43 xG generated;;28 total shots recorded;;Late winner sealed 5-goal thriller",
                statusLabel = "WON",
                isSimulatedData = true
            )
        )

        fun initialNews(): List<NewsUpdateEntity> = listOf(
            NewsUpdateEntity(
                id = 1,
                title = "Title Race Drama: Emirates Clash Produces Four-Goal Thriller",
                category = "MATCH PULSE",
                summary = "Arsenal and Manchester City trade tactical punches in an electric simulated Premier League showcase as both midfields push tempo past 70 minutes.",
                publishedAgo = "12m ago",
                leagueTag = "Premier League",
                isSimulatedData = true
            ),
            NewsUpdateEntity(
                id = 2,
                title = "Bernabeu Nights: Real Madrid Surge Ahead in European Heavyweight Duel",
                category = "UCL SPOTLIGHT",
                summary = "Lightning counter-attacks from Vinicius Jr and Jude Bellingham shift momentum decisively in the second half.",
                publishedAgo = "28m ago",
                leagueTag = "Champions League",
                isSimulatedData = true
            ),
            NewsUpdateEntity(
                id = 3,
                title = "Weekend Value Watch: Bundesliga xG Trends Favor Leverkusen & Dortmund",
                category = "ANALYTICS",
                summary = "Pre-match shot quality models highlight high-probability BTTS spots ahead of Saturday's BayArena showdown.",
                publishedAgo = "1h ago",
                leagueTag = "Bundesliga",
                isSimulatedData = true
            )
        )
    }
}
