package com.crate.app.data.repository

import com.crate.app.data.db.CrateDao
import com.crate.app.data.db.PlaylistEntity
import com.crate.app.data.db.PlaylistSongEntity
import com.crate.app.data.db.SongEntity
import com.crate.app.data.discovery.AudioDiscoveryManager
import com.crate.app.data.discovery.DiscoveredAudio
import kotlinx.coroutines.flow.Flow

class CrateRepository(
    private val dao: CrateDao,
    private val discoveryManager: AudioDiscoveryManager,
    val playbackPreferences: PlaybackPreferences
) {
    fun observeAllSongs(): Flow<List<SongEntity>> = dao.observeAllSongs()
    fun observeFavouriteSongs(): Flow<List<SongEntity>> = dao.observeFavouriteSongs()
    fun observeRecentlyPlayed(): Flow<List<SongEntity>> = dao.observeRecentlyPlayed()
    fun searchSongs(query: String): Flow<List<SongEntity>> = dao.searchSongs(query)
    fun observePlaylists(): Flow<List<PlaylistEntity>> = dao.observePlaylists()
    fun observePlaylistSongs(playlistId: Long): Flow<List<SongEntity>> =
        dao.observePlaylistSongs(playlistId)

    suspend fun getSongById(id: Long): SongEntity? = dao.getSongById(id)

    suspend fun scanForNewAudio(): List<DiscoveredAudio> {
        val existing = dao.getAllSongs()
        return discoveryManager.discoverNewAudio(existing)
    }

    suspend fun verifyLibraryAvailability() {
        val existing = dao.getAllSongs()
        for (song in existing) {
            val available = discoveryManager.isUriAvailable(song.uri)
            if (song.isAvailable != available) {
                dao.updateAvailability(song.id, available)
            }
        }
    }

    suspend fun importSongs(discovered: List<DiscoveredAudio>) {
        val entities = discovered.map {
            SongEntity(
                uri = it.uri,
                originalName = it.originalName,
                fileSize = it.fileSize,
                durationMs = it.durationMs,
                addedAt = System.currentTimeMillis(),
                isAvailable = true
            )
        }
        dao.insertSongs(entities)
    }

    suspend fun updateAlias(songId: Long, alias: String?) {
        val cleaned = alias?.trim()?.takeIf { it.isNotEmpty() }
        dao.updateAlias(songId, cleaned)
    }

    suspend fun toggleFavourite(song: SongEntity) {
        dao.updateFavourite(song.id, !song.isFavourite)
    }

    suspend fun removeSongFromLibrary(song: SongEntity) {
        dao.deleteSong(song)
    }

    suspend fun markSongPlayed(songId: Long) {
        dao.updateLastPlayedAt(songId, System.currentTimeMillis())
    }

    suspend fun createPlaylist(name: String): Long {
        return dao.insertPlaylist(PlaylistEntity(name = name.trim()))
    }

    suspend fun deletePlaylist(playlist: PlaylistEntity) {
        dao.deletePlaylist(playlist)
    }

    suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {
        val nextPos = dao.getNextPlaylistPosition(playlistId)
        dao.insertPlaylistSong(
            PlaylistSongEntity(
                playlistId = playlistId,
                songId = songId,
                position = nextPos
            )
        )
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        dao.removeSongFromPlaylist(playlistId, songId)
    }
}
