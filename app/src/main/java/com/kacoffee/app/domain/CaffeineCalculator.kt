package com.kacoffee.app.domain

import com.kacoffee.app.data.IntakeEntity
import kotlin.math.ln
import kotlin.math.pow

object CaffeineCalculator {
    const val ABSORPTION_HOURS = 0.75
    private const val MILLIS_PER_HOUR = 3_600_000.0

    data class CurvePoint(val timestampMillis: Long, val remainingMg: Double)

    fun remainingForSingleIntake(
        doseMg: Double,
        intakeTimeMillis: Long,
        targetTimeMillis: Long,
        halfLifeHours: Double = 5.0
    ): Double {
        if (doseMg <= 0.0 || targetTimeMillis < intakeTimeMillis) return 0.0
        val elapsedHours = (targetTimeMillis - intakeTimeMillis) / MILLIS_PER_HOUR
        val safeHalfLife = halfLifeHours.coerceIn(1.5, 12.0)
        return if (elapsedHours <= ABSORPTION_HOURS) {
            doseMg * (elapsedHours / ABSORPTION_HOURS)
        } else {
            doseMg * 0.5.pow((elapsedHours - ABSORPTION_HOURS) / safeHalfLife)
        }
    }

    fun totalRemainingAt(records: List<IntakeEntity>, targetTimeMillis: Long, halfLifeHours: Double = 5.0): Double {
        return records.sumOf {
            remainingForSingleIntake(it.caffeineMg.toDouble(), it.timestampMillis, targetTimeMillis, halfLifeHours)
        }
    }

    fun build24HourCurve(records: List<IntakeEntity>, startMillis: Long, halfLifeHours: Double = 5.0, stepMinutes: Int = 30): List<CurvePoint> {
        val totalSteps = (24 * 60) / stepMinutes
        return (0..totalSteps).map { i ->
            val t = startMillis + i * stepMinutes * 60_000L
            CurvePoint(t, totalRemainingAt(records, t, halfLifeHours))
        }
    }

    fun recommendedCutoffMillis(bedtimeMillis: Long, safeThresholdMg: Int, halfLifeHours: Double): Long {
        val safe = safeThresholdMg.coerceAtLeast(10).toDouble()
        val hoursNeeded = ABSORPTION_HOURS + halfLifeHours * (ln(150.0 / safe) / ln(2.0))
        return bedtimeMillis - (hoursNeeded * MILLIS_PER_HOUR).toLong()
    }
}
