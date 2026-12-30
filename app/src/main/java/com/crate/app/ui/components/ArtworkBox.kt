package com.crate.app.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.crate.app.ui.theme.SpotifyGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AudioMetadata(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val artwork: Bitmap? = null
)

@Composable
fun rememberAudioMetadata(uriString: String?): AudioMetadata {
    val context = LocalContext.current
    var metadata by remember(uriString) { mutableStateOf(AudioMetadata()) }

    LaunchedEffect(uriString) {
        metadata = if (uriString != null) {
            withContext(Dispatchers.IO) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, Uri.parse(uriString))
                    val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                        ?.trim()?.takeIf { it.isNotEmpty() }
                    val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                        ?.trim()?.takeIf { it.isNotEmpty() }
                    val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                        ?.trim()?.takeIf { it.isNotEmpty() }
                    val artBytes = retriever.embeddedPicture
                    val bitmap = artBytes?.let {
                        BitmapFactory.decodeByteArray(it, 0, it.size)
                    }
                    AudioMetadata(
                        title = title,
                        artist = artist,
                        album = album,
                        artwork = bitmap
                    )
                } catch (_: Exception) {
                    AudioMetadata()
                } finally {
                    try {
                        retriever.release()
                    } catch (_: Exception) {
                    }
                }
            }
        } else {
            AudioMetadata()
        }
    }
    return metadata
}

@Composable
fun ArtworkBox(
    uriString: String?,
    size: Dp = 48.dp,
    cornerRadius: Dp = 6.dp,
    modifier: Modifier = Modifier,
    preloadedBitmap: Bitmap? = null
) {
    val fetched = if (preloadedBitmap == null) rememberAudioMetadata(uriString) else null
    val bitmap = preloadedBitmap ?: fetched?.artwork

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Album art",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            ElegantWaveformPlaceholder(modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
fun ElegantWaveformPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF1A2A22),
                    Color(0xFF111916),
                    Color(0xFF0A0F0D)
                )
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize(0.56f)) {
            val barCount = 5
            val heights = listOf(0.32f, 0.62f, 0.94f, 0.56f, 0.30f)
            val totalWidth = size.width
            val totalHeight = size.height
            val spacing = totalWidth * 0.08f
            val barWidth = (totalWidth - spacing * (barCount - 1)) / barCount
            val radius = barWidth / 2f

            heights.forEachIndexed { index, fraction ->
                val barHeight = totalHeight * fraction
                val left = index * (barWidth + spacing)
                val top = (totalHeight - barHeight) / 2f
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            SpotifyGreen,
                            Color(0xFF148A3E)
                        ),
                        startY = top,
                        endY = top + barHeight
                    ),
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(radius, radius)
                )
            }
        }
    }
}
