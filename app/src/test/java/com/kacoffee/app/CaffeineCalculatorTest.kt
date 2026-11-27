package com.kacoffee.app

import com.kacoffee.app.data.DrinkPreset
import com.kacoffee.app.data.IntakeEntity
import com.kacoffee.app.data.QuickSlotDrink
import com.kacoffee.app.data.UserPrefs
import com.kacoffee.app.data.UserSettings
import com.kacoffee.app.domain.BackupManager
import com.kacoffee.app.domain.CaffeineCalculator
import com.kacoffee.app.domain.FavoriteDrinkResolver
import com.kacoffee.app.domain.OcrLabelParser
import com.kacoffee.app.domain.ShareCardRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaffeineCalculatorTest {
    private val samplePresets = listOf(
        DrinkPreset("luckin_americano", "美式", "瑞幸咖啡", "americano", "冰美式（双份估算）", 480, 150, 9.9),
        DrinkPreset("sbux_americano_grande", "大杯美式", "星巴克", "americano", "美式（大杯 Grande）", 473, 225, 30.0),
        DrinkPreset("sbux_americano_venti", "超大美式", "星巴克", "americano", "美式（超大杯 Venti）", 591, 300, 33.0),
        DrinkPreset("chagee_boya", "轻乳茶", "霸王茶姬", "tea", "伯牙绝弦（大杯参考）", 500, 112, 20.0),
        DrinkPreset("goodme_milk_tea", "云岭茉莉", "古茗", "tea", "云岭茉莉白轻乳茶（大杯）", 500, 105, 15.0),
        DrinkPreset("goodme_americano", "古茗美式", "古茗", "americano", "鲜萃美式咖啡（大杯）", 480, 150, 9.9)
    )

    @Test
    fun absorptionRampAndHalfLifeDecayWorkCorrectly() {
        val peak = CaffeineCalculator.remainingForSingleIntake(200.0, 0L, 45 * 60_000L, 5.0)
        assertEquals(200.0, peak, 0.01)
        val half = CaffeineCalculator.remainingForSingleIntake(200.0, 0L, (45 + 300) * 60_000L, 5.0)
        assertEquals(100.0, half, 0.01)
    }

    @Test
    fun ocrParserExtractsBrandPriceAndCaffeine() {
        val parsed = OcrLabelParser.parse("M Stand · 燕麦曲奇拿铁 大杯 加浓缩 ¥38", samplePresets)
        assertEquals("M Stand", parsed.brand)
        assertEquals("latte", parsed.kind)
        assertEquals("大杯", parsed.sizeLabel)
        assertEquals(225, parsed.estimatedCaffeineMg)
        assertEquals(38.0, parsed.estimatedPrice, 0.01)
        assertTrue(parsed.displayName.contains("燕麦曲奇拿铁"))
    }

    @Test
    fun ocrParserStripsOrderNumbersAndMatchesGoodmeDatabase() {
        val raw = """
            取餐号 A028 14:20
            古茗 上海静安寺店
            云岭茉莉白轻乳茶 大杯 少冰 半糖
            15元
        """.trimIndent()
        val parsed = OcrLabelParser.parse(raw, samplePresets)
        assertEquals("古茗", parsed.brand)
        assertEquals("goodme_milk_tea", parsed.matchedDrinkId)
        assertEquals("大杯", parsed.sizeLabel)
        assertEquals("tea", parsed.kind)
        assertEquals(105, parsed.estimatedCaffeineMg)
        assertEquals(15.0, parsed.estimatedPrice, 0.01)
        assertEquals("上海", parsed.city)
        assertFalse(parsed.displayName.contains("A028"))
        assertFalse(parsed.displayName.contains("14:20"))
    }

    @Test
    fun ocrParserMatchesStarbucksSizeFromDatabaseWithoutOrderCode() {
        val raw = """
            NO.112
            星巴克
            美式咖啡 超大杯
        """.trimIndent()
        val parsed = OcrLabelParser.parse(raw, samplePresets)
        assertEquals("星巴克", parsed.brand)
        assertEquals("sbux_americano_venti", parsed.matchedDrinkId)
        assertEquals("超大杯", parsed.sizeLabel)
        assertEquals(300, parsed.estimatedCaffeineMg)
        assertEquals(33.0, parsed.estimatedPrice, 0.01)
        assertFalse(parsed.displayName.contains("112"))
    }

    @Test
    fun ocrParserDefaultsPriceWhenCurrencyIsMissingWithoutPresets() {
        val parsed = OcrLabelParser.parse("星巴克 冷萃冰咖啡 473ml")
        assertEquals("星巴克", parsed.brand)
        assertEquals("coldbrew", parsed.kind)
        assertEquals(205, parsed.estimatedCaffeineMg)
        assertEquals(25.0, parsed.estimatedPrice, 0.01)
    }

    @Test
    fun favoriteDrinkResolverPicksMostFrequentAndFallsBackToFirstPreset() {
        val fallback = FavoriteDrinkResolver.resolve(emptyList(), samplePresets)
        assertEquals("luckin_americano", fallback.drinkId)
        assertEquals(150f, fallback.caffeineMg, 0.01f)

        val history = listOf(
            IntakeEntity(1, "luckin_americano", "美式", "瑞幸咖啡", "americano", 150f, 9.9, 1_000L),
            IntakeEntity(2, "chagee_boya", "轻乳茶", "霸王茶姬", "tea", 112f, 20.0, 2_000L),
            IntakeEntity(3, "chagee_boya", "轻乳茶", "霸王茶姬", "tea", 112f, 20.0, 3_000L)
        )
        val favorite = FavoriteDrinkResolver.resolve(history, samplePresets)
        assertEquals("chagee_boya", favorite.drinkId)
        assertEquals("霸王茶姬", favorite.brand)
        assertEquals(112f, favorite.caffeineMg, 0.01f)
    }

    @Test
    fun defaultQuickSlotsAlwaysReturnsSixItems() {
        val slots = UserPrefs.defaultQuickSlots(emptyList())
        assertEquals(6, slots.size)
        assertEquals("americano", slots.first().kind)
        val mapped = QuickSlotDrink.fromPreset(
            DrinkPreset("sbux_nitro", "气致冷萃", "星巴克", "coldbrew", "气致冷萃", 473, 280, 42.0)
        )
        assertEquals("气致冷萃", mapped.shortName)
        assertEquals(280, mapped.caffeineMg)
    }

    @Test
    fun backupRoundTripAndDeduplicationWorkCorrectly() {
        val rec1 = IntakeEntity(
            id = 10,
            drinkId = "goodme_milk_tea",
            displayName = "云岭茉莉白(大杯)",
            brand = "古茗",
            kind = "tea",
            caffeineMg = 105f,
            price = 15.0,
            timestampMillis = 1_700_000_000_000L,
            isJournal = true,
            city = "上海",
            rating = 5,
            tagsCsv = "花香清透",
            note = "很清爽",
            shopName = "静安寺店",
            countInIntake = false
        )
        val rec2 = IntakeEntity(
            id = 11,
            drinkId = "luckin_americano",
            displayName = "美式",
            brand = "瑞幸咖啡",
            kind = "americano",
            caffeineMg = 150f,
            price = 9.9,
            timestampMillis = 1_700_000_500_000L,
            countInIntake = true
        )
        val settings = UserSettings(dailyLimitMg = 300, halfLifeHours = 4.5, bedtimeHour = 22, bedtimeMinute = 30, bedtimeSafeThresholdMg = 40)
        val slots = UserPrefs.defaultQuickSlots(samplePresets)

        val encoded = BackupManager.encode(listOf(rec1, rec2), settings, slots, 1_700_001_000_000L)
        val decoded = BackupManager.decode(encoded).getOrThrow()
        assertEquals(2, decoded.records.size)
        assertEquals("静安寺店", decoded.records.first().shopName)
        assertFalse(decoded.records.first().countInIntake)
        assertEquals(22, decoded.settings.bedtimeHour)
        assertEquals(30, decoded.settings.bedtimeMinute)
        assertEquals(6, decoded.quickSlots.size)

        // Dedup against existing rec1 should only return rec2
        val toInsert = BackupManager.filterNewRecords(listOf(rec1), decoded.records)
        assertEquals(1, toInsert.size)
        assertEquals("luckin_americano", toInsert.first().drinkId)
    }

    @Test
    fun monthlyPersonaReflectsConsumptionTier() {
        assertEquals("佛系养生观察员", ShareCardRenderer.monthlyPersona(0, 0).first)
        assertEquals("轻盈赏味生活家", ShareCardRenderer.monthlyPersona(5, 750).first)
        assertEquals("优雅续命控糖派", ShareCardRenderer.monthlyPersona(18, 2600).first)
        assertEquals("深烘咖啡因战神", ShareCardRenderer.monthlyPersona(50, 8200).first)
    }
}
