package com.voltfair.app.data.repository

import androidx.room.withTransaction
import com.voltfair.app.data.backup.BackupBillingCycle
import com.voltfair.app.data.backup.BackupCalibrationLog
import com.voltfair.app.data.backup.BackupPreferences
import com.voltfair.app.data.backup.BackupSerializer
import com.voltfair.app.data.backup.BackupSubUser
import com.voltfair.app.data.backup.BackupUserShare
import com.voltfair.app.data.backup.VoltFairBackupPayload
import com.voltfair.app.data.local.VoltFairDatabase
import com.voltfair.app.data.local.entity.BillingCycleEntity
import com.voltfair.app.data.local.entity.BillingCycleUserShareEntity
import com.voltfair.app.data.local.entity.BillingCycleWithShares
import com.voltfair.app.data.local.entity.CalibrationLogEntity
import com.voltfair.app.data.local.entity.PowerSessionEntity
import com.voltfair.app.data.local.entity.SubUserEntity
import com.voltfair.app.data.powermonitor.PowerWindowMonitor
import com.voltfair.app.data.preferences.UserPreferences
import com.voltfair.app.data.preferences.UserPreferencesRepository
import com.voltfair.app.domain.model.BillSplitResult
import com.voltfair.app.domain.model.CableMaterial
import com.voltfair.app.domain.model.LoadProfile
import com.voltfair.app.domain.model.MeterType
import kotlinx.coroutines.flow.Flow

