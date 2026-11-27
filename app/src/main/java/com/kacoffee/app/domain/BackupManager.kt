package com.kacoffee.app.domain

import com.kacoffee.app.data.IntakeEntity
import com.kacoffee.app.data.QuickSlotDrink
import com.kacoffee.app.data.UserSettings
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupSettingsDto(
    val dailyLimitMg: Int = 400,
    val halfLifeHours: Double = 5.0,
    val bedtimeHour: Int = 23,
    val bedtimeMinute: Int = 0,
    val bedtimeSafeThresholdMg: Int = 50
)

@Serializable
data class BackupRecordDto(
    val drinkId: String,
    val displayName: String,
    val brand: String,
    val kind: String = "americano",
    val caffeineMg: Float,
    val price: Double = 0.0,
    val timestampMillis: Long,
    val isJournal: Boolean = false,
    val city: String = "",
    val rating: Int = 0,
    val tagsCsv: String = "",
    val note: String = "",
    val photoPath: String = "",
    val shopName: String = "",
    val countInIntake: Boolean = true
)

@Serializable
data class KaCoffeeBackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val settings: BackupSettingsDto = BackupSettingsDto(),
    val quickSlots: List<QuickSlotDrink> = emptyList(),
    val records: List<BackupRecordDto> = emptyList()
)

object BackupManager {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(
        records: List<IntakeEntity>,
        settings: UserSettings,
        quickSlots: List<QuickSlotDrink>,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val payload = KaCoffeeBackupPayload(
            version = 1,
            exportedAtMillis = nowMillis,
            settings = BackupSettingsDto(
                dailyLimitMg = settings.dailyLimitMg,
                halfLifeHours = settings.halfLifeHours,
                bedtimeHour = settings.bedtimeHour,
                bedtimeMinute = settings.bedtimeMinute,
                bedtimeSafeThresholdMg = settings.bedtimeSafeThresholdMg
            ),
            quickSlots = quickSlots.take(6),
            records = records.map {
                BackupRecordDto(
                    drinkId = it.drinkId,
                    displayName = it.displayName,
                    brand = it.brand,
                    kind = it.kind,
                    caffeineMg = it.caffeineMg,
                    price = it.price,
                    timestampMillis = it.timestampMillis,
                    isJournal = it.isJournal,
                    city = it.city,
                    rating = it.rating,
                    tagsCsv = it.tagsCsv,
                    note = it.note,
                    photoPath = it.photoPath,
                    shopName = it.shopName,
                    countInIntake = it.countInIntake
                )
            }
        )
        return json.encodeToString(payload)
    }

    fun decode(rawJson: String): Result<KaCoffeeBackupPayload> = runCatching {
        json.decodeFromString<KaCoffeeBackupPayload>(rawJson)
    }

    fun filterNewRecords(existing: List<IntakeEntity>, incoming: List<BackupRecordDto>): List<IntakeEntity> {
        val existingKeys = existing.map { recordKey(it.timestampMillis, it.drinkId, it.displayName) }.toHashSet()
        return incoming.mapNotNull { dto ->
            val key = recordKey(dto.timestampMillis, dto.drinkId, dto.displayName)
            if (!existingKeys.add(key)) return@mapNotNull null
            IntakeEntity(
                drinkId = dto.drinkId,
                displayName = dto.displayName,
                brand = dto.brand,
                kind = dto.kind,
                caffeineMg = dto.caffeineMg,
                price = dto.price,
                timestampMillis = dto.timestampMillis,
                isJournal = dto.isJournal,
                city = dto.city,
                rating = dto.rating,
                tagsCsv = dto.tagsCsv,
                note = dto.note,
                photoPath = dto.photoPath,
                shopName = dto.shopName,
                countInIntake = dto.countInIntake
            )
        }
    }

    fun toUserSettings(dto: BackupSettingsDto): UserSettings = UserSettings(
        dailyLimitMg = dto.dailyLimitMg.coerceIn(100, 1000),
        halfLifeHours = dto.halfLifeHours.coerceIn(2.0, 10.0),
        bedtimeHour = dto.bedtimeHour.coerceIn(0, 23),
        bedtimeMinute = dto.bedtimeMinute.coerceIn(0, 59),
        bedtimeSafeThresholdMg = dto.bedtimeSafeThresholdMg.coerceIn(10, 200)
    )

    private fun recordKey(ts: Long, drinkId: String, name: String): String = "$ts|$drinkId|$name"
}
