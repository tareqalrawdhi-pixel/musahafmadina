package alrawdhi.mushaf1405

import alrawdhi.mushaf1405.data.local.QuranAssetsRepository
import alrawdhi.mushaf1405.data.model.QuranConstants
import alrawdhi.mushaf1405.data.model.ReciterCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale

class MushafDataTest {

    private fun resolveAssetsDir(): File {
        val candidates = listOf(
            File("src/main/assets"),
            File("app/src/main/assets")
        )
        return candidates.first { it.exists() && it.isDirectory }
    }

    @Test
    fun `verify all 610 Mushaf WebP pages and bundled Quran and Tafsir datasets`() {
        val assetsDir = resolveAssetsDir()

        // 1. Verify all 610 framed Mushaf WebP pages (1..604 Quran, 605..606 Khatm, 607..610 Ahkam)
        val pagesDir = File(assetsDir, "pages")
        assertTrue(pagesDir.exists())
        val riffMagic = byteArrayOf('R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte())
        val webpMagic = byteArrayOf('W'.code.toByte(), 'E'.code.toByte(), 'B'.code.toByte(), 'P'.code.toByte())
        for (p in 1..QuranConstants.TOTAL_PAGES) {
            val pageFile = File(pagesDir, String.format(Locale.US, "page%03d.webp", p))
            assertTrue("Missing page $p", pageFile.exists() && pageFile.length() > 1000)
            val header = ByteArray(12)
            pageFile.inputStream().use { it.read(header) }
            assertTrue("Invalid RIFF header for page $p", header.sliceArray(0..3).contentEquals(riffMagic))
            assertTrue("Invalid WEBP signature for page $p", header.sliceArray(8..11).contentEquals(webpMagic))
        }

        // 2. Verify JSON assets exist cleanly
        val quranJson = File(assetsDir, "quran_data.json").readText(Charsets.UTF_8)
        assertTrue(quranJson.contains("\"surahs\"") && quranJson.contains("\"ayahs\""))
        assertTrue(quranJson.contains("\"g\":6236"))

        val boundsJson = File(assetsDir, "ayah_bounds.json").readText(Charsets.UTF_8)
        assertTrue(boundsJson.contains("\"604\":"))

        val muyassarJson = File(assetsDir, "tafsir_muyassar.json").readText(Charsets.UTF_8)
        assertTrue(muyassarJson.contains("\"1:1\":") && muyassarJson.contains("\"114:6\":"))

        val jalalaynJson = File(assetsDir, "tafsir_jalalayn.json").readText(Charsets.UTF_8)
        assertTrue(jalalaynJson.contains("\"1:1\":") && jalalaynJson.contains("\"114:6\":"))

        val meaningsJson = File(assetsDir, "word_meanings.json").readText(Charsets.UTF_8)
        assertTrue(meaningsJson.contains("\"2:2\":") && meaningsJson.contains("\"114:6\":"))
    }

    @Test
    fun `verify arabic search normalization and expanded reciter catalog`() {
        val normalized = QuranAssetsRepository.normalizeArabic("بِسْمِ ٱللَّهِ الرَّحْمَٰنِ")
        assertEquals("بسم الله الرحمن", normalized)
        assertEquals(47, ReciterCatalog.reciters.size)
        assertEquals(47, ReciterCatalog.reciters.map { it.id }.toSet().size)
        assertEquals(47, ReciterCatalog.reciters.map { it.everyAyahFolder }.toSet().size)
    }
}
