package com.voltfair.app.ui.screens.calibration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voltfair.app.data.local.entity.CalibrationLogEntity
import com.voltfair.app.data.repository.VoltFairRepository
import com.voltfair.app.domain.math.ElectricityMathEngine
import com.voltfair.app.domain.model.CalibrationHealth
import com.voltfair.app.domain.model.CalibrationRatio
import com.voltfair.app.domain.model.PulseCalibrationResult
import com.voltfair.app.domain.model.ReadingComparisonResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class CalibrationMode {
    PULSE_VS_REV,
    BEFORE_AFTER,
    OPTICAL_LED,
    LIVE_TICKER,
    BATTERY_SOC,
    QR_SCANNER
}

data class CalibrationUiState(
    val mode: CalibrationMode = CalibrationMode.PULSE_VS_REV,
    // Mode 1: Pulse vs Revolution
    val masterConstantText: String = "1600",
    val subConstantText: String = "360",
    val masterConstant: Int = 1600,
    val subConstant: Int = 360,
    val ratio: CalibrationRatio = ElectricityMathEngine.calculateCalibrationRatio(1600, 360),
    val masterPulses: Int = 0,
    val subRevs: Int = 0,
    val isTimerRunning: Boolean = false,
    val elapsedSeconds: Double = 0.0,
    val pulseResult: PulseCalibrationResult = ElectricityMathEngine.evaluatePulseCalibration(1600, 360, 0, 0, 0.0),
    // Mode 2: Before/After Reading Comparator
    val masterStartText: String = "",
    val masterEndText: String = "",
    val subStartText: String = "",
    val subEndText: String = "",
    val tariffPerKwh: Double = 30.0,
    val currencySymbol: String = "شيكل",
    val readingResult: ReadingComparisonResult = ElectricityMathEngine.evaluateReadingComparison(0.0, 0.0, 0.0, 0.0, 30.0)
)

