package com.voltfair.app.feature.battery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.voltfair.app.ui.components.EngineeringCard
import com.voltfair.app.ui.components.EngineeringNumberField
import com.voltfair.app.ui.components.Formatters
import com.voltfair.app.ui.components.MetricTile
import com.voltfair.app.ui.components.PillBadge
import com.voltfair.app.ui.components.SectionHeader
import com.voltfair.app.ui.components.StatusAlertBanner
import com.voltfair.app.ui.localization.LocalAppStrings
import com.voltfair.app.ui.theme.Amber500
import com.voltfair.app.ui.theme.Cyan500
import com.voltfair.app.ui.theme.Cyan900
import com.voltfair.app.ui.theme.Emerald500
import com.voltfair.app.ui.theme.Rose500
import com.voltfair.app.ui.theme.Rose900
import com.voltfair.app.ui.theme.Slate100
import com.voltfair.app.ui.theme.Slate300
import com.voltfair.app.ui.theme.Slate400
import com.voltfair.app.ui.theme.Slate700
import com.voltfair.app.ui.theme.Slate850

@Composable
fun BatteryEstimatorPanel(
    tariffPerKwh: Double,
    currencySymbol: String
) {
    val strings = LocalAppStrings.current
    var chemistry by remember { mutableStateOf(BatteryChemistry.LEAD_ACID) }
    var sysVoltage by remember { mutableStateOf(SystemVoltage.V12) }
    var currentVoltage by remember { mutableDoubleStateOf(12.2) }
    var ahText by remember { mutableStateOf("100") }
    var loadText by remember { mutableStateOf("150") }
    var effText by remember { mutableStateOf("85") }

    val minV = 10.5 * sysVoltage.scaleFactor
    val maxV = 13.8 * sysVoltage.scaleFactor
    val clampedV = currentVoltage.coerceIn(minV, maxV)

    val result = BatteryMathEngine.estimate(
        BatteryEstimateInput(
            chemistry = chemistry,
            systemVoltage = sysVoltage,
            currentVoltage = clampedV,
            capacityAh = ahText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 100.0,
            activeLoadWatts = loadText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 150.0,
            tariffPerKwh = tariffPerKwh,
            chargerEfficiencyPercent = effText.toDoubleOrNull()?.coerceIn(30.0, 100.0) ?: 85.0
        )
    )

    EngineeringCard(borderColor = Cyan900) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(
                title = if (strings.isArabic) "حاسبة البطارية وتكلفة الشحن" else "Battery SoC & Recharge Cost",
                icon = Icons.Default.BatteryChargingFull,
                accent = Emerald500,
                modifier = Modifier.weight(1f)
            )
            PillBadge(
                text = "SoC ${Formatters.fmt(result.socPercent, 0)}%",
                color = when {
                    result.isBelowSafeCutoff -> Rose500
                    result.socPercent < 70.0 -> Amber500
                    else -> Emerald500
                }
            )
        }

        // Chemistry selector
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                BatteryChemistry.LEAD_ACID to (if (strings.isArabic) "أسيد (50%)" else "Lead-Acid"),
                BatteryChemistry.GEL to (if (strings.isArabic) "جل (50%)" else "Gel"),
                BatteryChemistry.LIFEPO4 to "LiFePO4 (20%)"
            ).forEach { (chem, lbl) ->
                FilterChip(
                    selected = chemistry == chem,
                    onClick = { chemistry = chem },
                    label = { Text(lbl) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Cyan900,
                        selectedLabelColor = Slate100,
                        containerColor = Slate850,
                        labelColor = Slate300
                    )
                )
            }
        }

        // System Voltage 12V / 24V / 48V
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SystemVoltage.entries.forEach { sv ->
                FilterChip(
                    selected = sysVoltage == sv,
                    onClick = {
                        val normalized = clampedV / sysVoltage.scaleFactor
                        sysVoltage = sv
                        currentVoltage = normalized * sv.scaleFactor
                    },
                    label = { Text("${sv.nominalVolts}V") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Cyan900,
                        selectedLabelColor = Slate100,
                        containerColor = Slate850,
                        labelColor = Slate300
                    )
                )
            }
        }

        // Resting Voltage Slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (strings.isArabic) "جهد البطارية الحالي (فولت)" else "Current Battery Voltage (V)",
                style = MaterialTheme.typography.bodyMedium,
                color = Slate300
            )
            Text(
                text = "${Formatters.fmt(clampedV, 2)} V",
                style = MaterialTheme.typography.titleMedium,
                color = Cyan500
            )
        }
        Slider(
            value = clampedV.toFloat(),
            onValueChange = { currentVoltage = it.toDouble() },
            valueRange = minV.toFloat()..maxV.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = Cyan500,
                activeTrackColor = Cyan500,
                inactiveTrackColor = Slate700
            )
        )

        // Visual SoC Bar
        LinearProgressIndicator(
            progress = { (result.socPercent / 100.0).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = when {
                result.isBelowSafeCutoff -> Rose500
                result.socPercent < 70.0 -> Amber500
                else -> Emerald500
            },
            trackColor = Slate850
        )

        if (result.isBelowSafeCutoff) {
            StatusAlertBanner(
                title = if (strings.isArabic) "البطارية عند الحد الآمن للقطع!" else "Battery at Safe Cutoff!",
                body = if (strings.isArabic) {
                    "وصل الشحن إلى ${Formatters.fmt(result.socPercent, 0)}% (الحد الآمن ${result.safeCutoffSocPercent.toInt()}%). يُنصح بإعادة الشحن الآن لحماية عمر البطارية."
                } else {
                    "State of charge is ${Formatters.fmt(result.socPercent, 0)}% (safe cutoff ${result.safeCutoffSocPercent.toInt()}%). Recharge now to protect battery life."
                },
                icon = Icons.Default.Warning,
                accentColor = Rose500,
                containerColor = Rose900
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EngineeringNumberField(
                value = ahText,
                onValueChange = { ahText = it },
                label = if (strings.isArabic) "السعة (Ah)" else "Bank Ah",
                suffix = "Ah",
                modifier = Modifier.weight(1f)
            )
            EngineeringNumberField(
                value = loadText,
                onValueChange = { loadText = it },
                label = if (strings.isArabic) "الحمل (W)" else "Load W",
                suffix = "W",
                modifier = Modifier.weight(1f)
            )
            EngineeringNumberField(
                value = effText,
                onValueChange = { effText = it },
                label = if (strings.isArabic) "كفاءة الشاحن" else "Eff %",
                suffix = "%",
                modifier = Modifier.weight(0.9f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile(
                label = if (strings.isArabic) "ساعات التشغيل المتبقية" else "Usable Runtime",
                value = Formatters.fmt(result.estimatedRuntimeHours, 1),
                unit = "h",
                valueColor = Cyan500,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = if (strings.isArabic) "كهرباء الشحن (الشبكة)" else "Grid Recharge",
                value = Formatters.fmt(result.gridEnergyRequiredKwh, 2),
                unit = "kWh",
                valueColor = Amber500,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = if (strings.isArabic) "تكلفة الشحن الكامل" else "Recharge Cost",
                value = Formatters.fmt(result.rechargeCost, 2),
                unit = currencySymbol,
                valueColor = Emerald500,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
