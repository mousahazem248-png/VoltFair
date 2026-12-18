package com.voltfair.app.feature.opticalmeter

import kotlin.math.abs
import kotlin.math.sqrt

data class PulseDetectorSnapshot(
    val pulseCount: Int = 0,
    val instantaneousWatts: Double = 0.0,
    val averagedWatts: Double = 0.0,
    val costPerHour: Double = 0.0,
    val stabilityPercent: Int = 0,
    val lastDeltaSeconds: Double = 0.0,
    val lastSignalLevel: Double = 0.0,
    val adaptiveThreshold: Double = 0.0,
    val isFlashActive: Boolean = false
)

/**
 * Pure-Kotlin adaptive moving-average red-channel spike detector for electronic meter LED pulses.
 * Enforces >= 120ms debounce and averages the last 3-5 pulse intervals for stable Wattage.
 */
class PulseSignalDetector(
    private val minDebounceMs: Long = 120L,
    private val rollingWindowSize: Int = 5,
    private val baselineAlpha: Double = 0.08,
    private val spikeMarginFactor: Double = 1.22,
    private val minAbsoluteRise: Double = 18.0
) {
    private var baseline: Double = -1.0
    private var lastPulseTimeMs: Long = -1L
    private var pulseCount: Int = 0
    private val recentDeltasSec = ArrayDeque<Double>()
    private var inHighState: Boolean = false

    fun reset() {
        baseline = -1.0
        lastPulseTimeMs = -1L
        pulseCount = 0
        recentDeltasSec.clear()
        inHighState = false
    }

    /**
     * Feed a red-channel ROI mean luminance value (0..255) and monotonic timestamp (ms).
     */
    fun processSample(
        redLuminance: Double,
        timestampMs: Long,
        impPerKwh: Int,
        tariffPerKwh: Double
    ): PulseDetectorSnapshot {
        if (baseline < 0.0) {
            baseline = redLuminance
        }

        val threshold = maxOf(baseline * spikeMarginFactor, baseline + minAbsoluteRise)
        val isSpike = redLuminance >= threshold

        if (isSpike && !inHighState) {
            inHighState = true
            if (lastPulseTimeMs < 0L || (timestampMs - lastPulseTimeMs) >= minDebounceMs) {
                recordPulseTimestamp(timestampMs)
            }
        } else if (!isSpike && redLuminance < baseline + (minAbsoluteRise * 0.5)) {
            inHighState = false
        }

        // Update baseline slowly only when not inside a bright LED flash
        if (!isSpike) {
            baseline = baseline * (1.0 - baselineAlpha) + redLuminance * baselineAlpha
        }

        return buildSnapshot(
            impPerKwh = impPerKwh,
            tariffPerKwh = tariffPerKwh,
            lastSignal = redLuminance,
            threshold = threshold,
            flashActive = isSpike
        )
    }

    /**
     * Manual tap fallback mode: records a pulse timestamp directly with the same debounce & rolling average.
     */
    fun recordManualTap(
        timestampMs: Long,
        impPerKwh: Int,
        tariffPerKwh: Double
    ): PulseDetectorSnapshot {
        if (lastPulseTimeMs < 0L || (timestampMs - lastPulseTimeMs) >= minDebounceMs) {
            recordPulseTimestamp(timestampMs)
        }
        return buildSnapshot(
            impPerKwh = impPerKwh,
            tariffPerKwh = tariffPerKwh,
            lastSignal = 0.0,
            threshold = 0.0,
            flashActive = true
        )
    }

    private fun recordPulseTimestamp(timestampMs: Long) {
        if (lastPulseTimeMs >= 0L) {
            val deltaSec = (timestampMs - lastPulseTimeMs) / 1000.0
            if (deltaSec > 0.05) {
                if (recentDeltasSec.size >= rollingWindowSize) {
                    recentDeltasSec.removeFirst()
                }
                recentDeltasSec.addLast(deltaSec)
            }
        }
        lastPulseTimeMs = timestampMs
        pulseCount++
    }

    private fun buildSnapshot(
        impPerKwh: Int,
        tariffPerKwh: Double,
        lastSignal: Double,
        threshold: Double,
        flashActive: Boolean
    ): PulseDetectorSnapshot {
        val safeImp = impPerKwh.coerceAtLeast(1).toDouble()
        val lastDelta = recentDeltasSec.lastOrNull() ?: 0.0
        val instWatts = if (lastDelta > 0.0) 3_600_000.0 / (safeImp * lastDelta) else 0.0

        val avgDelta = if (recentDeltasSec.isNotEmpty()) recentDeltasSec.average() else 0.0
        val avgWatts = if (avgDelta > 0.0) 3_600_000.0 / (safeImp * avgDelta) else 0.0
        val costPerHour = (avgWatts / 1000.0) * tariffPerKwh.coerceAtLeast(0.0)

        val stability = computeStabilityPercent()

        return PulseDetectorSnapshot(
            pulseCount = pulseCount,
            instantaneousWatts = instWatts,
            averagedWatts = avgWatts,
            costPerHour = costPerHour,
            stabilityPercent = stability,
            lastDeltaSeconds = lastDelta,
            lastSignalLevel = lastSignal,
            adaptiveThreshold = threshold,
            isFlashActive = flashActive
        )
    }

    private fun computeStabilityPercent(): Int {
        if (recentDeltasSec.size < 2) return if (pulseCount > 0) 40 else 0
        val mean = recentDeltasSec.average()
        if (mean <= 0.0) return 0
        val variance = recentDeltasSec.sumOf { (it - mean) * (it - mean) } / recentDeltasSec.size
        val cv = sqrt(variance) / mean // coefficient of variation
        val score = ((1.0 - abs(cv) * 2.5) * 100.0).toInt().coerceIn(10, 100)
        return score
    }
}