class CalibrationViewModel(
    private val repository: VoltFairRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalibrationUiState())
    val uiState: StateFlow<CalibrationUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var accumulatedSeconds: Double = 0.0
    private var lastResumeNanos: Long = 0L

    init {
        viewModelScope.launch {
            repository.preferencesFlow.collect { prefs ->
                _uiState.update { state ->
                    recalculateReadings(
                        state.copy(
                            tariffPerKwh = prefs.defaultTariff,
                            currencySymbol = prefs.currencySymbol
                        )
                    )
                }
            }
        }
    }

    fun setMode(mode: CalibrationMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun onMasterConstantChanged(text: String) {
        val parsed = text.toIntOrNull()?.coerceIn(1, 100_000) ?: _uiState.value.masterConstant
        _uiState.update { state ->
            recalculatePulse(
                state.copy(
                    masterConstantText = text,
                    masterConstant = parsed,
                    ratio = ElectricityMathEngine.calculateCalibrationRatio(parsed, state.subConstant)
                )
            )
        }
    }

    fun onSubConstantChanged(text: String) {
        val parsed = text.toIntOrNull()?.coerceIn(1, 100_000) ?: _uiState.value.subConstant
        _uiState.update { state ->
            recalculatePulse(
                state.copy(
                    subConstantText = text,
                    subConstant = parsed,
                    ratio = ElectricityMathEngine.calculateCalibrationRatio(state.masterConstant, parsed)
                )
            )
        }
    }

    fun tapSubRevolution() {
        if (!_uiState.value.isTimerRunning && _uiState.value.elapsedSeconds == 0.0) {
            toggleTimer()
        }
        _uiState.update { state ->
            recalculatePulse(state.copy(subRevs = state.subRevs + 1))
        }
    }

    fun tapMasterPulse() {
        if (!_uiState.value.isTimerRunning && _uiState.value.elapsedSeconds == 0.0) {
            toggleTimer()
        }
        _uiState.update { state ->
            recalculatePulse(state.copy(masterPulses = state.masterPulses + 1))
        }
    }

    fun toggleTimer() {
        if (_uiState.value.isTimerRunning) {
            val delta = (System.nanoTime() - lastResumeNanos) / 1_000_000_000.0
            accumulatedSeconds += delta
            timerJob?.cancel()
            _uiState.update { recalculatePulse(it.copy(isTimerRunning = false, elapsedSeconds = accumulatedSeconds)) }
        } else {
            lastResumeNanos = System.nanoTime()
            _uiState.update { it.copy(isTimerRunning = true) }
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (isActive) {
                    val nowSec = accumulatedSeconds + (System.nanoTime() - lastResumeNanos) / 1_000_000_000.0
                    _uiState.update { recalculatePulse(it.copy(elapsedSeconds = nowSec)) }
                    delay(100L)
                }
            }
        }
    }

    fun resetPulseLab() {
        timerJob?.cancel()
        accumulatedSeconds = 0.0
        _uiState.update { state ->
            recalculatePulse(
                state.copy(
                    masterPulses = 0,
                    subRevs = 0,
                    isTimerRunning = false,
                    elapsedSeconds = 0.0
                )
            )
        }
    }

    fun onMasterStartChanged(text: String) {
        _uiState.update { recalculateReadings(it.copy(masterStartText = text)) }
    }

    fun onMasterEndChanged(text: String) {
        _uiState.update { recalculateReadings(it.copy(masterEndText = text)) }
    }

    fun onSubStartChanged(text: String) {
        _uiState.update { recalculateReadings(it.copy(subStartText = text)) }
    }

    fun onSubEndChanged(text: String) {
        _uiState.update { recalculateReadings(it.copy(subEndText = text)) }
    }

    fun saveCurrentCalibration(onSaved: () -> Unit) {
        val state = _uiState.value
        viewModelScope.launch {
            val log = when (state.mode) {
                CalibrationMode.PULSE_VS_REV -> {
                    if (state.pulseResult.health == CalibrationHealth.INSUFFICIENT_DATA) return@launch
                    CalibrationLogEntity(
                        modeName = "PULSE_REV",
                        masterConstant = state.masterConstant,
                        subConstant = state.subConstant,
                        masterValue = state.masterPulses.toDouble(),
                        subValue = state.subRevs.toDouble(),
                        elapsedSeconds = state.elapsedSeconds,
                        errorPercent = state.pulseResult.errorPercent,
                        healthName = state.pulseResult.health.name
                    )
                }
                CalibrationMode.BEFORE_AFTER -> {
                    if (state.readingResult.health == CalibrationHealth.INSUFFICIENT_DATA) return@launch
                    CalibrationLogEntity(
                        modeName = "READING_COMPARE",
                        masterConstant = state.masterConstant,
                        subConstant = state.subConstant,
                        masterValue = state.readingResult.masterDeltaKwh,
                        subValue = state.readingResult.subDeltaKwh,
                        elapsedSeconds = 0.0,
                        errorPercent = state.readingResult.errorPercent,
                        healthName = state.readingResult.health.name
                    )
                }
                else -> return@launch
            }
            repository.saveCalibrationLog(log)
            onSaved()
        }
    }

    private fun recalculatePulse(state: CalibrationUiState): CalibrationUiState {
        val res = ElectricityMathEngine.evaluatePulseCalibration(
            masterConstant = state.masterConstant,
            subConstant = state.subConstant,
            masterPulsesCounted = state.masterPulses,
            subRevsCounted = state.subRevs,
            elapsedSeconds = state.elapsedSeconds
        )
        return state.copy(pulseResult = res)
    }

    private fun recalculateReadings(state: CalibrationUiState): CalibrationUiState {
        val mStart = state.masterStartText.toDoubleOrNull() ?: 0.0
        val mEnd = state.masterEndText.toDoubleOrNull() ?: 0.0
        val sStart = state.subStartText.toDoubleOrNull() ?: 0.0
        val sEnd = state.subEndText.toDoubleOrNull() ?: 0.0
        val res = ElectricityMathEngine.evaluateReadingComparison(
            masterStartKwh = mStart,
            masterEndKwh = mEnd,
            subStartKwh = sStart,
            subEndKwh = sEnd,
            tariffPerKwh = state.tariffPerKwh
        )
        return state.copy(readingResult = res)
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
