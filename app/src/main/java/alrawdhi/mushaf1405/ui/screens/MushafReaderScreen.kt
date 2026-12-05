package alrawdhi.mushaf1405.ui.screens

import alrawdhi.mushaf1405.audio.PlaybackUiState
import alrawdhi.mushaf1405.data.local.BookmarkEntity
import alrawdhi.mushaf1405.data.local.UserPreferences
import alrawdhi.mushaf1405.data.model.AyahBound
import alrawdhi.mushaf1405.data.model.AyahRecord
import alrawdhi.mushaf1405.data.model.QuranConstants
import alrawdhi.mushaf1405.data.model.ReadingDisplayMode
import alrawdhi.mushaf1405.data.model.ReadingThemeMode
import alrawdhi.mushaf1405.data.model.ReciterCatalog
import alrawdhi.mushaf1405.ui.MushafViewModel
import alrawdhi.mushaf1405.ui.PageMetadataUi
import alrawdhi.mushaf1405.data.model.SurahInfo
import alrawdhi.mushaf1405.ui.components.EightPointStarMedallion
import alrawdhi.mushaf1405.ui.components.MushafPageOrnamentalFrame
import alrawdhi.mushaf1405.ui.components.SurahOrnamentalBanner
import alrawdhi.mushaf1405.ui.theme.AmiriFontFamily
import alrawdhi.mushaf1405.ui.theme.LocalMushafTokens
import alrawdhi.mushaf1405.ui.theme.ScheherazadeFontFamily
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val MUSHAF_PAGE_WIDTH = 456f
private const val MUSHAF_PAGE_HEIGHT = 672f
private const val MUSHAF_ASPECT_RATIO = MUSHAF_PAGE_WIDTH / MUSHAF_PAGE_HEIGHT

