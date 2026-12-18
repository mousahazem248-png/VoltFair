package com.voltfair.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "sub_users")
data class SubUserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val meterTypeName: String,
    val meterPowerWatts: Double,
    val cableLengthMeters: Double,
    val cableAreaMm2: Double,
    val cableMaterialName: String,
    val customResistivity: Double,
    val weakJointsCount: Int,
    val lastReadingKwh: Double,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "billing_cycles")
data class BillingCycleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long = System.currentTimeMillis(),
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
    val splitMethodName: String
)

@Entity(
    tableName = "billing_cycle_user_shares",
    foreignKeys = [
        ForeignKey(
            entity = BillingCycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["cycleId"])]
)
data class BillingCycleUserShareEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cycleId: Long,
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

data class BillingCycleWithShares(
    @Embedded val cycle: BillingCycleEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "cycleId"
    )
    val shares: List<BillingCycleUserShareEntity>
)

@Entity(tableName = "calibration_logs")
data class CalibrationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long = System.currentTimeMillis(),
    val modeName: String,
    val masterConstant: Int,
    val subConstant: Int,
    val masterValue: Double,
    val subValue: Double,
    val elapsedSeconds: Double,
    val errorPercent: Double,
    val healthName: String,
    val notes: String = ""
)

@Entity(tableName = "power_sessions")
data class PowerSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startMillis: Long,
    val endMillis: Long? = null
)
