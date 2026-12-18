package com.voltfair.app.domain.math

import com.voltfair.app.domain.model.AmpacityStatus
import com.voltfair.app.domain.model.BillSplitResult
import com.voltfair.app.domain.model.CableMaterial
import com.voltfair.app.domain.model.CableSpec
import com.voltfair.app.domain.model.CalibrationHealth
import com.voltfair.app.domain.model.CalibrationRatio
import com.voltfair.app.domain.model.ElectricalDiagnostics
import com.voltfair.app.domain.model.LossCalculationInput
import com.voltfair.app.domain.model.LossCalculationResult
import com.voltfair.app.domain.model.PulseCalibrationResult
import com.voltfair.app.domain.model.QuadraticCoefficients
import com.voltfair.app.domain.model.ReadingComparisonResult
import com.voltfair.app.domain.model.SplitMethod
import com.voltfair.app.domain.model.SubUserSplitInput
import com.voltfair.app.domain.model.SubUserSplitResult
import com.voltfair.app.domain.model.WhatIfComparison
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow

/**
 * Pure-Kotlin physics & mathematical engine for VoltFair (ميزان الكهرباء).
 * Zero Android dependencies for fast, deterministic unit testing.
 */
object ElectricityMathEngine {

    const val LOW_VOLTAGE_THRESHOLD_V = 155.0
    const val CALIBRATION_TOLERANCE_PERCENT = 2.0
    val STANDARD_GAUGES_MM2 = listOf(0.5, 0.75, 1.0, 1.5, 2.5, 4.0, 6.0)

    /**
     * 1. Dynamic round-trip cable resistance (live + neutral) plus optional weak joint resistance:
     *    R = (2 * rho * L) / A + (weakJointsCount * jointResistanceOhms)
     */
    fun calculateCableResistance(spec: CableSpec): Double {
        val safeLength = spec.lengthMeters.coerceAtLeast(0.0)
        val safeArea = spec.areaMm2.coerceAtLeast(0.05)
        val safeRho = spec.effectiveResistivity.coerceAtLeast(0.001)
        val wireR = (2.0 * safeRho * safeLength) / safeArea
        val jointsR = spec.weakJointsCount.coerceAtLeast(0) * spec.jointResistanceOhms.coerceAtLeast(0.0)
        return wireR + jointsR
    }

    /**
     * Safe continuous current rating (IEC 60364 / typical residential PVC insulated wire in air)
     * scaled by conductor material factor.
     */
    fun estimateSafeAmpacity(areaMm2: Double, material: CableMaterial): Double {
        val copperBase = when {
            areaMm2 <= 0.5 -> 6.0
            areaMm2 <= 0.75 -> 9.0
            areaMm2 <= 1.0 -> 12.0
            areaMm2 <= 1.5 -> 16.0
            areaMm2 <= 2.5 -> 24.0
            areaMm2 <= 4.0 -> 32.0
            areaMm2 <= 6.0 -> 41.0
            else -> 41.0 * (areaMm2 / 6.0).pow(0.72)
        }
        return copperBase * material.ampacityFactor
    }

