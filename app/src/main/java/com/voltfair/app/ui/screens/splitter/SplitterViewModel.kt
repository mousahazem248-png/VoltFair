package com.voltfair.app.ui.screens.splitter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voltfair.app.data.local.entity.SubUserEntity
import com.voltfair.app.data.preferences.UserPreferences
import com.voltfair.app.data.repository.VoltFairRepository
import com.voltfair.app.domain.math.ElectricityMathEngine
import com.voltfair.app.domain.model.BillSplitResult
import com.voltfair.app.domain.model.CableMaterial
import com.voltfair.app.domain.model.CableSpec
import com.voltfair.app.domain.model.MeterType
import com.voltfair.app.domain.model.SplitMethod
import com.voltfair.app.domain.model.SubUserSplitInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SplitterUiState(
    val cycleLabel: String = "",
    val masterPrevText: String = "0",
    val masterCurrentText: String = "0",
    val splitMethod: SplitMethod = SplitMethod.QUADRATIC_PHYSICS,
    val subUsers: List<SubUserEntity> = emptyList(),
    val userCurrentReadings: Map<Long, String> = emptyMap(),
    val preferences: UserPreferences = UserPreferences(),
    val splitResult: BillSplitResult? = null,
    val editingUser: SubUserEntity? = null,
    val showUserDialog: Boolean = false
)

