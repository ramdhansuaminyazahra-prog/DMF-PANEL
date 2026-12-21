package com.dancemusick.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "dance_musick")

class PreferencesStore(private val context: Context) {
    private val apiKeyPref = stringPreferencesKey("youtube_api_key")
    private val favoritesPref = stringPreferencesKey("favorite_tracks")
    private val gson = Gson()

    val apiKey: Flow<String> = context.dataStore.data.map { it[apiKeyPref].orEmpty() }

    /** Keep full metadata so favorites from live search remain visible after the current song changes. */
    val favoriteTracks: Flow<List<Track>> = context.dataStore.data.map { preferences ->
        runCatching {
            gson.fromJson(preferences[favoritesPref].orEmpty(), Array<Track>::class.java)?.toList().orEmpty()
        }.getOrDefault(emptyList())
    }

    suspend fun setApiKey(value: String) {
        context.dataStore.edit { it[apiKeyPref] = value.trim() }
    }

    suspend fun toggleFavorite(track: Track) {
        context.dataStore.edit { preferences ->
            val current = runCatching {
                gson.fromJson(preferences[favoritesPref].orEmpty(), Array<Track>::class.java)?.toList().orEmpty()
            }.getOrDefault(emptyList())
            val updated = if (current.any { it.id == track.id }) {
                current.filterNot { it.id == track.id }
            } else {
                current + track
            }
            preferences[favoritesPref] = gson.toJson(updated)
        }
    }
}