    /**
     * 2, 3, 4. Full loss calculation, quadratic coefficients y = a x^2 + c, and electrical diagnostics.
     */
    fun calculateLoss(input: LossCalculationInput): LossCalculationResult {
        val energy = input.energyKwh.coerceAtLeast(0.0)
        val tariff = input.tariffPerKwh.coerceAtLeast(0.0)
        val hours = input.supplyHours.coerceAtLeast(0.1)
        val voltage = input.supplyVoltage.coerceAtLeast(50.0)
        val meterWatts = input.meterPowerWatts.coerceAtLeast(0.0)
        val kFactor = input.loadFactorK.coerceAtLeast(0.1)

        val resistance = calculateCableResistance(input.cableSpec)

        // E_meter = (P_m * T) / 1000
        val meterLossKwh = (meterWatts * hours) / 1000.0

        // E_wire = k * (1000 * E^2 * R) / (T * V^2)
        val wireLossKwh = kFactor * (1000.0 * energy * energy * resistance) / (hours * voltage * voltage)

        val totalLossKwh = meterLossKwh + wireLossKwh
        val baseBillCost = tariff * energy
        val meterLossCost = tariff * meterLossKwh
        val wireLossCost = tariff * wireLossKwh
        val totalLossCost = tariff * totalLossKwh
        val totalToPay = baseBillCost + totalLossCost

        val lossPercentage = if (baseBillCost > 0.0) {
            (totalLossCost / baseBillCost) * 100.0
        } else {
            0.0
        }

        // Quadratic coefficients: y = a * x^2 + c
        val aKwh = (tariff * kFactor * 1000.0 * resistance) / (hours * voltage * voltage)
        val aBill = if (tariff > 0.0) aKwh / (tariff * tariff) else 0.0
        val cCost = meterLossCost

        // Diagnostics
        val pAvg = (1000.0 * energy) / hours
        val iAvg = pAvg / voltage
        val vDrop = iAvg * resistance
        val vSub = (voltage - vDrop).coerceAtLeast(0.0)
        val isLowVoltageRisk = vSub < LOW_VOLTAGE_THRESHOLD_V

        val safeAmpacity = estimateSafeAmpacity(input.cableSpec.areaMm2, input.cableSpec.material)
        val utilization = if (safeAmpacity > 0.0) (iAvg / safeAmpacity) * 100.0 else 0.0
        val ampacityStatus = when {
            iAvg > safeAmpacity -> AmpacityStatus.DANGER
            iAvg >= safeAmpacity * 0.8 -> AmpacityStatus.WARNING
            else -> AmpacityStatus.SAFE
        }

        return LossCalculationResult(
            energyKwh = energy,
            baseBillCost = baseBillCost,
            cableResistanceOhms = resistance,
            meterLossKwh = meterLossKwh,
            wireLossKwh = wireLossKwh,
            totalLossKwh = totalLossKwh,
            meterLossCost = meterLossCost,
            wireLossCost = wireLossCost,
            totalLossCost = totalLossCost,
            totalToPay = totalToPay,
            lossPercentage = lossPercentage,
            quadratic = QuadraticCoefficients(
                aKwh = aKwh,
                aBill = aBill,
                cCost = cCost
            ),
            diagnostics = ElectricalDiagnostics(
                averagePowerWatts = pAvg,
                averageCurrentAmps = iAvg,
                voltageDropVolts = vDrop,
                voltageAtSubMeter = vSub,
                isLowVoltageRisk = isLowVoltageRisk,
                safeAmpacityAmps = safeAmpacity,
                ampacityUtilizationPercent = utilization,
                ampacityStatus = ampacityStatus
            )
        )
    }

    /**
     * Evaluate quadratic loss cost directly from kWh using y = a * x^2 + c.
     */
    fun evaluateQuadraticFromKwh(coefficients: QuadraticCoefficients, energyKwh: Double): Double {
        val x = energyKwh.coerceAtLeast(0.0)
        return coefficients.aKwh * x * x + coefficients.cCost
    }

    /**
     * Evaluate quadratic loss cost directly from bill amount (NIS) using y = a_bill * x^2 + c.
     */
    fun evaluateQuadraticFromBill(coefficients: QuadraticCoefficients, billAmount: Double): Double {
        val x = billAmount.coerceAtLeast(0.0)
        return coefficients.aBill * x * x + coefficients.cCost
    }

