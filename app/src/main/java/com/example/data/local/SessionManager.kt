package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.LocalUserPick
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "odds24_prefs")

class SessionManager(private val context: Context) {
    private object Keys {
        val LOGGED_IN_USER_ID = intPreferencesKey("logged_in_user_id")
        val AUTO_LIVE_TICKER = booleanPreferencesKey("auto_live_ticker")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val FAVORITE_TEAMS = stringSetPreferencesKey("favorite_teams")
        val LOCAL_DISPLAY_NAME = stringPreferencesKey("local_display_name")
        val LOCAL_BIO = stringPreferencesKey("local_bio")
        val LOCAL_USER_PICKS = stringPreferencesKey("local_user_picks")
    }

    val loggedInUserId: Flow<Int?> = context.dataStore.data.map { prefs ->
        val id = prefs[Keys.LOGGED_IN_USER_ID] ?: -1
        if (id > 0) id else null
    }

    val autoLiveTicker: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.AUTO_LIVE_TICKER] ?: true
    }

    val appLanguage: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.APP_LANGUAGE] ?: "EN"
    }

    val favoriteTeams: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.FAVORITE_TEAMS] ?: setOf("Arsenal", "Real Madrid")
    }

    val localDisplayName: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.LOCAL_DISPLAY_NAME] ?: "ODDS 24 Fan"
    }

    val localBio: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.LOCAL_BIO] ?: "Football Never Stops"
    }

    val localUserPicks: Flow<List<LocalUserPick>> = context.dataStore.data.map { prefs ->
        parsePicks(prefs[Keys.LOCAL_USER_PICKS])
    }

    suspend fun setLoggedInUserId(userId: Int?) {
        context.dataStore.edit { prefs ->
            if (userId == null) {
                prefs.remove(Keys.LOGGED_IN_USER_ID)
            } else {
                prefs[Keys.LOGGED_IN_USER_ID] = userId
            }
        }
    }

    suspend fun setAutoLiveTicker(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_LIVE_TICKER] = enabled
        }
    }

    suspend fun setAppLanguage(languageCode: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = if (languageCode == "SW") "SW" else "EN"
        }
    }

    suspend fun setLocalProfile(displayName: String, bio: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LOCAL_DISPLAY_NAME] = displayName.trim().ifBlank { "ODDS 24 Fan" }.take(60)
            prefs[Keys.LOCAL_BIO] = bio.trim().ifBlank { "Football Never Stops" }.take(240)
        }
    }

    suspend fun saveLocalUserPick(pick: LocalUserPick) {
        context.dataStore.edit { prefs ->
            val list = parsePicks(prefs[Keys.LOCAL_USER_PICKS])
                .filterNot { it.matchId == pick.matchId }
                .toMutableList()
            list.add(0, pick)
            prefs[Keys.LOCAL_USER_PICKS] = serializePicks(list.take(100))
        }
    }

    suspend fun toggleFavoriteTeam(teamName: String) {
        val clean = teamName.trim()
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.FAVORITE_TEAMS] ?: setOf("Arsenal", "Real Madrid")).toMutableSet()
            if (current.any { it.equals(clean, ignoreCase = true) }) {
                current.removeAll { it.equals(clean, ignoreCase = true) }
            } else if (current.size < 20) {
                current.add(clean)
            }
            prefs[Keys.FAVORITE_TEAMS] = current
        }
    }

    suspend fun replaceFavoriteTeams(teams: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FAVORITE_TEAMS] = teams.take(20).toSet()
        }
    }

    private fun parsePicks(raw: String?): List<LocalUserPick> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        LocalUserPick(
                            matchId = obj.optInt("matchId"),
                            league = obj.optString("league", "Football"),
                            homeTeam = obj.optString("homeTeam", "Home"),
                            awayTeam = obj.optString("awayTeam", "Away"),
                            pick = obj.optString("pick", "HOME"),
                            predictedHomeScore = obj.optInt("predictedHomeScore", 1),
                            predictedAwayScore = obj.optInt("predictedAwayScore", 0),
                            status = obj.optString("status", "PENDING"),
                            updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.updatedAtMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializePicks(picks: List<LocalUserPick>): String {
        val arr = JSONArray()
        picks.forEach { p ->
            arr.put(
                JSONObject()
                    .put("matchId", p.matchId)
                    .put("league", p.league)
                    .put("homeTeam", p.homeTeam)
                    .put("awayTeam", p.awayTeam)
                    .put("pick", p.pick)
                    .put("predictedHomeScore", p.predictedHomeScore)
                    .put("predictedAwayScore", p.predictedAwayScore)
                    .put("status", p.status)
                    .put("updatedAtMillis", p.updatedAtMillis)
            )
        }
        return arr.toString()
    }
}
