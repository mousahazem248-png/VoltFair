package com.voltfair.app.ui.screens.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voltfair.app.data.repository.VoltFairRepository
import com.voltfair.app.domain.math.ElectricityMathEngine
import com.voltfair.app.domain.model.CableMaterial
import com.voltfair.app.domain.model.CableSpec
import com.voltfair.app.domain.model.LoadProfile
import com.voltfair.app.domain.model.LossCalculationInput
import com.voltfair.app.domain.model.LossCalculationResult
import com.voltfair.app.domain.model.MeterType
import com.voltfair.app.domain.model.WhatIfComparison
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

enum class UsageInputMode {
    KWH,
    BILL
}

data class CalculatorUiState(
    val inputMode: UsageInputMode = UsageInputMode.KWH,
    val usageText: String = "5.0",
    val energyKwh: Double = 5.0,
    val tariffText: String = "30.0",
    val tariffPerKwh: Double = 30.0,
    val currencySymbol: String = "شيكل",
    val supplyHoursText: String = "56",
    val supplyHours: Double = 56.0,
    val supplyVoltage: Double = 150.0,
    val meterType: MeterType = MeterType.ELECTRONIC,
    val customMeterWattsText: String = "1.0",
    val loadProfile: LoadProfile = LoadProfile.NORMAL,
    val customKText: String = "1.3",
    val cableLengthMeters: Double = 15.0,
    val cableLengthText: String = "15",
    val cableAreaMm2: Double = 1.5,
    val customAreaText: String = "1.5",
    val cableMaterial: CableMaterial = CableMaterial.PURE_COPPER,
    val customResistivityText: String = "0.0175",
    val weakJointsCount: Int = 0,
    val measured7DayHours: Double = 0.0,
    val showStepByStep: Boolean = false,
    val result: LossCalculationResult = ElectricityMathEngine.calculateLoss(LossCalculationInput()),
    val electronicComparisonResult: LossCalculationResult = ElectricityMathEngine.calculateLoss(
        LossCalculationInput(meterPowerWatts = MeterType.ELECTRONIC.defaultWatts)
    ),
    val mechanicalComparisonResult: LossCalculationResult = ElectricityMathEngine.calculateLoss(
        LossCalculationInput(meterPowerWatts = MeterType.MECHANICAL_DD862.defaultWatts)
    ),
    val whatIfScenarios: List<WhatIfComparison> = ElectricityMathEngine.generateWhatIfComparisons(LossCalculationInput())
)