    /**
     * Generates practical "What-If" cable upgrade / shortening scenarios.
     */
    fun generateWhatIfComparisons(input: LossCalculationInput): List<WhatIfComparison> {
        val baseline = calculateLoss(input)
        val spec = input.cableSpec
        val scenarios = mutableListOf<WhatIfComparison>()

        // Next larger standard gauges
        val largerGauges = STANDARD_GAUGES_MM2.filter { it > spec.areaMm2 + 0.01 }.take(2)
        for (gauge in largerGauges) {
            val modified = input.copy(cableSpec = spec.copy(areaMm2 = gauge))
            val res = calculateLoss(modified)
            scenarios += WhatIfComparison(
                labelAr = "ترقية السلك إلى ${formatGauge(gauge)} مم²",
                labelEn = "Upgrade to ${formatGauge(gauge)} mm²",
                targetAreaMm2 = gauge,
                targetLengthMeters = spec.lengthMeters,
                newLossCost = res.totalLossCost,
                savingsPerWeek = (baseline.totalLossCost - res.totalLossCost).coerceAtLeast(0.0),
                newResistanceOhms = res.cableResistanceOhms
            )
        }

        // Halving cable length if length >= 10m
        if (spec.lengthMeters >= 10.0) {
            val halfLength = (spec.lengthMeters / 2.0).coerceAtLeast(1.0)
            val modified = input.copy(cableSpec = spec.copy(lengthMeters = halfLength))
            val res = calculateLoss(modified)
            scenarios += WhatIfComparison(
                labelAr = "تقصير السلك إلى ${halfLength.toInt()} متر",
                labelEn = "Shorten cable to ${halfLength.toInt()} m",
                targetAreaMm2 = spec.areaMm2,
                targetLengthMeters = halfLength,
                newLossCost = res.totalLossCost,
                savingsPerWeek = (baseline.totalLossCost - res.totalLossCost).coerceAtLeast(0.0),
                newResistanceOhms = res.cableResistanceOhms
            )
        }

        // Switching to Pure Copper if currently using Aluminum or CCA
        if (spec.material != CableMaterial.PURE_COPPER) {
            val modified = input.copy(cableSpec = spec.copy(material = CableMaterial.PURE_COPPER))
            val res = calculateLoss(modified)
            scenarios += WhatIfComparison(
                labelAr = "التحويل لنحاس صافي",
                labelEn = "Switch to Pure Copper",
                targetAreaMm2 = spec.areaMm2,
                targetLengthMeters = spec.lengthMeters,
                newLossCost = res.totalLossCost,
                savingsPerWeek = (baseline.totalLossCost - res.totalLossCost).coerceAtLeast(0.0),
                newResistanceOhms = res.cableResistanceOhms
            )
        }

        return scenarios
    }

