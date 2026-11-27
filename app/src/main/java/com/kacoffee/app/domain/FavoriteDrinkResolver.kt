package com.kacoffee.app.domain

import com.kacoffee.app.data.DrinkPreset
import com.kacoffee.app.data.IntakeEntity

data class FavoriteDrink(
    val drinkId: String,
    val displayName: String,
    val brand: String,
    val kind: String,
    val caffeineMg: Float,
    val price: Double
)

object FavoriteDrinkResolver {
    fun resolve(recentRecords: List<IntakeEntity>, presets: List<DrinkPreset>): FavoriteDrink {
        val topGroup = recentRecords
            .groupBy { "${it.drinkId}|${it.brand}|${it.displayName}" }
            .values
            .maxWithOrNull(
                compareBy<List<IntakeEntity>> { it.size }
                    .thenBy { group -> group.maxOf { it.timestampMillis } }
            )

        val latestFromTop = topGroup?.maxByOrNull { it.timestampMillis }
        if (latestFromTop != null) {
            return FavoriteDrink(
                drinkId = latestFromTop.drinkId,
                displayName = latestFromTop.displayName,
                brand = latestFromTop.brand,
                kind = latestFromTop.kind,
                caffeineMg = latestFromTop.caffeineMg,
                price = latestFromTop.price
            )
        }

        val fallbackPreset = presets.firstOrNull()
        if (fallbackPreset != null) {
            return FavoriteDrink(
                drinkId = fallbackPreset.id,
                displayName = fallbackPreset.shortName,
                brand = fallbackPreset.brand,
                kind = fallbackPreset.kind,
                caffeineMg = fallbackPreset.caffeineMg.toFloat(),
                price = fallbackPreset.price
            )
        }

        return FavoriteDrink(
            drinkId = "luckin_americano",
            displayName = "美式",
            brand = "瑞幸咖啡",
            kind = "americano",
            caffeineMg = 150f,
            price = 9.9
        )
    }
}
