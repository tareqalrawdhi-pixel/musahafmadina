package alrawdhi.mushaf1405.ui.screens

import alrawdhi.mushaf1405.data.local.QuranAssetsRepository
import alrawdhi.mushaf1405.data.model.JuzInfo
import alrawdhi.mushaf1405.data.model.ReciterCatalog
import alrawdhi.mushaf1405.data.model.ReciterInfo
import alrawdhi.mushaf1405.data.model.SurahInfo
import alrawdhi.mushaf1405.ui.DownloadUiState
import alrawdhi.mushaf1405.ui.MushafViewModel
import alrawdhi.mushaf1405.ui.components.EightPointStarMedallion
import alrawdhi.mushaf1405.ui.components.IslamicGeometricWatermark
import alrawdhi.mushaf1405.ui.theme.AmiriFontFamily
import alrawdhi.mushaf1405.ui.theme.LocalMushafTokens
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    viewModel: MushafViewModel,
    selectedReciterId: String,
    favoriteReciterIds: Set<String>,
    surahs: List<SurahInfo>,
    juzList: List<JuzInfo>,
    downloadState: DownloadUiState,
    onBack: () -> Unit
) {
    val tokens = LocalMushafTokens.current
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Surahs, 1 = Juzs, 2 = Full Mushaf
    var searchQuery by remember { mutableStateOf("") }
    var openDirectoryFavoritesOnly by remember { mutableStateOf(false) }
    var showReciterDirectory by remember { mutableStateOf(false) }
    var surahPendingDelete by remember { mutableStateOf<SurahInfo?>(null) }
    var showConfirmDeleteAll by remember { mutableStateOf(false) }

    val downloadedMap = remember(downloadState.downloadedSurahs) {
        downloadState.downloadedSurahs.associateBy { it.surahNumber }
    }
    val activeReciter = remember(selectedReciterId) {
        ReciterCatalog.byId(selectedReciterId)
    }

    val numericQuery = remember(searchQuery) {
        searchQuery
            .replace("سورة", "")
            .replace("سوره", "")
            .replace("الجزء", "")
            .replace("جزء", "")
            .trim()
            .toIntOrNull()
    }

    val filteredSurahs = remember(surahs, searchQuery, numericQuery) {
        if (searchQuery.isBlank()) surahs
        else {
            val norm = QuranAssetsRepository.normalizeArabic(searchQuery)
            surahs.filter { s ->
                (numericQuery != null && s.number == numericQuery) ||
                    QuranAssetsRepository.normalizeArabic(s.name).contains(norm)
            }
        }
    }

    val filteredJuzs = remember(juzList, searchQuery, numericQuery) {
        if (searchQuery.isBlank()) juzList
        else {
            val norm = QuranAssetsRepository.normalizeArabic(searchQuery)
            juzList.filter { j ->
                (numericQuery != null && j.number == numericQuery) ||
                    QuranAssetsRepository.normalizeArabic(j.arabicName).contains(norm)
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "تنزيل التلاوات والقراء",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            openDirectoryFavoritesOnly = false
                            showReciterDirectory = true
                        },
                        modifier = Modifier.testTag("open_all_reciters_button")
                    ) {
                        Icon(
                            Icons.Rounded.People,
                            contentDescription = "تصفح كل القراء والمفضلة",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            if (downloadState.selectedSurahs.isNotEmpty() || downloadState.isDownloading) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        if (downloadState.isDownloading) {
                            Text(
                                text = "جاري التحميل: ${downloadState.currentSurahName} (${downloadState.progressPercent}%)",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { downloadState.progressPercent / 100f },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { viewModel.cancelDownloads() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("إيقاف التحميل")
                            }
                        } else {
                            val sizeLabel = formatMb(downloadState.estimatedSizeMb)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "المحدد: ${downloadState.selectedSurahs.size} سورة (${downloadState.estimatedAyahCount} آية جديدة)",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = "الحجم الإجمالي المتوقع: $sizeLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                TextButton(onClick = { viewModel.clearDownloadSelection() }) {
                                    Text("إلغاء التحديد")
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = { viewModel.startSelectedDownloads() },
                                enabled = downloadState.estimatedAyahCount > 0,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("start_multi_download_button")
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (downloadState.estimatedAyahCount > 0) "بدء التنزيل ($sizeLabel)"
                                    else "السور المحددة محمّلة بالفعل"
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.pageBackground)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            IslamicGeometricWatermark()

            Column(
                modifier = Modifier
                    .widthIn(max = 860.dp)
                    .fillMaxSize()
            ) {
                // Unified Search Input for Surahs & Juzs
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث عن سورة أو جزء...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("downloads_search_input")
                )

                // Active Reciter Card + Unified All Reciters / Favorites Directory Triggers
                val isActiveFavorite = activeReciter.id in favoriteReciterIds
                Surface(
                    onClick = {
                        openDirectoryFavoritesOnly = false
                        showReciterDirectory = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .border(0.9.dp, tokens.frameGold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .testTag("active_reciter_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "القارئ الحالي:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = activeReciter.arabicName,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 20.sp,
                                    lineHeight = 28.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeReciter.styleLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { viewModel.toggleFavoriteReciter(activeReciter.id) },
                            modifier = Modifier.testTag("active_reciter_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (isActiveFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = if (isActiveFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                                tint = if (isActiveFavorite) tokens.frameGold else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = true,
                        onClick = {
                            openDirectoryFavoritesOnly = false
                            showReciterDirectory = true
                        },
                        label = { Text("جميع القراء (${ReciterCatalog.reciters.size})") },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.People,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("browse_all_reciters_button")
                    )
                    FilterChip(
                        selected = favoriteReciterIds.isNotEmpty(),
                        onClick = {
                            openDirectoryFavoritesOnly = true
                            showReciterDirectory = true
                        },
                        label = { Text("المفضلة (${favoriteReciterIds.size})") },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = tokens.frameGold
                            )
                        },
                        modifier = Modifier.testTag("browse_favorite_reciters_button")
                    )
                }

                // Summary of already downloaded Surahs for current reciter
                val totalLocalBytes = downloadState.downloadedSurahs.sumOf { it.totalBytes }
                if (downloadState.downloadedSurahs.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "المحفوظ دون اتصال: ${downloadState.downloadedSurahs.size} سورة (${formatMb(totalLocalBytes / (1024.0 * 1024.0))})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(onClick = { showConfirmDeleteAll = true }) {
                            Text("حذف الكل", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                TabRow(
                    selectedTabIndex = modeTab,
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                ) {
                    Tab(selected = modeTab == 0, onClick = { modeTab = 0 }, text = { Text("عدة سور") })
                    Tab(selected = modeTab == 1, onClick = { modeTab = 1 }, text = { Text("أجزاء") })
                    Tab(selected = modeTab == 2, onClick = { modeTab = 2 }, text = { Text("المصحف كاملاً") })
                }

                val listBottomPad = if (downloadState.selectedSurahs.isNotEmpty() || downloadState.isDownloading) 16.dp else 80.dp

                when (modeTab) {
                    0 -> {
                        if (filteredSurahs.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "لا توجد سورة مطابقة لـ \"$searchQuery\"",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 12.dp,
                                    bottom = listBottomPad
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(filteredSurahs, key = { it.number }) { surah ->
                                    val isDownloaded = downloadedMap.containsKey(surah.number)
                                    val isSelected = surah.number in downloadState.selectedSurahs
                                    val reciter = ReciterCatalog.byId(selectedReciterId)
                                    val estMb = (surah.ayahCount * reciter.kbPerAyahEstimate) / 1024.0

                                    Surface(
                                        onClick = { viewModel.toggleDownloadSurah(surah.number) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(0.8.dp, tokens.frameGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Checkbox(
                                                    checked = isSelected || isDownloaded,
                                                    enabled = !isDownloaded,
                                                    onCheckedChange = { viewModel.toggleDownloadSurah(surah.number) }
                                                )
                                                EightPointStarMedallion(numberText = "${surah.number}", size = 36.dp)
                                                Spacer(Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        text = surah.name,
                                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily)
                                                    )
                                                    Text(
                                                        text = "${surah.ayahCount} آية • ~${formatMb(estMb)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            if (isDownloaded) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        Icons.Rounded.CloudDone,
                                                        contentDescription = "محفوظة",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                    IconButton(onClick = { surahPendingDelete = surah }) {
                                                        Icon(
                                                            Icons.Rounded.DeleteOutline,
                                                            contentDescription = "حذف السورة",
                                                            tint = MaterialTheme.colorScheme.error
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (filteredJuzs.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "لا يوجد جزء مطابق لـ \"$searchQuery\"",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 12.dp,
                                    bottom = listBottomPad
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(filteredJuzs, key = { it.number }) { juz ->
                                    val isSelected = juz.number in downloadState.selectedJuzs
                                    Surface(
                                        onClick = { viewModel.toggleDownloadJuz(juz.number) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(0.8.dp, tokens.frameGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = isSelected,
                                                onCheckedChange = { viewModel.toggleDownloadJuz(juz.number) }
                                            )
                                            EightPointStarMedallion(numberText = "${juz.number}", size = 38.dp)
                                            Spacer(Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = juz.arabicName,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily)
                                                )
                                                Text(
                                                    text = "تحديد سور الجزء تلقائياً وحساب الحجم المتوقع",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        val reciter = ReciterCatalog.byId(selectedReciterId)
                        val totalMushafMb = (6236 * reciter.kbPerAyahEstimate) / 1024.0
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = listBottomPad),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, tokens.frameGold.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "المصحف المرتل كاملاً (114 سورة • 6236 آية)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "القارئ: ${reciter.arabicName} (${reciter.styleLabel})",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "الحجم الإجمالي المتوقع للمصحف كاملاً: ${formatMb(totalMushafMb)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Button(
                                        onClick = { viewModel.toggleSelectAllMushaf() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        if (downloadState.isFullMushafSelected) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            Text("تم تحديد المصحف كاملاً (اضغط لإلغاء التحديد)")
                                        } else {
                                            Text("تحديد المصحف كاملاً للتنزيل")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Surah Deletion Confirmation Dialog
    if (surahPendingDelete != null) {
        val surah = surahPendingDelete!!
        val reciter = ReciterCatalog.byId(selectedReciterId)
        AlertDialog(
            onDismissRequest = { surahPendingDelete = null },
            icon = {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = "تأكيد حذف الملفات الصوتية",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "هل أنت متأكد من حذف الملفات الصوتية المحملة لـ (${surah.name}) بصوت القارئ ${reciter.arabicName}؟",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteDownloadedSurah(surah.number)
                        surahPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { surahPendingDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Delete All Confirmation Dialog
    if (showConfirmDeleteAll) {
        val reciter = ReciterCatalog.byId(selectedReciterId)
        AlertDialog(
            onDismissRequest = { showConfirmDeleteAll = false },
            icon = {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = "تأكيد حذف جميع التنزيلات",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "هل أنت متأكد من حذف جميع السور الصوتية المحملة دون اتصال (${downloadState.downloadedSurahs.size} سورة) للقارئ ${reciter.arabicName}؟",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAllDownloadsForReciter()
                        showConfirmDeleteAll = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف الكل")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteAll = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showReciterDirectory) {
        ReciterDirectoryBottomSheet(
            selectedReciterId = selectedReciterId,
            favoriteReciterIds = favoriteReciterIds,
            initialFavoritesOnly = openDirectoryFavoritesOnly,
            onSelectReciter = { reciterId ->
                viewModel.selectReciter(reciterId)
                showReciterDirectory = false
            },
            onToggleFavorite = { reciterId ->
                viewModel.toggleFavoriteReciter(reciterId)
            },
            onDismiss = { showReciterDirectory = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReciterDirectoryBottomSheet(
    selectedReciterId: String,
    favoriteReciterIds: Set<String>,
    initialFavoritesOnly: Boolean = false,
    onSelectReciter: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalMushafTokens.current
    var reciterQuery by remember { mutableStateOf("") }
    var favoritesTabOnly by remember(initialFavoritesOnly) { mutableStateOf(initialFavoritesOnly) }

    val filteredReciters = remember(reciterQuery, favoritesTabOnly, favoriteReciterIds, selectedReciterId) {
        val norm = QuranAssetsRepository.normalizeArabic(reciterQuery)
        ReciterCatalog.reciters
            .filter { r ->
                val matchesFav = !favoritesTabOnly || r.id in favoriteReciterIds
                val matchesQuery = reciterQuery.isBlank() ||
                    QuranAssetsRepository.normalizeArabic(r.arabicName).contains(norm) ||
                    r.styleLabel.contains(reciterQuery, ignoreCase = true)
                matchesFav && matchesQuery
            }
            .sortedWith(
                compareByDescending<ReciterInfo> { it.id in favoriteReciterIds }
                    .thenByDescending { it.id == selectedReciterId }
            )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 360.dp, max = 620.dp)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "دليل القراء (${ReciterCatalog.reciters.size} قارئاً)",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "اختر القارئ المفضل للتلاوة والتنزيل، وأضف قراءك إلى المفضلة لسهولة الوصول.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = reciterQuery,
                onValueChange = { reciterQuery = it },
                placeholder = { Text("ابحث باسم القارئ أو الرواية (مجود / مرتل)...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (reciterQuery.isNotEmpty()) {
                        IconButton(onClick = { reciterQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reciter_directory_search")
            )

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !favoritesTabOnly,
                    onClick = { favoritesTabOnly = false },
                    label = { Text("جميع القراء (${ReciterCatalog.reciters.size})") }
                )
                FilterChip(
                    selected = favoritesTabOnly,
                    onClick = { favoritesTabOnly = true },
                    label = { Text("المفضلة (${favoriteReciterIds.size})") },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = null,
                            tint = tokens.frameGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
            Spacer(Modifier.height(8.dp))

            if (filteredReciters.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (favoritesTabOnly) "لم تضف قراء إلى المفضلة بعد. اضغط على النجمة بجانب أي قارئ."
                        else "لا توجد نتائج مطابقة للبحث.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(filteredReciters, key = { it.id }) { reciter ->
                        val isSelected = reciter.id == selectedReciterId
                        val isFavorite = reciter.id in favoriteReciterIds
                        Surface(
                            onClick = { onSelectReciter(reciter.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (isSelected) 1.4.dp else 0.8.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else tokens.frameGold.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = reciter.arabicName,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 20.sp,
                                            lineHeight = 28.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${reciter.styleLabel} • ~${formatMb((6236 * reciter.kbPerAyahEstimate) / 1024.0)} للمصحف",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "القارئ الحالي",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    IconButton(
                                        onClick = { onToggleFavorite(reciter.id) },
                                        modifier = Modifier.testTag("fav_reciter_${reciter.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                            contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                                            tint = if (isFavorite) tokens.frameGold else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatMb(mb: Double): String {
    return if (mb >= 1024.0) {
        String.format(Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.1f MB", mb)
    }
}