    /**
     * Fair Weekly Bill Splitter:
     * Conserves total energy and total bill EXACTLY:
     *   sum(user.totalKwhBilled) == masterConsumedKwh
     *   sum(user.finalBillCost)  == masterConsumedKwh * tariffPerKwh
     */
    fun calculateFairBillSplit(
        masterPreviousKwh: Double,
        masterCurrentKwh: Double,
        subUsers: List<SubUserSplitInput>,
        tariffPerKwh: Double,
        supplyHours: Double,
        supplyVoltage: Double,
        loadFactorK: Double,
        splitMethod: SplitMethod
    ): BillSplitResult {
        val masterConsumed = (masterCurrentKwh - masterPreviousKwh).coerceAtLeast(0.0)
        val masterTotalBill = masterConsumed * tariffPerKwh.coerceAtLeast(0.0)
        val safeHours = supplyHours.coerceAtLeast(0.1)
        val safeVoltage = supplyVoltage.coerceAtLeast(50.0)
        val safeK = loadFactorK.coerceAtLeast(0.1)

        if (subUsers.isEmpty()) {
            return BillSplitResult(
                masterPreviousKwh = masterPreviousKwh,
                masterCurrentKwh = masterCurrentKwh,
                masterConsumedKwh = masterConsumed,
                masterTotalBill = masterTotalBill,
                sumSubUsersKwh = 0.0,
                realDiscrepancyKwh = masterConsumed,
                realDiscrepancyCost = masterTotalBill,
                totalMeterSelfLossKwh = 0.0,
                remainingWireLossKwh = masterConsumed,
                theoreticalWireLossKwh = 0.0,
                splitMethod = splitMethod,
                hasNegativeDiscrepancy = false,
                userResults = emptyList()
            )
        }

        val sumSub = subUsers.sumOf { it.measuredKwh }
        val realDiscrepancy = masterConsumed - sumSub
        val hasNegativeDiscrepancy = realDiscrepancy < -1e-9

        val resistances = subUsers.map { calculateCableResistance(it.cableSpec) }
        val rawMeterLosses = subUsers.map { (it.meterPowerWatts.coerceAtLeast(0.0) * safeHours) / 1000.0 }
        val sumRawMeterLoss = rawMeterLosses.sum()

        // Theoretical wire loss sum for comparison in history & diagnostics
        val theoreticalWireLoss = subUsers.indices.sumOf { i ->
            val e = subUsers[i].measuredKwh
            val r = resistances[i]
            safeK * (1000.0 * e * e * r) / (safeHours * safeVoltage * safeVoltage)
        }

        // Allocate meter self-loss and remaining wire/unmeasured loss so total ALWAYS sums to masterConsumed
        val allocatedMeterLosses: List<Double>
        val allocatedWireLosses: List<Double>

        when {
            realDiscrepancy >= sumRawMeterLoss -> {
                allocatedMeterLosses = rawMeterLosses
                val remaining = realDiscrepancy - sumRawMeterLoss
                allocatedWireLosses = distributeWeighted(
                    amount = remaining,
                    subUsers = subUsers,
                    resistances = resistances,
                    splitMethod = splitMethod
                )
            }
            realDiscrepancy >= 0.0 -> {
                // Discrepancy is smaller than theoretical meter self-consumption -> scale meter shares
                val scale = if (sumRawMeterLoss > 0.0) realDiscrepancy / sumRawMeterLoss else 0.0
                allocatedMeterLosses = rawMeterLosses.map { it * scale }
                allocatedWireLosses = List(subUsers.size) { 0.0 }
            }
            else -> {
                // Sub-meters read slightly more than master -> distribute negative discrepancy proportionally
                allocatedMeterLosses = List(subUsers.size) { 0.0 }
                allocatedWireLosses = distributeWeighted(
                    amount = realDiscrepancy,
                    subUsers = subUsers,
                    resistances = resistances,
                    splitMethod = SplitMethod.LINEAR_PROPORTIONAL
                )
            }
        }

        val results = subUsers.mapIndexed { index, user ->
            val measured = user.measuredKwh
            val meterLoss = allocatedMeterLosses[index]
            val wireLoss = allocatedWireLosses[index]
            val totalLoss = meterLoss + wireLoss
            val totalBilledKwh = measured + totalLoss
            val baseCost = measured * tariffPerKwh
            val lossCost = totalLoss * tariffPerKwh
            val finalCost = totalBilledKwh * tariffPerKwh
            val sharePct = if (masterConsumed > 0.0) (totalBilledKwh / masterConsumed) * 100.0 else 0.0

            SubUserSplitResult(
                id = user.id,
                name = user.name,
                meterType = user.meterType,
                cableResistanceOhms = resistances[index],
                previousReadingKwh = user.previousReadingKwh,
                currentReadingKwh = user.currentReadingKwh,
                measuredKwh = measured,
                baseCost = baseCost,
                meterLossKwh = meterLoss,
                wireLossShareKwh = wireLoss,
                totalLossKwh = totalLoss,
                lossCost = lossCost,
                totalKwhBilled = totalBilledKwh,
                finalBillCost = finalCost,
                sharePercentage = sharePct
            )
        }

        return BillSplitResult(
            masterPreviousKwh = masterPreviousKwh,
            masterCurrentKwh = masterCurrentKwh,
            masterConsumedKwh = masterConsumed,
            masterTotalBill = masterTotalBill,
            sumSubUsersKwh = sumSub,
            realDiscrepancyKwh = realDiscrepancy,
            realDiscrepancyCost = realDiscrepancy * tariffPerKwh,
            totalMeterSelfLossKwh = allocatedMeterLosses.sum(),
            remainingWireLossKwh = allocatedWireLosses.sum(),
            theoreticalWireLossKwh = theoreticalWireLoss,
            splitMethod = splitMethod,
            hasNegativeDiscrepancy = hasNegativeDiscrepancy,
            userResults = results
        )
    }

    private fun distributeWeighted(
        amount: Double,
        subUsers: List<SubUserSplitInput>,
        resistances: List<Double>,
        splitMethod: SplitMethod
    ): List<Double> {
        if (abs(amount) < 1e-12 || subUsers.isEmpty()) {
            return List(subUsers.size) { 0.0 }
        }
        val weights = subUsers.mapIndexed { index, user ->
            val e = user.measuredKwh
            when (splitMethod) {
                SplitMethod.QUADRATIC_PHYSICS -> e * e * max(resistances[index], 1e-6)
                SplitMethod.LINEAR_PROPORTIONAL -> e
            }
        }
        val weightSum = weights.sum()
        return if (weightSum > 1e-12) {
            weights.map { amount * (it / weightSum) }
        } else {
            // Equal split fallback if all sub-users have 0 consumption
            val equalShare = amount / subUsers.size
            List(subUsers.size) { equalShare }
        }
    }