class SplitterViewModel(
    private val repository: VoltFairRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SplitterUiState(
            cycleLabel = defaultCycleLabel()
        )
    )
    val uiState: StateFlow<SplitterUiState> = _uiState.asStateFlow()

    private var masterInitialized = false

    init {
        viewModelScope.launch {
            combine(
                repository.subUsersFlow,
                repository.preferencesFlow
            ) { users, prefs -> users to prefs }.collect { (users, prefs) ->
                _uiState.update { state ->
                    val currentMap = state.userCurrentReadings.toMutableMap()
                    for (user in users) {
                        if (!currentMap.containsKey(user.id)) {
                            currentMap[user.id] = fmtReading(user.lastReadingKwh)
                        }
                    }
                    val masterPrev = if (!masterInitialized) {
                        masterInitialized = true
                        fmtReading(prefs.lastMasterReadingKwh)
                    } else {
                        state.masterPrevText
                    }
                    val masterCurr = if (state.masterCurrentText == "0" && prefs.lastMasterReadingKwh > 0.0) {
                        fmtReading(prefs.lastMasterReadingKwh)
                    } else {
                        state.masterCurrentText
                    }

                    recalculate(
                        state.copy(
                            subUsers = users,
                            userCurrentReadings = currentMap,
                            preferences = prefs,
                            masterPrevText = masterPrev,
                            masterCurrentText = masterCurr
                        )
                    )
                }
            }
        }
    }

    fun onCycleLabelChanged(label: String) {
        _uiState.update { it.copy(cycleLabel = label) }
    }

    fun onMasterPrevChanged(text: String) {
        _uiState.update { recalculate(it.copy(masterPrevText = text)) }
    }

    fun onMasterCurrentChanged(text: String) {
        _uiState.update { recalculate(it.copy(masterCurrentText = text)) }
    }

    fun onSplitMethodSelected(method: SplitMethod) {
        _uiState.update { recalculate(it.copy(splitMethod = method)) }
    }

    fun onUserCurrentReadingChanged(userId: Long, text: String) {
        _uiState.update { state ->
            val updatedMap = state.userCurrentReadings.toMutableMap()
            updatedMap[userId] = text
            recalculate(state.copy(userCurrentReadings = updatedMap))
        }
    }

    fun openAddUserDialog() {
        _uiState.update { it.copy(editingUser = null, showUserDialog = true) }
    }

    fun openEditUserDialog(user: SubUserEntity) {
        _uiState.update { it.copy(editingUser = user, showUserDialog = true) }
    }

    fun dismissUserDialog() {
        _uiState.update { it.copy(editingUser = null, showUserDialog = false) }
    }

    fun saveSubUser(
        existingId: Long?,
        name: String,
        meterType: MeterType,
        meterWatts: Double,
        cableLength: Double,
        cableArea: Double,
        cableMaterial: CableMaterial,
        prevReading: Double
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val entity = SubUserEntity(
                id = existingId ?: 0L,
                name = name.trim(),
                meterTypeName = meterType.name,
                meterPowerWatts = meterWatts,
                cableLengthMeters = cableLength,
                cableAreaMm2 = cableArea,
                cableMaterialName = cableMaterial.name,
                customResistivity = cableMaterial.resistivity,
                weakJointsCount = 0,
                lastReadingKwh = prevReading
            )
            val savedId = repository.upsertSubUser(entity)
            val effectiveId = existingId ?: savedId
            _uiState.update { state ->
                val map = state.userCurrentReadings.toMutableMap()
                if (!map.containsKey(effectiveId) || existingId == null) {
                    map[effectiveId] = fmtReading(prevReading)
                }
                state.copy(
                    userCurrentReadings = map,
                    showUserDialog = false,
                    editingUser = null
                )
            }
        }
    }

    fun deleteSubUser(user: SubUserEntity) {
        viewModelScope.launch {
            repository.deleteSubUser(user)
            _uiState.update { state ->
                val map = state.userCurrentReadings.toMutableMap()
                map.remove(user.id)
                recalculate(state.copy(userCurrentReadings = map))
            }
        }
    }

    fun saveWeekAndRollover(onSaved: () -> Unit) {
        val state = _uiState.value
        val split = state.splitResult ?: return
        if (split.masterConsumedKwh <= 0.0 || split.userResults.isEmpty()) return

        viewModelScope.launch {
            val prefs = state.preferences
            repository.saveBillingCycleAndRollover(
                label = state.cycleLabel.ifBlank { defaultCycleLabel() },
                splitResult = split,
                tariffPerKwh = prefs.defaultTariff,
                currencySymbol = prefs.currencySymbol,
                supplyHours = prefs.totalWeeklyHours,
                supplyVoltage = prefs.defaultVoltage
            )
            // Roll over UI fields cleanly to new starting readings
            val rolledMaster = fmtReading(split.masterCurrentKwh)
            val rolledUsers = split.userResults.associate { it.id to fmtReading(it.currentReadingKwh) }
            _uiState.update { current ->
                recalculate(
                    current.copy(
                        cycleLabel = defaultCycleLabel(),
                        masterPrevText = rolledMaster,
                        masterCurrentText = rolledMaster,
                        userCurrentReadings = rolledUsers
                    )
                )
            }
            onSaved()
        }
    }

    fun buildShareReceiptText(isArabic: Boolean): String {
        val state = _uiState.value
        val split = state.splitResult ?: return ""
        return WhatsAppReceiptFormatter.formatReceipt(
            cycleLabel = state.cycleLabel,
            splitResult = split,
            tariffPerKwh = state.preferences.defaultTariff,
            currency = state.preferences.currencySymbol,
            isArabic = isArabic
        )
    }

    private fun recalculate(state: SplitterUiState): SplitterUiState {
        val masterPrev = state.masterPrevText.toDoubleOrNull() ?: 0.0
        val masterCurr = state.masterCurrentText.toDoubleOrNull() ?: masterPrev
        val prefs = state.preferences

        val inputs = state.subUsers.map { user ->
            val currentVal = state.userCurrentReadings[user.id]?.toDoubleOrNull() ?: user.lastReadingKwh
            val material = runCatching { CableMaterial.valueOf(user.cableMaterialName) }
                .getOrDefault(CableMaterial.PURE_COPPER)
            val meterType = runCatching { MeterType.valueOf(user.meterTypeName) }
                .getOrDefault(MeterType.ELECTRONIC)
            SubUserSplitInput(
                id = user.id,
                name = user.name,
                meterType = meterType,
                meterPowerWatts = user.meterPowerWatts,
                cableSpec = CableSpec(
                    lengthMeters = user.cableLengthMeters,
                    areaMm2 = user.cableAreaMm2,
                    material = material,
                    customResistivity = user.customResistivity,
                    weakJointsCount = user.weakJointsCount
                ),
                previousReadingKwh = user.lastReadingKwh,
                currentReadingKwh = currentVal
            )
        }

        val split = ElectricityMathEngine.calculateFairBillSplit(
            masterPreviousKwh = masterPrev,
            masterCurrentKwh = masterCurr,
            subUsers = inputs,
            tariffPerKwh = prefs.defaultTariff,
            supplyHours = prefs.totalWeeklyHours,
            supplyVoltage = prefs.defaultVoltage,
            loadFactorK = prefs.defaultLoadProfile.defaultKFactor,
            splitMethod = state.splitMethod
        )
        return state.copy(splitResult = split)
    }

    private fun defaultCycleLabel(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    private fun fmtReading(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }
}
