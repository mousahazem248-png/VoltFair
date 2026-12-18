package com.voltfair.app.domain.math

import com.voltfair.app.domain.model.AmpacityStatus
import com.voltfair.app.domain.model.CableMaterial
import com.voltfair.app.domain.model.CableSpec
import com.voltfair.app.domain.model.CalibrationHealth
import com.voltfair.app.domain.model.LossCalculationInput
import com.voltfair.app.domain.model.MeterType
import com.voltfair.app.domain.model.SplitMethod
import com.voltfair.app.domain.model.SubUserSplitInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ElectricityMathEngineTest {

    @Test
    fun `cable resistance for 15m of 1_5mm2 pure copper is exactly 0_35 ohms`() {
        val spec = CableSpec(
            lengthMeters = 15.0,
            areaMm2 = 1.5,
            material = CableMaterial.PURE_COPPER,
            weakJointsCount = 0
        )
        val r = ElectricityMathEngine.calculateCableResistance(spec)
        assertEquals(0.35, r, 1e-6)
    }

    @Test
    fun `weak joints add 0_05 ohms per joint`() {
        val spec = CableSpec(
            lengthMeters = 15.0,
            areaMm2 = 1.5,
            material = CableMaterial.PURE_COPPER,
            weakJointsCount = 3,
            jointResistanceOhms = 0.05
        )
        val r = ElectricityMathEngine.calculateCableResistance(spec)
        assertEquals(0.50, r, 1e-6)
    }

    @Test
    fun `half kWh on electronic meter yields approximately 1_68 NIS loss`() {
        val input = LossCalculationInput(
            energyKwh = 0.5,
            tariffPerKwh = 30.0,
            supplyHours = 56.0,
            supplyVoltage = 150.0,
            meterPowerWatts = MeterType.ELECTRONIC.defaultWatts, // 1.0 W
            loadFactorK = 1.3,
            cableSpec = CableSpec(
                lengthMeters = 15.0,
                areaMm2 = 1.5,
                material = CableMaterial.PURE_COPPER
            )
        )
        val result = ElectricityMathEngine.calculateLoss(input)

        assertEquals(0.35, result.cableResistanceOhms, 1e-6)
        assertEquals(1.68, result.meterLossCost, 1e-3)
        assertEquals(1.68, result.totalLossCost, 0.01)
        assertEquals(15.0, result.baseBillCost, 1e-6)
        assertEquals(16.68, result.totalToPay, 0.01)
    }

    @Test
    fun `quadratic formula in kWh and NIS modes evaluate identically`() {
        val input = LossCalculationInput(
            energyKwh = 12.0,
            tariffPerKwh = 30.0,
            supplyHours = 56.0,
            supplyVoltage = 150.0,
            meterPowerWatts = MeterType.MECHANICAL_DD862.defaultWatts,
            loadFactorK = 1.6,
            cableSpec = CableSpec(lengthMeters = 40.0, areaMm2 = 1.0, material = CableMaterial.CCA_MIXED)
        )
        val result = ElectricityMathEngine.calculateLoss(input)
        val fromKwh = ElectricityMathEngine.evaluateQuadraticFromKwh(result.quadratic, input.energyKwh)
        val fromBill = ElectricityMathEngine.evaluateQuadraticFromBill(result.quadratic, result.baseBillCost)

        assertEquals(result.totalLossCost, fromKwh, 1e-6)
        assertEquals(result.totalLossCost, fromBill, 1e-6)
    }

    @Test
    fun `low voltage alert triggers when Vsub drops below 155V`() {
        val input = LossCalculationInput(
            energyKwh = 20.0,
            tariffPerKwh = 30.0,
            supplyHours = 56.0,
            supplyVoltage = 156.0,
            meterPowerWatts = 1.0,
            loadFactorK = 1.3,
            cableSpec = CableSpec(lengthMeters = 50.0, areaMm2 = 1.0, material = CableMaterial.ALUMINUM)
        )
        val result = ElectricityMathEngine.calculateLoss(input)

        assertTrue(result.diagnostics.voltageDropVolts > 1.0)
        assertTrue(result.diagnostics.voltageAtSubMeter < ElectricityMathEngine.LOW_VOLTAGE_THRESHOLD_V)
        assertTrue(result.diagnostics.isLowVoltageRisk)
    }

    @Test
    fun `ampacity danger triggers when current exceeds safe rating`() {
        val input = LossCalculationInput(
            energyKwh = 80.0,
            tariffPerKwh = 30.0,
            supplyHours = 40.0,
            supplyVoltage = 150.0, // P_avg = 2000W -> I_avg = 13.33A (> 6A for 0.5mm2)
            meterPowerWatts = 1.0,
            loadFactorK = 1.0,
            cableSpec = CableSpec(lengthMeters = 10.0, areaMm2 = 0.5, material = CableMaterial.PURE_COPPER)
        )
        val result = ElectricityMathEngine.calculateLoss(input)
        assertEquals(AmpacityStatus.DANGER, result.diagnostics.ampacityStatus)
    }

    @Test
    fun `quadratic fair bill split sums exactly to master bill and weights quadratically`() {
        val users = listOf(
            SubUserSplitInput(
                id = 1L,
                name = "أحمد",
                meterType = MeterType.ELECTRONIC,
                meterPowerWatts = 1.0,
                cableSpec = CableSpec(lengthMeters = 15.0, areaMm2 = 1.5, material = CableMaterial.PURE_COPPER),
                previousReadingKwh = 100.0,
                currentReadingKwh = 110.0 // 10 kWh
            ),
            SubUserSplitInput(
                id = 2L,
                name = "خالد",
                meterType = MeterType.ELECTRONIC,
                meterPowerWatts = 1.0,
                cableSpec = CableSpec(lengthMeters = 15.0, areaMm2 = 1.5, material = CableMaterial.PURE_COPPER),
                previousReadingKwh = 200.0,
                currentReadingKwh = 220.0 // 20 kWh (2x Ahmad -> 4x wire loss weight!)
            )
        )

        val split = ElectricityMathEngine.calculateFairBillSplit(
            masterPreviousKwh = 1000.0,
            masterCurrentKwh = 1033.0, // 33 kWh total (3 kWh discrepancy)
            subUsers = users,
            tariffPerKwh = 30.0,
            supplyHours = 56.0,
            supplyVoltage = 150.0,
            loadFactorK = 1.3,
            splitMethod = SplitMethod.QUADRATIC_PHYSICS
        )

        assertFalse(split.hasNegativeDiscrepancy)
        assertEquals(33.0, split.masterConsumedKwh, 1e-6)
        assertEquals(990.0, split.masterTotalBill, 1e-6)

        val sumBilledKwh = split.userResults.sumOf { it.totalKwhBilled }
        val sumFinalBills = split.userResults.sumOf { it.finalBillCost }
        assertEquals(split.masterConsumedKwh, sumBilledKwh, 1e-6)
        assertEquals(split.masterTotalBill, sumFinalBills, 1e-6)

        // Since both have identical R and Khalid used 2x energy, Khalid's wire loss share must be 4x Ahmad's
        val ahmadWire = split.userResults[0].wireLossShareKwh
        val khalidWire = split.userResults[1].wireLossShareKwh
        assertEquals(4.0, khalidWire / ahmadWire, 1e-6)
    }

    @Test
    fun `gcd calibration ratio for 1600 imp and 360 rev yields 9 revs = 40 pulses = 0_025 kWh`() {
        val ratio = ElectricityMathEngine.calculateCalibrationRatio(
            masterConstant = 1600,
            subConstant = 360
        )
        assertEquals(40, ratio.gcd)
        assertEquals(9, ratio.subRevolutions)
        assertEquals(40, ratio.masterPulses)
        assertEquals(0.025, ratio.energyPerCycleKwh, 1e-6)
    }

    @Test
    fun `pulse calibration passes within plus or minus 2 percent tolerance`() {
        val passResult = ElectricityMathEngine.evaluatePulseCalibration(
            masterConstant = 1600,
            subConstant = 360,
            masterPulsesCounted = 40,
            subRevsCounted = 9,
            elapsedSeconds = 90.0
        )
        assertEquals(0.0, passResult.errorPercent, 1e-6)
        assertEquals(1000.0, passResult.masterPowerWatts, 1e-3)
        assertEquals(1000.0, passResult.subPowerWatts, 1e-3)
        assertEquals(CalibrationHealth.PASS, passResult.health)

        val failResult = ElectricityMathEngine.evaluatePulseCalibration(
            masterConstant = 1600,
            subConstant = 360,
            masterPulsesCounted = 40,
            subRevsCounted = 10, // +11.11% fast
            elapsedSeconds = 90.0
        )
        assertEquals(CalibrationHealth.FAIL_FAST, failResult.health)
        assertTrue(failResult.errorPercent > 10.0)
    }

    @Test
    fun `before after reading comparison detects error percentage and cost`() {
        val result = ElectricityMathEngine.evaluateReadingComparison(
            masterStartKwh = 100.0,
            masterEndKwh = 110.0, // 10 kWh
            subStartKwh = 50.0,
            subEndKwh = 59.5, // 9.5 kWh -> -5% slow
            tariffPerKwh = 30.0
        )
        assertEquals(10.0, result.masterDeltaKwh, 1e-6)
        assertEquals(9.5, result.subDeltaKwh, 1e-6)
        assertEquals(-0.5, result.differenceKwh, 1e-6)
        assertEquals(-15.0, result.differenceCost, 1e-6)
        assertEquals(-5.0, result.errorPercent, 1e-6)
        assertEquals(CalibrationHealth.FAIL_SLOW, result.health)
    }
}
