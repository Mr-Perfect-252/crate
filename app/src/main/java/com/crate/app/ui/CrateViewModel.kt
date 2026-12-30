package com.crate.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crate.app.data.db.PlaylistEntity
import com.crate.app.data.db.SongEntity
import com.crate.app.data.discovery.DiscoveredAudio
import com.crate.app.data.repository.CrateRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class CrateViewModel(private val repository: CrateRepository) : ViewModel() {

    val allSongs: StateFlow<List<SongEntity>> = repository.observeAllSongs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favouriteSongs: StateFlow<List<SongEntity>> = repository.observeFavouriteSongs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayed: StateFlow<List<SongEntity>> = repository.observeRecentlyPlayed()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistEntity>> = repository.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<SongEntity>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) repository.observeAllSongs() else repository.searchSongs(query)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _discoveredAudio = MutableStateFlow<List<DiscoveredAudio>>(emptyList())
    val discoveredAudio: StateFlow<List<DiscoveredAudio>> = _discoveredAudio.asStateFlow()

    private val _selectedDiscoveryUris = MutableStateFlow<Set<String>>(emptySet())
    val selectedDiscoveryUris: StateFlow<Set<String>> = _selectedDiscoveryUris.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun scanDevice() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            try {
                repository.verifyLibraryAvailability()
                val found = repository.scanForNewAudio()
                _discoveredAudio.value = found
                _selectedDiscoveryUris.value = emptySet()
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun toggleDiscoverySelection(uri: String) {
        val current = _selectedDiscoveryUris.value.toMutableSet()
        if (uri in current) current.remove(uri) else current.add(uri)
        _selectedDiscoveryUris.value = current
    }

    fun selectAllDiscovered() {
        _selectedDiscoveryUris.value = _discoveredAudio.value.map { it.uri }.toSet()
    }

    fun importSelected() {
        val selected = _discoveredAudio.value.filter { it.uri in _selectedDiscoveryUris.value }
        if (selected.isEmpty()) return
        viewModelScope.launch {
            repository.importSongs(selected)
            _discoveredAudio.value = _discoveredAudio.value.filterNot { it.uri in _selectedDiscoveryUris.value }
            _selectedDiscoveryUris.value = emptySet()
        }
    }

    fun renameAlias(songId: Long, alias: String?) {
        viewModelScope.launch { repository.updateAlias(songId, alias) }
    }

    fun toggleFavourite(song: SongEntity) {
        viewModelScope.launch { repository.toggleFavourite(song) }
    }

    fun removeSongFromLibrary(song: SongEntity) {
        viewModelScope.launch { repository.removeSongFromLibrary(song) }
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.createPlaylist(name) }
    }

    fun deletePlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch { repository.deletePlaylist(playlist) }
    }

    fun observePlaylistSongs(playlistId: Long): Flow<List<SongEntity>> =
        repository.observePlaylistSongs(playlistId)

    fun addSongToPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch { repository.addSongToPlaylist(playlistId, songId) }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch { repository.removeSongFromPlaylist(playlistId, songId) }
    }

    class Factory(private val repository: CrateRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CrateViewModel(repository) as T
        }
    }
}
