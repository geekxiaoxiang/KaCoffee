package com.kacoffee.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "intake_records")
data class IntakeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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
