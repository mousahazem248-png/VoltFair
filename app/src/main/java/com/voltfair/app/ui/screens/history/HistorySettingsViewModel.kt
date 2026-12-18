package com.voltfair.app.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voltfair.app.data.local.entity.BillingCycleWithShares
import com.voltfair.app.data.local.entity.CalibrationLogEntity
import com.voltfair.app.data.preferences.UserPreferences
import com.voltfair.app.data.repository.VoltFairRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistorySettingsUiState(
    val billingHistory: List<BillingCycleWithShares> = emptyList(),
    val calibrationLogs: List<CalibrationLogEntity> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val tariffText: String = "30",
    val currencyText: String = "شيكل",
    val hoursPerDayText: String = "8",
    val daysPerWeekText: String = "7",
    val voltageText: String = "150",
    val cableLengthText: String = "15",
    val cableAreaText: String = "1.5",
    val rolling7DaySupplyHours: Double = 0.0
)

class HistorySettingsViewModel(
    private val repository: VoltFairRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistorySettingsUiState())
    val uiState: StateFlow<HistorySettingsUiState> = _uiState.asStateFlow()

    private var fieldsInitialized = false

    init {
        viewModelScope.launch {
            launch {
                repository.rolling7DaySupplyHoursFlow.collect { hours ->
                    _uiState.update { it.copy(rolling7DaySupplyHours = hours) }
                }
            }
            combine(
                repository.billingHistoryFlow,
                repository.calibrationLogsFlow,
                repository.preferencesFlow
            ) { history, logs, prefs ->
                Triple(history, logs, prefs)
            }.collect { (history, logs, prefs) ->
                _uiState.update { state ->
                    if (!fieldsInitialized) {
                        fieldsInitialized = true
                        state.copy(
                            billingHistory = history,
                            calibrationLogs = logs,
                            preferences = prefs,
                            tariffText = fmtNum(prefs.defaultTariff),
                            currencyText = prefs.currencySymbol,
                            hoursPerDayText = fmtNum(prefs.hoursPerDay),
                            daysPerWeekText = prefs.daysPerWeek.toString(),
                            voltageText = fmtNum(prefs.defaultVoltage),
                            cableLengthText = fmtNum(prefs.defaultCableLength),
                            cableAreaText = fmtNum(prefs.defaultCableArea)
                        )
                    } else {
                        state.copy(
                            billingHistory = history,
                            calibrationLogs = logs,
                            preferences = prefs
                        )
                    }
                }
            }
        }
    }

    fun onTariffChanged(v: String) = _uiState.update { it.copy(tariffText = v) }
    fun onCurrencyChanged(v: String) = _uiState.update { it.copy(currencyText = v) }
    fun onHoursPerDayChanged(v: String) = _uiState.update { it.copy(hoursPerDayText = v) }
    fun onDaysPerWeekChanged(v: String) = _uiState.update { it.copy(daysPerWeekText = v) }
    fun onVoltageChanged(v: String) = _uiState.update { it.copy(voltageText = v) }
    fun onCableLengthChanged(v: String) = _uiState.update { it.copy(cableLengthText = v) }
    fun onCableAreaChanged(v: String) = _uiState.update { it.copy(cableAreaText = v) }

    fun setLanguage(languageCode: String) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(languageCode = languageCode) }
        }
    }

    fun setAutoTrackPowerWindow(enabled: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(autoTrackPowerWindow = enabled) }
        }
    }

    fun setPowerAlertNotifications(enabled: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(powerAlertNotifications = enabled) }
        }
    }

    fun saveDefaults(onSaved: () -> Unit) {
        val state = _uiState.value
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                prefs.copy(
                    defaultTariff = state.tariffText.toDoubleOrNull()?.coerceAtLeast(0.1) ?: prefs.defaultTariff,
                    currencySymbol = state.currencyText.ifBlank { prefs.currencySymbol },
                    hoursPerDay = state.hoursPerDayText.toDoubleOrNull()?.coerceIn(1.0, 24.0) ?: prefs.hoursPerDay,
                    daysPerWeek = state.daysPerWeekText.toIntOrNull()?.coerceIn(1, 31) ?: prefs.daysPerWeek,
                    defaultVoltage = state.voltageText.toDoubleOrNull()?.coerceIn(100.0, 240.0) ?: prefs.defaultVoltage,
                    defaultCableLength = state.cableLengthText.toDoubleOrNull()?.coerceIn(1.0, 300.0) ?: prefs.defaultCableLength,
                    defaultCableArea = state.cableAreaText.toDoubleOrNull()?.coerceIn(0.25, 120.0) ?: prefs.defaultCableArea
                )
            }
            onSaved()
        }
    }

    fun deleteBillingCycle(cycleId: Long) {
        viewModelScope.launch { repository.deleteBillingCycle(cycleId) }
    }

    fun deleteCalibrationLog(id: Long) {
        viewModelScope.launch { repository.deleteCalibrationLog(id) }
    }

    fun exportBackup(onReady: (String) -> Unit, onError: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.exportBackupJson() }
                .onSuccess(onReady)
                .onFailure { onError() }
        }
    }

    fun importBackup(rawJson: String, onSuccess: () -> Unit, onError: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.importBackupJson(rawJson) }
                .onSuccess {
                    fieldsInitialized = false
                    onSuccess()
                }
                .onFailure { onError() }
        }
    }

    private fun fmtNum(value: Double): String {
        return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
    }
}
