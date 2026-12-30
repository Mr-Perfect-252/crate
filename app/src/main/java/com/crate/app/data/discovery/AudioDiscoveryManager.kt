package com.crate.app.data.discovery

import android.content.ContentUris
import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.MediaStore
import com.crate.app.data.db.SongEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AudioDiscoveryManager(private val context: Context) {

    suspend fun discoverNewAudio(existingSongs: List<SongEntity>): List<DiscoveredAudio> =
        withContext(Dispatchers.IO) {
            val discovered = mutableListOf<DiscoveredAudio>()
            val existingUris = existingSongs.map { it.uri }.toHashSet()
            val existingNameSizePairs = existingSongs.map { it.originalName to it.fileSize }.toHashSet()

            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.DISPLAY_NAME,
                MediaStore.Audio.Media.SIZE,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.MIME_TYPE
            )

            val selection = "${MediaStore.Audio.Media.MIME_TYPE} IN (?, ?, ?)"
            val selectionArgs = arrayOf("audio/mpeg", "audio/mp4", "video/mp4")
            val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: continue
                    val size = cursor.getLong(sizeCol)
                    val duration = cursor.getLong(durationCol)
                    val mime = cursor.getString(mimeCol) ?: ""

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    ).toString()

                    // Deduplicate by both URI and (originalName, fileSize)
                    if (contentUri in existingUris || (name to size) in existingNameSizePairs) {
                        continue
                    }

                    // For MP4 containers, verify it actually contains a playable audio track
                    if (mime == "video/mp4" && !hasAudioTrack(Uri.parse(contentUri))) {
                        continue
                    }

                    discovered.add(
                        DiscoveredAudio(
                            uri = contentUri,
                            originalName = name,
                            fileSize = size,
                            durationMs = duration,
                            mimeType = mime
                        )
                    )
                }
            }

            discovered
        }

    suspend fun isUriAvailable(uriString: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.parse(uriString)
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
        } catch (_: Exception) {
            false
        }
    }

    private fun hasAudioTrack(uri: Uri): Boolean {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    return true
                }
            }
            false
        } catch (_: Exception) {
            false
        } finally {
            extractor.release()
        }
    }
}
