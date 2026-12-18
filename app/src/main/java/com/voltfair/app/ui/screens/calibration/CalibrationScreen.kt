package com.voltfair.app.ui.screens.calibration

import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.voltfair.app.core.export.QrScannerPanel
import com.voltfair.app.feature.battery.BatteryEstimatorPanel
import com.voltfair.app.feature.liveticker.LiveTickerPanel
import com.voltfair.app.feature.opticalmeter.OpticalMeterPanel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.voltfair.app.domain.model.CalibrationHealth
import com.voltfair.app.ui.components.EngineeringCard
import com.voltfair.app.ui.components.EngineeringNumberField
import com.voltfair.app.ui.components.Formatters
import com.voltfair.app.ui.components.MetricTile
import com.voltfair.app.ui.components.PillBadge
import com.voltfair.app.ui.components.SectionHeader
import com.voltfair.app.ui.localization.LocalAppStrings
import com.voltfair.app.ui.theme.Amber500
import com.voltfair.app.ui.theme.Cyan500
import com.voltfair.app.ui.theme.Cyan900
import com.voltfair.app.ui.theme.Emerald500
import com.voltfair.app.ui.theme.Rose500
import com.voltfair.app.ui.theme.Slate100
import com.voltfair.app.ui.theme.Slate400
import com.voltfair.app.ui.theme.Slate700
import com.voltfair.app.ui.theme.Slate850
import com.voltfair.app.ui.theme.Slate950

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalibrationScreen(
    viewModel: CalibrationViewModel,
    contentPadding: PaddingValues
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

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
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.tabCalibration,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Cyan500
                )
                Text(
                    text = strings.calibrationHeader,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate400
                )
            }
        }

        // Mode Selector (6 Pro Engineering Lab & Field Tools)
        item {
            val modes = listOf(
                CalibrationMode.PULSE_VS_REV to strings.modePulseRev,
                CalibrationMode.BEFORE_AFTER to strings.modeBeforeAfter,
                CalibrationMode.OPTICAL_LED to (if (strings.isArabic) "📷 كاميرا الواط" else "📷 Optical LED"),
                CalibrationMode.LIVE_TICKER to (if (strings.isArabic) "⏱️ عدّاد التكلفة" else "⏱️ Live Ticker"),
                CalibrationMode.BATTERY_SOC to (if (strings.isArabic) "🔋 البطارية" else "🔋 Battery SoC"),
                CalibrationMode.QR_SCANNER to (if (strings.isArabic) "🔍 مسح إيصال QR" else "🔍 Scan QR")
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                modes.forEach { (mode, label) ->
                    FilterChip(
                        selected = state.mode == mode,
                        onClick = { viewModel.setMode(mode) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Cyan900,
                            selectedLabelColor = Slate100,
                            containerColor = Slate850,
                            labelColor = Slate400
                        )
                    )
                }
            }
        }

        if (state.mode == CalibrationMode.OPTICAL_LED) {
            item {
                OpticalMeterPanel(
                    tariffPerKwh = state.tariffPerKwh,
                    currencySymbol = state.currencySymbol
                )
            }
        } else if (state.mode == CalibrationMode.LIVE_TICKER) {
            item {
                LiveTickerPanel(
                    tariffPerKwh = state.tariffPerKwh,
                    currencySymbol = state.currencySymbol
                )
            }
        } else if (state.mode == CalibrationMode.BATTERY_SOC) {
            item {
                BatteryEstimatorPanel(
                    tariffPerKwh = state.tariffPerKwh,
                    currencySymbol = state.currencySymbol
                )
            }
        } else if (state.mode == CalibrationMode.QR_SCANNER) {
            item {
                QrScannerPanel()
            }
        } else if (state.mode == CalibrationMode.PULSE_VS_REV) {
            // Constants & Exact GCD Ratio
            item {
                EngineeringCard(borderColor = Cyan900) {
                    SectionHeader(title = strings.exactRatioTitle, icon = Icons.Default.Speed)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EngineeringNumberField(
                            value = state.masterConstantText,
                            onValueChange = viewModel::onMasterConstantChanged,
                            label = strings.masterConstantLabel,
                            isInteger = true,
                            modifier = Modifier.weight(1f)
                        )
                        EngineeringNumberField(
                            value = state.subConstantText,
                            onValueChange = viewModel::onSubConstantChanged,
                            label = strings.subConstantLabel,
                            isInteger = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val r = state.ratio
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Slate850,
                        border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${r.subRevolutions} ${strings.revolutionsWord} = ${r.masterPulses} ${strings.pulsesWord} = ${Formatters.fmtSmart(r.energyPerCycleKwh)} kWh",
                                style = MaterialTheme.typography.titleMedium,
                                color = Cyan500,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "GCD(${r.masterConstant}, ${r.subConstant}) = ${r.gcd}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate400
                            )
                        }
                    }
                }
            }

            // Built-in Stopwatch + Large Tactile Tap Counters
            item {
                EngineeringCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            title = Formatters.fmtStopwatch(state.elapsedSeconds),
                            icon = Icons.Default.Timer,
                            accent = if (state.isTimerRunning) Emerald500 else Cyan500,
                            modifier = Modifier.weight(1f)
                        )
                        CalibrationHealthBadge(health = state.pulseResult.health)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = viewModel::toggleTimer,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.isTimerRunning) Amber500 else Emerald500,
                                contentColor = Slate950
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (state.isTimerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (state.isTimerRunning) strings.pauseTimer else strings.startTimer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = viewModel::resetPulseLab,
                            border = BorderStroke(1.dp, Slate700),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = Slate400)
                            Spacer(Modifier.width(4.dp))
                            Text(strings.resetLab, color = Slate400)
                        }
                    }

                    // Two Huge Tactile Tap Pads
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TactileTapPad(
                            title = strings.tapSubRev,
                            count = state.subRevs,
                            target = state.ratio.subRevolutions,
                            accentColor = Amber500,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.tapSubRevolution()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        TactileTapPad(
                            title = strings.tapMasterPulse,
                            count = state.masterPulses,
                            target = state.ratio.masterPulses,
                            accentColor = Cyan500,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.tapMasterPulse()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Live Power & Error Readouts
                    val pRes = state.pulseResult
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricTile(
                            label = strings.subLoadWatts,
                            value = Formatters.fmt(pRes.subPowerWatts, 0),
                            unit = "W",
                            valueColor = Amber500,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = strings.masterLoadWatts,
                            value = Formatters.fmt(pRes.masterPowerWatts, 0),
                            unit = "W",
                            valueColor = Cyan500,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = strings.errorMargin,
                            value = "${if (pRes.errorPercent > 0) "+" else ""}${Formatters.fmt(pRes.errorPercent, 2)}",
                            unit = "%",
                            valueColor = healthColor(pRes.health),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.saveCurrentCalibration {
                                Toast.makeText(context, strings.calibrationSavedToast, Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = state.pulseResult.health != CalibrationHealth.INSUFFICIENT_DATA,
                        colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = Slate950),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.saveCalibrationLog, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // Mode 2: Before/After Reading Comparator
            item {
                EngineeringCard(borderColor = Cyan900) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            title = strings.modeBeforeAfter,
                            icon = Icons.Default.CompareArrows,
                            modifier = Modifier.weight(1f)
                        )
                        CalibrationHealthBadge(health = state.readingResult.health)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EngineeringNumberField(
                            value = state.masterStartText,
                            onValueChange = viewModel::onMasterStartChanged,
                            label = strings.masterStart,
                            suffix = "kWh",
                            modifier = Modifier.weight(1f)
                        )
                        EngineeringNumberField(
                            value = state.masterEndText,
                            onValueChange = viewModel::onMasterEndChanged,
                            label = strings.masterEnd,
                            suffix = "kWh",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EngineeringNumberField(
                            value = state.subStartText,
                            onValueChange = viewModel::onSubStartChanged,
                            label = strings.subStart,
                            suffix = "kWh",
                            modifier = Modifier.weight(1f)
                        )
                        EngineeringNumberField(
                            value = state.subEndText,
                            onValueChange = viewModel::onSubEndChanged,
                            label = strings.subEnd,
                            suffix = "kWh",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val rRes = state.readingResult
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricTile(
                            label = strings.diffKwh,
                            value = "${if (rRes.differenceKwh > 0) "+" else ""}${Formatters.fmt(rRes.differenceKwh, 3)}",
                            unit = "kWh",
                            valueColor = healthColor(rRes.health),
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = strings.diffMoney,
                            value = "${if (rRes.differenceCost > 0) "+" else ""}${Formatters.fmt(rRes.differenceCost, 2)}",
                            unit = state.currencySymbol,
                            valueColor = healthColor(rRes.health),
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = strings.errorMargin,
                            value = "${if (rRes.errorPercent > 0) "+" else ""}${Formatters.fmt(rRes.errorPercent, 2)}",
                            unit = "%",
                            valueColor = healthColor(rRes.health),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.saveCurrentCalibration {
                                Toast.makeText(context, strings.calibrationSavedToast, Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = state.readingResult.health != CalibrationHealth.INSUFFICIENT_DATA,
                        colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = Slate950),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.saveCalibrationLog, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TactileTapPad(
    title: String,
    count: Int,
    target: Int,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.5.dp, accentColor),
        modifier = modifier.height(126.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = accentColor,
                textAlign = TextAlign.Center
            )
            Text(
                text = "$count",
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Slate100
            )
            Text(
                text = "/ $target",
                style = MaterialTheme.typography.labelMedium,
                color = Slate400
            )
        }
    }
}

@Composable
private fun CalibrationHealthBadge(health: CalibrationHealth) {
    val strings = LocalAppStrings.current
    val text = when (health) {
        CalibrationHealth.PASS -> strings.passBadge
        CalibrationHealth.FAIL_FAST -> strings.failFastBadge
        CalibrationHealth.FAIL_SLOW -> strings.failSlowBadge
        CalibrationHealth.INSUFFICIENT_DATA -> strings.waitingDataBadge
    }
    PillBadge(text = text, color = healthColor(health))
}

private fun healthColor(health: CalibrationHealth): Color = when (health) {
    CalibrationHealth.PASS -> Emerald500
    CalibrationHealth.FAIL_FAST -> Rose500
    CalibrationHealth.FAIL_SLOW -> Amber500
    CalibrationHealth.INSUFFICIENT_DATA -> Slate400
}
