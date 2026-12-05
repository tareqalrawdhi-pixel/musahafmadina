package alrawdhi.mushaf1405.audio

import alrawdhi.mushaf1405.data.local.DownloadedAudioEntity
import alrawdhi.mushaf1405.data.local.MushafDatabase
import alrawdhi.mushaf1405.data.local.QuranAssetsRepository
import alrawdhi.mushaf1405.data.model.ReciterCatalog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit

class AudioDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val reciterId = inputData.getString(KEY_RECITER_ID) ?: return@withContext Result.failure()
        val surahs = inputData.getIntArray(KEY_SURAH_NUMBERS) ?: return@withContext Result.failure()
        val reciter = ReciterCatalog.byId(reciterId)

        val assetsRepo = QuranAssetsRepository(applicationContext)
        assetsRepo.ensureInitialized()
        val db = MushafDatabase.getInstance(applicationContext)
        val dao = db.downloadedAudioDao()

        val surahInfos = assetsRepo.getSurahs().associateBy { it.number }
        val totalAyahs = surahs.sumOf { surahInfos[it]?.ayahCount ?: 0 }.coerceAtLeast(1)
        var completedAyahs = 0

        setForeground(createForegroundInfo(reciter.arabicName, 0, totalAyahs))

        for (surahNum in surahs) {
            if (isStopped) return@withContext Result.failure()
            val info = surahInfos[surahNum] ?: continue
            val existing = dao.getDownloadedSurah(reciterId, surahNum)
            if (existing != null && existing.ayahCount >= info.ayahCount) {
                completedAyahs += info.ayahCount
                continue
            }

            val dir = File(
                applicationContext.filesDir,
                String.format(Locale.US, "audio/%s/%03d", reciterId, surahNum)
            )
            if (!dir.exists()) dir.mkdirs()

            var surahBytes = 0L
            for (ayahNum in 1..info.ayahCount) {
                if (isStopped) return@withContext Result.failure()
                val targetFile = RecitationController.localAudioFile(applicationContext, reciterId, surahNum, ayahNum)
                if (!targetFile.exists() || targetFile.length() < 512) {
                    val url = RecitationController.remoteAyahUrl(reciter.everyAyahFolder, surahNum, ayahNum)
                    val request = Request.Builder().url(url).build()
                    val success = runCatching {
                        client.newCall(request).execute().use { resp ->
                            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                            val bytes = resp.body?.bytes() ?: throw IllegalStateException("Empty body")
                            val tempFile = File(dir, "${targetFile.name}.tmp")
                            tempFile.writeBytes(bytes)
                            tempFile.renameTo(targetFile)
                            bytes.size.toLong()
                        }
                    }.getOrNull() ?: return@withContext Result.retry()
                    surahBytes += success
                } else {
                    surahBytes += targetFile.length()
                }
                completedAyahs++
                if (completedAyahs % 3 == 0 || completedAyahs == totalAyahs) {
                    val progress = ((completedAyahs * 100f) / totalAyahs).toInt().coerceIn(0, 100)
                    setProgress(
                        Data.Builder()
                            .putInt(KEY_PROGRESS_PERCENT, progress)
                            .putString(KEY_CURRENT_SURAH_NAME, info.name)
                            .putInt(KEY_COMPLETED_AYAHS, completedAyahs)
                            .putInt(KEY_TOTAL_AYAHS, totalAyahs)
                            .build()
                    )
                    setForeground(createForegroundInfo("${reciter.arabicName} • ${info.name}", completedAyahs, totalAyahs))
                }
            }

            dao.upsert(
                DownloadedAudioEntity(
                    reciterId = reciterId,
                    surahNumber = surahNum,
                    ayahCount = info.ayahCount,
                    totalBytes = surahBytes
                )
            )
        }

        Result.success()
    }

    private fun createForegroundInfo(subtitle: String, done: Int, total: Int): ForegroundInfo {
        val channelId = "mushaf1405_audio_download_channel"
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.getNotificationChannel(channelId) == null) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, "تنزيل التلاوات", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("جاري تحميل التلاوات للاستماع دون إنترنت")
            .setContentText(subtitle)
            .setProgress(total, done, total <= 0)
            .setOngoing(true)
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(202, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(202, notification)
        }
    }

    companion object {
        const val WORK_NAME = "mushaf1405_audio_download"
        const val KEY_RECITER_ID = "reciter_id"
        const val KEY_SURAH_NUMBERS = "surah_numbers"
        const val KEY_PROGRESS_PERCENT = "progress_percent"
        const val KEY_CURRENT_SURAH_NAME = "current_surah_name"
        const val KEY_COMPLETED_AYAHS = "completed_ayahs"
        const val KEY_TOTAL_AYAHS = "total_ayahs"
    }
}

class AudioDownloadManager(
    private val context: Context,
    private val db: MushafDatabase
) {
    private val workManager = WorkManager.getInstance(context)

    fun observeWorkInfo(): Flow<List<WorkInfo>> {
        return workManager.getWorkInfosForUniqueWorkFlow(AudioDownloadWorker.WORK_NAME)
    }

    fun enqueueDownload(reciterId: String, surahNumbers: List<Int>) {
        if (surahNumbers.isEmpty()) return
        val data = Data.Builder()
            .putString(AudioDownloadWorker.KEY_RECITER_ID, reciterId)
            .putIntArray(AudioDownloadWorker.KEY_SURAH_NUMBERS, surahNumbers.distinct().sorted().toIntArray())
            .build()
        val request = OneTimeWorkRequestBuilder<AudioDownloadWorker>()
            .setInputData(data)
            .build()
        workManager.enqueueUniqueWork(AudioDownloadWorker.WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelDownloads() {
        workManager.cancelUniqueWork(AudioDownloadWorker.WORK_NAME)
    }

    suspend fun deleteDownloadedSurah(reciterId: String, surahNumber: Int) = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, String.format(Locale.US, "audio/%s/%03d", reciterId, surahNumber))
        dir.deleteRecursively()
        db.downloadedAudioDao().delete(reciterId, surahNumber)
    }

    suspend fun deleteAllForReciter(reciterId: String) = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "audio/$reciterId")
        dir.deleteRecursively()
        db.downloadedAudioDao().deleteAllForReciter(reciterId)
    }
}
