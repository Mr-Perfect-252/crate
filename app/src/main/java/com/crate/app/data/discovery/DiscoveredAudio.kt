package com.crate.app.data.discovery

data class DiscoveredAudio(
    val uri: String,
    val originalName: String,
    val fileSize: Long,
    val durationMs: Long,
    val mimeType: String
)
