package alrawdhi.mushaf1405

import alrawdhi.mushaf1405.audio.AudioDownloadManager
import alrawdhi.mushaf1405.audio.RecitationController
import alrawdhi.mushaf1405.data.local.MushafDatabase
import alrawdhi.mushaf1405.data.local.PreferencesRepository
import alrawdhi.mushaf1405.data.local.QuranAssetsRepository
import alrawdhi.mushaf1405.data.local.UserDataRepository
import alrawdhi.mushaf1405.sync.NearbySyncManager
import android.app.Application

class MushafApplication : Application() {

    val assetsRepository: QuranAssetsRepository by lazy {
        QuranAssetsRepository(this)
    }

    val database: MushafDatabase by lazy {
        MushafDatabase.getInstance(this)
    }

    val userDataRepository: UserDataRepository by lazy {
        UserDataRepository(
            bookmarkDao = database.bookmarkDao(),
            noteDao = database.noteDao(),
            downloadedAudioDao = database.downloadedAudioDao()
        )
    }

    val preferencesRepository: PreferencesRepository by lazy {
        PreferencesRepository(this)
    }

    val recitationController: RecitationController by lazy {
        RecitationController(this, assetsRepository)
    }

    val downloadManager: AudioDownloadManager by lazy {
        AudioDownloadManager(this, database)
    }

    val nearbySyncManager: NearbySyncManager by lazy {
        NearbySyncManager(this)
    }
}
