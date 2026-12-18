package com.voltfair.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.voltfair.app.data.local.dao.BillingCycleDao
import com.voltfair.app.data.local.dao.CalibrationLogDao
import com.voltfair.app.data.local.dao.PowerSessionDao
import com.voltfair.app.data.local.dao.SubUserDao
import com.voltfair.app.data.local.entity.BillingCycleEntity
import com.voltfair.app.data.local.entity.BillingCycleUserShareEntity
import com.voltfair.app.data.local.entity.CalibrationLogEntity
import com.voltfair.app.data.local.entity.PowerSessionEntity
import com.voltfair.app.data.local.entity.SubUserEntity

@Database(
    entities = [
        SubUserEntity::class,
        BillingCycleEntity::class,
        BillingCycleUserShareEntity::class,
        CalibrationLogEntity::class,
        PowerSessionEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class VoltFairDatabase : RoomDatabase() {
    abstract fun subUserDao(): SubUserDao
    abstract fun billingCycleDao(): BillingCycleDao
    abstract fun calibrationLogDao(): CalibrationLogDao
    abstract fun powerSessionDao(): PowerSessionDao

    companion object {
        private const val DB_NAME = "voltfair_database.db"

        @Volatile
        private var INSTANCE: VoltFairDatabase? = null

        fun getInstance(context: Context): VoltFairDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VoltFairDatabase::class.java,
                    DB_NAME
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
