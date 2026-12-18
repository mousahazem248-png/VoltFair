package com.voltfair.app.data.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class VoltFairBackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val preferences: BackupPreferences,
    val subUsers: List<BackupSubUser>,
    val billingCycles: List<BackupBillingCycle>,
    val calibrationLogs: List<BackupCalibrationLog>
)

@Serializable
data class BackupPreferences(
    val defaultTariff: Double,
    val currencySymbol: String,
    val hoursPerDay: Double,
    val daysPerWeek: Int,
    val defaultVoltage: Double,
    val defaultCableLength: Double,
    val defaultCableArea: Double,
    val defaultCableMaterial: String,
    val defaultMeterType: String,
    val defaultLoadProfile: String,
    val lastMasterReadingKwh: Double,
    val languageCode: String
)

@Serializable
data class BackupSubUser(
    val id: Long,
    val name: String,
    val meterTypeName: String,
    val meterPowerWatts: Double,
    val cableLengthMeters: Double,
    val cableAreaMm2: Double,
    val cableMaterialName: String,
    val customResistivity: Double,
    val weakJointsCount: Int,
    val lastReadingKwh: Double,
    val createdAtMillis: Long
)

@Serializable
data class BackupBillingCycle(
    val timestampMillis: Long,
    val label: String,
    val masterPrevKwh: Double,
    val masterCurrentKwh: Double,
    val masterConsumedKwh: Double,
    val tariffPerKwh: Double,
    val currencySymbol: String,
    val supplyHours: Double,
    val supplyVoltage: Double,
    val totalBillCost: Double,
    val actualLossKwh: Double,
    val theoreticalLossKwh: Double,
    val splitMethodName: String,
    val shares: List<BackupUserShare>
)

@Serializable
data class BackupUserShare(
    val subUserId: Long,
    val userName: String,
    val prevReadingKwh: Double,
    val currentReadingKwh: Double,
    val measuredKwh: Double,
    val meterLossKwh: Double,
    val wireLossKwh: Double,
    val totalKwhBilled: Double,
    val finalBillCost: Double
)

@Serializable
data class BackupCalibrationLog(
    val timestampMillis: Long,
    val modeName: String,
    val masterConstant: Int,
    val subConstant: Int,
    val masterValue: Double,
    val subValue: Double,
    val elapsedSeconds: Double,
    val errorPercent: Double,
    val healthName: String,
    val notes: String
)

object BackupSerializer {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(payload: VoltFairBackupPayload): String = json.encodeToString(payload)

    fun decode(rawJson: String): VoltFairBackupPayload = json.decodeFromString(rawJson)
}
