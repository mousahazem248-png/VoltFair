package com.voltfair.app.domain.model

enum class CableMaterial(
    val resistivity: Double,
    val ampacityFactor: Double
) {
    PURE_COPPER(0.0175, 1.0),
    CCA_MIXED(0.025, 0.78),
    ALUMINUM(0.028, 0.75),
    CUSTOM(0.0175, 0.85)
}

enum class MeterType(val defaultWatts: Double) {
    ELECTRONIC(1.0),
    MECHANICAL_DD862(1.75),
    CUSTOM(1.0)
}

enum class LoadProfile(val defaultKFactor: Double) {
    CONSTANT(1.0),
    NORMAL(1.3),
    BURSTY_HEAVY(1.6),
    CUSTOM(1.3)
}

enum class SplitMethod {
    QUADRATIC_PHYSICS,
    LINEAR_PROPORTIONAL
}

enum class AmpacityStatus {
    SAFE,
    WARNING,
    DANGER
}

enum class CalibrationHealth {
    PASS,
    FAIL_FAST,
    FAIL_SLOW,
    INSUFFICIENT_DATA
}

data class CableSpec(
    val lengthMeters: Double = 15.0,
    val areaMm2: Double = 1.5,
    val material: CableMaterial = CableMaterial.PURE_COPPER,
    val customResistivity: Double = 0.0175,
    val weakJointsCount: Int = 0,
    val jointResistanceOhms: Double = 0.05
) {
    val effectiveResistivity: Double
        get() = if (material == CableMaterial.CUSTOM) customResistivity else material.resistivity
}

data class LossCalculationInput(
    val energyKwh: Double = 5.0,
    val tariffPerKwh: Double = 30.0,
    val supplyHours: Double = 56.0,
    val supplyVoltage: Double = 150.0,
    val meterPowerWatts: Double = 1.0,
    val loadFactorK: Double = 1.3,
    val cableSpec: CableSpec = CableSpec()
)

data class QuadraticCoefficients(
    val aKwh: Double,
    val aBill: Double,
    val cCost: Double
)

data class ElectricalDiagnostics(
    val averagePowerWatts: Double,
    val averageCurrentAmps: Double,
    val voltageDropVolts: Double,
    val voltageAtSubMeter: Double,
    val isLowVoltageRisk: Boolean,
    val safeAmpacityAmps: Double,
    val ampacityUtilizationPercent: Double,
    val ampacityStatus: AmpacityStatus
)

data class LossCalculationResult(
    val energyKwh: Double,
    val baseBillCost: Double,
    val cableResistanceOhms: Double,
    val meterLossKwh: Double,
    val wireLossKwh: Double,
    val totalLossKwh: Double,
    val meterLossCost: Double,
    val wireLossCost: Double,
    val totalLossCost: Double,
    val totalToPay: Double,
    val lossPercentage: Double,
    val quadratic: QuadraticCoefficients,
    val diagnostics: ElectricalDiagnostics
)

data class WhatIfComparison(
    val labelAr: String,
    val labelEn: String,
    val targetAreaMm2: Double,
    val targetLengthMeters: Double,
    val newLossCost: Double,
    val savingsPerWeek: Double,
    val newResistanceOhms: Double
)

data class SubUserSplitInput(
    val id: Long,
    val name: String,
    val meterType: MeterType,
    val meterPowerWatts: Double,
    val cableSpec: CableSpec,
    val previousReadingKwh: Double,
    val currentReadingKwh: Double
) {
    val measuredKwh: Double
        get() = (currentReadingKwh - previousReadingKwh).coerceAtLeast(0.0)
}

data class SubUserSplitResult(
    val id: Long,
    val name: String,
    val meterType: MeterType,
    val cableResistanceOhms: Double,
    val previousReadingKwh: Double,
    val currentReadingKwh: Double,
    val measuredKwh: Double,
    val baseCost: Double,
    val meterLossKwh: Double,
    val wireLossShareKwh: Double,
    val totalLossKwh: Double,
    val lossCost: Double,
    val totalKwhBilled: Double,
    val finalBillCost: Double,
    val sharePercentage: Double
)

data class BillSplitResult(
    val masterPreviousKwh: Double,
    val masterCurrentKwh: Double,
    val masterConsumedKwh: Double,
    val masterTotalBill: Double,
    val sumSubUsersKwh: Double,
    val realDiscrepancyKwh: Double,
    val realDiscrepancyCost: Double,
    val totalMeterSelfLossKwh: Double,
    val remainingWireLossKwh: Double,
    val theoreticalWireLossKwh: Double,
    val splitMethod: SplitMethod,
    val hasNegativeDiscrepancy: Boolean,
    val userResults: List<SubUserSplitResult>
)

data class CalibrationRatio(
    val masterConstant: Int,
    val subConstant: Int,
    val gcd: Int,
    val subRevolutions: Int,
    val masterPulses: Int,
    val energyPerCycleKwh: Double
)

data class PulseCalibrationResult(
    val subPowerWatts: Double,
    val masterPowerWatts: Double,
    val subEnergyKwh: Double,
    val masterEnergyKwh: Double,
    val errorPercent: Double,
    val health: CalibrationHealth
)

data class ReadingComparisonResult(
    val masterDeltaKwh: Double,
    val subDeltaKwh: Double,
    val differenceKwh: Double,
    val differenceCost: Double,
    val errorPercent: Double,
    val health: CalibrationHealth
)
