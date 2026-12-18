package com.voltfair.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.voltfair.app.data.local.entity.BillingCycleEntity
import com.voltfair.app.data.local.entity.BillingCycleUserShareEntity
import com.voltfair.app.data.local.entity.BillingCycleWithShares
import com.voltfair.app.data.local.entity.CalibrationLogEntity
import com.voltfair.app.data.local.entity.PowerSessionEntity
import com.voltfair.app.data.local.entity.SubUserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SubUserDao {
    @Query("SELECT * FROM sub_users ORDER BY createdAtMillis ASC")
    fun observeAll(): Flow<List<SubUserEntity>>

    @Query("SELECT * FROM sub_users ORDER BY createdAtMillis ASC")
    suspend fun getAllOnce(): List<SubUserEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(user: SubUserEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(users: List<SubUserEntity>)

    @Update
    suspend fun update(user: SubUserEntity)

    @Delete
    suspend fun delete(user: SubUserEntity)

    @Query("UPDATE sub_users SET lastReadingKwh = :newReading WHERE id = :userId")
    suspend fun updateLastReading(userId: Long, newReading: Double)

    @Query("DELETE FROM sub_users")
    suspend fun clearAll()
}

@Dao
interface BillingCycleDao {
    @Transaction
    @Query("SELECT * FROM billing_cycles ORDER BY timestampMillis DESC")
    fun observeAllWithShares(): Flow<List<BillingCycleWithShares>>

    @Transaction
    @Query("SELECT * FROM billing_cycles ORDER BY timestampMillis DESC")
    suspend fun getAllWithSharesOnce(): List<BillingCycleWithShares>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCycle(cycle: BillingCycleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShares(shares: List<BillingCycleUserShareEntity>)

    @Query("DELETE FROM billing_cycles WHERE id = :cycleId")
    suspend fun deleteCycleById(cycleId: Long)

    @Query("DELETE FROM billing_cycles")
    suspend fun clearAll()
}

@Dao
interface CalibrationLogDao {
    @Query("SELECT * FROM calibration_logs ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<CalibrationLogEntity>>

    @Query("SELECT * FROM calibration_logs ORDER BY timestampMillis DESC")
    suspend fun getAllOnce(): List<CalibrationLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: CalibrationLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<CalibrationLogEntity>)

    @Query("DELETE FROM calibration_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM calibration_logs")
    suspend fun clearAll()
}

@Dao
interface PowerSessionDao {
    @Query("SELECT * FROM power_sessions WHERE startMillis >= :sinceMillis OR endMillis IS NULL OR endMillis >= :sinceMillis ORDER BY startMillis DESC")
    fun observeSessionsSince(sinceMillis: Long): Flow<List<PowerSessionEntity>>

    @Query("SELECT * FROM power_sessions WHERE endMillis IS NULL ORDER BY startMillis DESC LIMIT 1")
    suspend fun getActiveSession(): PowerSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: PowerSessionEntity): Long

    @Query("UPDATE power_sessions SET endMillis = :endMillis WHERE id = :id")
    suspend fun closeSession(id: Long, endMillis: Long)

    @Query("DELETE FROM power_sessions")
    suspend fun clearAll()
}
