package com.voltfair.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.voltfair.app.domain.model.CableMaterial
import com.voltfair.app.domain.model.LoadProfile
import com.voltfair.app.domain.model.MeterType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.voltFairDataStore: DataStore<Preferences> by preferencesDataStore(name = "voltfair_prefs")

data class UserPreferences(
    val defaultTariff: Double = 30.0,
    val currencySymbol: String = "شيكل",
    val hoursPerDay: Double = 8.0,
    val daysPerWeek: Int = 7,
    val defaultVoltage: Double = 150.0,
    val defaultCableLength: Double = 15.0,
    val defaultCableArea: Double = 1.5,
    val defaultCableMaterial: CableMaterial = CableMaterial.PURE_COPPER,
    val defaultMeterType: MeterType = MeterType.ELECTRONIC,
    val defaultLoadProfile: LoadProfile = LoadProfile.NORMAL,
    val lastMasterReadingKwh: Double = 0.0,
    val languageCode: String = "ar",
    val autoTrackPowerWindow: Boolean = false,
    val powerAlertNotifications: Boolean = true
) {
    val totalWeeklyHours: Double
        get() = (hoursPerDay * daysPerWeek).coerceAtLeast(1.0)
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val DEFAULT_TARIFF = doublePreferencesKey("default_tariff")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val HOURS_PER_DAY = doublePreferencesKey("hours_per_day")
        val DAYS_PER_WEEK = intPreferencesKey("days_per_week")
        val DEFAULT_VOLTAGE = doublePreferencesKey("default_voltage")
        val DEFAULT_CABLE_LENGTH = doublePreferencesKey("default_cable_length")
        val DEFAULT_CABLE_AREA = doublePreferencesKey("default_cable_area")
        val DEFAULT_CABLE_MATERIAL = stringPreferencesKey("default_cable_material")
        val DEFAULT_METER_TYPE = stringPreferencesKey("default_meter_type")
        val DEFAULT_LOAD_PROFILE = stringPreferencesKey("default_load_profile")
        val LAST_MASTER_READING = doublePreferencesKey("last_master_reading")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val AUTO_TRACK_POWER = booleanPreferencesKey("auto_track_power_window")
        val POWER_ALERT_NOTIF = booleanPreferencesKey("power_alert_notifications")
    }

    val preferencesFlow: Flow<UserPreferences> = context.voltFairDataStore.data.map { prefs ->
        UserPreferences(
            defaultTariff = prefs[Keys.DEFAULT_TARIFF] ?: 30.0,
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "شيكل",
            hoursPerDay = prefs[Keys.HOURS_PER_DAY] ?: 8.0,
            daysPerWeek = prefs[Keys.DAYS_PER_WEEK] ?: 7,
            defaultVoltage = prefs[Keys.DEFAULT_VOLTAGE] ?: 150.0,
            defaultCableLength = prefs[Keys.DEFAULT_CABLE_LENGTH] ?: 15.0,
            defaultCableArea = prefs[Keys.DEFAULT_CABLE_AREA] ?: 1.5,
            defaultCableMaterial = runCatching {
                CableMaterial.valueOf(prefs[Keys.DEFAULT_CABLE_MATERIAL] ?: CableMaterial.PURE_COPPER.name)
            }.getOrDefault(CableMaterial.PURE_COPPER),
            defaultMeterType = runCatching {
                MeterType.valueOf(prefs[Keys.DEFAULT_METER_TYPE] ?: MeterType.ELECTRONIC.name)
            }.getOrDefault(MeterType.ELECTRONIC),
            defaultLoadProfile = runCatching {
                LoadProfile.valueOf(prefs[Keys.DEFAULT_LOAD_PROFILE] ?: LoadProfile.NORMAL.name)
            }.getOrDefault(LoadProfile.NORMAL),
            lastMasterReadingKwh = prefs[Keys.LAST_MASTER_READING] ?: 0.0,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "ar",
            autoTrackPowerWindow = prefs[Keys.AUTO_TRACK_POWER] ?: false,
            powerAlertNotifications = prefs[Keys.POWER_ALERT_NOTIF] ?: true
        )
    }

    suspend fun getPreferencesOnce(): UserPreferences = preferencesFlow.first()

    suspend fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        val current = getPreferencesOnce()
        val updated = transform(current)
        context.voltFairDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_TARIFF] = updated.defaultTariff
            prefs[Keys.CURRENCY_SYMBOL] = updated.currencySymbol
            prefs[Keys.HOURS_PER_DAY] = updated.hoursPerDay
            prefs[Keys.DAYS_PER_WEEK] = updated.daysPerWeek
            prefs[Keys.DEFAULT_VOLTAGE] = updated.defaultVoltage
            prefs[Keys.DEFAULT_CABLE_LENGTH] = updated.defaultCableLength
            prefs[Keys.DEFAULT_CABLE_AREA] = updated.defaultCableArea
            prefs[Keys.DEFAULT_CABLE_MATERIAL] = updated.defaultCableMaterial.name
            prefs[Keys.DEFAULT_METER_TYPE] = updated.defaultMeterType.name
            prefs[Keys.DEFAULT_LOAD_PROFILE] = updated.defaultLoadProfile.name
            prefs[Keys.LAST_MASTER_READING] = updated.lastMasterReadingKwh
            prefs[Keys.LANGUAGE_CODE] = updated.languageCode
            prefs[Keys.AUTO_TRACK_POWER] = updated.autoTrackPowerWindow
            prefs[Keys.POWER_ALERT_NOTIF] = updated.powerAlertNotifications
        }
    }

    suspend fun updateLastMasterReading(reading: Double) {
        context.voltFairDataStore.edit { prefs ->
            prefs[Keys.LAST_MASTER_READING] = reading
        }
    }
}
