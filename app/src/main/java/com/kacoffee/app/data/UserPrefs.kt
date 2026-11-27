package com.kacoffee.app.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class QuickSlotDrink(
    val id: String,
    val shortName: String,
    val brand: String,
    val kind: String,
    val caffeineMg: Int,
    val price: Double
) {
    companion object {
        fun fromPreset(preset: DrinkPreset): QuickSlotDrink = QuickSlotDrink(
            id = preset.id,
            shortName = preset.shortName,
            brand = preset.brand,
            kind = preset.kind,
            caffeineMg = preset.caffeineMg,
            price = preset.price
        )
    }
}

data class UserSettings(
    val dailyLimitMg: Int = 400,
    val halfLifeHours: Double = 5.0,
    val bedtimeHour: Int = 23,
    val bedtimeMinute: Int = 0,
    val bedtimeSafeThresholdMg: Int = 50
)

class UserPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("kacoffee_prefs_v2", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun load(): UserSettings = UserSettings(
        dailyLimitMg = prefs.getInt("daily_limit_mg", 400),
        halfLifeHours = prefs.getFloat("half_life_hours", 5.0f).toDouble(),
        bedtimeHour = prefs.getInt("bedtime_hour", 23),
        bedtimeMinute = prefs.getInt("bedtime_minute", 0),
        bedtimeSafeThresholdMg = prefs.getInt("bedtime_safe_mg", 50)
    )

    fun save(settings: UserSettings) {
        prefs.edit()
            .putInt("daily_limit_mg", settings.dailyLimitMg)
            .putFloat("half_life_hours", settings.halfLifeHours.toFloat())
            .putInt("bedtime_hour", settings.bedtimeHour)
            .putInt("bedtime_minute", settings.bedtimeMinute)
            .putInt("bedtime_safe_mg", settings.bedtimeSafeThresholdMg)
            .apply()
    }

    fun loadQuickSlots(presets: List<DrinkPreset>): List<QuickSlotDrink> {
        val raw = prefs.getString("quick_slots_json", null)
        if (!raw.isNullOrBlank()) {
            val parsed = runCatching { json.decodeFromString<List<QuickSlotDrink>>(raw) }.getOrNull()
            if (!parsed.isNullOrEmpty() && parsed.size == 6) return parsed
        }
        return defaultQuickSlots(presets)
    }

    fun saveQuickSlots(slots: List<QuickSlotDrink>) {
        val normalized = slots.take(6)
        prefs.edit().putString("quick_slots_json", json.encodeToString(normalized)).apply()
    }

    companion object {
        fun defaultQuickSlots(presets: List<DrinkPreset>): List<QuickSlotDrink> {
            val base = presets.take(6).map { QuickSlotDrink.fromPreset(it) }
            if (base.size == 6) return base
            val fallback = listOf(
                QuickSlotDrink("luckin_americano", "美式", "瑞幸咖啡", "americano", 150, 9.9),
                QuickSlotDrink("luckin_coconut", "生椰拿铁", "瑞幸咖啡", "latte", 150, 12.9),
                QuickSlotDrink("chagee_boya", "轻乳茶", "霸王茶姬", "tea", 112, 20.0),
                QuickSlotDrink("sbux_cold_brew", "冷萃", "星巴克", "coldbrew", 205, 36.0),
                QuickSlotDrink("pourover_250", "手冲", "手冲/速溶", "pourover", 113, 28.0),
                QuickSlotDrink("redbull_250", "红牛", "能量/茶饮", "energy", 75, 6.0)
            )
            return (base + fallback).take(6)
        }
    }
}