class CalculatorViewModel(
    private val repository: VoltFairRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = repository.preferencesFlow.first()
            _uiState.update { state ->
                recalculate(
                    state.copy(
                        tariffPerKwh = prefs.defaultTariff,
                        tariffText = fmtInput(prefs.defaultTariff),
                        currencySymbol = prefs.currencySymbol,
                        supplyHours = prefs.totalWeeklyHours,
                        supplyHoursText = fmtInput(prefs.totalWeeklyHours),
                        supplyVoltage = prefs.defaultVoltage,
                        cableLengthMeters = prefs.defaultCableLength,
                        cableLengthText = fmtInput(prefs.defaultCableLength),
                        cableAreaMm2 = prefs.defaultCableArea,
                        customAreaText = fmtInput(prefs.defaultCableArea),
                        cableMaterial = prefs.defaultCableMaterial,
                        meterType = prefs.defaultMeterType,
                        customMeterWattsText = fmtInput(prefs.defaultMeterType.defaultWatts),
                        loadProfile = prefs.defaultLoadProfile,
                        customKText = fmtInput(prefs.defaultLoadProfile.defaultKFactor)
                    )
                )
            }
            // Keep currency synced when updated in Settings
            launch {
                repository.preferencesFlow.collect { latest ->
                    _uiState.update { it.copy(currencySymbol = latest.currencySymbol) }
                }
            }
            launch {
                repository.rolling7DaySupplyHoursFlow.collect { hours ->
                    _uiState.update { it.copy(measured7DayHours = hours) }
                }
            }
        }
    }

    fun syncSupplyHoursFromPowerWindow() {
        val measured = _uiState.value.measured7DayHours
        if (measured >= 0.5) {
            val rounded = kotlin.math.round(measured * 10.0) / 10.0
            _uiState.update { state ->
                recalculate(state.copy(supplyHours = rounded, supplyHoursText = fmtInput(rounded)))
            }
        }
    }

    fun setInputMode(mode: UsageInputMode) {
        _uiState.update { state ->
            if (state.inputMode == mode) return@update state
            val newText = when (mode) {
                UsageInputMode.KWH -> fmtInput(state.energyKwh)
                UsageInputMode.BILL -> fmtInput(state.energyKwh * state.tariffPerKwh)
            }
            recalculate(state.copy(inputMode = mode, usageText = newText))
        }
    }

    fun onUsageTextChanged(text: String) {
        _uiState.update { state ->
            val parsed = text.toDoubleOrNull() ?: 0.0
            val kwh = when (state.inputMode) {
                UsageInputMode.KWH -> parsed.coerceAtLeast(0.0)
                UsageInputMode.BILL -> if (state.tariffPerKwh > 0.0) (parsed / state.tariffPerKwh).coerceAtLeast(0.0) else 0.0
            }
            recalculate(state.copy(usageText = text, energyKwh = kwh))
        }
    }

    fun onCableLengthSliderChanged(length: Double) {
        val rounded = kotlin.math.round(length * 2.0) / 2.0
        _uiState.update { state ->
            recalculate(state.copy(cableLengthMeters = rounded, cableLengthText = fmtInput(rounded)))
        }
    }

    fun onCableLengthTextChanged(text: String) {
        val parsed = text.toDoubleOrNull()?.coerceIn(0.5, 500.0) ?: _uiState.value.cableLengthMeters
        _uiState.update { state ->
            recalculate(state.copy(cableLengthText = text, cableLengthMeters = parsed))
        }
    }

    fun onCableAreaPresetSelected(area: Double) {
        _uiState.update { state ->
            recalculate(state.copy(cableAreaMm2 = area, customAreaText = fmtInput(area)))
        }
    }

    fun onCustomAreaTextChanged(text: String) {
        val parsed = text.toDoubleOrNull()?.coerceIn(0.1, 120.0) ?: _uiState.value.cableAreaMm2
        _uiState.update { state ->
            recalculate(state.copy(customAreaText = text, cableAreaMm2 = parsed))
        }
    }

    fun onCableMaterialSelected(material: CableMaterial) {
        _uiState.update { state ->
            val rhoText = if (material == CableMaterial.CUSTOM) state.customResistivityText else material.resistivity.toString()
            recalculate(state.copy(cableMaterial = material, customResistivityText = rhoText))
        }
    }

    fun onCustomResistivityChanged(text: String) {
        _uiState.update { state ->
            recalculate(state.copy(cableMaterial = CableMaterial.CUSTOM, customResistivityText = text))
        }
    }

    fun onWeakJointsChanged(delta: Int) {
        _uiState.update { state ->
            val next = (state.weakJointsCount + delta).coerceIn(0, 20)
            recalculate(state.copy(weakJointsCount = next))
        }
    }

    fun onVoltageChanged(voltage: Double) {
        val rounded = kotlin.math.round(voltage)
        _uiState.update { state ->
            recalculate(state.copy(supplyVoltage = rounded))
        }
    }

    fun onSupplyHoursTextChanged(text: String) {
        val parsed = text.toDoubleOrNull()?.coerceIn(1.0, 744.0) ?: _uiState.value.supplyHours
        _uiState.update { state ->
            recalculate(state.copy(supplyHoursText = text, supplyHours = parsed))
        }
    }

    fun onTariffTextChanged(text: String) {
        val parsed = text.toDoubleOrNull()?.coerceAtLeast(0.0) ?: _uiState.value.tariffPerKwh
        _uiState.update { state ->
            val updatedEnergy = if (state.inputMode == UsageInputMode.BILL && parsed > 0.0) {
                (state.usageText.toDoubleOrNull() ?: 0.0) / parsed
            } else {
                state.energyKwh
            }
            recalculate(state.copy(tariffText = text, tariffPerKwh = parsed, energyKwh = updatedEnergy))
        }
    }

    fun onMeterTypeSelected(type: MeterType) {
        _uiState.update { state ->
            val wattsText = if (type == MeterType.CUSTOM) state.customMeterWattsText else fmtInput(type.defaultWatts)
            recalculate(state.copy(meterType = type, customMeterWattsText = wattsText))
        }
    }

    fun onCustomMeterWattsChanged(text: String) {
        _uiState.update { state ->
            recalculate(state.copy(meterType = MeterType.CUSTOM, customMeterWattsText = text))
        }
    }

    fun onLoadProfileSelected(profile: LoadProfile) {
        _uiState.update { state ->
            val kText = if (profile == LoadProfile.CUSTOM) state.customKText else fmtInput(profile.defaultKFactor)
            recalculate(state.copy(loadProfile = profile, customKText = kText))
        }
    }

    fun onCustomKChanged(text: String) {
        _uiState.update { state ->
            recalculate(state.copy(loadProfile = LoadProfile.CUSTOM, customKText = text))
        }
    }

    fun toggleStepByStep() {
        _uiState.update { it.copy(showStepByStep = !it.showStepByStep) }
    }

    fun applyWhatIfScenario(scenario: WhatIfComparison) {
        _uiState.update { state ->
            val updatedMaterial = if (scenario.labelEn.contains("Copper")) CableMaterial.PURE_COPPER else state.cableMaterial
            recalculate(
                state.copy(
                    cableAreaMm2 = scenario.targetAreaMm2,
                    customAreaText = fmtInput(scenario.targetAreaMm2),
                    cableLengthMeters = scenario.targetLengthMeters,
                    cableLengthText = fmtInput(scenario.targetLengthMeters),
                    cableMaterial = updatedMaterial
                )
            )
        }
    }

    private fun recalculate(state: CalculatorUiState): CalculatorUiState {
        val meterWatts = when (state.meterType) {
            MeterType.CUSTOM -> state.customMeterWattsText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 1.0
            else -> state.meterType.defaultWatts
        }
        val kFactor = when (state.loadProfile) {
            LoadProfile.CUSTOM -> state.customKText.toDoubleOrNull()?.coerceAtLeast(0.1) ?: 1.3
            else -> state.loadProfile.defaultKFactor
        }
        val customRho = state.customResistivityText.toDoubleOrNull()?.coerceAtLeast(0.001) ?: 0.0175

        val cableSpec = CableSpec(
            lengthMeters = state.cableLengthMeters,
            areaMm2 = state.cableAreaMm2,
            material = state.cableMaterial,
            customResistivity = customRho,
            weakJointsCount = state.weakJointsCount
        )

        val input = LossCalculationInput(
            energyKwh = state.energyKwh,
            tariffPerKwh = state.tariffPerKwh,
            supplyHours = state.supplyHours,
            supplyVoltage = state.supplyVoltage,
            meterPowerWatts = meterWatts,
            loadFactorK = kFactor,
            cableSpec = cableSpec
        )

        val mainResult = ElectricityMathEngine.calculateLoss(input)
        val elecResult = ElectricityMathEngine.calculateLoss(input.copy(meterPowerWatts = MeterType.ELECTRONIC.defaultWatts))
        val mechResult = ElectricityMathEngine.calculateLoss(input.copy(meterPowerWatts = MeterType.MECHANICAL_DD862.defaultWatts))
        val whatIf = ElectricityMathEngine.generateWhatIfComparisons(input)

        return state.copy(
            result = mainResult,
            electronicComparisonResult = elecResult,
            mechanicalComparisonResult = mechResult,
            whatIfScenarios = whatIf
        )
    }

    private fun fmtInput(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }
}
