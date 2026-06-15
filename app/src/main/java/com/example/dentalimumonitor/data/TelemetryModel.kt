package com.example.dentalimumonitor.data

import kotlinx.serialization.Serializable

@Serializable
data class TelemetrySample(
    val timestampMs: Long,
    val rawPitch: Float,
    val rawRoll: Float,
    val filteredPitch: Float,
    val filteredRoll: Float,
    val deviationPitch: Float,
    val deviationRoll: Float,
    val isDrilling: Boolean
)

@Serializable
data class SessionReport(
    val id: String,
    val dateString: String,
    val durationSeconds: Long,
    val meanError: Float,
    val maxError: Float,
    val greenZonePercentage: Float,
    val redEventsCount: Int,
    val samples: List<TelemetrySample>
)

@Serializable
data class TelemetrySettings(
    val targetPitch: Float = 0.0f,
    val targetRoll: Float = 0.0f,
    val greenZoneLimit: Float = 2.0f,
    val redEventLimit: Float = 4.0f,
    val filterAlpha: Float = 0.10f,
    val isDemoMode: Boolean = false,
    val bleServiceUuid: String = "12345678-1234-1234-1234-1234567890ab",
    val bleCharUuid: String = "abcd1234-5678-1234-5678-abcdef123456"
)
