package com.example.domain

/**
 * Deterministic Environmental Priority Engine (India Profile IN-v1.0).
 * Keeps Environmental Need (Priority Score) strictly separate from Planting Readiness (Water Availability).
 * AI must never alter official scores.
 */
data class PriorityResult(
    val score: Int,
    val band: PriorityBand,
    val exposurePoints: Int,
    val sunPoints: Int,
    val shadePoints: Int,
    val readinessLabel: String,
    val version: String = INDIA_SCORING_VERSION
)

const val INDIA_SCORING_VERSION = "IN-v1.0"

object PriorityEngine {
    fun calculate(
        exposure: ExposureLevel,
        sun: SunLevel,
        shade: ShadeLevel,
        waterAvailable: Boolean,
        countryCode: String = "IN"
    ): PriorityResult {
        val score = (exposure.points + sun.points + shade.points).coerceIn(0, 100)
        val band = when {
            score >= 75 -> PriorityBand.HIGH
            score >= 45 -> PriorityBand.MEDIUM
            else -> PriorityBand.LOW
        }
        val readiness = if (waterAvailable) {
            "Ready — local water access reported"
        } else {
            "Needs water plan before planting"
        }
        val version = if (countryCode == "IN") INDIA_SCORING_VERSION else "GLOBAL-v1.0-ref"
        return PriorityResult(
            score = score,
            band = band,
            exposurePoints = exposure.points,
            sunPoints = sun.points,
            shadePoints = shade.points,
            readinessLabel = readiness,
            version = version
        )
    }
}
