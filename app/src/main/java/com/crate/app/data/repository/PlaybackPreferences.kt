package com.crate.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "crate_playback_prefs")

data class LastPlaybackState(
    val songId: Long,
    val positionMs: Long
)

class PlaybackPreferences(private val context: Context) {
    private object Keys {
        val LAST_SONG_ID = longPreferencesKey("last_song_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
    }

    val lastPlaybackState: Flow<LastPlaybackState?> = context.dataStore.data.map { prefs ->
        val songId = prefs[Keys.LAST_SONG_ID] ?: return@map null
        val positionMs = prefs[Keys.LAST_POSITION_MS] ?: 0L
        LastPlaybackState(songId = songId, positionMs = positionMs)
    }

    suspend fun savePlaybackState(songId: Long, positionMs: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SONG_ID] = songId
            prefs[Keys.LAST_POSITION_MS] = positionMs.coerceAtLeast(0L)
        }
    }

    suspend fun clearPlaybackState() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.LAST_SONG_ID)
            prefs.remove(Keys.LAST_POSITION_MS)
        }
    }
}
