package alrawdhi.mushaf1405.ui

import alrawdhi.mushaf1405.MushafApplication
import alrawdhi.mushaf1405.audio.AudioDownloadWorker
import alrawdhi.mushaf1405.audio.PlaybackUiState
import alrawdhi.mushaf1405.data.local.BookmarkEntity
import alrawdhi.mushaf1405.data.local.DownloadedAudioEntity
import alrawdhi.mushaf1405.data.local.NoteEntity
import alrawdhi.mushaf1405.data.local.UserPreferences
import alrawdhi.mushaf1405.data.model.AyahBound
import alrawdhi.mushaf1405.data.model.AyahRecord
import alrawdhi.mushaf1405.data.model.JuzInfo
import alrawdhi.mushaf1405.data.model.QuranConstants
import alrawdhi.mushaf1405.data.model.ReadingDisplayMode
import alrawdhi.mushaf1405.data.model.ReadingThemeMode
import alrawdhi.mushaf1405.data.model.ReciterCatalog
import alrawdhi.mushaf1405.data.model.ShareCardTheme
import alrawdhi.mushaf1405.data.model.SurahInfo
import alrawdhi.mushaf1405.data.model.TafsirSource
import alrawdhi.mushaf1405.reminders.ReminderScheduler
import alrawdhi.mushaf1405.share.AyahShareHelper
import alrawdhi.mushaf1405.sync.DiscoveredDevice
import alrawdhi.mushaf1405.sync.NearbySyncUiState
import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PageMetadataUi(
    val page: Int = 1,
    val surahNumber: Int = 1,
    val surahName: String = "سُورَةُ ٱلْفَاتِحَةِ",
    val juzNumber: Int = 1,
    val hizbQuarter: Int = 1,
    val ayahs: List<AyahRecord> = emptyList(),
    val bounds: List<AyahBound> = emptyList()
)

data class AyahInspectionState(
    val ayah: AyahRecord,
    val surahName: String,
    val selectedSource: TafsirSource = TafsirSource.MUYASSAR,
    val tafsirText: String = "",
    val isLoading: Boolean = true
)

