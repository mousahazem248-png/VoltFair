package com.voltfair.app.feature.battery

enum class BatteryChemistry(val safeCutoffSocPercent: Double) {
    LEAD_ACID(50.0),
    GEL(50.0),
    LIFEPO4(20.0)
}

enum class SystemVoltage(val nominalVolts: Int, val scaleFactor: Double) {
    V12(12, 1.0),
    V24(24, 2.0),
    V48(48, 4.0)
}

data class BatteryEstimateInput(
    val chemistry: BatteryChemistry = BatteryChemistry.LEAD_ACID,
    val systemVoltage: SystemVoltage = SystemVoltage.V12,
    val currentVoltage: Double = 12.2,
    val capacityAh: Double = 100.0,
    val activeLoadWatts: Double = 150.0,
    val tariffPerKwh: Double = 30.0,
    val chargerEfficiencyPercent: Double = 85.0
)

data class BatteryEstimateResult(
    val socPercent: Double,
    val safeCutoffSocPercent: Double,
    val usableSocPercent: Double,
    val totalBankWh: Double,
    val usableRemainingWh: Double,
    val estimatedRuntimeHours: Double,
    val energyToFullWh: Double,
    val gridEnergyRequiredKwh: Double,
    val rechargeCost: Double,
    val isBelowSafeCutoff: Boolean
)

/**
 * Pure-Kotlin Battery Voltage-to-SoC & Grid Recharge Cost Estimator.
 * Uses resting-voltage lookup tables scaled automatically for 12V / 24V / 48V banks.
 */
object BatteryMathEngine {

    // 12V resting voltage -> SoC% lookup tables (sorted descending by voltage)
    private val leadAcidTable12V = listOf(
        12.70 to 100.0,
        12.50 to 85.0,
        12.35 to 75.0,
        12.20 to 60.0,
        12.05 to 50.0,
        11.95 to 40.0,
        11.80 to 30.0,
        11.65 to 20.0,
        11.50 to 10.0,
        10.50 to 0.0
    )

    private val gelTable12V = listOf(
        12.85 to 100.0,
        12.65 to 85.0,
        12.50 to 75.0,
        12.30 to 60.0,
        12.15 to 50.0,
        12.00 to 40.0,
        11.85 to 30.0,
        11.70 to 20.0,
        11.55 to 10.0,
        10.80 to 0.0
    )

    // 4S LiFePO4 (12.8V nominal) resting voltage -> SoC%
    private val lifepo4Table12V = listOf(
        13.60 to 100.0,
        13.40 to 99.0,
        13.30 to 90.0,
        13.20 to 70.0,
        13.10 to 40.0,
        13.00 to 30.0,
        12.90 to 20.0,
        12.80 to 17.0,
        12.50 to 14.0,
        12.00 to 9.0,
        10.00 to 0.0
    )

    fun voltageToSocPercent(
        voltage: Double,
        chemistry: BatteryChemistry,
        systemVoltage: SystemVoltage
    ): Double {
        val normalized12V = voltage / systemVoltage.scaleFactor
        val table = when (chemistry) {
            BatteryChemistry.LEAD_ACID -> leadAcidTable12V
            BatteryChemistry.GEL -> gelTable12V
            BatteryChemistry.LIFEPO4 -> lifepo4Table12V
        }

        if (normalized12V >= table.first().first) return 100.0
        if (normalized12V <= table.last().first) return 0.0

        for (i in 0 until table.size - 1) {
            val (vHigh, socHigh) = table[i]
            val (vLow, socLow) = table[i + 1]
            if (normalized12V <= vHigh && normalized12V >= vLow) {
                val ratio = (normalized12V - vLow) / (vHigh - vLow)
                return socLow + ratio * (socHigh - socLow)
            }
        }
        return 0.0
    }

    fun estimate(input: BatteryEstimateInput): BatteryEstimateResult {
        val soc = voltageToSocPercent(input.currentVoltage, input.chemistry, input.systemVoltage)
        val cutoff = input.chemistry.safeCutoffSocPercent
        val usableSoc = (soc - cutoff).coerceAtLeast(0.0)

        val totalWh = input.systemVoltage.nominalVolts.toDouble() * input.capacityAh.coerceAtLeast(1.0)
        val usableWh = totalWh * (usableSoc / 100.0)

        val loadW = input.activeLoadWatts.coerceAtLeast(1.0)
        val runtimeHours = usableWh / loadW

        val energyToFullWh = totalWh * ((100.0 - soc).coerceAtLeast(0.0) / 100.0)
        val eff = (input.chargerEfficiencyPercent.coerceIn(30.0, 100.0)) / 100.0
        val gridKwh = (energyToFullWh / 1000.0) / eff
        val cost = gridKwh * input.tariffPerKwh.coerceAtLeast(0.0)

        return BatteryEstimateResult(
            socPercent = soc,
            safeCutoffSocPercent = cutoff,
            usableSocPercent = usableSoc,
            totalBankWh = totalWh,
            usableRemainingWh = usableWh,
            estimatedRuntimeHours = runtimeHours,
            energyToFullWh = energyToFullWh,
            gridEnergyRequiredKwh = gridKwh,
            rechargeCost = cost,
            isBelowSafeCutoff = soc <= cutoff
        )
    }
}
