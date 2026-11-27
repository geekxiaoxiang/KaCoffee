package com.kacoffee.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kacoffee.app.data.AppDatabase
import com.kacoffee.app.data.DrinkPreset
import com.kacoffee.app.data.DrinkPresetLoader
import com.kacoffee.app.data.IntakeEntity
import com.kacoffee.app.data.QuickSlotDrink
import com.kacoffee.app.data.UserPrefs
import com.kacoffee.app.data.UserSettings
import com.kacoffee.app.domain.BackupManager
import com.kacoffee.app.domain.CaffeineCalculator
import com.kacoffee.app.widget.KaCoffeeWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class DailySummary(val dateLabel: String, val totalMg: Int)

data class KaCoffeeUiState(
    val presets: List<DrinkPreset> = emptyList(),
    val quickSlots: List<QuickSlotDrink> = emptyList(),
    val todayRecords: List<IntakeEntity> = emptyList(),
    val journalRecords: List<IntakeEntity> = emptyList(),
    val todayTotalMg: Int = 0,
    val currentRemainingMg: Int = 0,
    val bedtimeRemainingMg: Int = 0,
    val cutoffLabel: String = "14:15",
    val curvePoints: List<CaffeineCalculator.CurvePoint> = emptyList(),
    val nowMillis: Long = System.currentTimeMillis(),
    val bedtimeMillis: Long = 0L,
    val last7Days: List<DailySummary> = emptyList(),
    val monthLabel: String = "",
    val monthCupCount: Int = 0,
    val monthTotalMg: Int = 0,
    val monthCost: Double = 0.0,
    val topDrinks: List<Pair<String, Int>> = emptyList(),
    val settings: UserSettings = UserSettings()
)

class KaCoffeeViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getInstance(application).intakeDao()
    private val prefs = UserPrefs(application)
    private val presets = DrinkPresetLoader.loadFromAssets(application)
    private val settingsFlow = MutableStateFlow(prefs.load())
    private val quickSlotsFlow = MutableStateFlow(prefs.loadQuickSlots(presets))
    private val thirtyDaysAgoMillis = System.currentTimeMillis() - 30L * 24 * 3_600_000L

    val uiState: StateFlow<KaCoffeeUiState> = combine(
        dao.observeSince(thirtyDaysAgoMillis),
        dao.observeJournal(),
        settingsFlow,
        quickSlotsFlow
    ) { allRecords, journalRecords, settings, quickSlots ->
        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        val today = LocalDate.now(zone)
        val dayStartMillis = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val monthStartMillis = today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val curveStartMillis = today.atTime(6, 0).atZone(zone).toInstant().toEpochMilli()

        val bedtimeDate = if (settings.bedtimeHour < 6) today.plusDays(1) else today
        val bedtimeMillis = LocalDateTime.of(
            bedtimeDate,
            LocalTime.of(settings.bedtimeHour, settings.bedtimeMinute)
        ).atZone(zone).toInstant().toEpochMilli()

        val todayRecords = allRecords.filter { it.timestampMillis >= dayStartMillis }
        val last24hRecords = allRecords.filter { it.timestampMillis >= now - 24 * 3_600_000L }

        val todayTotal = todayRecords.sumOf { it.caffeineMg.toDouble() }.toInt()
        val currentRemaining = CaffeineCalculator.totalRemainingAt(last24hRecords, now, settings.halfLifeHours).toInt()
        val bedtimeRemaining = CaffeineCalculator.totalRemainingAt(last24hRecords, bedtimeMillis, settings.halfLifeHours).toInt()
        val curve = CaffeineCalculator.build24HourCurve(last24hRecords, curveStartMillis, settings.halfLifeHours, 30)
        val cutoffMillis = CaffeineCalculator.recommendedCutoffMillis(bedtimeMillis, settings.bedtimeSafeThresholdMg, settings.halfLifeHours)
        val cutoffLabel = Instant.ofEpochMilli(cutoffMillis).atZone(zone).format(DateTimeFormatter.ofPattern("HH:mm"))

        val last7Days = (6 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            val start = d.atStartOfDay(zone).toInstant().toEpochMilli()
            val end = d.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val sum = allRecords.filter { it.timestampMillis in start until end }.sumOf { it.caffeineMg.toDouble() }.toInt()
            DailySummary("${d.monthValue}/${d.dayOfMonth}", sum)
        }

        val monthRecords = allRecords.filter { it.timestampMillis >= monthStartMillis }
        val monthCost = monthRecords.sumOf { it.price }
        val monthCupCount = monthRecords.size
        val monthTotalMg = monthRecords.sumOf { it.caffeineMg.toDouble() }.toInt()
        val monthLabel = "${today.year}年${today.monthValue}月"
        val topDrinks = allRecords.take(100)
            .groupingBy { "${it.brand} · ${it.displayName}" }
            .eachCount()
            .entries.sortedByDescending { it.value }.take(3).map { it.key to it.value }

        KaCoffeeUiState(
            presets = presets,
            quickSlots = quickSlots,
            todayRecords = todayRecords,
            journalRecords = journalRecords,
            todayTotalMg = todayTotal,
            currentRemainingMg = currentRemaining,
            bedtimeRemainingMg = bedtimeRemaining,
            cutoffLabel = cutoffLabel,
            curvePoints = curve,
            nowMillis = now,
            bedtimeMillis = bedtimeMillis,
            last7Days = last7Days,
            monthLabel = monthLabel,
            monthCupCount = monthCupCount,
            monthTotalMg = monthTotalMg,
            monthCost = monthCost,
            topDrinks = topDrinks,
            settings = settings
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        KaCoffeeUiState(presets = presets, quickSlots = prefs.loadQuickSlots(presets))
    )

    fun addIntake(
        drinkId: String,
        displayName: String,
        brand: String,
        kind: String,
        caffeineMg: Float,
        price: Double,
        timestampMillis: Long = System.currentTimeMillis(),
        isJournal: Boolean = false,
        city: String = "",
        rating: Int = 0,
        tagsCsv: String = "",
        note: String = "",
        photoPath: String = "",
        shopName: String = "",
        countInIntake: Boolean = true
    ) {
        viewModelScope.launch {
            dao.insert(
                IntakeEntity(
                    drinkId = drinkId,
                    displayName = displayName,
                    brand = brand,
                    kind = kind,
                    caffeineMg = caffeineMg,
                    price = price,
                    timestampMillis = timestampMillis,
                    isJournal = isJournal,
                    city = city,
                    rating = rating,
                    tagsCsv = tagsCsv,
                    note = note,
                    photoPath = photoPath,
                    shopName = shopName,
                    countInIntake = countInIntake
                )
            )
            refreshWidgets()
        }
    }

    fun updateRecord(updated: IntakeEntity) {
        viewModelScope.launch {
            dao.update(updated)
            refreshWidgets()
        }
    }

    fun updateQuickSlot(index: Int, slot: QuickSlotDrink) {
        val current = quickSlotsFlow.value.toMutableList()
        if (index !in current.indices) return
        current[index] = slot
        prefs.saveQuickSlots(current)
        quickSlotsFlow.value = current
        viewModelScope.launch { refreshWidgets() }
    }

    fun deleteIntake(record: IntakeEntity) {
        viewModelScope.launch {
            dao.delete(record)
            refreshWidgets()
        }
    }

    fun clearToday() {
        val dayStart = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        viewModelScope.launch {
            dao.clearToday(dayStart)
            refreshWidgets()
        }
    }

    fun updateSettings(updated: UserSettings) {
        prefs.save(updated)
        settingsFlow.value = updated
    }

    suspend fun buildBackupJson(): String = withContext(Dispatchers.IO) {
        val all = dao.getAllSync()
        BackupManager.encode(all, settingsFlow.value, quickSlotsFlow.value)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        BackupManager.decode(rawJson).map { payload ->
            val existing = dao.getAllSync()
            val newRecords = BackupManager.filterNewRecords(existing, payload.records)
            if (newRecords.isNotEmpty()) {
                dao.insertAll(newRecords)
            }
            val restoredSettings = BackupManager.toUserSettings(payload.settings)
            prefs.save(restoredSettings)
            settingsFlow.value = restoredSettings
            if (payload.quickSlots.size == 6) {
                prefs.saveQuickSlots(payload.quickSlots)
                quickSlotsFlow.value = payload.quickSlots
            }
            refreshWidgets()
            newRecords.size
        }
    }

    private suspend fun refreshWidgets() {
        runCatching { KaCoffeeWidgetUpdater.refreshAll(getApplication()) }
    }
}
