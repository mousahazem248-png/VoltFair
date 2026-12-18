package com.voltfair.app.feature

import com.voltfair.app.feature.battery.BatteryChemistry
import com.voltfair.app.feature.battery.BatteryEstimateInput
import com.voltfair.app.feature.battery.BatteryMathEngine
import com.voltfair.app.feature.battery.SystemVoltage
import com.voltfair.app.feature.opticalmeter.PulseSignalDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase2EnginesTest {

    @Test
    fun `optical pulse detector computes exact wattage and respects 120ms debounce`() {
        val detector = PulseSignalDetector(minDebounceMs = 120L)
        val impPerKwh = 1600
        val tariff = 30.0

        // Seed low baseline
        detector.processSample(40.0, 0L, impPerKwh, tariff)
        detector.processSample(42.0, 50L, impPerKwh, tariff)

        // Pulse 1 at t = 1000ms
        detector.processSample(140.0, 1000L, impPerKwh, tariff)
        // Bounce 50ms later should be ignored by debounce
        detector.processSample(40.0, 1030L, impPerKwh, tariff)
        detector.processSample(150.0, 1050L, impPerKwh, tariff)
        detector.processSample(40.0, 1200L, impPerKwh, tariff)

        // Pulse 2 at t = 3250ms (delta = 2.25s -> 3600000 / (1600 * 2.25) = 1000 W!)
        val snap = detector.processSample(150.0, 3250L, impPerKwh, tariff)

        assertEquals(2, snap.pulseCount)
        assertEquals(1000.0, snap.instantaneousWatts, 1.0)
        assertEquals(1000.0, snap.averagedWatts, 1.0)
        assertEquals(30.0, snap.costPerHour, 0.1)
    }

    @Test
    fun `lead acid 12V resting voltages match specification lookup table`() {
        assertEquals(100.0, BatteryMathEngine.voltageToSocPercent(12.7, BatteryChemistry.LEAD_ACID, SystemVoltage.V12), 0.1)
        assertEquals(60.0, BatteryMathEngine.voltageToSocPercent(12.2, BatteryChemistry.LEAD_ACID, SystemVoltage.V12), 0.1)
        assertEquals(30.0, BatteryMathEngine.voltageToSocPercent(11.8, BatteryChemistry.LEAD_ACID, SystemVoltage.V12), 0.1)
    }

    @Test
    fun `battery estimator scales cleanly to 24V and computes recharge cost with 85 percent efficiency`() {
        val res = BatteryMathEngine.estimate(
            BatteryEstimateInput(
                chemistry = BatteryChemistry.LEAD_ACID,
                systemVoltage = SystemVoltage.V24,
                currentVoltage = 24.4, // 2 x 12.2V -> 60% SoC
                capacityAh = 100.0,    // 2400 Wh total
                activeLoadWatts = 240.0,
                tariffPerKwh = 30.0,
                chargerEfficiencyPercent = 85.0
            )
        )
        assertEquals(60.0, res.socPercent, 0.1)
        assertEquals(10.0, res.usableSocPercent, 0.1) // 60% - 50% cutoff
        assertEquals(240.0, res.usableRemainingWh, 1.0)
        assertEquals(1.0, res.estimatedRuntimeHours, 0.05)
        // Energy to full = 40% of 2400Wh = 960Wh = 0.96 kWh -> /0.85 = 1.1294 kWh -> *30 = 33.88 NIS
        assertTrue(res.rechargeCost in 33.5..34.2)
    }
}
