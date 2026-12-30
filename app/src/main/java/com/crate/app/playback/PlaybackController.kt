package com.crate.app.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.crate.app.data.db.SongEntity
import com.crate.app.data.repository.CrateRepository
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

data class PlaybackUiState(
    val currentSong: SongEntity? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val queue: List<SongEntity> = emptyList(),
    val currentIndex: Int = -1
)

class PlaybackController(
    private val context: Context,
    private val repository: CrateRepository,
    private val scope: CoroutineScope
) {
    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var restoredInitialState = false

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(
            context,
            ComponentName(context, CratePlaybackService::class.java)
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            val mc = future.get()
            controller = mc
            attachPlayerListener(mc)
            scope.launch { restoreLastPlaybackIfIdle(mc) }
        }, MoreExecutors.directExecutor())
    }

    private fun attachPlayerListener(mc: MediaController) {
        mc.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.value = _uiState.value.copy(isPlaying = isPlaying)
                if (isPlaying) {
                    startProgressPolling()
                } else {
                    stopProgressPolling()
                    persistCurrentPosition()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val index = mc.currentMediaItemIndex
                val queue = _uiState.value.queue
                val song = queue.getOrNull(index)
                _uiState.value = _uiState.value.copy(
                    currentSong = song,
                    currentIndex = index,
                    durationMs = mc.duration.coerceAtLeast(song?.durationMs ?: 0L)
                )
                if (song != null) {
                    scope.launch {
                        repository.markSongPlayed(song.id)
                        repository.playbackPreferences.savePlaybackState(song.id, mc.currentPosition)
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    _uiState.value = _uiState.value.copy(
                        durationMs = mc.duration.coerceAtLeast(0L)
                    )
                }
            }
        })
    }

    private suspend fun restoreLastPlaybackIfIdle(mc: MediaController) {
        if (restoredInitialState || mc.mediaItemCount > 0) return
        restoredInitialState = true

        val lastState = repository.playbackPreferences.lastPlaybackState.firstOrNull() ?: return
        val song = repository.getSongById(lastState.songId) ?: return
        if (!song.isAvailable) return

        val mediaItem = song.toMediaItem()
        _uiState.value = PlaybackUiState(
            currentSong = song,
            isPlaying = false,
            positionMs = lastState.positionMs,
            durationMs = song.durationMs,
            queue = listOf(song),
            currentIndex = 0
        )
        mc.setMediaItem(mediaItem, lastState.positionMs)
        mc.prepare()
        mc.pause()
    }

    fun playSong(song: SongEntity, queue: List<SongEntity> = listOf(song)) {
        val mc = controller ?: return
        val safeQueue = if (queue.any { it.id == song.id }) queue else listOf(song)
        val startIndex = safeQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)

        _uiState.value = _uiState.value.copy(
            currentSong = song,
            queue = safeQueue,
            currentIndex = startIndex,
            durationMs = song.durationMs
        )

        mc.setMediaItems(safeQueue.map { it.toMediaItem() }, startIndex, 0L)
        mc.prepare()
        mc.play()

        scope.launch {
            repository.markSongPlayed(song.id)
            repository.playbackPreferences.savePlaybackState(song.id, 0L)
        }
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) {
            mc.pause()
        } else {
            mc.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        mc.seekTo(positionMs)
        _uiState.value = _uiState.value.copy(positionMs = positionMs)
        persistCurrentPosition()
    }

    fun skipNext() {
        val mc = controller ?: return
        if (mc.hasNextMediaItem()) {
            mc.seekToNextMediaItem()
        }
    }

    fun skipPrevious() {
        val mc = controller ?: return
        if (mc.currentPosition > 3000L) {
            mc.seekTo(0L)
        } else if (mc.hasPreviousMediaItem()) {
            mc.seekToPreviousMediaItem()
        } else {
            mc.seekTo(0L)
        }
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch(Dispatchers.Main) {
            while (true) {
                val mc = controller ?: break
                _uiState.value = _uiState.value.copy(
                    positionMs = mc.currentPosition.coerceAtLeast(0L),
                    durationMs = mc.duration.coerceAtLeast(_uiState.value.currentSong?.durationMs ?: 0L)
                )
                delay(500L)
            }
        }
    }

    private fun stopProgressPolling() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun persistCurrentPosition() {
        val song = _uiState.value.currentSong ?: return
        val pos = controller?.currentPosition ?: _uiState.value.positionMs
        scope.launch {
            repository.playbackPreferences.savePlaybackState(song.id, pos)
        }
    }

    private fun SongEntity.toMediaItem(): MediaItem {
        return MediaItem.Builder()
            .setUri(Uri.parse(uri))
            .setMediaId(id.toString())
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(displayName)
                    .build()
            )
            .build()
    }
}
