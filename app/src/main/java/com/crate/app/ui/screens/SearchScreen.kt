package com.crate.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.crate.app.data.db.SongEntity
import com.crate.app.ui.components.SongRow
import com.crate.app.ui.theme.CrateTextSecondary

@Composable
fun SearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    results: List<SongEntity>,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onToggleFavourite: (SongEntity) -> Unit,
    onRenameAlias: (SongEntity) -> Unit,
    onAddToPlaylist: (SongEntity) -> Unit,
    onRemoveFromLibrary: (SongEntity) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Search",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
        )

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search songs or aliases...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        if (results.isEmpty()) {
            Text(
                text = if (query.isBlank()) "Your library is empty." else "No songs match \"$query\".",
                style = MaterialTheme.typography.bodyMedium,
                color = CrateTextSecondary,
                modifier = Modifier.padding(16.dp)
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(top = 8.dp)) {
                items(results, key = { it.id }) { song ->
                    SongRow(
                        song = song,
                        onClick = { onPlaySong(song, results) },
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