    /**
     * Exact GCD-based integer calibration ratio between Master and Sub meter constants.
     * Example: 1600 imp/kWh vs 360 r/kWh -> gcd = 40 -> 9 revs = 40 pulses = 0.025 kWh.
     */
    fun calculateCalibrationRatio(masterConstant: Int, subConstant: Int): CalibrationRatio {
        val safeMaster = masterConstant.coerceAtLeast(1)
        val safeSub = subConstant.coerceAtLeast(1)
        val g = gcd(safeMaster, safeSub)
        return CalibrationRatio(
            masterConstant = safeMaster,
            subConstant = safeSub,
            gcd = g,
            subRevolutions = safeSub / g,
            masterPulses = safeMaster / g,
            energyPerCycleKwh = 1.0 / g.toDouble()
        )
    }

    fun gcd(a: Int, b: Int): Int {
        var x = abs(a)
        var y = abs(b)
        while (y != 0) {
            val temp = x % y
            x = y
            y = temp
        }
        return max(x, 1)
    }

    /**
     * Live pulse vs revolution stopwatch calibration evaluation.
     */
    fun evaluatePulseCalibration(
        masterConstant: Int,
        subConstant: Int,
        masterPulsesCounted: Int,
        subRevsCounted: Int,
        elapsedSeconds: Double
    ): PulseCalibrationResult {
        val safeMasterK = masterConstant.coerceAtLeast(1).toDouble()
        val safeSubK = subConstant.coerceAtLeast(1).toDouble()

        val masterEnergy = masterPulsesCounted.coerceAtLeast(0) / safeMasterK
        val subEnergy = subRevsCounted.coerceAtLeast(0) / safeSubK

        val subPower = if (elapsedSeconds > 0.1 && subRevsCounted > 0) {
            (3_600_000.0 * subRevsCounted) / (safeSubK * elapsedSeconds)
        } else 0.0

        val masterPower = if (elapsedSeconds > 0.1 && masterPulsesCounted > 0) {
            (3_600_000.0 * masterPulsesCounted) / (safeMasterK * elapsedSeconds)
        } else 0.0

        if (masterPulsesCounted <= 0 || subRevsCounted <= 0) {
            return PulseCalibrationResult(
                subPowerWatts = subPower,
                masterPowerWatts = masterPower,
                subEnergyKwh = subEnergy,
                masterEnergyKwh = masterEnergy,
                errorPercent = 0.0,
                health = CalibrationHealth.INSUFFICIENT_DATA
            )
        }

        val errorPct = ((subEnergy - masterEnergy) / masterEnergy) * 100.0
        val health = when {
            abs(errorPct) <= CALIBRATION_TOLERANCE_PERCENT -> CalibrationHealth.PASS
            errorPct > 0 -> CalibrationHealth.FAIL_FAST
            else -> CalibrationHealth.FAIL_SLOW
        }

        return PulseCalibrationResult(
            subPowerWatts = subPower,
            masterPowerWatts = masterPower,
            subEnergyKwh = subEnergy,
            masterEnergyKwh = masterEnergy,
            errorPercent = errorPct,
            health = health
        )
    }

    /**
     * Before/After reading comparator between Master and Sub meter.
     */
    fun evaluateReadingComparison(
        masterStartKwh: Double,
        masterEndKwh: Double,
        subStartKwh: Double,
        subEndKwh: Double,
        tariffPerKwh: Double
    ): ReadingComparisonResult {
        val masterDelta = (masterEndKwh - masterStartKwh).coerceAtLeast(0.0)
        val subDelta = (subEndKwh - subStartKwh).coerceAtLeast(0.0)
        val diffKwh = subDelta - masterDelta
        val diffCost = diffKwh * tariffPerKwh.coerceAtLeast(0.0)

        if (masterDelta <= 1e-9) {
            return ReadingComparisonResult(
                masterDeltaKwh = masterDelta,
                subDeltaKwh = subDelta,
                differenceKwh = diffKwh,
                differenceCost = diffCost,
                errorPercent = 0.0,
                health = CalibrationHealth.INSUFFICIENT_DATA
            )
        }

        val errorPct = (diffKwh / masterDelta) * 100.0
        val health = when {
            abs(errorPct) <= CALIBRATION_TOLERANCE_PERCENT -> CalibrationHealth.PASS
            errorPct > 0 -> CalibrationHealth.FAIL_FAST
            else -> CalibrationHealth.FAIL_SLOW
        }

        return ReadingComparisonResult(
            masterDeltaKwh = masterDelta,
            subDeltaKwh = subDelta,
            differenceKwh = diffKwh,
            differenceCost = diffCost,
            errorPercent = errorPct,
            health = health
        )
    }

    private fun formatGauge(value: Double): String {
        return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
    }
}
