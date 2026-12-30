package com.crate.app

import android.app.Application
import com.crate.app.data.db.CrateDatabase
import com.crate.app.data.discovery.AudioDiscoveryManager
import com.crate.app.data.repository.CrateRepository
import com.crate.app.data.repository.PlaybackPreferences
import com.crate.app.playback.PlaybackController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class CrateApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    val database by lazy { CrateDatabase.getInstance(this) }
    val repository by lazy {
        CrateRepository(
            dao = database.crateDao(),
            discoveryManager = AudioDiscoveryManager(this),
            playbackPreferences = PlaybackPreferences(this)
        )
    }
    val playbackController by lazy {
        PlaybackController(
            context = this,
            repository = repository,
            scope = appScope
        )
    }
}
