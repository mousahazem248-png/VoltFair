package com.voltfair.app.feature.liveticker

import android.content.Context
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import com.voltfair.app.ui.theme.Slate850
import com.voltfair.app.ui.theme.Slate950
import kotlinx.coroutines.delay

private data class AppliancePreset(val nameAr: String, val nameEn: String, val watts: Int)

private val appliancePresets = listOf(
    AppliancePreset("راوتر", "Router", 12),
    AppliancePreset("مروحة", "Fan", 65),
    AppliancePreset("ثلاجة", "Fridge", 150),
    AppliancePreset("تلفاز", "TV", 90),
    AppliancePreset("غسالة", "Washer", 1800),
    AppliancePreset("سخان ماء", "Heater", 2000)
)

@Composable
fun LiveTickerPanel(
    tariffPerKwh: Double,
    currencySymbol: String
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var wattsText by remember { mutableStateOf("150") }
    var budgetText by remember { mutableStateOf("5") }
    var isRunning by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    var foregroundNotifEnabled by remember { mutableStateOf(false) }
    var alarmTriggered by remember { mutableStateOf(false) }

    val watts = wattsText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val budgetThreshold = budgetText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val accumulatedWh = watts * (elapsedSeconds / 3600.0)
    val liveCost = (accumulatedWh / 1000.0) * tariffPerKwh

    LaunchedEffect(isRunning, watts, tariffPerKwh, foregroundNotifEnabled) {
        while (isRunning) {
            delay(1000L)
            elapsedSeconds++
            val whNow = watts * (elapsedSeconds / 3600.0)
            val costNow = (whNow / 1000.0) * tariffPerKwh

            if (foregroundNotifEnabled) {
                LiveTickerService.updateNotification(context, watts, whNow, costNow, currencySymbol)
            }
            if (budgetThreshold > 0.0 && costNow >= budgetThreshold && !alarmTriggered) {
                alarmTriggered = true
                triggerBudgetAlarm(context)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            LiveTickerService.stopNotification(context)
        }
    }

    EngineeringCard(borderColor = Cyan900) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(
                title = if (strings.isArabic) "عدّاد التكلفة الحي (Taxi-Meter)" else "Live Cost Ticker",
                icon = Icons.Default.Timer,
                modifier = Modifier.weight(1f)
            )
            if (alarmTriggered) {
                PillBadge(
                    text = if (strings.isArabic) "بلغت الميزانية!" else "Budget Reached!",
                    color = Rose500
                )
            }
        }

        // Quick Appliance Combo Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            appliancePresets.forEach { preset ->
                FilterChip(
                    selected = watts.toInt() == preset.watts,
                    onClick = { wattsText = preset.watts.toString() },
                    label = { Text("${if (strings.isArabic) preset.nameAr else preset.nameEn} (${preset.watts}W)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Cyan900,
                        selectedLabelColor = Slate100,
                        containerColor = Slate850,
                        labelColor = Slate300
                    )
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EngineeringNumberField(
                value = wattsText,
                onValueChange = { wattsText = it },
                label = if (strings.isArabic) "قدرة الحمل (W)" else "Load Power (W)",
                suffix = "W",
                modifier = Modifier.weight(1f)
            )
            EngineeringNumberField(
                value = budgetText,
                onValueChange = {
                    budgetText = it
                    alarmTriggered = false
                },
                label = if (strings.isArabic) "منبّه الميزانية" else "Budget Alarm",
                suffix = currencySymbol,
                modifier = Modifier.weight(1f)
            )
        }

        // Live Taxi-Meter Readout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricTile(
                label = if (strings.isArabic) "الوقت" else "Elapsed",
                value = Formatters.fmtStopwatch(elapsedSeconds.toDouble()),
                valueColor = Cyan500,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = if (strings.isArabic) "الطاقة" else "Energy",
                value = Formatters.fmt(accumulatedWh, 2),
                unit = "Wh",
                valueColor = Amber500,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = if (strings.isArabic) "التكلفة الآن" else "Live Cost",
                value = Formatters.fmt(liveCost, 3),
                unit = currencySymbol,
                valueColor = if (alarmTriggered) Rose500 else Emerald500,
                modifier = Modifier.weight(1f)
            )
        }

        // Persistent foreground notification toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = Cyan500)
                Text(
                    text = if (strings.isArabic) "إشعار مستمر أثناء التشغيل" else "Persistent notification while running",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate300
                )
            }
            Switch(
                checked = foregroundNotifEnabled,
                onCheckedChange = { enabled ->
                    foregroundNotifEnabled = enabled
                    if (!enabled) LiveTickerService.stopNotification(context)
                },
                colors = SwitchDefaults.colors(checkedThumbColor = Slate950, checkedTrackColor = Cyan500)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    isRunning = !isRunning
                    if (!isRunning) LiveTickerService.stopNotification(context)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) Amber500 else Emerald500,
                    contentColor = Slate950
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isRunning) strings.pauseTimer else strings.startTimer,
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedButton(
                onClick = {
                    isRunning = false
                    elapsedSeconds = 0L
                    alarmTriggered = false
                    LiveTickerService.stopNotification(context)
                },
                border = BorderStroke(1.dp, Slate700),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = Slate400)
                Spacer(Modifier.width(4.dp))
                Text(strings.resetLab, color = Slate400)
            }
        }
    }
}

private fun triggerBudgetAlarm(context: Context) {
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator.vibrate(VibrationEffect.createOneShot(450L, VibrationEffect.DEFAULT_AMPLITUDE))
    }
    runCatching {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        RingtoneManager.getRingtone(context, uri)?.play()
    }
}