data class DownloadUiState(
    val selectedSurahs: Set<Int> = emptySet(),
    val selectedJuzs: Set<Int> = emptySet(),
    val isFullMushafSelected: Boolean = false,
    val estimatedSizeMb: Double = 0.0,
    val estimatedAyahCount: Int = 0,
    val isDownloading: Boolean = false,
    val progressPercent: Int = 0,
    val currentSurahName: String = "",
    val downloadedSurahs: List<DownloadedAudioEntity> = emptyList()
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MushafViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MushafApplication
    private val assetsRepo = app.assetsRepository
    private val userDataRepo = app.userDataRepository
    private val prefsRepo = app.preferencesRepository
    private val recitationController = app.recitationController
    private val downloadManager = app.downloadManager
    private val nearbySyncManager = app.nearbySyncManager

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserPreferences()
    )

    val playbackState: StateFlow<PlaybackUiState> = recitationController.state

    val bookmarks: StateFlow<List<BookmarkEntity>> = userDataRepo.bookmarks.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _noteSearchQuery = MutableStateFlow("")
    val noteSearchQuery: StateFlow<String> = _noteSearchQuery.asStateFlow()

    val notes: StateFlow<List<NoteEntity>> = _noteSearchQuery
        .flatMapLatest { q -> userDataRepo.searchNotes(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val nearbySyncState: StateFlow<NearbySyncUiState> = nearbySyncManager.uiState

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _currentPage = MutableStateFlow(1)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _surahs = MutableStateFlow<List<SurahInfo>>(emptyList())
    val surahs: StateFlow<List<SurahInfo>> = _surahs.asStateFlow()

    private val _juzList = MutableStateFlow<List<JuzInfo>>(emptyList())
    val juzList: StateFlow<List<JuzInfo>> = _juzList.asStateFlow()

    private val _indexSearchQuery = MutableStateFlow("")
    val indexSearchQuery: StateFlow<String> = _indexSearchQuery.asStateFlow()

    private val _verseSearchResults = MutableStateFlow<List<AyahRecord>>(emptyList())
    val verseSearchResults: StateFlow<List<AyahRecord>> = _verseSearchResults.asStateFlow()

    private val _selectedAyah = MutableStateFlow<AyahRecord?>(null)
    val selectedAyah: StateFlow<AyahRecord?> = _selectedAyah.asStateFlow()

    private val _ayahInspection = MutableStateFlow<AyahInspectionState?>(null)
    val ayahInspection: StateFlow<AyahInspectionState?> = _ayahInspection.asStateFlow()

    private val _sharePreviewAyah = MutableStateFlow<AyahRecord?>(null)
    val sharePreviewAyah: StateFlow<AyahRecord?> = _sharePreviewAyah.asStateFlow()

    private val _noteEditorTarget = MutableStateFlow<Pair<AyahRecord, NoteEntity?>?>(null)
    val noteEditorTarget: StateFlow<Pair<AyahRecord, NoteEntity?>?> = _noteEditorTarget.asStateFlow()

    private val _syncToastMessage = MutableStateFlow<String?>(null)
    val syncToastMessage: StateFlow<String?> = _syncToastMessage.asStateFlow()

    private val _selectedDownloadSurahs = MutableStateFlow<Set<Int>>(emptySet())
    private val _selectedDownloadJuzs = MutableStateFlow<Set<Int>>(emptySet())

    private var juzToSurahsMap: Map<Int, Set<Int>> = emptyMap()

    val downloadUiState: StateFlow<DownloadUiState> = combine(
        _selectedDownloadSurahs,
        _selectedDownloadJuzs,
        preferences,
        userDataRepo.allDownloads,
        downloadManager.observeWorkInfo()
    ) { selSurahs, selJuzs, prefs, allDownloaded, workInfos ->
        val reciter = ReciterCatalog.byId(prefs.selectedReciterId)
        val reciterDownloads = allDownloaded.filter { it.reciterId == reciter.id }
        val alreadyDownloadedIds = reciterDownloads.map { it.surahNumber }.toSet()

        val surahMap = _surahs.value.associateBy { it.number }
        val pendingIds = selSurahs - alreadyDownloadedIds
        val estimatedAyahs = pendingIds.sumOf { surahMap[it]?.ayahCount ?: 0 }
        val estimatedMb = (estimatedAyahs * reciter.kbPerAyahEstimate) / 1024.0

        val activeWork = workInfos.firstOrNull {
            it.state == WorkInfo.State.RUNNING || it.state == WorkInfo.State.ENQUEUED
        }
        val progress = activeWork?.progress?.getInt(AudioDownloadWorker.KEY_PROGRESS_PERCENT, 0) ?: 0
        val currentSurah = activeWork?.progress?.getString(AudioDownloadWorker.KEY_CURRENT_SURAH_NAME) ?: ""

        DownloadUiState(
            selectedSurahs = selSurahs,
            selectedJuzs = selJuzs,
            isFullMushafSelected = selSurahs.size == 114,
            estimatedSizeMb = estimatedMb,
            estimatedAyahCount = estimatedAyahs,
            isDownloading = activeWork != null,
            progressPercent = progress,
            currentSurahName = currentSurah,
            downloadedSurahs = reciterDownloads
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DownloadUiState())

    init {
        viewModelScope.launch {
            assetsRepo.ensureInitialized()
            val allSurahs = assetsRepo.getSurahs()
            val allJuzs = assetsRepo.getJuzList()
            val allAyahs = assetsRepo.getAllAyahs()
            juzToSurahsMap = allAyahs.groupBy { it.juz }
                .mapValues { (_, list) -> list.map { it.surah }.toSet() }

            _surahs.value = allSurahs
            _juzList.value = allJuzs
            val initialPrefs = preferences.value
            _currentPage.value = initialPrefs.lastPage
            _isReady.value = true
        }

        // Observe prefs initial load to restore lastPage on cold start
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                if (!_isReady.value) {
                    _currentPage.value = prefs.lastPage
                }
            }
        }

        // Observe incoming nearby sync JSON
        viewModelScope.launch {
            nearbySyncManager.uiState.collect { syncState ->
                val incoming = syncState.pendingIncomingJson
                if (incoming != null) {
                    nearbySyncManager.consumePendingIncomingJson()
                    runCatching {
                        val summary = userDataRepo.importSyncJson(incoming)
                        _syncToastMessage.value =
                            "تمت المزامنة: ${summary.importedBookmarks} علامة و ${summary.importedNotes} ملاحظة (صفحة ${summary.lastPage})"
                    }.onFailure {
                        _syncToastMessage.value = "تعذر قراءة بيانات المزامنة المستلمة"
                    }
                }
            }
        }
    }

    fun openPage(page: Int) {
        val safe = page.coerceIn(1, QuranConstants.TOTAL_PAGES)
        _currentPage.value = safe
        viewModelScope.launch {
            prefsRepo.setLastPage(safe)
        }
    }

    fun selectAyah(ayah: AyahRecord?) {
        _selectedAyah.value = ayah
    }

    suspend fun loadPageMetadata(page: Int): PageMetadataUi {
        assetsRepo.ensureInitialized()
        if (QuranConstants.isAppendixPage(page)) {
            return PageMetadataUi(
                page = page,
                surahNumber = 0,
                surahName = QuranConstants.appendixTitleForPage(page),
                juzNumber = 30,
                hizbQuarter = 240,
                ayahs = emptyList(),
                bounds = emptyList()
            )
        }
        val ayahs = assetsRepo.getAyahsForPage(page)
        val bounds = assetsRepo.getBoundsForPage(page)
        val first = ayahs.firstOrNull()
        val surahNum = first?.surah ?: 1
        return PageMetadataUi(
            page = page,
            surahNumber = surahNum,
            surahName = assetsRepo.getSurahName(surahNum),
            juzNumber = first?.juz ?: 1,
            hizbQuarter = first?.hizbQuarter ?: 1,
            ayahs = ayahs,
            bounds = bounds
        )
    }

    suspend fun loadPageBitmap(page: Int): Bitmap? {
        return assetsRepo.loadPageBitmap(page)
    }

    fun getSurahName(surahNumber: Int): String = assetsRepo.getSurahName(surahNumber)

    fun updateIndexSearch(query: String) {
        _indexSearchQuery.value = query
        viewModelScope.launch {
            if (query.trim().length >= 2) {
                _verseSearchResults.value = assetsRepo.searchAyahs(query)
            } else {
                _verseSearchResults.value = emptyList()
            }
        }
    }

    fun updateNoteSearch(query: String) {
        _noteSearchQuery.value = query
    }

    // Tafsir & Word Meanings
    fun openTafsirForAyah(ayah: AyahRecord, source: TafsirSource = TafsirSource.MUYASSAR) {
        val surahName = assetsRepo.getSurahName(ayah.surah)
        _ayahInspection.value = AyahInspectionState(
            ayah = ayah,
            surahName = surahName,
            selectedSource = source,
            tafsirText = "",
            isLoading = true
        )
        viewModelScope.launch {
            val text = assetsRepo.getTafsirText(ayah.surah, ayah.ayah, source)
            _ayahInspection.update { current ->
                if (current?.ayah?.globalNumber == ayah.globalNumber) {
                    current.copy(selectedSource = source, tafsirText = text, isLoading = false)
                } else {
                    current
                }
            }
        }
    }

    fun switchTafsirSource(source: TafsirSource) {
        val current = _ayahInspection.value ?: return
        openTafsirForAyah(current.ayah, source)
    }

    fun navigateTafsirAyah(delta: Int) {
        val current = _ayahInspection.value ?: return
        viewModelScope.launch {
            val all = assetsRepo.getAllAyahs()
            val idx = all.indexOfFirst { it.globalNumber == current.ayah.globalNumber }
            val next = all.getOrNull(idx + delta) ?: return@launch
            openTafsirForAyah(next, current.selectedSource)
        }
    }

    fun closeTafsir() {
        _ayahInspection.value = null
    }

    // Bookmarks
    fun addQuickKhatmahBookmark(page: Int, surah: Int, ayah: Int) {
        viewModelScope.launch {
            val sName = if (QuranConstants.isAppendixPage(page) || surah <= 0) {
                QuranConstants.appendixTitleForPage(page)
            } else {
                assetsRepo.getSurahName(surah)
            }
            userDataRepo.addBookmark(
                page = page,
                surah = surah,
                ayah = ayah,
                surahName = sName,
                label = "علامة الختمة",
                colorArgb = 0xFFC89B3C,
                isKhatmahPin = true
            )
            _syncToastMessage.value = "تم حفظ علامة الختمة عند الصفحة $page"
        }
    }

    fun addCustomBookmark(
        page: Int,
        surah: Int,
        ayah: Int,
        label: String,
        colorArgb: Long,
        isKhatmahPin: Boolean
    ) {
        viewModelScope.launch {
            val sName = if (QuranConstants.isAppendixPage(page) || surah <= 0) {
                QuranConstants.appendixTitleForPage(page)
            } else {
                assetsRepo.getSurahName(surah)
            }
            userDataRepo.addBookmark(
                page = page,
                surah = surah,
                ayah = ayah,
                surahName = sName,
                label = label.ifBlank { "علامة محفوظة" },
                colorArgb = colorArgb,
                isKhatmahPin = isKhatmahPin
            )
            _syncToastMessage.value = "تمت إضافة العلامة في الصفحة $page"
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { userDataRepo.deleteBookmark(id) }
    }

    // Personal Notes
    fun openNoteEditor(ayah: AyahRecord, existing: NoteEntity? = null) {
        _noteEditorTarget.value = ayah to existing
    }

    fun closeNoteEditor() {
        _noteEditorTarget.value = null
    }

    fun saveNote(ayah: AyahRecord, existingId: Long, title: String, body: String, tags: String) {
        if (body.isBlank()) return
        viewModelScope.launch {
            userDataRepo.saveNote(
                id = existingId,
                surah = ayah.surah,
                ayah = ayah.ayah,
                page = ayah.page,
                surahName = assetsRepo.getSurahName(ayah.surah),
                title = title,
                body = body,
                tags = tags
            )
            _noteEditorTarget.value = null
            _syncToastMessage.value = "تم حفظ الملاحظة"
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { userDataRepo.deleteNote(id) }
    }

    // Sharing
    fun openShareSheet(ayah: AyahRecord) {
        _sharePreviewAyah.value = ayah
    }

    fun closeShareSheet() {
        _sharePreviewAyah.value = null
    }

    fun shareVerbatimText(context: Context, ayah: AyahRecord) {
        AyahShareHelper.shareVerbatimText(context, ayah, assetsRepo.getSurahName(ayah.surah))
    }

    fun shareDesignedCard(context: Context, ayah: AyahRecord, cardTheme: ShareCardTheme) {
        AyahShareHelper.shareDesignedCard(context, ayah, assetsRepo.getSurahName(ayah.surah), cardTheme)
    }

    fun shareTafsirText(context: Context, state: AyahInspectionState) {
        if (state.tafsirText.isBlank()) return
        AyahShareHelper.shareTafsirText(
            context = context,
            ayah = state.ayah,
            surahName = state.surahName,
            source = state.selectedSource,
            tafsirText = state.tafsirText
        )
    }

    fun copyTafsirText(context: Context, state: AyahInspectionState) {
        if (state.tafsirText.isBlank()) return
        AyahShareHelper.copyTafsirText(
            context = context,
            ayah = state.ayah,
            surahName = state.surahName,
            source = state.selectedSource,
            tafsirText = state.tafsirText
        )
        _syncToastMessage.value = "تم نسخ الآية و${state.selectedSource.arabicTitle}"
    }

    fun shareTafsirCard(context: Context, state: AyahInspectionState, cardTheme: ShareCardTheme) {
        if (state.tafsirText.isBlank()) return
        AyahShareHelper.shareTafsirCard(
            context = context,
            ayah = state.ayah,
            surahName = state.surahName,
            source = state.selectedSource,
            tafsirText = state.tafsirText,
            cardTheme = cardTheme
        )
    }

    // Audio playback
    fun togglePlayback(page: Int) {
        recitationController.togglePlayPause(page, preferences.value.selectedReciterId)
    }

    fun playFromAyah(ayah: AyahRecord) {
        _selectedAyah.value = ayah
        recitationController.playFromAyah(ayah.surah, ayah.ayah, preferences.value.selectedReciterId)
    }


    fun skipNextSurah() = recitationController.skipToNextSurah()
    fun skipPreviousSurah() = recitationController.skipToPreviousSurah()
    fun playSurah(surahNum: Int) = recitationController.playSurah(surahNum)

    fun skipNextAyah() = recitationController.skipToNextAyah()
    fun skipPreviousAyah() = recitationController.skipToPreviousAyah()
    fun stopAudio() = recitationController.stopPlayback()
    fun clearAudioError() = recitationController.clearError()

    fun selectReciter(reciterId: String) {
        viewModelScope.launch {
            prefsRepo.setSelectedReciter(reciterId)
            recitationController.setReciter(reciterId)
        }
    }

    fun toggleFavoriteReciter(reciterId: String) {
        viewModelScope.launch {
            prefsRepo.toggleFavoriteReciter(reciterId)
        }
    }

    // Multi-Download Selection (Surahs, Juzs, Full Mushaf)
    fun toggleDownloadSurah(surahNumber: Int) {
        _selectedDownloadSurahs.update { current ->
            if (surahNumber in current) current - surahNumber else current + surahNumber
        }
    }

    fun toggleDownloadJuz(juzNumber: Int) {
        val juzSurahs = juzToSurahsMap[juzNumber].orEmpty()
        _selectedDownloadJuzs.update { currentJuzs ->
            val adding = juzNumber !in currentJuzs
            _selectedDownloadSurahs.update { curSurahs ->
                if (adding) curSurahs + juzSurahs else curSurahs - juzSurahs
            }
            if (adding) currentJuzs + juzNumber else currentJuzs - juzNumber
        }
    }

    fun toggleSelectAllMushaf() {
        val isAll = _selectedDownloadSurahs.value.size == 114
        if (isAll) {
            _selectedDownloadSurahs.value = emptySet()
            _selectedDownloadJuzs.value = emptySet()
        } else {
            _selectedDownloadSurahs.value = (1..114).toSet()
            _selectedDownloadJuzs.value = (1..30).toSet()
        }
    }

    fun clearDownloadSelection() {
        _selectedDownloadSurahs.value = emptySet()
        _selectedDownloadJuzs.value = emptySet()
    }

    fun startSelectedDownloads() {
        val selected = _selectedDownloadSurahs.value.sorted()
        if (selected.isEmpty()) return
        downloadManager.enqueueDownload(preferences.value.selectedReciterId, selected)
    }

    fun cancelDownloads() = downloadManager.cancelDownloads()

    fun deleteDownloadedSurah(surahNumber: Int) {
        viewModelScope.launch {
            downloadManager.deleteDownloadedSurah(preferences.value.selectedReciterId, surahNumber)
        }
    }

    fun deleteAllDownloadsForReciter() {
        viewModelScope.launch {
            downloadManager.deleteAllForReciter(preferences.value.selectedReciterId)
        }
    }

    // Preferences & Reminders
    fun cycleThemeMode() {
        val modes = ReadingThemeMode.entries
        val next = modes[(modes.indexOf(preferences.value.themeMode) + 1) % modes.size]
        setThemeMode(next)
    }

    fun setThemeMode(mode: ReadingThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setDisplayMode(mode: ReadingDisplayMode) {
        viewModelScope.launch { prefsRepo.setDisplayMode(mode) }
    }

    fun setFlexibleFontSize(sizeSp: Float) {
        viewModelScope.launch { prefsRepo.setFlexibleFontSize(sizeSp) }
    }

    fun setReversePortraitSwipe(reverse: Boolean) {
        viewModelScope.launch { prefsRepo.setReversePortraitSwipe(reverse) }
    }

    fun updateDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            prefsRepo.setDailyReminder(enabled, hour, minute)
            ReminderScheduler.scheduleDailyReminder(getApplication(), enabled, hour, minute)
        }
    }

    fun updateFridayKahfReminder(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setFridayKahfReminder(enabled)
            ReminderScheduler.scheduleFridayKahfReminder(getApplication(), enabled)
        }
    }

    // Nearby Sync (Device-to-Device Only)
    fun startNearbySend() {
        viewModelScope.launch {
            val json = userDataRepo.exportSyncJson(_currentPage.value)
            nearbySyncManager.startSending(json)
        }
    }

    fun startNearbyReceive() {
        nearbySyncManager.startReceiving()
    }

    fun connectNearbyDevice(device: DiscoveredDevice) {
        nearbySyncManager.connectToDevice(device)
    }

    fun stopNearbySync() {
        nearbySyncManager.stopAll()
    }

    fun exportSyncFile(context: Context) {
        viewModelScope.launch {
            val json = userDataRepo.exportSyncJson(_currentPage.value)
            AyahShareHelper.shareJsonFile(context, "mushaf_madinah_sync.json", json)
        }
    }

    fun importSyncFile(context: Context, uri: Uri) {
        viewModelScope.launch {
            val json = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }
            if (json.isNullOrBlank()) {
                _syncToastMessage.value = "تعذر قراءة الملف المختار"
                return@launch
            }
            runCatching {
                val summary = userDataRepo.importSyncJson(json)
                _syncToastMessage.value =
                    "تم الاستيراد: ${summary.importedBookmarks} علامة و ${summary.importedNotes} ملاحظة"
            }.onFailure {
                _syncToastMessage.value = "صيغة ملف المزامنة غير صالحة"
            }
        }
    }

    fun clearToastMessage() {
        _syncToastMessage.value = null
    }

    override fun onCleared() {
        nearbySyncManager.stopAll()
        super.onCleared()
    }
}
