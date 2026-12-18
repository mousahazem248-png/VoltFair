package com.voltfair.app.ui.screens.calculator

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.voltfair.app.domain.math.ElectricityMathEngine
import com.voltfair.app.domain.model.AmpacityStatus
import com.voltfair.app.domain.model.CableMaterial
import com.voltfair.app.domain.model.LoadProfile
import com.voltfair.app.domain.model.MeterType
import com.voltfair.app.ui.components.EngineeringCard
import com.voltfair.app.ui.components.EngineeringNumberField
import com.voltfair.app.ui.components.Formatters
import com.voltfair.app.ui.components.MetricTile
import com.voltfair.app.ui.components.PillBadge
import com.voltfair.app.ui.components.SectionHeader
import com.voltfair.app.ui.components.StatusAlertBanner
import com.voltfair.app.ui.localization.LocalAppStrings
import com.voltfair.app.ui.theme.Amber500
import com.voltfair.app.ui.theme.Amber900
import com.voltfair.app.ui.theme.Cyan500
import com.voltfair.app.ui.theme.Cyan900
import com.voltfair.app.ui.theme.Emerald500
import com.voltfair.app.ui.theme.Rose500
import com.voltfair.app.ui.theme.Rose900
import com.voltfair.app.ui.theme.Slate100
import com.voltfair.app.ui.theme.Slate300
import com.voltfair.app.ui.theme.Slate400
import com.voltfair.app.ui.theme.Slate700
import com.voltfair.app.ui.theme.Slate800
import com.voltfair.app.ui.theme.Slate850

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel,
    contentPadding: PaddingValues
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val result = state.result
    val diag = result.diagnostics
    val currency = state.currencySymbol

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Cyan500
                )
                Text(
                    text = strings.calcHeader,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate400
                )
            }
        }

        // Input Mode Toggle + Usage Entry
        item {
            EngineeringCard {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = state.inputMode == UsageInputMode.KWH,
                        onClick = { viewModel.setInputMode(UsageInputMode.KWH) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = Cyan900,
                            activeContentColor = Slate100,
                            inactiveContainerColor = Slate850,
                            inactiveContentColor = Slate400
                        )
                    ) {
                        Text(strings.inputModeKwh)
                    }
                    SegmentedButton(
                        selected = state.inputMode == UsageInputMode.BILL,
                        onClick = { viewModel.setInputMode(UsageInputMode.BILL) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = Cyan900,
                            activeContentColor = Slate100,
                            inactiveContainerColor = Slate850,
                            inactiveContentColor = Slate400
                        )
                    ) {
                        Text(strings.inputModeBill)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EngineeringNumberField(
                        value = state.usageText,
                        onValueChange = viewModel::onUsageTextChanged,
                        label = if (state.inputMode == UsageInputMode.KWH) strings.consumptionKwh else strings.baseBillAmount,
                        suffix = if (state.inputMode == UsageInputMode.KWH) "kWh" else currency,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Slate850,
                        border = BorderStroke(1.dp, Slate800)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (state.inputMode == UsageInputMode.KWH) strings.baseBill else "kWh",
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate400
                            )
                            Text(
                                text = if (state.inputMode == UsageInputMode.KWH) {
                                    "${Formatters.fmt(result.baseBillCost)} $currency"
                                } else {
                                    "${Formatters.fmt(result.energyKwh, 2)} kWh"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = Cyan500,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Safety Warnings (Low Voltage + Ampacity)
        if (diag.isLowVoltageRisk) {
            item {
                StatusAlertBanner(
                    title = strings.lowVoltageTitle,
                    body = "${strings.lowVoltageBody} (V_sub = ${Formatters.fmt(diag.voltageAtSubMeter, 1)} V)",
                    icon = Icons.Default.Warning,
                    accentColor = Rose500,
                    containerColor = Rose900
                )
            }
        }

        if (diag.ampacityStatus != AmpacityStatus.SAFE) {
            item {
                val isDanger = diag.ampacityStatus == AmpacityStatus.DANGER
                StatusAlertBanner(
                    title = if (isDanger) strings.ampacityDangerTitle else strings.ampacityWarnTitle,
                    body = "${strings.ampacityBodyPrefix} ${Formatters.fmt(diag.safeAmpacityAmps, 1)} A — ${strings.avgCurrent}: ${Formatters.fmt(diag.averageCurrentAmps, 2)} A (${Formatters.fmt(diag.ampacityUtilizationPercent, 0)}%)",
                    icon = Icons.Default.Warning,
                    accentColor = if (isDanger) Rose500 else Amber500,
                    containerColor = if (isDanger) Rose900 else Amber900
                )
            }
        }

        // Live Result Dashboard
        item {
            EngineeringCard(borderColor = Cyan900) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = strings.totalToPay,
                            style = MaterialTheme.typography.labelLarge,
                            color = Slate400
                        )
                        Text(
                            text = "${Formatters.fmt(result.totalToPay)} $currency",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Cyan500
                        )
                    }
                    PillBadge(
                        text = "${strings.lossPercentage}: ${Formatters.fmt(result.lossPercentage, 2)}%",
                        color = when {
                            result.lossPercentage > 15.0 -> Rose500
                            result.lossPercentage > 7.0 -> Amber500
                            else -> Emerald500
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricTile(
                        label = strings.baseBill,
                        value = Formatters.fmt(result.baseBillCost),
                        unit = currency,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = strings.meterSelfLoss,
                        value = Formatters.fmt(result.meterLossCost),
                        unit = currency,
                        valueColor = Amber500,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = strings.wireHeatLoss,
                        value = Formatters.fmt(result.wireLossCost),
                        unit = currency,
                        valueColor = Rose500,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricTile(
                        label = strings.cableResistance,
                        value = Formatters.fmt(result.cableResistanceOhms, 3),
                        unit = "Ω",
                        valueColor = Cyan500,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = strings.voltageDrop,
                        value = Formatters.fmt(diag.voltageDropVolts, 2),
                        unit = "V",
                        valueColor = if (diag.voltageDropVolts > 5.0) Amber500 else Slate100,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = strings.subMeterVoltage,
                        value = Formatters.fmt(diag.voltageAtSubMeter, 1),
                        unit = "V",
                        valueColor = if (diag.isLowVoltageRisk) Rose500 else Emerald500,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricTile(
                        label = strings.avgPower,
                        value = Formatters.fmt(diag.averagePowerWatts, 0),
                        unit = "W",
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = strings.avgCurrent,
                        value = Formatters.fmt(diag.averageCurrentAmps, 2),
                        unit = "A",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Live Equation Card + Collapsible Breakdown
        item {
            EngineeringCard {
                SectionHeader(title = strings.liveEquationTitle, icon = Icons.Default.Functions)
                val q = result.quadratic
                val eqText = if (state.inputMode == UsageInputMode.KWH) {
                    "y = ${Formatters.fmtSmart(q.aKwh)} · x² + ${Formatters.fmt(q.cCost, 2)}   (x = kWh)"
                } else {
                    "y = ${Formatters.fmtSmart(q.aBill)} · x² + ${Formatters.fmt(q.cCost, 2)}   (x = $currency)"
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Slate850,
                    border = BorderStroke(1.dp, Cyan900),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = eqText,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                        color = Cyan500,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                TextButton(
                    onClick = viewModel::toggleStepByStep,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.stepByStepTitle, color = Slate300)
                    Spacer(Modifier.weight(1f))
                    Icon(
                        imageVector = if (state.showStepByStep) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = Cyan500
                    )
                }

                AnimatedVisibility(visible = state.showStepByStep) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        val rho = if (state.cableMaterial == CableMaterial.CUSTOM) {
                            state.customResistivityText
                        } else {
                            state.cableMaterial.resistivity.toString()
                        }
                        BreakdownLine("1) R = (2 × $rho × ${Formatters.fmt(state.cableLengthMeters, 1)}) / ${Formatters.fmt(state.cableAreaMm2, 2)} + ${state.weakJointsCount}×0.05 = ${Formatters.fmt(result.cableResistanceOhms, 4)} Ω")
                        BreakdownLine("2) E_meter = (P_m × ${Formatters.fmt(state.supplyHours, 1)}) / 1000 = ${Formatters.fmt(result.meterLossKwh, 4)} kWh (${Formatters.fmt(result.meterLossCost, 2)} $currency)")
                        BreakdownLine("3) E_wire = k × (1000 × ${Formatters.fmt(result.energyKwh, 2)}² × ${Formatters.fmt(result.cableResistanceOhms, 3)}) / (${Formatters.fmt(state.supplyHours, 1)} × ${Formatters.fmt(state.supplyVoltage, 0)}²) = ${Formatters.fmt(result.wireLossKwh, 4)} kWh (${Formatters.fmt(result.wireLossCost, 2)} $currency)")
                        BreakdownLine("4) C_loss = ${Formatters.fmt(result.meterLossCost, 2)} + ${Formatters.fmt(result.wireLossCost, 2)} = ${Formatters.fmt(result.totalLossCost, 2)} $currency")
                    }
                }
            }
        }

        // Interactive Quadratic Loss Curve Canvas Chart
        item {
            EngineeringCard {
                SectionHeader(title = strings.lossCurveTitle, icon = Icons.Default.ShowChart)
                LossCurveChart(
                    electronicCoeff = state.electronicComparisonResult.quadratic,
                    mechanicalCoeff = state.mechanicalComparisonResult.quadratic,
                    currentEnergyKwh = result.energyKwh,
                    currentLossCost = result.totalLossCost,
                    currencySymbol = currency
                )
            }
        }

        // What-If Comparison Chips
        if (state.whatIfScenarios.isNotEmpty()) {
            item {
                EngineeringCard {
                    SectionHeader(
                        title = strings.whatIfTitle,
                        icon = Icons.Default.TipsAndUpdates,
                        accent = Emerald500
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.whatIfScenarios.forEach { scenario ->
                            Surface(
                                onClick = { viewModel.applyWhatIfScenario(scenario) },
                                shape = RoundedCornerShape(12.dp),
                                color = Slate850,
                                border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.5f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = if (strings.isArabic) scenario.labelAr else scenario.labelEn,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Slate100
                                    )
                                    Text(
                                        text = "${strings.savePerWeek}: ${Formatters.fmt(scenario.savingsPerWeek, 2)} $currency  (R=${Formatters.fmt(scenario.newResistanceOhms, 2)}Ω)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Emerald500
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Cable Specifications Card
        item {
            EngineeringCard {
                SectionHeader(title = strings.cableParamsTitle, icon = Icons.Default.Cable)

                // Length Slider + Numeric input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.cableLengthMeters, style = MaterialTheme.typography.bodyMedium, color = Slate300)
                    Text(
                        text = "${Formatters.fmt(state.cableLengthMeters, 1)} m",
                        style = MaterialTheme.typography.titleMedium,
                        color = Cyan500
                    )
                }
                Slider(
                    value = state.cableLengthMeters.toFloat().coerceIn(1f, 300f),
                    onValueChange = { viewModel.onCableLengthSliderChanged(it.toDouble()) },
                    valueRange = 1f..300f,
                    colors = SliderDefaults.colors(
                        thumbColor = Cyan500,
                        activeTrackColor = Cyan500,
                        inactiveTrackColor = Slate700
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EngineeringNumberField(
                        value = state.cableLengthText,
                        onValueChange = viewModel::onCableLengthTextChanged,
                        label = strings.cableLengthMeters,
                        suffix = "m",
                        modifier = Modifier.weight(1f)
                    )
                    EngineeringNumberField(
                        value = state.customAreaText,
                        onValueChange = viewModel::onCustomAreaTextChanged,
                        label = strings.cableGaugeMm2,
                        suffix = "mm²",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Gauge Presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ElectricityMathEngine.STANDARD_GAUGES_MM2.forEach { gauge ->
                        val selected = kotlin.math.abs(state.cableAreaMm2 - gauge) < 0.01
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.onCableAreaPresetSelected(gauge) },
                            label = { Text("$gauge mm²") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Cyan900,
                                selectedLabelColor = Slate100,
                                containerColor = Slate850,
                                labelColor = Slate300
                            )
                        )
                    }
                }

                // Material Presets
                Text(strings.cableMaterial, style = MaterialTheme.typography.labelLarge, color = Slate400)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val materials = listOf(
                        CableMaterial.PURE_COPPER to "${strings.pureCopper} (0.0175)",
                        CableMaterial.CCA_MIXED to "${strings.ccaMixed} (0.025)",
                        CableMaterial.ALUMINUM to "${strings.aluminum} (0.028)",
                        CableMaterial.CUSTOM to strings.customMaterial
                    )
                    materials.forEach { (mat, label) ->
                        FilterChip(
                            selected = state.cableMaterial == mat,
                            onClick = { viewModel.onCableMaterialSelected(mat) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Cyan900,
                                selectedLabelColor = Slate100,
                                containerColor = Slate850,
                                labelColor = Slate300
                            )
                        )
                    }
                }

                if (state.cableMaterial == CableMaterial.CUSTOM) {
                    EngineeringNumberField(
                        value = state.customResistivityText,
                        onValueChange = viewModel::onCustomResistivityChanged,
                        label = strings.resistivityLabel,
                        suffix = "Ω·mm²/m",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Weak Joints Counter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.weakJointsLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate300,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.onWeakJointsChanged(-1) }) {
                            Icon(Icons.Default.Remove, contentDescription = null, tint = Slate300)
                        }
                        Text(
                            text = "${state.weakJointsCount}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (state.weakJointsCount > 0) Amber500 else Slate100
                        )
                        IconButton(onClick = { viewModel.onWeakJointsChanged(1) }) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = Cyan500)
                        }
                    }
                }
            }
        }

        // Electrical & Tariff Parameters Card
        item {
            EngineeringCard {
                SectionHeader(title = strings.electricalParamsTitle, icon = Icons.Default.Tune)

                // Voltage Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.supplyVoltageV, style = MaterialTheme.typography.bodyMedium, color = Slate300)
                    Text(
                        text = "${state.supplyVoltage.toInt()} V",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (state.supplyVoltage < 155.0) Amber500 else Emerald500
                    )
                }
                Slider(
                    value = state.supplyVoltage.toFloat().coerceIn(100f, 240f),
                    onValueChange = { viewModel.onVoltageChanged(it.toDouble()) },
                    valueRange = 100f..240f,
                    colors = SliderDefaults.colors(
                        thumbColor = Cyan500,
                        activeTrackColor = Cyan500,
                        inactiveTrackColor = Slate700
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EngineeringNumberField(
                        value = state.supplyHoursText,
                        onValueChange = viewModel::onSupplyHoursTextChanged,
                        label = strings.supplyHoursWeek,
                        suffix = "h",
                        modifier = Modifier.weight(1f)
                    )
                    EngineeringNumberField(
                        value = state.tariffText,
                        onValueChange = viewModel::onTariffTextChanged,
                        label = strings.tariffPrice,
                        suffix = currency,
                        modifier = Modifier.weight(1f)
                    )
                }

                // 1-Tap Sync T from Automatic Power-Window Logger
                if (state.measured7DayHours >= 0.1) {
                    FilterChip(
                        selected = false,
                        onClick = viewModel::syncSupplyHoursFromPowerWindow,
                        label = {
                            Text(
                                text = if (strings.isArabic) {
                                    "⚡ مزامنة T من الساعات المقاسة (${Formatters.fmt(state.measured7DayHours, 1)} ساعة)"
                                } else {
                                    "⚡ Sync T from Measured 7d Hours (${Formatters.fmt(state.measured7DayHours, 1)} h)"
                                }
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Cyan900.copy(alpha = 0.4f),
                            labelColor = Cyan500
                        )
                    )
                }

                // Meter Type
                Text(strings.meterPowerWatts, style = MaterialTheme.typography.labelLarge, color = Slate400)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val meterTypes = listOf(
                        MeterType.ELECTRONIC to strings.electronicMeter,
                        MeterType.MECHANICAL_DD862 to strings.mechanicalMeter,
                        MeterType.CUSTOM to strings.customMeter
                    )
                    meterTypes.forEach { (type, label) ->
                        FilterChip(
                            selected = state.meterType == type,
                            onClick = { viewModel.onMeterTypeSelected(type) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Cyan900,
                                selectedLabelColor = Slate100,
                                containerColor = Slate850,
                                labelColor = Slate300
                            )
                        )
                    }
                }
                if (state.meterType == MeterType.CUSTOM) {
                    EngineeringNumberField(
                        value = state.customMeterWattsText,
                        onValueChange = viewModel::onCustomMeterWattsChanged,
                        label = strings.meterPowerWatts,
                        suffix = "W",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Load Profile (k)
                Text(strings.loadProfile, style = MaterialTheme.typography.labelLarge, color = Slate400)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val profiles = listOf(
                        LoadProfile.CONSTANT to strings.loadConstant,
                        LoadProfile.NORMAL to strings.loadNormal,
                        LoadProfile.BURSTY_HEAVY to strings.loadBursty,
                        LoadProfile.CUSTOM to strings.loadCustom
                    )
                    profiles.forEach { (prof, label) ->
                        FilterChip(
                            selected = state.loadProfile == prof,
                            onClick = { viewModel.onLoadProfileSelected(prof) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Cyan900,
                                selectedLabelColor = Slate100,
                                containerColor = Slate850,
                                labelColor = Slate300
                            )
                        )
                    }
                }
                if (state.loadProfile == LoadProfile.CUSTOM) {
                    EngineeringNumberField(
                        value = state.customKText,
                        onValueChange = viewModel::onCustomKChanged,
                        label = "k",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun BreakdownLine(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
        color = Slate300
    )
}
