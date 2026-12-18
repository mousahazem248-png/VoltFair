package com.voltfair.app.ui.screens.history

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.voltfair.app.data.local.entity.BillingCycleWithShares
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
import com.voltfair.app.ui.theme.Slate300
import com.voltfair.app.ui.theme.Slate400
import com.voltfair.app.ui.theme.Slate700
import com.voltfair.app.ui.theme.Slate800
import com.voltfair.app.ui.theme.Slate850
import com.voltfair.app.ui.theme.Slate950

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorySettingsScreen(
    viewModel: HistorySettingsViewModel,
    contentPadding: PaddingValues
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    // Offline JSON Export via Storage Access Framework
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(
                onReady = { json ->
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }.onSuccess {
                        Toast.makeText(context, strings.exportSuccess, Toast.LENGTH_SHORT).show()
                    }.onFailure {
                        Toast.makeText(context, strings.backupError, Toast.LENGTH_SHORT).show()
                    }
                },
                onError = {
                    Toast.makeText(context, strings.backupError, Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    // Offline JSON Import via Storage Access Framework
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()
            if (raw != null) {
                viewModel.importBackup(
                    rawJson = raw,
                    onSuccess = {
                        Toast.makeText(context, strings.importSuccess, Toast.LENGTH_SHORT).show()
                    },
                    onError = {
                        Toast.makeText(context, strings.backupError, Toast.LENGTH_SHORT).show()
                    }
                )
            } else {
                Toast.makeText(context, strings.backupError, Toast.LENGTH_SHORT).show()
            }
        }
    }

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
                    text = strings.tabHistorySettings,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Cyan500
                )
                Text(
                    text = strings.historyHeader,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate400
                )
            }
        }

        // Global Default Settings Card
        item {
            EngineeringCard(borderColor = Cyan900) {
                SectionHeader(title = strings.settingsTitle, icon = Icons.Default.Settings)

                Text(strings.languageLabel, style = MaterialTheme.typography.labelLarge, color = Slate400)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = state.preferences.languageCode == "ar",
                        onClick = { viewModel.setLanguage("ar") },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = Cyan900,
                            activeContentColor = Slate100,
                            inactiveContainerColor = Slate850,
                            inactiveContentColor = Slate400
                        )
                    ) {
                        Text(strings.arabicLabel)
                    }
                    SegmentedButton(
                        selected = state.preferences.languageCode == "en",
                        onClick = { viewModel.setLanguage("en") },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = Cyan900,
                            activeContentColor = Slate100,
                            inactiveContainerColor = Slate850,
                            inactiveContentColor = Slate400
                        )
                    ) {
                        Text(strings.englishLabel)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EngineeringNumberField(
                        value = state.tariffText,
                        onValueChange = viewModel::onTariffChanged,
                        label = strings.tariffPrice,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.currencyText,
                        onValueChange = viewModel::onCurrencyChanged,
                        label = { Text(strings.currencyLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Cyan500,
                            unfocusedBorderColor = Slate700,
                            focusedTextColor = Slate100,
                            unfocusedTextColor = Slate100,
                            focusedContainerColor = Slate850,
                            unfocusedContainerColor = Slate850
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EngineeringNumberField(
                        value = state.hoursPerDayText,
                        onValueChange = viewModel::onHoursPerDayChanged,
                        label = strings.hoursPerDay,
                        suffix = "h",
                        modifier = Modifier.weight(1f)
                    )
                    EngineeringNumberField(
                        value = state.daysPerWeekText,
                        onValueChange = viewModel::onDaysPerWeekChanged,
                        label = strings.daysPerWeek,
                        isInteger = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EngineeringNumberField(
                        value = state.voltageText,
                        onValueChange = viewModel::onVoltageChanged,
                        label = strings.supplyVoltageV,
                        suffix = "V",
                        modifier = Modifier.weight(1f)
                    )
                    EngineeringNumberField(
                        value = state.cableLengthText,
                        onValueChange = viewModel::onCableLengthChanged,
                        label = strings.cableLengthMeters,
                        suffix = "m",
                        modifier = Modifier.weight(1f)
                    )
                    EngineeringNumberField(
                        value = state.cableAreaText,
                        onValueChange = viewModel::onCableAreaChanged,
                        label = "mm²",
                        modifier = Modifier.weight(0.9f)
                    )
                }

                Button(
                    onClick = {
                        viewModel.saveDefaults {
                            Toast.makeText(context, strings.defaultsSaved, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = Slate950),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.applyDefaults, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Automatic Power-Window Logger Card
        item {
            EngineeringCard(borderColor = Cyan900) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = if (strings.isArabic) "تتبع ساعات وصل الكهرباء تلقائياً" else "Auto Power-Window Logger",
                        icon = Icons.Default.Speed,
                        accent = Emerald500,
                        modifier = Modifier.weight(1f)
                    )
                    PillBadge(
                        text = "${Formatters.fmt(state.rolling7DaySupplyHours, 1)} h / 7d",
                        color = Cyan500
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (strings.isArabic) "تسجيل وصل/فصل الشاحن لحساب T الفعلي" else "Track AC power ON/OFF for real 7d T",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate300,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = state.preferences.autoTrackPowerWindow,
                        onCheckedChange = viewModel::setAutoTrackPowerWindow,
                        colors = SwitchDefaults.colors(checkedThumbColor = Slate950, checkedTrackColor = Emerald500)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (strings.isArabic) "إشعار محلي عند عودة أو انقطاع الكهرباء" else "Local alert when grid power returns/drops",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate300,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = state.preferences.powerAlertNotifications,
                        onCheckedChange = viewModel::setPowerAlertNotifications,
                        colors = SwitchDefaults.colors(checkedThumbColor = Slate950, checkedTrackColor = Cyan500)
                    )
                }
            }
        }

        // Offline JSON Export / Import Card
        item {
            EngineeringCard {
                SectionHeader(title = strings.backupTitle, icon = Icons.Default.CloudOff, accent = Emerald500)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { exportLauncher.launch("voltfair_backup.json") },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.exportJson, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        border = BorderStroke(1.dp, Cyan500),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = Cyan500, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.importJson, color = Cyan500)
                    }
                }
            }
        }

        // Weekly Billing History Section
        item {
            SectionHeader(
                title = "${strings.billingHistoryTitle} (${state.billingHistory.size})",
                icon = Icons.Default.History
            )
        }

        if (state.billingHistory.isEmpty()) {
            item {
                EngineeringCard {
                    Text(strings.noHistoryYet, style = MaterialTheme.typography.bodyMedium, color = Slate400)
                }
            }
        } else {
            items(state.billingHistory, key = { it.cycle.id }) { item ->
                BillingHistoryCard(
                    cycleWithShares = item,
                    onDelete = { viewModel.deleteBillingCycle(item.cycle.id) }
                )
            }
        }

        // Calibration Logs Section
        item {
            SectionHeader(
                title = "${strings.calibrationHistoryTitle} (${state.calibrationLogs.size})",
                icon = Icons.Default.Speed,
                accent = Amber500
            )
        }

        if (state.calibrationLogs.isEmpty()) {
            item {
                EngineeringCard {
                    Text(strings.noHistoryYet, style = MaterialTheme.typography.bodyMedium, color = Slate400)
                }
            }
        } else {
            items(state.calibrationLogs, key = { it.id }) { log ->
                EngineeringCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Formatters.fmtDate(log.timestampMillis),
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate400
                            )
                            Text(
                                text = "${log.modeName} • ${if (log.errorPercent > 0) "+" else ""}${Formatters.fmt(log.errorPercent, 2)}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = Slate100
                            )
                        }
                        val healthColor = when (runCatching { CalibrationHealth.valueOf(log.healthName) }.getOrNull()) {
                            CalibrationHealth.PASS -> Emerald500
                            CalibrationHealth.FAIL_FAST -> Rose500
                            CalibrationHealth.FAIL_SLOW -> Amber500
                            else -> Slate400
                        }
                        PillBadge(text = log.healthName, color = healthColor)
                        IconButton(onClick = { viewModel.deleteCalibrationLog(log.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = Rose500, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BillingHistoryCard(
    cycleWithShares: BillingCycleWithShares,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val cycle = cycleWithShares.cycle
    var expanded by remember { mutableStateOf(false) }

    EngineeringCard(
        modifier = Modifier.clickable { expanded = !expanded }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cycle.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = Slate100,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = Formatters.fmtDate(cycle.timestampMillis),
                    style = MaterialTheme.typography.labelMedium,
                    color = Slate400
                )
            }
            PillBadge(
                text = "${Formatters.fmt(cycle.totalBillCost, 2)} ${cycle.currencySymbol}",
                color = Emerald500
            )
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = Rose500, modifier = Modifier.size(18.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricTile(
                label = strings.consumed,
                value = Formatters.fmt(cycle.masterConsumedKwh, 2),
                unit = "kWh",
                valueColor = Cyan500,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = strings.actualLoss,
                value = Formatters.fmt(cycle.actualLossKwh, 3),
                unit = "kWh",
                valueColor = Amber500,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = strings.theoreticalLoss,
                value = Formatters.fmt(cycle.theoreticalLossKwh, 3),
                unit = "kWh",
                valueColor = Slate300,
                modifier = Modifier.weight(1f)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HorizontalDivider(color = Slate800)
                cycleWithShares.shares.forEach { share ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${share.userName} (${Formatters.fmt(share.measuredKwh, 2)} kWh)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Slate300
                        )
                        Text(
                            text = "${Formatters.fmt(share.finalBillCost, 2)} ${cycle.currencySymbol}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Emerald500,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