@Composable
fun MushafReaderScreen(
    viewModel: MushafViewModel,
    currentPage: Int,
    preferences: UserPreferences,
    playbackState: PlaybackUiState,
    bookmarks: List<BookmarkEntity>,
    selectedAyah: AyahRecord?,
    onOpenIndex: () -> Unit,
    onOpenBookmarksNotes: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettingsSync: () -> Unit,
    onRequestAddBookmark: (page: Int, surah: Int, ayah: Int) -> Unit,
    onShowAyahActions: (AyahRecord) -> Unit
) {
    val tokens = LocalMushafTokens.current
    val scope = rememberCoroutineScope()
    var toolsVisible by remember { mutableStateOf(true) }
    var showFontSlider by remember { mutableStateOf(false) }
    var showSurahAudioPicker by remember { mutableStateOf(false) }
    var showReciterPicker by remember { mutableStateOf(false) }
    val surahs by viewModel.surahs.collectAsStateWithLifecycle()

    val activeMeta by produceState(initialValue = PageMetadataUi(page = currentPage), key1 = currentPage) {
        value = viewModel.loadPageMetadata(currentPage)
    }

    val isCurrentPageBookmarked = remember(bookmarks, currentPage) {
        bookmarks.any { it.page == currentPage }
    }
    val isAppendixPage = QuranConstants.isAppendixPage(currentPage)

    // Auto-turn page when recitation moves to another page
    LaunchedEffect(playbackState.isPlaying, playbackState.currentPage) {
        if (playbackState.isPlaying && playbackState.currentPage in 1..QuranConstants.QURAN_PAGES && playbackState.currentPage != currentPage) {
            viewModel.openPage(playbackState.currentPage)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.pageBackground)
    ) {
        val isLandscape = maxWidth > maxHeight

        if (!isLandscape) {
            // PORTRAIT MODE: Horizontal swipe (Right to advance, Left to go back in RTL)
            val pagerState = rememberPagerState(
                initialPage = (currentPage - 1).coerceIn(0, QuranConstants.TOTAL_PAGES - 1),
                pageCount = { QuranConstants.TOTAL_PAGES }
            )

            SyncPagerWithCurrentPage(
                pagerState = pagerState,
                currentPage = currentPage,
                onUserSettledPage = { viewModel.openPage(it) }
            )

            HorizontalPager(
                state = pagerState,
                reverseLayout = preferences.reversePortraitSwipe,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("mushaf_portrait_pager")
            ) { pageIndex ->
                val pageNum = pageIndex + 1
                MushafPageCanvas(
                    pageNumber = pageNum,
                    isLandscape = false,
                    viewModel = viewModel,
                    preferences = preferences,
                    playbackState = playbackState,
                    selectedAyah = selectedAyah,
                    onTapPage = {
                        showFontSlider = false
                        toolsVisible = !toolsVisible
                    },
                    onLongPressAyah = { ayah ->
                        viewModel.selectAyah(ayah)
                        onShowAyahActions(ayah)
                    }
                )
            }
        } else {
            // LANDSCAPE MODE: Full-width page without shrinking, vertical scroll inside page + vertical swipe up/down for next/prev page
            val verticalPagerState = rememberPagerState(
                initialPage = (currentPage - 1).coerceIn(0, QuranConstants.TOTAL_PAGES - 1),
                pageCount = { QuranConstants.TOTAL_PAGES }
            )

            SyncPagerWithCurrentPage(
                pagerState = verticalPagerState,
                currentPage = currentPage,
                onUserSettledPage = { viewModel.openPage(it) }
            )

            VerticalPager(
                state = verticalPagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("mushaf_landscape_pager")
            ) { pageIndex ->
                val pageNum = pageIndex + 1
                MushafPageCanvas(
                    pageNumber = pageNum,
                    isLandscape = true,
                    viewModel = viewModel,
                    preferences = preferences,
                    playbackState = playbackState,
                    selectedAyah = selectedAyah,
                    onTapPage = {
                        showFontSlider = false
                        toolsVisible = !toolsVisible
                    },
                    onLongPressAyah = { ayah ->
                        viewModel.selectAyah(ayah)
                        onShowAyahActions(ayah)
                    }
                )
            }
        }

        // TOP OVERLAY BAR (Fades & slides in/out on page tap)
        AnimatedVisibility(
            visible = toolsVisible,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 780.dp)
        ) {
            Surface(
                color = tokens.toolbarSurface,
                shadowElevation = 6.dp,
                shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 0.8.dp,
                        color = tokens.frameGold.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Right side (in RTL): Index/Search & Bookmarks browser
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenIndex,
                            modifier = Modifier.testTag("top_index_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "فهرس السور والبحث",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onOpenBookmarksNotes,
                            modifier = Modifier.testTag("top_saved_bookmarks_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmarks,
                                contentDescription = "استعراض العلامات والملاحظات المحفوظة",
                                tint = tokens.frameGold
                            )
                        }
                    }

                    // Center: Surah Title & Juz/Page metadata
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenIndex() }
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = activeMeta.surahName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = AmiriFontFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isAppendixPage) {
                                QuranConstants.appendixSubtitleForPage(activeMeta.page)
                            } else {
                                "الجزء ${activeMeta.juzNumber} • الصفحة ${activeMeta.page}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Left side (in RTL): Add Bookmark, Theme Cycle, Display Mode / Settings
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val first = activeMeta.ayahs.firstOrNull()
                                onRequestAddBookmark(
                                    currentPage,
                                    first?.surah ?: if (isAppendixPage) 0 else activeMeta.surahNumber,
                                    first?.ayah ?: if (isAppendixPage) 0 else 1
                                )
                            },
                            modifier = Modifier.testTag("top_add_bookmark_button")
                        ) {
                            Icon(
                                imageVector = if (isCurrentPageBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd,
                                contentDescription = "إضافة علامة",
                                tint = if (isCurrentPageBookmarked) tokens.frameGold else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { viewModel.cycleThemeMode() },
                            modifier = Modifier.testTag("top_theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (preferences.themeMode == ReadingThemeMode.NIGHT) {
                                    Icons.Rounded.LightMode
                                } else {
                                    Icons.Rounded.DarkMode
                                },
                                contentDescription = "تبديل وضع القراءة الليلي",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = onOpenSettingsSync,
                            modifier = Modifier.testTag("top_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "الإعدادات والمزامنة القريبة",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // BOTTOM FLOATING DOCK (Audio sync + Quick Actions)
        AnimatedVisibility(
            visible = toolsVisible,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                // Optional Font Size / Display Mode quick bar
                AnimatedVisibility(visible = showFontSlider) {
                    Surface(
                        color = tokens.toolbarSurface,
                        shape = RoundedCornerShape(18.dp),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .border(0.8.dp, tokens.frameGold.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "وضع العرض:",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DisplayModeChip(
                                        label = "صفحة المجمع",
                                        selected = preferences.displayMode == ReadingDisplayMode.OFFICIAL_PAGES,
                                        onClick = { viewModel.setDisplayMode(ReadingDisplayMode.OFFICIAL_PAGES) }
                                    )
                                    DisplayModeChip(
                                        label = "خط مرن",
                                        selected = preferences.displayMode == ReadingDisplayMode.FLEXIBLE_TEXT,
                                        onClick = { viewModel.setDisplayMode(ReadingDisplayMode.FLEXIBLE_TEXT) }
                                    )
                                }
                            }
                            if (preferences.displayMode == ReadingDisplayMode.FLEXIBLE_TEXT) {
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "حجم الخط: ${preferences.flexibleFontSizeSp.roundToInt()}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Slider(
                                        value = preferences.flexibleFontSizeSp,
                                        onValueChange = { viewModel.setFlexibleFontSize(it) },
                                        valueRange = 18f..36f,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Main Floating Control Dock
                Surface(
                    color = tokens.toolbarSurface,
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, tokens.frameGold.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        val activeReciter = ReciterCatalog.byId(preferences.selectedReciterId)

                        // Top Header of Audio Dock: Surah & Page & Reciter Info + 114 Surah Picker Trigger
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showReciterPicker = true }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (playbackState.hasActiveQueue) {
                                        "${playbackState.currentSurahName} • آية ${playbackState.currentAyah}"
                                    } else if (isAppendixPage) {
                                        QuranConstants.appendixSubtitleForPage(currentPage)
                                    } else {
                                        "${activeMeta.surahName} • صفحة $currentPage"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "القارئ: ${activeReciter.arabicName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Interactive 114 Surah Selector Button
                            Surface(
                                onClick = { showSurahAudioPicker = true },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                border = BorderStroke(0.8.dp, tokens.frameGold.copy(alpha = 0.5f)),
                                modifier = Modifier.testTag("audio_surah_picker_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QueueMusic,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "السور (114)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        // Audio Player & Navigation Control Bar (Pages, Surahs, Ayahs, Play/Pause, Stop)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            // Previous Page Button (الصفحة السابقة)
                            IconButton(
                                onClick = { if (currentPage > 1) viewModel.openPage(currentPage - 1) },
                                enabled = currentPage > 1,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("audio_prev_page_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "الصفحة السابقة",
                                    tint = if (currentPage > 1) tokens.frameGold else tokens.frameGold.copy(alpha = 0.25f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Previous Surah Button (السورة السابقة)
                            IconButton(
                                onClick = { viewModel.skipPreviousSurah() },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("audio_prev_surah_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FastRewind,
                                    contentDescription = "السورة السابقة",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            // Previous Ayah Button (الآية السابقة)
                            IconButton(
                                onClick = { viewModel.skipPreviousAyah() },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("audio_prev_ayah_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipPrevious,
                                    contentDescription = "الآية السابقة",
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            // Main Play / Pause Button (تشغيل / إيقاف مؤقت)
                            FilledIconButton(
                                onClick = { viewModel.togglePlayback(currentPage) },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("audio_play_pause_button")
                            ) {
                                if (playbackState.isBuffering && playbackState.isPlaying) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (playbackState.isPlaying) "إيقاف مؤقت" else "تشغيل التلاوة",
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            // Next Ayah Button (الآية التالية)
                            IconButton(
                                onClick = { viewModel.skipNextAyah() },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("audio_next_ayah_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "الآية التالية",
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            // Next Surah Button (السورة التالية)
                            IconButton(
                                onClick = { viewModel.skipNextSurah() },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("audio_next_surah_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FastForward,
                                    contentDescription = "السورة التالية",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            // Next Page Button (الصفحة التالية)
                            IconButton(
                                onClick = { if (currentPage < QuranConstants.TOTAL_PAGES) viewModel.openPage(currentPage + 1) },
                                enabled = currentPage < QuranConstants.TOTAL_PAGES,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("audio_next_page_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "الصفحة التالية",
                                    tint = if (currentPage < QuranConstants.TOTAL_PAGES) tokens.frameGold else tokens.frameGold.copy(alpha = 0.25f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Stop Audio Button (إيقاف تام)
                            IconButton(
                                onClick = { viewModel.stopAudio() },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("audio_stop_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = "إيقاف التلاوة",
                                    tint = if (playbackState.hasActiveQueue || playbackState.isPlaying) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (!playbackState.errorMessage.isNullOrBlank()) {
                            Text(
                                text = playbackState.errorMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp)
                            )
                        }

                        Spacer(Modifier.height(4.dp))

                        // Quick Feature Actions Row
                        val hasAyahTarget = !isAppendixPage && (selectedAyah ?: activeMeta.ayahs.firstOrNull()) != null
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DockActionItem(
                                icon = Icons.AutoMirrored.Rounded.MenuBook,
                                label = "التفسير",
                                tag = "dock_tafsir_button",
                                enabled = hasAyahTarget,
                                onClick = {
                                    val target = selectedAyah ?: activeMeta.ayahs.firstOrNull()
                                    if (target != null) viewModel.openTafsirForAyah(target)
                                }
                            )
                            DockActionItem(
                                icon = Icons.Rounded.EditNote,
                                label = "ملاحظة",
                                tag = "dock_note_button",
                                enabled = hasAyahTarget,
                                onClick = {
                                    val target = selectedAyah ?: activeMeta.ayahs.firstOrNull()
                                    if (target != null) viewModel.openNoteEditor(target)
                                }
                            )
                            DockActionItem(
                                icon = Icons.Rounded.Share,
                                label = "مشاركة",
                                tag = "dock_share_button",
                                enabled = hasAyahTarget,
                                onClick = {
                                    val target = selectedAyah ?: activeMeta.ayahs.firstOrNull()
                                    if (target != null) viewModel.openShareSheet(target)
                                }
                            )
                            DockActionItem(
                                icon = Icons.Rounded.FormatSize,
                                label = "الخط والعرض",
                                tag = "dock_display_button",
                                onClick = { showFontSlider = !showFontSlider }
                            )
                            DockActionItem(
                                icon = Icons.Rounded.CloudDownload,
                                label = "التنزيلات",
                                tag = "dock_downloads_button",
                                onClick = onOpenDownloads
                            )
                            DockActionItem(
                                icon = Icons.AutoMirrored.Rounded.List,
                                label = "الفهرس",
                                tag = "dock_index_button",
                                onClick = onOpenIndex
                            )
                        }
                    }
                }
            }
        }

        if (showSurahAudioPicker) {
            SurahAudioPickerDialog(
                surahs = surahs,
                currentSurahNumber = if (playbackState.hasActiveQueue) playbackState.currentSurah else activeMeta.surahNumber,
                onSelectSurah = { surah ->
                    viewModel.openPage(surah.startPage)
                    viewModel.playSurah(surah.number)
                    showSurahAudioPicker = false
                },
                onDismiss = { showSurahAudioPicker = false }
            )
        }

        if (showReciterPicker) {
            ReciterDirectoryBottomSheet(
                selectedReciterId = preferences.selectedReciterId,
                favoriteReciterIds = preferences.favoriteReciterIds,
                onSelectReciter = { reciterId ->
                    viewModel.selectReciter(reciterId)
                    showReciterPicker = false
                },
                onToggleFavorite = { reciterId ->
                    viewModel.toggleFavoriteReciter(reciterId)
                },
                onDismiss = { showReciterPicker = false }
            )
        }
    }
}

@Composable
private fun SyncPagerWithCurrentPage(
    pagerState: androidx.compose.foundation.pager.PagerState,
    currentPage: Int,
    onUserSettledPage: (Int) -> Unit
) {
    val latestCurrentPage by rememberUpdatedState(currentPage)
    val latestOnUserSettled by rememberUpdatedState(onUserSettledPage)
    var isProgrammaticMove by remember { mutableStateOf(false) }

    LaunchedEffect(currentPage) {
        val target = (currentPage - 1).coerceIn(0, QuranConstants.TOTAL_PAGES - 1)
        if (pagerState.currentPage != target || pagerState.settledPage != target) {
            isProgrammaticMove = true
            try {
                if (kotlin.math.abs(pagerState.currentPage - target) == 1) {
                    pagerState.animateScrollToPage(target)
                } else {
                    pagerState.scrollToPage(target)
                }
            } finally {
                isProgrammaticMove = false
            }
        }
    }

    LaunchedEffect(pagerState) {
        var wasScrolling = false
        snapshotFlow {
            Triple(pagerState.isScrollInProgress, pagerState.settledPage, isProgrammaticMove)
        }.collect { (isScrolling, settledIdx, programmatic) ->
            if (isScrolling && !programmatic) {
                wasScrolling = true
            } else if (!isScrolling && wasScrolling && !programmatic) {
                wasScrolling = false
                val settledPage = settledIdx + 1
                if (settledPage != latestCurrentPage) {
                    latestOnUserSettled(settledPage)
                }
            } else if (!isScrolling && programmatic) {
                wasScrolling = false
            }
        }
    }
}

@Composable
private fun MushafPageCanvas(
    pageNumber: Int,
    isLandscape: Boolean,
    viewModel: MushafViewModel,
    preferences: UserPreferences,
    playbackState: PlaybackUiState,
    selectedAyah: AyahRecord?,
    onTapPage: () -> Unit,
    onLongPressAyah: (AyahRecord) -> Unit
) {
    val tokens = LocalMushafTokens.current
    val pageMeta by produceState(initialValue = PageMetadataUi(page = pageNumber), key1 = pageNumber) {
        value = viewModel.loadPageMetadata(pageNumber)
    }

    val activeHighlightKey: Pair<Int, Int>? = when {
        playbackState.isPlaying && playbackState.currentPage == pageNumber ->
            playbackState.currentSurah to playbackState.currentAyah
        selectedAyah != null && selectedAyah.page == pageNumber ->
            selectedAyah.surah to selectedAyah.ayah
        else -> null
    }

    if (preferences.displayMode == ReadingDisplayMode.OFFICIAL_PAGES) {
        val pageBitmap by produceState<Bitmap?>(initialValue = null, key1 = pageNumber) {
            value = viewModel.loadPageBitmap(pageNumber)
        }
        val colorFilter = remember(preferences.themeMode) {
            when (preferences.themeMode) {
                ReadingThemeMode.NIGHT -> ColorFilter.colorMatrix(
                    ColorMatrix(
                        floatArrayOf(
                            -0.92f, 0f, 0f, 0f, 234f,
                            0f, -0.89f, 0f, 0f, 227f,
                            0f, 0f, -0.82f, 0f, 210f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
                ReadingThemeMode.SEPIA -> ColorFilter.colorMatrix(
                    ColorMatrix(
                        floatArrayOf(
                            0.96f, 0f, 0f, 0f, 4f,
                            0f, 0.92f, 0f, 0f, 0f,
                            0f, 0f, 0.80f, 0f, -14f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
                ReadingThemeMode.PARCHMENT -> null
            }
        }

        if (!isLandscape) {
            // Portrait: Maximize width edge-to-edge while keeping page strictly between status bar and navigation buttons
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.pageBackground)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                OfficialPageInteractiveSurface(
                    bitmap = pageBitmap,
                    colorFilter = colorFilter,
                    pageMeta = pageMeta,
                    activeHighlightKey = activeHighlightKey,
                    modifier = Modifier.fillMaxSize(),
                    onTap = onTapPage,
                    onLongPressAyah = onLongPressAyah
                )
            }
        } else {
            // Landscape: Fill full width without shrinking, vertical scroll inside page
            val scrollState = rememberScrollState()
            var containerHeightPx by remember { mutableStateOf(0) }
            var imageWidthPx by remember { mutableStateOf(0) }

            // Auto-scroll vertically to keep currently playing Ayah visible in Landscape mode
            LaunchedEffect(activeHighlightKey, imageWidthPx, containerHeightPx) {
                if (activeHighlightKey != null && imageWidthPx > 0 && containerHeightPx > 0) {
                    val targetBound = pageMeta.bounds.firstOrNull {
                        it.surah == activeHighlightKey.first && it.ayah == activeHighlightKey.second
                    }
                    if (targetBound != null) {
                        val scale = imageWidthPx / MUSHAF_PAGE_WIDTH
                        val centerY = ((targetBound.minY + targetBound.maxY) / 2f) * scale
                        val desiredScroll = (centerY - containerHeightPx / 2f).toInt().coerceAtLeast(0)
                        scrollState.animateScrollTo(desiredScroll)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.pageBackground)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .onSizeChanged { containerHeightPx = it.height }
                    .verticalScroll(scrollState)
            ) {
                OfficialPageInteractiveSurface(
                    bitmap = pageBitmap,
                    colorFilter = colorFilter,
                    pageMeta = pageMeta,
                    activeHighlightKey = activeHighlightKey,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(MUSHAF_ASPECT_RATIO)
                        .onSizeChanged { imageWidthPx = it.width },
                    onTap = onTapPage,
                    onLongPressAyah = onLongPressAyah
                )
            }
        }
    } else {
        // Flexible Text Mode (Uses exact unmodified official Uthmanic text with adjustable font size)
        val scrollState = rememberScrollState()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.pageBackground)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            MushafPageOrnamentalFrame()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .pointerInput(pageMeta.ayahs) {
                        detectTapGestures(onTap = { onTapPage() })
                    }
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (QuranConstants.isAppendixPage(pageNumber)) {
                    SurahOrnamentalBanner(
                        surahName = QuranConstants.appendixTitleForPage(pageNumber),
                        subtitle = "الصفحة $pageNumber"
                    )
                    Text(
                        text = appendixFlexibleText(pageNumber),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = ScheherazadeFontFamily,
                            fontSize = preferences.flexibleFontSizeSp.sp,
                            lineHeight = (preferences.flexibleFontSizeSp * 1.75f).sp,
                            color = tokens.pageInk
                        ),
                        textAlign = TextAlign.Justify,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                    Surface(
                        onClick = { viewModel.setDisplayMode(ReadingDisplayMode.OFFICIAL_PAGES) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, tokens.frameGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 8.dp)
                    ) {
                        Text(
                            text = "عرض الصفحة المبروزة الرسمية",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                } else {
                    val groupedBySurah = pageMeta.ayahs.groupBy { it.surah }
                    groupedBySurah.forEach { (surahNum, ayahs) ->
                        if (ayahs.firstOrNull()?.ayah == 1) {
                            SurahOrnamentalBanner(
                                surahName = viewModel.getSurahName(surahNum),
                                subtitle = "الصفحة $pageNumber"
                            )
                        }
                        ayahs.forEach { ayah ->
                            val isHighlighted = activeHighlightKey?.first == ayah.surah &&
                                activeHighlightKey.second == ayah.ayah
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isHighlighted) tokens.highlightFill else Color.Transparent)
                                    .pointerInput(ayah) {
                                        detectTapGestures(
                                            onTap = { onTapPage() },
                                            onLongPress = { onLongPressAyah(ayah) }
                                        )
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${ayah.textUthmani} ﴿${ayah.ayah}﴾",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = ScheherazadeFontFamily,
                                        fontSize = preferences.flexibleFontSizeSp.sp,
                                        lineHeight = (preferences.flexibleFontSizeSp * 1.75f).sp,
                                        color = tokens.pageInk
                                    ),
                                    textAlign = TextAlign.Justify,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun appendixFlexibleText(pageNumber: Int): String = when (pageNumber) {
    605 -> """
        صَدَقَ اللهُ العَظِيمُ، وَبَلَّغَ رَسُولُهُ النَّبِيُّ الكَرِيمُ، وَنَحْنُ عَلَى ذَلِكَ مِنَ الشَّاهِدِينَ.
        اللَّهُمَّ ارْحَمْنَا بِالقُرْآنِ العَظِيمِ، وَاجْعَلْهُ لَنَا إِمَاماً وَنُوراً وَهُدًى وَرَحْمَةً.
        اللَّهُمَّ ذَكِّرْنَا مِنْهُ مَا نُسِّينَا، وَعَلِّمْنَا مِنْهُ مَا جَهِلْنَا، وَارْزُقْنَا تِلَاوَتَهُ آنَاءَ اللَّيْلِ وَأَطْرَافَ النَّهَارِ، وَاجْعَلْهُ لَنَا حُجَّةً يَا رَبَّ العَالَمِينَ.
        اللَّهُمَّ أَصْلِحْ لَنَا دِينَنَا الَّذِي هُوَ عِصْمَةُ أَمْرِنَا، وَأَصْلِحْ لَنَا دُنْيَانَا الَّتِي فِيهَا مَعَاشُنَا، وَأَصْلِحْ لَنَا آخِرَتَنَا الَّتِي فِيهَا مَعَادُنَا، وَاجْعَلِ الحَيَاةَ زِيَادَةً لَنَا فِي كُلِّ خَيْرٍ، وَاجْعَلِ المَوْتَ رَاحَةً لَنَا مِنْ كُلِّ شَرٍّ.
        اللَّهُمَّ اجْعَلْ خَيْرَ أَعْمَارِنَا أَوَاخِرَهَا، وَخَيْرَ أَعْمَالِنَا خَوَاتِمَهَا، وَخَيْرَ أَيَّامِنَا يَوْمَ نَلْقَاكَ فِيهِ.
    """.trimIndent()
    606 -> """
        اللَّهُمَّ إِنَّا نَسْأَلُكَ عِيشَةً هَنِيَّةً، وَمِيتَةً سَوِيَّةً، وَمَرَدًّا غَيْرَ مُخْزٍ وَلَا فَاضِحٍ.
        اللَّهُمَّ إِنَّا نَسْأَلُكَ خَيْرَ المَسْأَلَةِ، وَخَيْرَ الدُّعَاءِ، وَخَيْرَ النَّجَاحِ، وَخَيْرَ العِلْمِ، وَخَيْرَ العَمَلِ، وَخَيْرَ الثَّوَابِ، وَخَيْرَ الحَيَاةِ، وَخَيْرَ المَمَاتِ، وَثَبِّتْنَا وَثَقِّلْ مَوَازِينَنَا، وَحَقِّقْ إِيمَانَنَا، وَارْفَعْ دَرَجَاتِنَا، وَتَقَبَّلْ صَلَاتَنَا، وَاغْفِرْ خَطِيئَاتِنَا، وَنَسْأَلُكَ العُلَا مِنَ الجَنَّةِ.
        اللَّهُمَّ انْقُلْنَا بِالقُرْآنِ مِنَ الشَّقَاءِ إِلَى السَّعَادَةِ، وَمِنَ النَّارِ إِلَى الجَنَّةِ، وَمِنَ الضَّلَالِ إِلَى الهِدَايَةِ، وَمِنَ الذُّلِّ إِلَى العِزِّ.
        اللَّهُمَّ تَقَبَّلْ مِنَّا خَتْمَ القُرْآنِ الكَرِيمِ، وَتَجَاوَزْ عَمَّا كَانَ فِيهِ مِنْ زَلَلٍ أَوْ تَقْصِيرٍ، وَصَلِّ اللَّهُمَّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ وَعَلَى آلِهِ وَصَحْبِهِ أَجْمَعِينَ، وَآخِرُ دَعْوَانَا أَنِ الحَمْدُ لِلَّهِ رَبِّ العَالَمِينَ.
    """.trimIndent()
    607 -> """
        علامات الوقف في المصحف الشريف:
        • (مـ) علامة الوقف اللازم: يلزم الوقف عندها لأن الوصل قد يوهم غير المعنى المراد.
        • (لا) علامة الوقف الممنوع: لا يصح الوقف عندها لتعلق ما بعدها بما قبلها لفظاً ومعنى.
        • (ج) علامة الوقف الجائز: يجوز الوقف عندها ويجوز الوصل على حد سواء.
        • (صلى) علامة الوقف الجائز مع كون الوصل أولى.
        • (قلى) علامة الوقف الجائز مع كون الوقف أولى.
        • (∴ ∴) علامة تعانق الوقف: يجوز الوقف على أحد الموضعين دون الآخر.
    """.trimIndent()
    608 -> """
        مصطلحات الضبط والعلامات في مصحف المدينة:
        • (۝) رأس الآية وبداخلها رقمها.
        • (۞) علامة بداية الحزب أو نصفه أو ربعه.
        • (۩ / السجدة) علامة موضع سجود التلاوة؛ يُستحب السجود عند تلاوته.
        • (س) علامة السكتة اللطيفة بدون تنفس بمقدار حركتين.
        • (هـ / ○) الصفر المستدير فوق الحرف يدل على زيادته فلا يُنطق وصلاً ولا وقفاً.
        • (٠) الصفر المستطيل القائم فوق الألف يدل على زيادتها وصلاً وإثباتها وقفاً.
        • (~) علامة المد الزائد على المد الطبيعي.
    """.trimIndent()
    609 -> """
        أحكام النون الساكنة والتنوين:
        ١. الإظهار الحلقي: النطق بالنون أو التنوين واضحاً بلا غنة عند (ء هـ ع ح غ خ).
        ٢. الإدغام: إدخال النون في الحرف التالي عند حروف (يرملون)؛ بغنة في (ينمو) وبغير غنة في (ل ر).
        ٣. الإقلاب: قلب النون الساكنة أو التنوين ميماً مخفاة بغنة عند حرف (ب).
        ٤. الإخفاء الحقيقي: النطق بالحرف بين الإظهار والإدغام مع غنة بمقدار حركتين عند بقية الحروف.

        أحكام الميم الساكنة:
        • الإدغام الشفوي عند (م) مع الغنة.
        • الإخفاء الشفوي عند (ب) مع الغنة.
        • الإظهار الشفوي عند بقية حروف الهجاء.
    """.trimIndent()
    else -> """
        أحكام المدود والقلقلة ومراتب التفخيم:
        • المد الطبيعي (حركتان): ألف ساكنة قبلها فتح، أو واو ساكنة قبلها ضم، أو ياء ساكنة قبلها كسر.
        • المد المتصل (٤ أو ٥ حركات): أن يأتي حرف المد وبعده همزة في كلمة واحدة.
        • المد المنفصل (٤ أو ٥ حركات): أن يأتي حرف المد آخر كلمة والهمزة أول الكلمة التالية.
        • المد اللازم (٦ حركات): أن يأتي بعد حرف المد حرف ساكن سكوناً أصلياً.
        • حروف القلقلة (قطب جد): ق ط ب ج د وتُقلقل إذا سكنت.
        • حروف التفخيم (خص ضغط قظ): تُفخَّم دائماً بخلاف حروف الاستفال المرققة.
    """.trimIndent()
}

@Composable
private fun OfficialPageInteractiveSurface(
    bitmap: Bitmap?,
    colorFilter: ColorFilter?,
    pageMeta: PageMetadataUi,
    activeHighlightKey: Pair<Int, Int>?,
    modifier: Modifier = Modifier,
    onTap: () -> Unit,
    onLongPressAyah: (AyahRecord) -> Unit
) {
    val tokens = LocalMushafTokens.current
    var drawnSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = modifier
            .onSizeChanged { drawnSize = it }
            .pointerInput(pageMeta.bounds, pageMeta.ayahs, drawnSize) {
                detectTapGestures(
                    onTap = { onTap() },
                    onLongPress = { offset ->
                        if (drawnSize.width > 0 && drawnSize.height > 0) {
                            val imgX = (offset.x / drawnSize.width) * MUSHAF_PAGE_WIDTH
                            val imgY = (offset.y / drawnSize.height) * MUSHAF_PAGE_HEIGHT
                            val hitBound = pageMeta.bounds.firstOrNull { b ->
                                imgX >= b.minX - 16 && imgX <= b.maxX + 16 &&
                                    imgY >= b.minY - 12 && imgY <= b.maxY + 12
                            }
                            val matchedAyah = if (hitBound != null) {
                                pageMeta.ayahs.firstOrNull {
                                    it.surah == hitBound.surah && it.ayah == hitBound.ayah
                                }
                            } else {
                                // Closest ayah fallback by Y distance
                                val nearest = pageMeta.bounds.minByOrNull { b ->
                                    val cy = (b.minY + b.maxY) / 2f
                                    kotlin.math.abs(cy - imgY)
                                }
                                pageMeta.ayahs.firstOrNull {
                                    nearest != null && it.surah == nearest.surah && it.ayah == nearest.ayah
                                }
                            }
                            if (matchedAyah != null) {
                                onLongPressAyah(matchedAyah)
                            }
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        if (bitmap == null) {
            CircularProgressIndicator(color = tokens.frameGold)
        } else {
            val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
            Image(
                bitmap = imageBitmap,
                contentDescription = "صفحة ${pageMeta.page} من مصحف المدينة",
                contentScale = ContentScale.FillBounds,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize()
            )
            if (activeHighlightKey != null) {
                val activeBounds = pageMeta.bounds.filter {
                    it.surah == activeHighlightKey.first && it.ayah == activeHighlightKey.second
                }
                if (activeBounds.isNotEmpty()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sx = size.width / MUSHAF_PAGE_WIDTH
                        val sy = size.height / MUSHAF_PAGE_HEIGHT
                        for (b in activeBounds) {
                            val padX = 4f * sx
                            val padY = 2f * sy
                            drawRoundRect(
                                color = tokens.highlightFill,
                                topLeft = Offset(b.minX * sx - padX, b.minY * sy - padY),
                                size = Size((b.maxX - b.minX) * sx + padX * 2, (b.maxY - b.minY) * sy + padY * 2),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DisplayModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun DockActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tag: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            maxLines = 1
        )
    }
}

@Composable
private fun SurahAudioPickerDialog(
    surahs: List<SurahInfo>,
    currentSurahNumber: Int,
    onSelectSurah: (SurahInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalMushafTokens.current
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(surahs, searchQuery) {
        if (searchQuery.isBlank()) surahs
        else {
            val q = searchQuery.trim()
            surahs.filter {
                it.number.toString() == q || it.name.contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "اختيار السورة لتشغيل التلاوة (114)",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث باسم السورة أو رقمها...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.number }) { surah ->
                        val isCurrent = surah.number == currentSurahNumber
                        Surface(
                            onClick = { onSelectSurah(surah) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(
                                0.8.dp,
                                if (isCurrent) tokens.frameGold else tokens.frameGold.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    EightPointStarMedallion(numberText = "${surah.number}", size = 34.dp)
                                    Column {
                                        Text(
                                            text = surah.name,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = AmiriFontFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            text = "${surah.ayahCount} آية • ${if (surah.isMeccan) "مكية" else "مدنية"} • صفحة ${surah.startPage}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.PlayCircle,
                                    contentDescription = "تشغيل ${surah.name}",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

