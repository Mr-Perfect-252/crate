package com.crate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.crate.app.data.db.SongEntity
import com.crate.app.ui.components.ArtworkBox
import com.crate.app.ui.components.SongRow
import com.crate.app.ui.theme.CrateBlack
import com.crate.app.ui.theme.CrateSurface
import com.crate.app.ui.theme.CrateTextSecondary
import com.crate.app.ui.theme.SpotifyGreen

@Composable
fun HomeScreen(
    recentlyPlayed: List<SongEntity>,
    favouriteSongs: List<SongEntity>,
    discoveredCount: Int,
    onOpenDiscovery: () -> Unit,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onToggleFavourite: (SongEntity) -> Unit,
    onRenameAlias: (SongEntity) -> Unit,
    onAddToPlaylist: (SongEntity) -> Unit,
    onRemoveFromLibrary: (SongEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Text(
                text = "Crate",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
            )
        }

        if (discoveredCount > 0) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CrateSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$discoveredCount new audio ${if (discoveredCount == 1) "file" else "files"} found",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Choose which songs to add to your library",
                                style = MaterialTheme.typography.bodySmall,
                                color = CrateTextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = onOpenDiscovery,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SpotifyGreen,
                                contentColor = CrateBlack
                            )
                        ) {
                            Text("Review")
                        }
                    }
                }
            }
        }

        if (recentlyPlayed.isNotEmpty()) {
            item {
                Text(
                    text = "Recently Played",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentlyPlayed, key = { it.id }) { song ->
                        Column(
                            modifier = Modifier
                                .width(120.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CrateSurface)
                                .clickable(enabled = song.isAvailable) {
                                    onPlaySong(song, recentlyPlayed)
                                }
                                .padding(8.dp)
                        ) {
                            ArtworkBox(uriString = song.uri, size = 104.dp, cornerRadius = 6.dp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = song.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Favourites",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }

        if (favouriteSongs.isEmpty()) {
            item {
                Text(
                    text = "No favourites yet. Tap the heart on any song to pin it here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrateTextSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        } else {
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
