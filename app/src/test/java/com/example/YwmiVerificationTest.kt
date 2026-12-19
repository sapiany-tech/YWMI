package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.content.AuthenticAdhkarData
import com.example.data.content.AuthenticDuasData
import com.example.data.content.AuthenticHadithData
import com.example.data.content.HeartDhikrData
import com.example.data.content.MuezzinCatalog
import com.example.data.content.QuranRepository
import com.example.data.local.YwmiSettings
import com.example.domain.HijriCalendarHelper
import com.example.domain.PrayerTimeCalculator
import com.example.notifications.AlarmScheduler
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YwmiVerificationTest {

    @Test
    fun verify_quran_asset_integrity_114_surahs_6236_ayahs() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranRepository(context)
        val surahs = repo.getSurahs()
        assertEquals(114, surahs.size)
        val totalAyahs = surahs.sumOf { it.ayahs.size }
        assertEquals(6236, totalAyahs)

        // Check Al-Fatihah 1:1 has no leading BOM and keeps exact Uthmani text
        val fatihah1 = surahs.first().ayahs.first().text
        assertFalse(fatihah1.startsWith("\uFEFF"))
        assertTrue(fatihah1.contains("ٱلرَّحْمَٰنِ"))

        // Check Surah 9 At-Tawbah has NO Basmala prefix
        val tawbah1 = surahs[8].ayahs.first().text
        assertFalse(tawbah1.startsWith(QuranRepository.BASMALA_DISPLAY))

        // Check display Basmala split on Al-Ikhlas 112:1 keeps the real verse text intact
        val ikhlas1Display = QuranRepository.splitDisplayBasmala(112, 1, surahs[111].ayahs.first().text)
        assertTrue(ikhlas1Display.contains("قُلْ هُوَ ٱللَّهُ أَحَدٌ"))

        // Check diacritic-insensitive search
        val (_, hits) = repo.search("قل هو الله احد")
        assertTrue(hits.any { it.surahNumber == 112 && it.ayahNumber == 1 })

        // Check Juz list count
        assertEquals(30, repo.getJuzList().size)
    }

    @Test
    fun verify_prayer_times_al_maaras_and_asr_methods() {
        val shafi = PrayerTimeCalculator.calculate(
            year = 2026,
            month = 6,
            day = 15,
            latitude = 15.6933,
            longitude = 43.1600,
            timezoneHours = 3.0,
            methodId = "umm_al_qura",
            asrJuristic = "shafi"
        )
        val hanafi = PrayerTimeCalculator.calculate(
            year = 2026,
            month = 6,
            day = 15,
            latitude = 15.6933,
            longitude = 43.1600,
            timezoneHours = 3.0,
            methodId = "umm_al_qura",
            asrJuristic = "hanafi"
        )

        assertTrue(shafi.fajrMinutes < shafi.sunriseMinutes)
        assertTrue(shafi.sunriseMinutes < shafi.dhuhrMinutes)
        assertTrue(shafi.dhuhrMinutes < shafi.asrMinutes)
        assertTrue(shafi.asrMinutes < shafi.maghribMinutes)
        assertTrue(shafi.maghribMinutes < shafi.ishaMinutes)
        // Hanafi Asr is strictly later than Shafi Asr
        assertTrue(hanafi.asrMinutes > shafi.asrMinutes)
        // Umm al-Qura Isha is exactly 90 minutes after Maghrib
        assertEquals(90, shafi.ishaMinutes - shafi.maghribMinutes)
        // Al-Ma'aras Dhuhr around midday (11:30 - 12:35 local UTC+3)
        assertTrue(shafi.dhuhrMinutes in (11 * 60 + 30)..(12 * 60 + 35))
    }

    @Test
    fun verify_hijri_calendar_and_offset() {
        val cal = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 19) }
        val base = HijriCalendarHelper.gregorianToHijri(cal, 0)
        val plusOne = HijriCalendarHelper.gregorianToHijri(cal, 1)
        assertTrue(base.month in 1..12)
        assertTrue(base.day in 1..30)
        assertTrue(base.year > 1440)
        assertTrue(plusOne.day != base.day || plusOne.month != base.month)
        assertEquals(12, HijriCalendarHelper.monthNames.size)
        assertTrue(HijriCalendarHelper.occasions.isNotEmpty())
    }

    @Test
    fun verify_authentic_content_sources_and_strings() {
        assertTrue(AuthenticAdhkarData.items.all { it.source.isNotBlank() && it.count > 0 })
        assertTrue(AuthenticDuasData.items.all { it.source.isNotBlank() && it.text.isNotBlank() })
        assertTrue(AuthenticHadithData.items.size >= 30)
        assertTrue(AuthenticHadithData.items.all { it.source.isNotBlank() && it.grade.isNotBlank() })

        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("يومي – YWMI", context.getString(R.string.app_name))
        assertEquals("عبدالمجيد الصبياني", context.getString(R.string.developer_one))
        assertEquals("فارس الصبياني", context.getString(R.string.developer_two))
        assertEquals("عمل يجمعنا، وأثر نرجو أن يبقى ❤️", context.getString(R.string.brotherhood_quote))
        assertEquals("https://www.facebook.com/share/1FqGoWqQXH/", context.getString(R.string.contact_facebook_url))
        assertTrue(context.getString(R.string.contact_location).contains("المعرص"))
    }

    @Test
    fun verify_muezzin_catalog_and_overrides() {
        assertEquals(6, MuezzinCatalog.list.size)
        val defaultMuezzin = MuezzinCatalog.byId(MuezzinCatalog.DEFAULT_ID)
        assertTrue(defaultMuezzin.isBundled)
        assertEquals("أحمد النفيس", defaultMuezzin.nameArabic)
        assertTrue(MuezzinCatalog.list.all { it.url.startsWith("https://cdn.aladhan.com/audio/adhans/") })
        // Ensure excluded non-Azan file (a3.mp3) is never present
        assertFalse(MuezzinCatalog.list.any { it.url.endsWith("/a3.mp3") })

        // Unknown ID falls back safely to default bundled muezzin
        assertEquals(MuezzinCatalog.DEFAULT_ID, MuezzinCatalog.byId("nonexistent_id").id)

        val settings = YwmiSettings(
            defaultMuezzinId = "ahmad_al_nafees",
            fajrMuezzinId = "mansour_al_zahrani",
            ishaMuezzinId = ""
        )
        assertEquals("mansour_al_zahrani", settings.effectiveMuezzinFor("fajr"))
        assertEquals("ahmad_al_nafees", settings.effectiveMuezzinFor("isha"))
        assertEquals("ahmad_al_nafees", settings.effectiveMuezzinFor("dhuhr"))
    }

    @Test
    fun verify_heart_dhikr_catalog_and_time_windows() {
        assertEquals(12, HeartDhikrData.items.size)
        assertTrue(HeartDhikrData.items.all { it.title.isNotBlank() && it.text.isNotBlank() && it.source.isNotBlank() })

        val filtered = HeartDhikrData.enabledItemsFromCsv("salawat,istighfar")
        assertEquals(2, filtered.size)
        assertEquals(listOf("salawat", "istighfar"), filtered.map { it.id })
        assertTrue(HeartDhikrData.enabledItemsFromCsv("").isEmpty())

        // Daytime window: 06:00 (360) .. 22:00 (1320)
        assertTrue(AlarmScheduler.isInsideWindow(360, 360, 1320))
        assertTrue(AlarmScheduler.isInsideWindow(720, 360, 1320))
        assertTrue(AlarmScheduler.isInsideWindow(1320, 360, 1320))
        assertFalse(AlarmScheduler.isInsideWindow(300, 360, 1320))
        assertFalse(AlarmScheduler.isInsideWindow(1380, 360, 1320))

        // Overnight window: 22:00 (1320) .. 04:00 (240)
        assertTrue(AlarmScheduler.isInsideWindow(1350, 1320, 240))
        assertTrue(AlarmScheduler.isInsideWindow(0, 1320, 240))
        assertTrue(AlarmScheduler.isInsideWindow(200, 1320, 240))
        assertFalse(AlarmScheduler.isInsideWindow(720, 1320, 240))
    }

    @Test
    fun verify_quiet_defaults_for_heart_dhikr() {
        val defaults = YwmiSettings()
        assertFalse(defaults.heartDhikrSound)
        assertFalse(defaults.heartDhikrVibrate)
        assertFalse(defaults.heartDhikrUseOverlay)
        assertEquals("right", defaults.heartDhikrSide)
        assertEquals("sequential", defaults.heartDhikrOrderMode)
    }
}
