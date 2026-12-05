package alrawdhi.mushaf1405.audio

import alrawdhi.mushaf1405.data.local.QuranAssetsRepository
import alrawdhi.mushaf1405.data.model.AyahRecord
import alrawdhi.mushaf1405.data.model.ReciterCatalog
import alrawdhi.mushaf1405.data.model.ReciterInfo
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

data class PlaybackUiState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val hasActiveQueue: Boolean = false,
    val currentSurah: Int = 1,
    val currentAyah: Int = 1,
    val currentPage: Int = 1,
    val currentSurahName: String = "",
    val reciterId: String = ReciterCatalog.reciters.first().id,
    val errorMessage: String? = null
)

class RecitationController(
    private val context: Context,
    private val assetsRepo: QuranAssetsRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var queuedAyahs: List<AyahRecord> = emptyList()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            _state.update { it.copy(isBuffering = buffering) }
            if (playbackState == Player.STATE_ENDED) {
                _state.update { it.copy(isPlaying = false, isBuffering = false) }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncCurrentItemFromMediaItem(mediaItem)
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "تعذر تشغيل التلاوة. تأكد من الاتصال بالإنترنت أو حمل السورة للاستماع دون اتصال."
                )
            }
        }
    }

    private suspend fun getOrConnectController(): MediaController {
        mediaController?.let { return it }
        val token = SessionToken(context, ComponentName(context, RecitationPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        return kotlinx.coroutines.suspendCancellableCoroutine { cont ->
            future.addListener({
                runCatching { future.get() }
                    .onSuccess { controller ->
                        mediaController = controller
                        controller.addListener(playerListener)
                        if (cont.isActive) cont.resumeWith(Result.success(controller))
                    }
                    .onFailure { err ->
                        if (cont.isActive) cont.resumeWith(Result.failure(err))
                    }
            }, ContextCompat.getMainExecutor(context))
        }
    }

    fun playFromAyah(surah: Int, ayah: Int, reciterId: String) {
        scope.launch {
            assetsRepo.ensureInitialized()
            val allAyahs = assetsRepo.getAllAyahs()
            val startIndex = allAyahs.indexOfFirst { it.surah == surah && it.ayah == ayah }
                .takeIf { it >= 0 } ?: 0
            // Queue up to 120 ayahs ahead so continuous playback across surahs works smoothly
            val slice = allAyahs.subList(startIndex, minOf(startIndex + 120, allAyahs.size))
            playAyahQueue(slice, reciterId)
        }
    }

    fun playPage(page: Int, reciterId: String) {
        scope.launch {
            assetsRepo.ensureInitialized()
            val pageAyahs = assetsRepo.getAyahsForPage(page)
            val first = pageAyahs.firstOrNull() ?: return@launch
            playFromAyah(first.surah, first.ayah, reciterId)
        }
    }

    private suspend fun playAyahQueue(ayahs: List<AyahRecord>, reciterId: String) {
        if (ayahs.isEmpty()) return
        val reciter = ReciterCatalog.byId(reciterId)
        queuedAyahs = ayahs
        val mediaItems = ayahs.map { record -> buildMediaItem(record, reciter) }
        runCatching {
            val controller = getOrConnectController()
            controller.setMediaItems(mediaItems, 0, 0L)
            controller.prepare()
            controller.play()
            val first = ayahs.first()
            _state.update {
                it.copy(
                    hasActiveQueue = true,
                    isPlaying = true,
                    isBuffering = true,
                    currentSurah = first.surah,
                    currentAyah = first.ayah,
                    currentPage = first.page,
                    currentSurahName = assetsRepo.getSurahName(first.surah),
                    reciterId = reciter.id,
                    errorMessage = null
                )
            }
        }.onFailure {
            _state.update {
                it.copy(errorMessage = "تعذر تشغيل مشغل التلاوة")
            }
        }
    }

    fun togglePlayPause(fallbackPage: Int, reciterId: String) {
        val controller = mediaController
        if (controller == null || controller.mediaItemCount == 0) {
            playPage(fallbackPage, reciterId)
            return
        }
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_ENDED) {
                controller.seekTo(0, 0L)
            }
            controller.play()
        }
    }


    fun skipToNextSurah() {
        scope.launch {
            assetsRepo.ensureInitialized()
            val curSurah = _state.value.currentSurah
            if (curSurah < 114) {
                val nextSurah = curSurah + 1
                val allAyahs = assetsRepo.getAllAyahs()
                val firstAyah = allAyahs.firstOrNull { it.surah == nextSurah }
                if (firstAyah != null) {
                    playFromAyah(firstAyah.surah, firstAyah.ayah, _state.value.reciterId)
                }
            }
        }
    }

    fun skipToPreviousSurah() {
        scope.launch {
            assetsRepo.ensureInitialized()
            val curSurah = _state.value.currentSurah
            if (curSurah > 1) {
                val prevSurah = curSurah - 1
                val allAyahs = assetsRepo.getAllAyahs()
                val firstAyah = allAyahs.firstOrNull { it.surah == prevSurah }
                if (firstAyah != null) {
                    playFromAyah(firstAyah.surah, firstAyah.ayah, _state.value.reciterId)
                }
            }
        }
    }

    fun playSurah(surahNumber: Int) {
        scope.launch {
            assetsRepo.ensureInitialized()
            val allAyahs = assetsRepo.getAllAyahs()
            val firstAyah = allAyahs.firstOrNull { it.surah == surahNumber }
            if (firstAyah != null) {
                playFromAyah(firstAyah.surah, firstAyah.ayah, _state.value.reciterId)
            }
        }
    }

    fun skipToNextAyah() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        }
    }

    fun skipToPreviousAyah() {
        val controller = mediaController ?: return
        if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        }
    }

    fun stopPlayback() {
        mediaController?.pause()
        mediaController?.stop()
        _state.update { it.copy(isPlaying = false, isBuffering = false, hasActiveQueue = false) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun setReciter(reciterId: String) {
        val wasPlaying = _state.value.isPlaying
        val currentSurah = _state.value.currentSurah
        val currentAyah = _state.value.currentAyah
        _state.update { it.copy(reciterId = reciterId) }
        if (wasPlaying) {
            playFromAyah(currentSurah, currentAyah, reciterId)
        }
    }

    private fun syncCurrentItemFromMediaItem(mediaItem: MediaItem?) {
        val extras = mediaItem?.mediaMetadata?.extras ?: return
        val surah = extras.getInt("surah", 0)
        val ayah = extras.getInt("ayah", 0)
        val page = extras.getInt("page", 0)
        if (surah > 0 && ayah > 0 && page > 0) {
            _state.update {
                it.copy(
                    hasActiveQueue = true,
                    currentSurah = surah,
                    currentAyah = ayah,
                    currentPage = page,
                    currentSurahName = assetsRepo.getSurahName(surah),
                    errorMessage = null
                )
            }
        }
    }

    private fun buildMediaItem(record: AyahRecord, reciter: ReciterInfo): MediaItem {
        val localFile = localAudioFile(context, reciter.id, record.surah, record.ayah)
        val uri = if (localFile.exists() && localFile.length() > 512) {
            Uri.fromFile(localFile)
        } else {
            Uri.parse(remoteAyahUrl(reciter.everyAyahFolder, record.surah, record.ayah))
        }
        val surahName = assetsRepo.getSurahName(record.surah)
        val extras = Bundle().apply {
            putInt("surah", record.surah)
            putInt("ayah", record.ayah)
            putInt("page", record.page)
        }
        val metadata = MediaMetadata.Builder()
            .setTitle("$surahName - آية ${record.ayah}")
            .setArtist(reciter.arabicName)
            .setExtras(extras)
            .build()
        return MediaItem.Builder()
            .setMediaId("${reciter.id}:${record.surah}:${record.ayah}")
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    fun release() {
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        mediaController = null
    }

    companion object {
        fun localAudioFile(context: Context, reciterId: String, surah: Int, ayah: Int): File {
            val dir = File(context.filesDir, String.format(Locale.US, "audio/%s/%03d", reciterId, surah))
            return File(dir, String.format(Locale.US, "%03d%03d.mp3", surah, ayah))
        }

        fun remoteAyahUrl(folder: String, surah: Int, ayah: Int): String {
            return String.format(Locale.US, "https://everyayah.com/data/%s/%03d%03d.mp3", folder, surah, ayah)
        }
    }
}
