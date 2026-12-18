package com.voltfair.app.ui.screens.splitter

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ElectricMeter
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.voltfair.app.core.export.ReceiptCardRenderer
import com.voltfair.app.core.export.ReceiptCardRequest
import com.voltfair.app.data.local.entity.SubUserEntity
import com.voltfair.app.domain.math.ElectricityMathEngine
import com.voltfair.app.domain.model.CableMaterial
import com.voltfair.app.domain.model.MeterType
import com.voltfair.app.domain.model.SplitMethod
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
import com.voltfair.app.ui.theme.Slate100
import com.voltfair.app.ui.theme.Slate300
import com.voltfair.app.ui.theme.Slate400
import com.voltfair.app.ui.theme.Slate700
import com.voltfair.app.ui.theme.Slate850
import com.voltfair.app.ui.theme.Slate900
import com.voltfair.app.ui.theme.Slate950

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitterScreen(
    viewModel: SplitterViewModel,
    contentPadding: PaddingValues
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val currency = state.preferences.currencySymbol
    val split = state.splitResult

    if (state.showUserDialog) {
        SubUserEditorDialog(
            existing = state.editingUser,
            defaultLength = state.preferences.defaultCableLength,
            defaultArea = state.preferences.defaultCableArea,
            defaultMaterial = state.preferences.defaultCableMaterial,
            defaultMeter = state.preferences.defaultMeterType,
            onDismiss = viewModel::dismissUserDialog,
            onSave = { name, meterType, watts, len, area, mat, prev ->
                viewModel.saveSubUser(
                    existingId = state.editingUser?.id,
                    name = name,
                    meterType = meterType,
                    meterWatts = watts,
                    cableLength = len,
                    cableArea = area,
                    cableMaterial = mat,
                    prevReading = prev
                )
            }
        )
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
                    text = strings.tabSplitter,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Cyan500
                )
                Text(
                    text = strings.splitterHeader,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate400
                )
            }
        }

        // Master Meter Card
        item {
            EngineeringCard(borderColor = Cyan900) {
                SectionHeader(title = strings.masterMeterCard, icon = Icons.Default.ElectricMeter)

                OutlinedTextField(
                    value = state.cycleLabel,
                    onValueChange = viewModel::onCycleLabelChanged,
                    label = { Text(strings.cycleLabelHint) },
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
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EngineeringNumberField(
                        value = state.masterPrevText,
                        onValueChange = viewModel::onMasterPrevChanged,
                        label = strings.prevReading,
                        suffix = "kWh",
                        modifier = Modifier.weight(1f)
                    )
                    EngineeringNumberField(
                        value = state.masterCurrentText,
                        onValueChange = viewModel::onMasterCurrentChanged,
                        label = strings.currentReading,
                        suffix = "kWh",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (split != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricTile(
                            label = strings.consumed,
                            value = Formatters.fmt(split.masterConsumedKwh, 2),
                            unit = "kWh",
                            valueColor = Cyan500,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = strings.masterTotalBill,
                            value = Formatters.fmt(split.masterTotalBill, 2),
                            unit = currency,
                            valueColor = Emerald500,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = strings.realDiscrepancy,
                            value = Formatters.fmt(split.realDiscrepancyKwh, 2),
                            unit = "kWh",
                            valueColor = if (split.hasNegativeDiscrepancy) Rose500 else Amber500,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (split?.hasNegativeDiscrepancy == true) {
            item {
                StatusAlertBanner(
                    title = strings.realDiscrepancy,
                    body = strings.negativeDiscrepancyWarning,
                    icon = Icons.Default.Warning,
                    accentColor = Amber500,
                    containerColor = Amber900
                )
            }
        }

        // Split Method Toggle
        item {
            EngineeringCard {
                Text(strings.splitMethodTitle, style = MaterialTheme.typography.labelLarge, color = Slate300)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = state.splitMethod == SplitMethod.QUADRATIC_PHYSICS,
                        onClick = { viewModel.onSplitMethodSelected(SplitMethod.QUADRATIC_PHYSICS) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = Cyan900,
                            activeContentColor = Slate100,
                            inactiveContainerColor = Slate850,
                            inactiveContentColor = Slate400
                        )
                    ) {
                        Text(strings.quadraticSplit)
                    }
                    SegmentedButton(
                        selected = state.splitMethod == SplitMethod.LINEAR_PROPORTIONAL,
                        onClick = { viewModel.onSplitMethodSelected(SplitMethod.LINEAR_PROPORTIONAL) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = Cyan900,
                            activeContentColor = Slate100,
                            inactiveContainerColor = Slate850,
                            inactiveContentColor = Slate400
                        )
                    ) {
                        Text(strings.linearSplit)
                    }
                }
            }
        }

        // Sub-Users Header + Add Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(
                    title = "${strings.subUsersTitle} (${state.subUsers.size})",
                    icon = Icons.Default.Group,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = viewModel::openAddUserDialog,
                    colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = Slate950),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.addSubUser, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (state.subUsers.isEmpty()) {
            item {
                EngineeringCard {
                    Text(
                        text = strings.noUsersYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate400
                    )
                }
            }
        } else {
            items(state.subUsers, key = { it.id }) { user ->
                val userResult = split?.userResults?.find { it.id == user.id }
                val currentText = state.userCurrentReadings[user.id] ?: user.lastReadingKwh.toString()

                EngineeringCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = Slate100,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${Formatters.fmt(user.cableLengthMeters, 0)}m • ${user.cableAreaMm2}mm² • ${user.meterPowerWatts}W",
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate400
                            )
                        }
                        if (userResult != null) {
                            PillBadge(
                                text = "${Formatters.fmt(userResult.finalBillCost, 2)} $currency",
                                color = Emerald500
                            )
                        }
                        IconButton(onClick = { viewModel.openEditUserDialog(user) }) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = Cyan500, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { viewModel.deleteSubUser(user) }) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = Rose500, modifier = Modifier.size(18.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MetricTile(
                            label = strings.prevReading,
                            value = Formatters.fmt(user.lastReadingKwh, 2),
                            unit = "kWh",
                            modifier = Modifier.weight(0.9f)
                        )
                        EngineeringNumberField(
                            value = currentText,
                            onValueChange = { viewModel.onUserCurrentReadingChanged(user.id, it) },
                            label = strings.currentReading,
                            suffix = "kWh",
                            modifier = Modifier.weight(1.2f)
                        )
                    }

                    if (userResult != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricTile(
                                label = strings.baseUsage,
                                value = Formatters.fmt(userResult.measuredKwh, 2),
                                unit = "kWh",
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = strings.lossesShare,
                                value = Formatters.fmt(userResult.lossCost, 2),
                                unit = currency,
                                valueColor = Amber500,
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = strings.finalBill,
                                value = Formatters.fmt(userResult.finalBillCost, 2),
                                unit = currency,
                                valueColor = Emerald500,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Visual PNG Receipt Card (with Offline QR) & PDF Share
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    ReceiptCardRenderer.exportAndSharePng(
                                        context = context,
                                        req = ReceiptCardRequest(
                                            userResult = userResult,
                                            cycleLabel = state.cycleLabel,
                                            tariffPerKwh = state.preferences.defaultTariff,
                                            currency = currency,
                                            splitMethod = state.splitMethod,
                                            isDarkStyle = true,
                                            isArabic = strings.isArabic
                                        )
                                    )
                                },
                                border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (strings.isArabic) "🖼️ إيصال PNG + QR" else "🖼️ PNG + QR Card",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Cyan500
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    ReceiptCardRenderer.exportAndSharePdf(
                                        context = context,
                                        req = ReceiptCardRequest(
                                            userResult = userResult,
                                            cycleLabel = state.cycleLabel,
                                            tariffPerKwh = state.preferences.defaultTariff,
                                            currency = currency,
                                            splitMethod = state.splitMethod,
                                            isDarkStyle = false,
                                            isArabic = strings.isArabic
                                        )
                                    )
                                },
                                border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (strings.isArabic) "📄 فاتورة PDF" else "📄 PDF Invoice",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Emerald500
                                )
                            }
                        }
                    }
                }
            }

            // Action Buttons: Save Week + WhatsApp Share + Copy
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.saveWeekAndRollover {
                                Toast.makeText(context, strings.weekSavedToast, Toast.LENGTH_LONG).show()
                            }
                        },
                        enabled = (split?.masterConsumedKwh ?: 0.0) > 0.0,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.saveWeekHistory, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val text = viewModel.buildShareReceiptText(strings.isArabic)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, text)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, strings.shareWhatsApp))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = Slate950),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.shareWhatsApp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                val text = viewModel.buildShareReceiptText(strings.isArabic)
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("VoltFair Receipt", text))
                                Toast.makeText(context, strings.copiedToast, Toast.LENGTH_SHORT).show()
                            },
                            border = BorderStroke(1.dp, Cyan500),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.8f)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Cyan500, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.copyReceipt, color = Cyan500)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubUserEditorDialog(
    existing: SubUserEntity?,
    defaultLength: Double,
    defaultArea: Double,
    defaultMaterial: CableMaterial,
    defaultMeter: MeterType,
    onDismiss: () -> Unit,
    onSave: (String, MeterType, Double, Double, Double, CableMaterial, Double) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var prevText by remember { mutableStateOf(existing?.lastReadingKwh?.toString() ?: "0") }
    var lengthText by remember { mutableStateOf((existing?.cableLengthMeters ?: defaultLength).toString()) }
    var area by remember { mutableStateOf(existing?.cableAreaMm2 ?: defaultArea) }
    var material by remember {
        mutableStateOf(
            runCatching { CableMaterial.valueOf(existing?.cableMaterialName ?: defaultMaterial.name) }
                .getOrDefault(defaultMaterial)
        )
    }
    var meterType by remember {
        mutableStateOf(
            runCatching { MeterType.valueOf(existing?.meterTypeName ?: defaultMeter.name) }
                .getOrDefault(defaultMeter)
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Slate900,
        title = {
            Text(
                text = if (existing == null) strings.addSubUser else strings.editSubUser,
                color = Cyan500,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.userName) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EngineeringNumberField(
                        value = prevText,
                        onValueChange = { prevText = it },
                        label = strings.prevReading,
                        suffix = "kWh",
                        modifier = Modifier.weight(1f)
                    )
                    EngineeringNumberField(
                        value = lengthText,
                        onValueChange = { lengthText = it },
                        label = strings.cableLengthMeters,
                        suffix = "m",
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(strings.cableGaugeMm2, style = MaterialTheme.typography.labelMedium, color = Slate400)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ElectricityMathEngine.STANDARD_GAUGES_MM2.forEach { g ->
                        FilterChip(
                            selected = kotlin.math.abs(area - g) < 0.01,
                            onClick = { area = g },
                            label = { Text("$g") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Cyan900,
                                selectedLabelColor = Slate100
                            )
                        )
                    }
                }
                Text(strings.meterPowerWatts, style = MaterialTheme.typography.labelMedium, color = Slate400)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = meterType == MeterType.ELECTRONIC,
                        onClick = { meterType = MeterType.ELECTRONIC },
                        label = { Text(strings.electronicMeter) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Cyan900, selectedLabelColor = Slate100)
                    )
                    FilterChip(
                        selected = meterType == MeterType.MECHANICAL_DD862,
                        onClick = { meterType = MeterType.MECHANICAL_DD862 },
                        label = { Text(strings.mechanicalMeter) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Cyan900, selectedLabelColor = Slate100)
                    )
                }
                Text(strings.cableMaterial, style = MaterialTheme.typography.labelMedium, color = Slate400)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        CableMaterial.PURE_COPPER to strings.pureCopper,
                        CableMaterial.CCA_MIXED to strings.ccaMixed,
                        CableMaterial.ALUMINUM to strings.aluminum
                    ).forEach { (mat, lbl) ->
                        FilterChip(
                            selected = material == mat,
                            onClick = { material = mat },
                            label = { Text(lbl) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Cyan900, selectedLabelColor = Slate100)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        meterType,
                        meterType.defaultWatts,
                        lengthText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: defaultLength,
                        area,
                        material,
                        prevText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    )
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = Slate950)
            ) {
                Text(strings.save, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = Slate400)
            }
        }
    )
}