class VoltFairRepository(
    private val database: VoltFairDatabase,
    private val preferencesRepository: UserPreferencesRepository,
    val powerWindowMonitor: PowerWindowMonitor
) {
    val subUsersFlow: Flow<List<SubUserEntity>> = database.subUserDao().observeAll()
    val billingHistoryFlow: Flow<List<BillingCycleWithShares>> = database.billingCycleDao().observeAllWithShares()
    val calibrationLogsFlow: Flow<List<CalibrationLogEntity>> = database.calibrationLogDao().observeAll()
    val preferencesFlow: Flow<UserPreferences> = preferencesRepository.preferencesFlow
    val rolling7DaySupplyHoursFlow: Flow<Double> = powerWindowMonitor.observeRolling7DayHours()
    val recentPowerSessionsFlow: Flow<List<PowerSessionEntity>> = powerWindowMonitor.observeRecentSessions()

    suspend fun upsertSubUser(user: SubUserEntity): Long {
        return database.subUserDao().insert(user)
    }

    suspend fun deleteSubUser(user: SubUserEntity) {
        database.subUserDao().delete(user)
    }

    suspend fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        preferencesRepository.updatePreferences(transform)
    }

    /**
     * Saves a completed weekly billing cycle to Room and rolls current readings over
     * as next week's starting readings for both the Master meter and all Sub-users.
     */
    suspend fun saveBillingCycleAndRollover(
        label: String,
        splitResult: BillSplitResult,
        tariffPerKwh: Double,
        currencySymbol: String,
        supplyHours: Double,
        supplyVoltage: Double
    ): Long {
        val cycleId = database.withTransaction {
            val cycleEntity = BillingCycleEntity(
                timestampMillis = System.currentTimeMillis(),
                label = label,
                masterPrevKwh = splitResult.masterPreviousKwh,
                masterCurrentKwh = splitResult.masterCurrentKwh,
                masterConsumedKwh = splitResult.masterConsumedKwh,
                tariffPerKwh = tariffPerKwh,
                currencySymbol = currencySymbol,
                supplyHours = supplyHours,
                supplyVoltage = supplyVoltage,
                totalBillCost = splitResult.masterTotalBill,
                actualLossKwh = splitResult.realDiscrepancyKwh,
                theoreticalLossKwh = splitResult.totalMeterSelfLossKwh + splitResult.theoreticalWireLossKwh,
                splitMethodName = splitResult.splitMethod.name
            )
            val insertedCycleId = database.billingCycleDao().insertCycle(cycleEntity)
            val shareEntities = splitResult.userResults.map { user ->
                BillingCycleUserShareEntity(
                    cycleId = insertedCycleId,
                    subUserId = user.id,
                    userName = user.name,
                    prevReadingKwh = user.previousReadingKwh,
                    currentReadingKwh = user.currentReadingKwh,
                    measuredKwh = user.measuredKwh,
                    meterLossKwh = user.meterLossKwh,
                    wireLossKwh = user.wireLossShareKwh,
                    totalKwhBilled = user.totalKwhBilled,
                    finalBillCost = user.finalBillCost
                )
            }
            database.billingCycleDao().insertShares(shareEntities)

            // Roll over each sub-user's current reading as next week's previous reading
            for (user in splitResult.userResults) {
                database.subUserDao().updateLastReading(user.id, user.currentReadingKwh)
            }
            insertedCycleId
        }
        // Roll over master meter reading in DataStore
        preferencesRepository.updateLastMasterReading(splitResult.masterCurrentKwh)
        return cycleId
    }

    suspend fun deleteBillingCycle(cycleId: Long) {
        database.billingCycleDao().deleteCycleById(cycleId)
    }

    suspend fun saveCalibrationLog(log: CalibrationLogEntity): Long {
        return database.calibrationLogDao().insert(log)
    }

    suspend fun deleteCalibrationLog(id: Long) {
        database.calibrationLogDao().deleteById(id)
    }

    suspend fun exportBackupJson(): String {
        val prefs = preferencesRepository.getPreferencesOnce()
        val users = database.subUserDao().getAllOnce()
        val cycles = database.billingCycleDao().getAllWithSharesOnce()
        val logs = database.calibrationLogDao().getAllOnce()

        val payload = VoltFairBackupPayload(
            preferences = BackupPreferences(
                defaultTariff = prefs.defaultTariff,
                currencySymbol = prefs.currencySymbol,
                hoursPerDay = prefs.hoursPerDay,
                daysPerWeek = prefs.daysPerWeek,
                defaultVoltage = prefs.defaultVoltage,
                defaultCableLength = prefs.defaultCableLength,
                defaultCableArea = prefs.defaultCableArea,
                defaultCableMaterial = prefs.defaultCableMaterial.name,
                defaultMeterType = prefs.defaultMeterType.name,
                defaultLoadProfile = prefs.defaultLoadProfile.name,
                lastMasterReadingKwh = prefs.lastMasterReadingKwh,
                languageCode = prefs.languageCode
            ),
            subUsers = users.map {
                BackupSubUser(
                    id = it.id,
                    name = it.name,
                    meterTypeName = it.meterTypeName,
                    meterPowerWatts = it.meterPowerWatts,
                    cableLengthMeters = it.cableLengthMeters,
                    cableAreaMm2 = it.cableAreaMm2,
                    cableMaterialName = it.cableMaterialName,
                    customResistivity = it.customResistivity,
                    weakJointsCount = it.weakJointsCount,
                    lastReadingKwh = it.lastReadingKwh,
                    createdAtMillis = it.createdAtMillis
                )
            },
            billingCycles = cycles.map { cws ->
                BackupBillingCycle(
                    timestampMillis = cws.cycle.timestampMillis,
                    label = cws.cycle.label,
                    masterPrevKwh = cws.cycle.masterPrevKwh,
                    masterCurrentKwh = cws.cycle.masterCurrentKwh,
                    masterConsumedKwh = cws.cycle.masterConsumedKwh,
                    tariffPerKwh = cws.cycle.tariffPerKwh,
                    currencySymbol = cws.cycle.currencySymbol,
                    supplyHours = cws.cycle.supplyHours,
                    supplyVoltage = cws.cycle.supplyVoltage,
                    totalBillCost = cws.cycle.totalBillCost,
                    actualLossKwh = cws.cycle.actualLossKwh,
                    theoreticalLossKwh = cws.cycle.theoreticalLossKwh,
                    splitMethodName = cws.cycle.splitMethodName,
                    shares = cws.shares.map { s ->
                        BackupUserShare(
                            subUserId = s.subUserId,
                            userName = s.userName,
                            prevReadingKwh = s.prevReadingKwh,
                            currentReadingKwh = s.currentReadingKwh,
                            measuredKwh = s.measuredKwh,
                            meterLossKwh = s.meterLossKwh,
                            wireLossKwh = s.wireLossKwh,
                            totalKwhBilled = s.totalKwhBilled,
                            finalBillCost = s.finalBillCost
                        )
                    }
                )
            },
            calibrationLogs = logs.map {
                BackupCalibrationLog(
                    timestampMillis = it.timestampMillis,
                    modeName = it.modeName,
                    masterConstant = it.masterConstant,
                    subConstant = it.subConstant,
                    masterValue = it.masterValue,
                    subValue = it.subValue,
                    elapsedSeconds = it.elapsedSeconds,
                    errorPercent = it.errorPercent,
                    healthName = it.healthName,
                    notes = it.notes
                )
            }
        )
        return BackupSerializer.encode(payload)
    }

    suspend fun importBackupJson(rawJson: String) {
        val payload = BackupSerializer.decode(rawJson)
        database.withTransaction {
            database.billingCycleDao().clearAll()
            database.subUserDao().clearAll()
            database.calibrationLogDao().clearAll()

            database.subUserDao().insertAll(
                payload.subUsers.map {
                    SubUserEntity(
                        id = it.id,
                        name = it.name,
                        meterTypeName = it.meterTypeName,
                        meterPowerWatts = it.meterPowerWatts,
                        cableLengthMeters = it.cableLengthMeters,
                        cableAreaMm2 = it.cableAreaMm2,
                        cableMaterialName = it.cableMaterialName,
                        customResistivity = it.customResistivity,
                        weakJointsCount = it.weakJointsCount,
                        lastReadingKwh = it.lastReadingKwh,
                        createdAtMillis = it.createdAtMillis
                    )
                }
            )

            for (cycle in payload.billingCycles) {
                val cycleId = database.billingCycleDao().insertCycle(
                    BillingCycleEntity(
                        timestampMillis = cycle.timestampMillis,
                        label = cycle.label,
                        masterPrevKwh = cycle.masterPrevKwh,
                        masterCurrentKwh = cycle.masterCurrentKwh,
                        masterConsumedKwh = cycle.masterConsumedKwh,
                        tariffPerKwh = cycle.tariffPerKwh,
                        currencySymbol = cycle.currencySymbol,
                        supplyHours = cycle.supplyHours,
                        supplyVoltage = cycle.supplyVoltage,
                        totalBillCost = cycle.totalBillCost,
                        actualLossKwh = cycle.actualLossKwh,
                        theoreticalLossKwh = cycle.theoreticalLossKwh,
                        splitMethodName = cycle.splitMethodName
                    )
                )
                database.billingCycleDao().insertShares(
                    cycle.shares.map { s ->
                        BillingCycleUserShareEntity(
                            cycleId = cycleId,
                            subUserId = s.subUserId,
                            userName = s.userName,
                            prevReadingKwh = s.prevReadingKwh,
                            currentReadingKwh = s.currentReadingKwh,
                            measuredKwh = s.measuredKwh,
                            meterLossKwh = s.meterLossKwh,
                            wireLossKwh = s.wireLossKwh,
                            totalKwhBilled = s.totalKwhBilled,
                            finalBillCost = s.finalBillCost
                        )
                    }
                )
            }

            database.calibrationLogDao().insertAll(
                payload.calibrationLogs.map {
                    CalibrationLogEntity(
                        timestampMillis = it.timestampMillis,
                        modeName = it.modeName,
                        masterConstant = it.masterConstant,
                        subConstant = it.subConstant,
                        masterValue = it.masterValue,
                        subValue = it.subValue,
                        elapsedSeconds = it.elapsedSeconds,
                        errorPercent = it.errorPercent,
                        healthName = it.healthName,
                        notes = it.notes
                    )
                }
            )
        }

        val bp = payload.preferences
        preferencesRepository.updatePreferences {
            UserPreferences(
                defaultTariff = bp.defaultTariff,
                currencySymbol = bp.currencySymbol,
                hoursPerDay = bp.hoursPerDay,
                daysPerWeek = bp.daysPerWeek,
                defaultVoltage = bp.defaultVoltage,
                defaultCableLength = bp.defaultCableLength,
                defaultCableArea = bp.defaultCableArea,
                defaultCableMaterial = runCatching { CableMaterial.valueOf(bp.defaultCableMaterial) }
                    .getOrDefault(CableMaterial.PURE_COPPER),
                defaultMeterType = runCatching { MeterType.valueOf(bp.defaultMeterType) }
                    .getOrDefault(MeterType.ELECTRONIC),
                defaultLoadProfile = runCatching { LoadProfile.valueOf(bp.defaultLoadProfile) }
                    .getOrDefault(LoadProfile.NORMAL),
                lastMasterReadingKwh = bp.lastMasterReadingKwh,
                languageCode = bp.languageCode
            )
        }
    }
}
