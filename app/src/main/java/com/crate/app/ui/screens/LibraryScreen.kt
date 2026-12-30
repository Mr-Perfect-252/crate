package com.crate.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.crate.app.data.db.PlaylistEntity
import com.crate.app.data.db.SongEntity
import com.crate.app.ui.components.SongRow
import com.crate.app.ui.theme.CrateBlack
import com.crate.app.ui.theme.CrateTextSecondary
import com.crate.app.ui.theme.SpotifyGreen
import kotlinx.coroutines.flow.Flow

@Composable
fun LibraryScreen(
    allSongs: List<SongEntity>,
    favouriteSongs: List<SongEntity>,
    playlists: List<PlaylistEntity>,
    discoveredCount: Int,
    isScanning: Boolean,
    observePlaylistSongs: (Long) -> Flow<List<SongEntity>>,
    onScanDevice: () -> Unit,
    onOpenDiscovery: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onDeletePlaylist: (PlaylistEntity) -> Unit,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onToggleFavourite: (SongEntity) -> Unit,
    onRenameAlias: (SongEntity) -> Unit,
    onAddToPlaylist: (SongEntity) -> Unit,
    onRemoveFromLibrary: (SongEntity) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var activePlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }

    val currentPlaylist = activePlaylist
    if (currentPlaylist != null) {
        val playlistSongs by observePlaylistSongs(currentPlaylist.id).collectAsState(initial = emptyList())
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { activePlaylist = null }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = currentPlaylist.name,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
            }
            if (playlistSongs.isEmpty()) {
                Text(
                    text = "This playlist is empty. Add songs from the 3-dot menu.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrateTextSecondary,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(playlistSongs, key = { it.id }) { song ->
                        SongRow(
                            song = song,
                            onClick = { onPlaySong(song, playlistSongs) },
                            onToggleFavourite = { onToggleFavourite(song) },
                            onRenameAlias = { onRenameAlias(song) },
                            onAddToPlaylist = { onAddToPlaylist(song) },
                            onRemoveFromLibrary = { onRemoveFromLibrary(song) }
                        )
                    }
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Your Library",
                style = MaterialTheme.typography.headlineMedium
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (discoveredCount > 0) {
                    Button(
                        onClick = onOpenDiscovery,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SpotifyGreen,
                            contentColor = CrateBlack
                        )
                    ) {
                        Text("Import ($discoveredCount)")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                IconButton(onClick = onScanDevice, enabled = !isScanning) {
                    Icon(Icons.Default.Refresh, contentDescription = "Scan device")
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text("Songs (${allSongs.size})") }
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = { Text("Playlists (${playlists.size})") }
            )
            FilterChip(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                label = { Text("Favourites (${favouriteSongs.size})") }
            )
        }

        when (selectedTab) {
            0 -> {
                if (allSongs.isEmpty()) {
                    Text(
                        text = "No songs in Crate yet. Tap Scan or Import to add local MP3/MP4 audio.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrateTextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(allSongs, key = { it.id }) { song ->
                            SongRow(
                                song = song,
                                onClick = { onPlaySong(song, allSongs) },
                                onToggleFavourite = { onToggleFavourite(song) },
                                onRenameAlias = { onRenameAlias(song) },
                                onAddToPlaylist = { onAddToPlaylist(song) },
                                onRemoveFromLibrary = { onRemoveFromLibrary(song) }
                            )
                        }
                    }
                }
            }
            1 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCreatePlaylist() }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = SpotifyGreen)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Create Playlist", style = MaterialTheme.typography.titleMedium)
                }
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(playlists, key = { it.id }) { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { activePlaylist = playlist }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.LibraryMusic,
                                contentDescription = null,
                                tint = SpotifyGreen
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = playlist.name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onDeletePlaylist(playlist) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete playlist",
                                    tint = CrateTextSecondary
                                )
                            }
                        }
                    }
                }
            }
            2 -> {
                if (favouriteSongs.isEmpty()) {
                    Text(
                        text = "No favourite songs yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrateTextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(favouriteSongs, key = { it.id }) { song ->
                            SongRow(
                                song = song,
                                onClick = { onPlaySong(song, favouriteSongs) },
                                onToggleFavourite = { onToggleFavourite(song) },
                                onRenameAlias = { onRenameAlias(song) },
                                onAddToPlaylist = { onAddToPlaylist(song) },
                                onRemoveFromLibrary = { onRemoveFromLibrary(song) }
                            )
                        }
                    }
                }
            }
        }
    }
}
