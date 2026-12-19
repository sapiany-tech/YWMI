package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.YwmiApplication
import com.example.data.content.AuthenticHadithData
import com.example.data.content.CityOption
import com.example.data.content.HadithItem
import com.example.data.content.JuzInfo
import com.example.data.content.QuranSearchResult
import com.example.data.content.SurahData
import com.example.data.local.BookmarkEntity
import com.example.data.local.CachedPrayerDayEntity
import com.example.data.local.DownloadedSurahEntity
import com.example.data.local.FavoriteItemEntity
import com.example.data.local.GoodDeedLogEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TasbihRecordEntity
import com.example.data.local.YwmiSettings
import com.example.domain.AudioPlayerState
import com.example.domain.BackupManager
import com.example.domain.PrayerSchedule
import com.example.domain.PrayerTimeCalculator
import com.example.notifications.AlarmScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class YwmiViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as YwmiApplication
    private val dao = app.database.ywmiDao()
    private val settingsStore = app.settingsDataStore
    val quranRepo = app.quranRepository
    val downloadManager = app.downloadManager
    val audioManager = app.audioManager

    val settings: StateFlow<YwmiSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), YwmiSettings())

    val bookmarks: StateFlow<List<BookmarkEntity>> = dao.getAllBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasbihRecords: StateFlow<List<TasbihRecordEntity>> = dao.getTasbihRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteAdhkar: StateFlow<List<FavoriteItemEntity>> = dao.getFavoritesByType("dhikr")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteDuas: StateFlow<List<FavoriteItemEntity>> = dao.getFavoritesByType("dua")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val goodDeeds: StateFlow<List<GoodDeedLogEntity>> = dao.getAllGoodDeeds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = dao.getAllReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedSurahs: StateFlow<List<DownloadedSurahEntity>> = dao.getAllDownloadedSurahs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadProgress: StateFlow<Map<String, Float>> = downloadManager.progressMap
    val audioState: StateFlow<AudioPlayerState> = audioManager.state

    private val _surahs = MutableStateFlow<List<SurahData>>(emptyList())
    val surahs: StateFlow<List<SurahData>> = _surahs.asStateFlow()

    private val _juzList = MutableStateFlow<List<JuzInfo>>(emptyList())
    val juzList: StateFlow<List<JuzInfo>> = _juzList.asStateFlow()

    private val _quranLoading = MutableStateFlow(true)
    val quranLoading: StateFlow<Boolean> = _quranLoading.asStateFlow()

    private val _searchSurahs = MutableStateFlow<List<SurahData>>(emptyList())
    val searchSurahs: StateFlow<List<SurahData>> = _searchSurahs.asStateFlow()

    private val _searchAyahs = MutableStateFlow<List<QuranSearchResult>>(emptyList())
    val searchAyahs: StateFlow<List<QuranSearchResult>> = _searchAyahs.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    val todayHadith: HadithItem = AuthenticHadithData.hadithOfDay()

    val todaySchedule: StateFlow<PrayerSchedule> = settings.combine(MutableStateFlow(Unit)) { s, _ ->
        val now = Calendar.getInstance()
        val sched = PrayerTimeCalculator.calculateForCalendar(
            calendar = now,
            latitude = s.cityLat,
            longitude = s.cityLng,
            timezoneHours = s.cityTimezoneHours,
            methodId = s.calcMethodId,
            asrJuristic = s.asrJuristic
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertCachedPrayerDay(
                CachedPrayerDayEntity(
                    dateKey = sched.dateKey,
                    cityName = s.cityName,
                    fajr = sched.formatTime24h(sched.fajrMinutes),
                    sunrise = sched.formatTime24h(sched.sunriseMinutes),
                    dhuhr = sched.formatTime24h(sched.dhuhrMinutes),
                    asr = sched.formatTime24h(sched.asrMinutes),
                    maghrib = sched.formatTime24h(sched.maghribMinutes),
                    isha = sched.formatTime24h(sched.ishaMinutes),
                    methodId = s.calcMethodId,
                    asrJuristic = s.asrJuristic
                )
            )
        }
        sched
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        PrayerTimeCalculator.calculateForCalendar(
            Calendar.getInstance(),
            15.6933,
            43.1600,
            3.0,
            "umm_al_qura",
            "shafi"
        )
    )

    init {
        viewModelScope.launch {
            _quranLoading.value = true
            _surahs.value = quranRepo.getSurahs()
            _juzList.value = quranRepo.getJuzList()
            _quranLoading.value = false
        }
        viewModelScope.launch {
            downloadManager.errorState.collect { msg ->
                if (!msg.isNullOrBlank()) {
                    _toastMessage.emit(msg)
                    downloadManager.clearError()
                }
            }
        }
        viewModelScope.launch {
            audioManager.state.collect { st ->
                if (!st.errorMessage.isNullOrBlank()) {
                    _toastMessage.emit(st.errorMessage)
                    audioManager.clearError()
                }
            }
        }
    }

    fun emitToast(message: String) {
        viewModelScope.launch { _toastMessage.emit(message) }
    }

    // ---- Quran Actions ----
    fun searchQuran(query: String) {
        viewModelScope.launch {
            if (query.isBlank()) {
                _searchSurahs.value = emptyList()
                _searchAyahs.value = emptyList()
                return@launch
            }
            val (s, a) = quranRepo.search(query)
            _searchSurahs.value = s
            _searchAyahs.value = a
        }
    }

    fun saveLastRead(surahNum: Int, ayahNum: Int) {
        viewModelScope.launch { settingsStore.setLastRead(surahNum, ayahNum) }
    }

    fun toggleBookmark(surahNum: Int, ayahNum: Int, surahName: String, ayahText: String) {
        val key = "$surahNum:$ayahNum"
        viewModelScope.launch {
            val existing = bookmarks.value.any { it.key == key }
            if (existing) {
                dao.deleteBookmarkByKey(key)
                _toastMessage.emit("تمت إزالة العلامة المرجعية")
            } else {
                dao.insertBookmark(
                    BookmarkEntity(
                        key = key,
                        surahNum = surahNum,
                        ayahNum = ayahNum,
                        surahName = surahName,
                        ayahPreview = ayahText.take(90)
                    )
                )
                _toastMessage.emit("تم حفظ العلامة المرجعية")
            }
        }
    }

    fun removeBookmark(key: String) {
        viewModelScope.launch { dao.deleteBookmarkByKey(key) }
    }

    fun setQuranFontSize(sizeSp: Float) {
        viewModelScope.launch { settingsStore.setQuranFontSize(sizeSp) }
    }

    fun setQuranNightMode(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setQuranNightMode(enabled) }
    }

    fun updateDailyWirdTarget(targetPages: Int) {
        viewModelScope.launch {
            val today = todayDateKey()
            val cur = settingsStore.getSettingsOnce()
            val done = if (cur.dailyWirdDateKey == today) cur.dailyWirdPagesDone else 0
            settingsStore.setDailyWird(targetPages, done, today)
        }
    }

    fun adjustDailyWirdDone(delta: Int) {
        viewModelScope.launch {
            val today = todayDateKey()
            val cur = settingsStore.getSettingsOnce()
            val baseDone = if (cur.dailyWirdDateKey == today) cur.dailyWirdPagesDone else 0
            val newDone = (baseDone + delta).coerceAtLeast(0)
            settingsStore.setDailyWird(cur.dailyWirdTargetPages, newDone, today)
        }
    }

    fun setReciter(reciterId: String) {
        viewModelScope.launch { settingsStore.setReciterId(reciterId) }
    }

    fun playSurah(surahNum: Int) {
        audioManager.playSurah(surahNum, settings.value.selectedReciterId)
    }

    fun downloadSurah(surahNum: Int) {
        viewModelScope.launch {
            val reciterId = settings.value.selectedReciterId
            _toastMessage.emit("جارٍ تنزيل السورة للاستماع دون إنترنت...")
            val ok = downloadManager.downloadSurah(surahNum, reciterId)
            if (ok) _toastMessage.emit("تم تنزيل السورة بنجاح")
        }
    }

    fun deleteDownload(item: DownloadedSurahEntity) {
        viewModelScope.launch {
            downloadManager.deleteDownloadedSurah(item)
            _toastMessage.emit("تم حذف الملف الصوتي المحفوظ")
        }
    }

    // ---- Favorites (Adhkar & Duas) ----
    fun toggleFavorite(itemType: String, itemId: String, title: String) {
        val compId = "${itemType}_$itemId"
        viewModelScope.launch {
            val list = if (itemType == "dhikr") favoriteAdhkar.value else favoriteDuas.value
            if (list.any { it.compositeId == compId }) {
                dao.deleteFavorite(compId)
            } else {
                dao.insertFavorite(
                    FavoriteItemEntity(
                        compositeId = compId,
                        itemType = itemType,
                        itemId = itemId,
                        title = title
                    )
                )
            }
        }
    }

    // ---- Tasbih Actions ----
    fun saveTasbihState(phrase: String, count: Int, target: Int, vibrate: Boolean) {
        viewModelScope.launch { settingsStore.saveTasbihState(phrase, count, target, vibrate) }
    }

    fun recordTasbihSession(phrase: String, count: Int, target: Int) {
        if (count <= 0) return
        viewModelScope.launch {
            dao.insertTasbihRecord(TasbihRecordEntity(phrase = phrase, count = count, target = target))
            _toastMessage.emit("تم حفظ التسبيح في السجل")
        }
    }

    fun deleteTasbihRecord(id: Long) {
        viewModelScope.launch { dao.deleteTasbihRecord(id) }
    }

    // ---- Good Deeds ----
    fun addGoodDeed(categoryKey: String, categoryTitle: String, note: String = "") {
        viewModelScope.launch {
            dao.insertGoodDeed(
                GoodDeedLogEntity(
                    categoryKey = categoryKey,
                    categoryTitle = categoryTitle,
                    note = note.trim(),
                    dateKey = todayDateKey()
                )
            )
            _toastMessage.emit("تم تسجيل العمل في متابعتك الشخصية")
        }
    }

    fun deleteGoodDeed(id: Long) {
        viewModelScope.launch { dao.deleteGoodDeed(id) }
    }

    // ---- Prayer & City Settings ----
    fun selectCity(city: CityOption) {
        viewModelScope.launch {
            settingsStore.setCity(city.nameArabic, city.lat, city.lng, city.timezoneHours)
            reschedulePrayers()
            _toastMessage.emit("تم تحديث المدينة إلى ${city.nameArabic}")
        }
    }

    fun setCustomCoordinates(name: String, lat: Double, lng: Double, tzHours: Double) {
        viewModelScope.launch {
            settingsStore.setCity(name, lat, lng, tzHours)
            reschedulePrayers()
            _toastMessage.emit("تم تحديد موقعك: $name")
        }
    }

    fun setCalcMethod(methodId: String) {
        viewModelScope.launch {
            settingsStore.setCalcMethod(methodId)
            reschedulePrayers()
        }
    }

    fun setAsrJuristic(juristic: String) {
        viewModelScope.launch {
            settingsStore.setAsrJuristic(juristic)
            reschedulePrayers()
        }
    }

    fun setPrayerSoundMode(mode: String) {
        viewModelScope.launch {
            settingsStore.setPrayerSoundMode(mode)
            reschedulePrayers()
        }
    }

    fun setPrayerSoundEnabled(prayerKey: String, enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setPrayerSoundEnabled(prayerKey, enabled)
            reschedulePrayers()
        }
    }

    fun setPrePrayerMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsStore.setPrePrayerMinutes(minutes)
            reschedulePrayers()
        }
    }

    private suspend fun reschedulePrayers() {
        val s = settingsStore.getSettingsOnce()
        AlarmScheduler.scheduleAllPrayers(app, s)
    }

    // ---- Reminders ----
    fun toggleReminder(reminder: ReminderEntity, enabled: Boolean) {
        viewModelScope.launch {
            val updated = reminder.copy(enabled = enabled)
            dao.updateReminder(updated)
            AlarmScheduler.scheduleReminder(app, updated)
        }
    }

    fun saveReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            val id = if (reminder.id == 0) {
                dao.insertReminder(reminder).toInt()
            } else {
                dao.updateReminder(reminder)
                reminder.id
            }
            AlarmScheduler.scheduleReminder(app, reminder.copy(id = id))
            _toastMessage.emit("تم حفظ التذكير وتفعيله")
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            AlarmScheduler.cancelReminder(app, reminder.id)
            dao.deleteReminder(reminder)
        }
    }

    // ---- Hijri & General Settings ----
    fun adjustHijriOffset(delta: Int) {
        viewModelScope.launch {
            val cur = settingsStore.getSettingsOnce().hijriDayOffset
            settingsStore.setHijriDayOffset((cur + delta).coerceIn(-2, 2))
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun setUiFontScale(scale: Float) {
        viewModelScope.launch { settingsStore.setUiFontScale(scale) }
    }

    // ---- Backup & Restore ----
    suspend fun buildBackupJson(): String = BackupManager.exportToJson(dao, settingsStore)

    fun restoreFromBackupJson(json: String) {
        viewModelScope.launch {
            val result = BackupManager.importFromJson(json, dao, settingsStore)
            result.onSuccess { count ->
                reschedulePrayers()
                val rems = dao.getAllRemindersOnce()
                AlarmScheduler.scheduleAllReminders(app, rems)
                _toastMessage.emit("تمت استعادة النسخة الاحتياطية بنجاح ($count عنصر)")
            }.onFailure { err ->
                _toastMessage.emit(err.message ?: "تعذر قراءة ملف النسخة الاحتياطية")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.stop()
    }

    companion object {
        fun todayDateKey(): String {
            val c = Calendar.getInstance()
            return String.format(
                Locale.US,
                "%04d-%02d-%02d",
                c.get(Calendar.YEAR),
                c.get(Calendar.MONTH) + 1,
                c.get(Calendar.DAY_OF_MONTH)
            )
        }
    }
}
