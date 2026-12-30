package com.crate.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.crate.app.data.db.SongEntity
import com.crate.app.ui.CrateViewModel
import com.crate.app.ui.components.MiniPlayer
import com.crate.app.ui.components.formatDuration
import com.crate.app.ui.screens.HomeScreen
import com.crate.app.ui.screens.LibraryScreen
import com.crate.app.ui.screens.PlayerScreen
import com.crate.app.ui.screens.SearchScreen
import com.crate.app.ui.theme.CrateBlack
import com.crate.app.ui.theme.CrateTextSecondary
import com.crate.app.ui.theme.CrateTheme

class MainActivity : ComponentActivity() {

    private val viewModel: CrateViewModel by viewModels {
        CrateViewModel.Factory((application as CrateApplication).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as CrateApplication
        app.playbackController.connect()

        setContent {
            CrateTheme {
                CrateApp(
                    viewModel = viewModel,
                    app = app
                )
            }
        }
    }
}

@Composable
private fun CrateApp(
    viewModel: CrateViewModel,
    app: CrateApplication
) {
    val context = LocalContext.current
    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[audioPermission] == true) {
            viewModel.scanDevice()
        }
    }

    LaunchedEffect(Unit) {
        val hasAudio = ContextCompat.checkSelfPermission(
            context,
            audioPermission
        ) == PackageManager.PERMISSION_GRANTED

        if (hasAudio) {
            viewModel.scanDevice()
        } else {
            val toRequest = buildList {
                add(audioPermission)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            permissionLauncher.launch(toRequest)
        }
    }

    val allSongs by viewModel.allSongs.collectAsState()
    val favouriteSongs by viewModel.favouriteSongs.collectAsState()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val discoveredAudio by viewModel.discoveredAudio.collectAsState()
    val selectedDiscoveryUris by viewModel.selectedDiscoveryUris.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val playbackState by app.playbackController.uiState.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showFullPlayer by remember { mutableStateOf(false) }
    var showDiscoveryDialog by remember { mutableStateOf(false) }
    var songToRename by remember { mutableStateOf<SongEntity?>(null) }
    var songToAddToPlaylist by remember { mutableStateOf<SongEntity?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = showFullPlayer || selectedTab != 0) {
        when {
            showFullPlayer -> showFullPlayer = false
            selectedTab != 0 -> selectedTab = 0
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            bottomBar = {
                Column {
                    MiniPlayer(
                        playbackState = playbackState,
                        onTogglePlayPause = { app.playbackController.togglePlayPause() },
                        onOpenPlayer = { showFullPlayer = true }
                    )
                    NavigationBar(containerColor = CrateBlack) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                            label = { Text("Home") }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                            label = { Text("Search") }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Default.LibraryMusic, contentDescription = "Your Library") },
                            label = { Text("Your Library") }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                when (selectedTab) {
                    0 -> HomeScreen(
                        recentlyPlayed = recentlyPlayed,
                        favouriteSongs = favouriteSongs,
                        discoveredCount = discoveredAudio.size,
                        onOpenDiscovery = { showDiscoveryDialog = true },
                        onPlaySong = { song, queue -> app.playbackController.playSong(song, queue) },
                        onToggleFavourite = { viewModel.toggleFavourite(it) },
                        onRenameAlias = { songToRename = it },
                        onAddToPlaylist = { songToAddToPlaylist = it },
                        onRemoveFromLibrary = { viewModel.removeSongFromLibrary(it) }
                    )
                    1 -> SearchScreen(
                        query = searchQuery,
                        onQueryChange = { viewModel.updateSearchQuery(it) },
                        results = searchResults,
                        onPlaySong = { song, queue -> app.playbackController.playSong(song, queue) },
                        onToggleFavourite = { viewModel.toggleFavourite(it) },
                        onRenameAlias = { songToRename = it },
                        onAddToPlaylist = { songToAddToPlaylist = it },
                        onRemoveFromLibrary = { viewModel.removeSongFromLibrary(it) }
                    )
                    2 -> LibraryScreen(
                        allSongs = allSongs,
                        favouriteSongs = favouriteSongs,
                        playlists = playlists,
                        discoveredCount = discoveredAudio.size,
                        isScanning = isScanning,
                        observePlaylistSongs = { viewModel.observePlaylistSongs(it) },
                        onScanDevice = { viewModel.scanDevice() },
                        onOpenDiscovery = { showDiscoveryDialog = true },
                        onCreatePlaylist = { showCreatePlaylistDialog = true },
                        onDeletePlaylist = { viewModel.deletePlaylist(it) },
                        onPlaySong = { song, queue -> app.playbackController.playSong(song, queue) },
                        onToggleFavourite = { viewModel.toggleFavourite(it) },
                        onRenameAlias = { songToRename = it },
                        onAddToPlaylist = { songToAddToPlaylist = it },
                        onRemoveFromLibrary = { viewModel.removeSongFromLibrary(it) }
                    )
                }
            }
        }

        if (showFullPlayer && playbackState.currentSong != null) {
            PlayerScreen(
                playbackState = playbackState,
                onClose = { showFullPlayer = false },
                onTogglePlayPause = { app.playbackController.togglePlayPause() },
                onSeekTo = { app.playbackController.seekTo(it) },
                onNext = { app.playbackController.skipNext() },
                onPrevious = { app.playbackController.skipPrevious() },
                onToggleFavourite = {
                    playbackState.currentSong?.let { viewModel.toggleFavourite(it) }
                }
            )
        }
    }

    if (showDiscoveryDialog) {
        AlertDialog(
            onDismissRequest = { showDiscoveryDialog = false },
            title = { Text("Discovered Audio (${discoveredAudio.size})") },
            text = {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Select files to import",
                            style = MaterialTheme.typography.bodySmall,
                            color = CrateTextSecondary
                        )
                        TextButton(onClick = { viewModel.selectAllDiscovered() }) {
                            Text("Select All")
                        }
                    }
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(discoveredAudio, key = { it.uri }) { item ->
                            val checked = item.uri in selectedDiscoveryUris
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.toggleDiscoverySelection(item.uri) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { viewModel.toggleDiscoverySelection(item.uri) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.originalName, maxLines = 1)
                                    Text(
                                        text = formatDuration(item.durationMs),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CrateTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.importSelected()
                        showDiscoveryDialog = false
                    },
                    enabled = selectedDiscoveryUris.isNotEmpty()
                ) {
                    Text("Import (${selectedDiscoveryUris.size})")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscoveryDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    songToRename?.let { song ->
        var aliasText by remember(song.id) { mutableStateOf(song.alias ?: "") }
        AlertDialog(
            onDismissRequest = { songToRename = null },
            title = { Text("Rename Song") },
            text = {
                Column {
                    Text(
                        text = "Original: ${song.originalName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrateTextSecondary
                    )
                    Spacer(modifier = Modifier.padding(4.dp))
                    OutlinedTextField(
                        value = aliasText,
                        onValueChange = { aliasText = it },
                        label = { Text("Custom alias") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameAlias(song.id, aliasText)
                    songToRename = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { songToRename = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showCreatePlaylistDialog) {
        var playlistName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = playlistName,
                    onValueChange = { playlistName = it },
                    label = { Text("Playlist name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createPlaylist(playlistName)
                        showCreatePlaylistDialog = false
                    },
                    enabled = playlistName.isNotBlank()
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    songToAddToPlaylist?.let { song ->
        AlertDialog(
            onDismissRequest = { songToAddToPlaylist = null },
            title = { Text("Add to Playlist") },
            text = {
                if (playlists.isEmpty()) {
                    Text("No playlists yet. Create one in Your Library -> Playlists.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(playlists, key = { it.id }) { playlist ->
                            Text(
                                text = playlist.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.addSongToPlaylist(playlist.id, song.id)
                                        songToAddToPlaylist = null
                                    }
                                    .padding(vertical = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { songToAddToPlaylist = null }) {
                    Text("Close")
                }
            }
        )
    }
}
