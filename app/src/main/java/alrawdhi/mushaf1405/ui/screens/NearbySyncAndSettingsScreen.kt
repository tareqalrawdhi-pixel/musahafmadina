package alrawdhi.mushaf1405.ui.screens

import alrawdhi.mushaf1405.data.local.UserPreferences
import alrawdhi.mushaf1405.data.model.ReadingDisplayMode
import alrawdhi.mushaf1405.data.model.ReadingThemeMode
import alrawdhi.mushaf1405.sync.NearbySyncStatus
import alrawdhi.mushaf1405.sync.NearbySyncUiState
import alrawdhi.mushaf1405.ui.MushafViewModel
import alrawdhi.mushaf1405.ui.components.IslamicGeometricWatermark
import alrawdhi.mushaf1405.ui.theme.AmiriFontFamily
import alrawdhi.mushaf1405.ui.theme.LocalMushafTokens
import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbySyncAndSettingsScreen(
    viewModel: MushafViewModel,
    preferences: UserPreferences,
    nearbySyncState: NearbySyncUiState,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalMushafTokens.current
    var pendingNearbyAction by remember { mutableStateOf<String?>(null) }

    val nearbyPermissions = remember {
        buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.NEARBY_WIFI_DEVICES)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_ADVERTISE)
                add(Manifest.permission.BLUETOOTH_CONNECT)
                add(Manifest.permission.BLUETOOTH_SCAN)
            } else {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        }.toTypedArray()
    }

    val nearbyPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        when (pendingNearbyAction) {
            "send" -> viewModel.startNearbySend()
            "receive" -> viewModel.startNearbyReceive()
        }
        pendingNearbyAction = null
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.updateDailyReminder(true, preferences.reminderHour, preferences.reminderMinute)
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importSyncFile(context, uri)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "الإعدادات والمزامنة القريبة",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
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
                    .widthIn(max = 820.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Reading Appearance & Swipe Behavior
                SectionCard(title = "مظهر المصحف والتصفح") {
                    Text("نمط الألوان المريح للعين:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReadingThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(mode.arabicLabel) }
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text("وضع عرض الآيات:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReadingDisplayMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.displayMode == mode,
                                onClick = { viewModel.setDisplayMode(mode) },
                                label = { Text(mode.arabicLabel) }
                            )
                        }
                    }

                    if (preferences.displayMode == ReadingDisplayMode.FLEXIBLE_TEXT) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "حجم الخط في الوضع المرن: ${preferences.flexibleFontSizeSp.roundToInt()} sp",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = preferences.flexibleFontSizeSp,
                            onValueChange = { viewModel.setFlexibleFontSize(it) },
                            valueRange = 18f..36f
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("اتجاه السحب في الوضع الطولي", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = if (!preferences.reversePortraitSwipe) {
                                    "الافتراضي: السحب لليمين يتقدم، ولليسار يرجع"
                                } else {
                                    "معكوس: السحب لليسار يتقدم، ولليمين يرجع"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.reversePortraitSwipe,
                            onCheckedChange = { viewModel.setReversePortraitSwipe(it) }
                        )
                    }
                }

                // 2. Daily Reading Reminders
                SectionCard(title = "التنبيهات اليومية والورد", icon = Icons.Rounded.NotificationsActive) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تذكير الورد اليومي", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "الساعة %02d:%02d يومياً",
                                    preferences.reminderHour,
                                    preferences.reminderMinute
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Switch(
                            checked = preferences.dailyReminderEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.updateDailyReminder(enabled, preferences.reminderHour, preferences.reminderMinute)
                                }
                            },
                            modifier = Modifier.testTag("daily_reminder_switch")
                        )
                    }

                    if (preferences.dailyReminderEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val nextHour = (preferences.reminderHour + 1) % 24
                                    viewModel.updateDailyReminder(true, nextHour, preferences.reminderMinute)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("الساعة: ${preferences.reminderHour}")
                            }
                            OutlinedButton(
                                onClick = {
                                    val nextMin = (preferences.reminderMinute + 15) % 60
                                    viewModel.updateDailyReminder(true, preferences.reminderHour, nextMin)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("الدقيقة: ${preferences.reminderMinute}")
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تذكير سورة الكهف (يوم الجمعة)", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "إشعار صباح كل جمعة لفتح صفحة سورة الكهف",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.fridayKahfReminderEnabled,
                            onCheckedChange = { viewModel.updateFridayKahfReminder(it) }
                        )
                    }
                }

                // 3. Nearby Device Sync Only (No Cloud)
                SectionCard(title = "مزامنة الأجهزة القريبة فقط (بدون سحابة)", icon = Icons.Rounded.Devices) {
                    Text(
                        text = "جميع علاماتك وملاحظاتك تُحفظ محلياً في جهازك، ويمكنك مزامنتها مباشرة مع هاتفك أو جهازك اللوحي القريب عبر الواي فاي المباشر والبلوتوث.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val statusText = when (val st = nearbySyncState.status) {
                        NearbySyncStatus.Idle -> "جاهز للمزامنة القريبة"
                        NearbySyncStatus.Advertising -> "جاري البث للأجهزة القريبة... افتح الاستقبال في الجهاز الآخر"
                        NearbySyncStatus.Discovering -> "جاري البحث عن أجهزة قريبة..."
                        is NearbySyncStatus.Connecting -> "جاري الاتصال بـ ${st.deviceName}..."
                        is NearbySyncStatus.Connected -> "متصل بـ ${st.deviceName}"
                        is NearbySyncStatus.Success -> st.message
                        is NearbySyncStatus.Error -> st.message
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Radar, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(statusText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    if (nearbySyncState.status is NearbySyncStatus.Error) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "تأكد من تشغيل أجهزة الراديو في التابلت والهاتف:",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "يلزم تفعيل الواي فاي والبلوتوث و«الموقع الجغرافي GPS» في أندرويد لكي يتصل الجهازان ببعضهما، أو يمكنك استخدام خيار تصدير/استيراد الملف أدناه.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("ضبط الموقع", style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("ضبط الواي فاي", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                pendingNearbyAction = "send"
                                nearbyPermissionLauncher.launch(nearbyPermissions)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("nearby_send_button")
                        ) {
                            Text("إرسال من هنا")
                        }
                        OutlinedButton(
                            onClick = {
                                pendingNearbyAction = "receive"
                                nearbyPermissionLauncher.launch(nearbyPermissions)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("nearby_receive_button")
                        ) {
                            Text("استقبال قريب")
                        }
                    }

                    if (nearbySyncState.status !is NearbySyncStatus.Idle) {
                        OutlinedButton(
                            onClick = { viewModel.stopNearbySync() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("إيقاف الاتصال القريب")
                        }
                    }

                    nearbySyncState.discoveredDevices.forEach { device ->
                        Surface(
                            onClick = { viewModel.connectNearbyDevice(device) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(device.name, style = MaterialTheme.typography.titleSmall)
                                Text("اتصال", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("أو عبر مشاركة/استيراد ملف مباشر (Quick Share):", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.exportSyncFile(context) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تصدير ملف")
                        }
                        OutlinedButton(
                            onClick = { importFileLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("استيراد ملف")
                        }
                    }
                }

                // 4. About & Contact Card
                SectionCard(title = "عن التطبيق والتواصل", icon = Icons.Rounded.Email) {
                    Text(
                        text = "القرآن الكريم • مصحف المدينة - رواية حفص",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "اللهم اغفر لي ولوالدي وجميع المسلمين",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = AmiriFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { openSupportEmail(context) }
                            .padding(vertical = 4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Email,
                            contentDescription = "إيميل التواصل",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "tareqalrawdhi@gmail.com",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    content: @Composable () -> Unit
) {
    val tokens = LocalMushafTokens.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        modifier = Modifier
            .fillMaxWidth()
            .border(0.9.dp, tokens.frameGold.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            content()
        }
    }
}
