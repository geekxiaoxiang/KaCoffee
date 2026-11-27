package com.kacoffee.app.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class DrinkPreset(
    val id: String,
    val shortName: String,
    val brand: String,
    val kind: String,
    val name: String,
    val defaultVolumeMl: Int,
    val caffeineMg: Int,
    val price: Double = 0.0,
    val caffeinePerExtraShotMg: Int = 75,
    val isEstimate: Boolean = true
)

object DrinkPresetLoader {
    private val json = Json { ignoreUnknownKeys = true }

    fun loadFromAssets(context: Context): List<DrinkPreset> {
        return runCatching {
            val raw = context.assets.open("drinks_preset.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<DrinkPreset>>(raw)
        }.getOrDefault(emptyList())
    }
}
