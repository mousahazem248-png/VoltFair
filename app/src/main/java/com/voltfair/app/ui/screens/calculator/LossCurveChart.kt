package com.voltfair.app.ui.screens.calculator

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.voltfair.app.domain.math.ElectricityMathEngine
import com.voltfair.app.domain.model.QuadraticCoefficients
import com.voltfair.app.ui.components.Formatters
import com.voltfair.app.ui.localization.LocalAppStrings
import com.voltfair.app.ui.theme.Amber500
import com.voltfair.app.ui.theme.Cyan500
import com.voltfair.app.ui.theme.Emerald500
import com.voltfair.app.ui.theme.Slate400
import com.voltfair.app.ui.theme.Slate700
import com.voltfair.app.ui.theme.Slate800
import kotlin.math.max

@Composable
fun LossCurveChart(
    electronicCoeff: QuadraticCoefficients,
    mechanicalCoeff: QuadraticCoefficients,
    currentEnergyKwh: Double,
    currentLossCost: Double,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val maxX = max(20.0, currentEnergyKwh * 1.6)
    val maxY = max(
        5.0,
        max(
            ElectricityMathEngine.evaluateQuadraticFromKwh(mechanicalCoeff, maxX),
            currentLossCost * 1.25
        )
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendItem(color = Cyan500, label = strings.electronicMeter)
            LegendItem(color = Amber500, label = strings.mechanicalMeter)
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
        ) {
            val padLeft = 10.dp.toPx()
            val padRight = 10.dp.toPx()
            val padTop = 12.dp.toPx()
            val padBottom = 16.dp.toPx()

            val chartW = (size.width - padLeft - padRight).coerceAtLeast(1f)
            val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

            fun xToPx(x: Double): Float = padLeft + ((x / maxX).toFloat() * chartW)
            fun yToPx(y: Double): Float = padTop + chartH - ((y / maxY).toFloat() * chartH)

            // Horizontal & vertical engineering grid
            val gridSteps = 4
            for (i in 0..gridSteps) {
                val y = padTop + (chartH / gridSteps) * i
                drawLine(
                    color = Slate800,
                    start = Offset(padLeft, y),
                    end = Offset(padLeft + chartW, y),
                    strokeWidth = 1.dp.toPx()
                )
                val x = padLeft + (chartW / gridSteps) * i
                drawLine(
                    color = Slate800.copy(alpha = 0.6f),
                    start = Offset(x, padTop),
                    end = Offset(x, padTop + chartH),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Build quadratic paths
            val samples = 48
            val mechPath = Path()
            val elecPath = Path()
            for (i in 0..samples) {
                val xVal = (maxX / samples) * i
                val px = xToPx(xVal)
                val mechY = yToPx(ElectricityMathEngine.evaluateQuadraticFromKwh(mechanicalCoeff, xVal))
                val elecY = yToPx(ElectricityMathEngine.evaluateQuadraticFromKwh(electronicCoeff, xVal))

                if (i == 0) {
                    mechPath.moveTo(px, mechY)
                    elecPath.moveTo(px, elecY)
                } else {
                    mechPath.lineTo(px, mechY)
                    elecPath.lineTo(px, elecY)
                }
            }

            // Draw Mechanical curve (Amber dashed)
            drawPath(
                path = mechPath,
                color = Amber500,
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
            )

            // Draw Electronic curve (Cyan solid)
            drawPath(
                path = elecPath,
                color = Cyan500,
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            )

            // Current operating point crosshair & glowing marker
            val curX = xToPx(currentEnergyKwh.coerceIn(0.0, maxX))
            val curY = yToPx(currentLossCost.coerceIn(0.0, maxY))

            drawLine(
                color = Slate700,
                start = Offset(curX, padTop),
                end = Offset(curX, padTop + chartH),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            )
            drawCircle(
                color = Emerald500.copy(alpha = 0.28f),
                radius = 11.dp.toPx(),
                center = Offset(curX, curY)
            )
            drawCircle(
                color = Emerald500,
                radius = 5.dp.toPx(),
                center = Offset(curX, curY)
            )
        }

        // Axis range readout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "0 kWh",
                style = MaterialTheme.typography.labelMedium,
                color = Slate400
            )
            Text(
                text = "● ${Formatters.fmt(currentEnergyKwh, 1)} kWh → ${Formatters.fmt(currentLossCost, 2)} $currencySymbol",
                style = MaterialTheme.typography.labelMedium,
                color = Emerald500
            )
            Text(
                text = "${Formatters.fmt(maxX, 0)} kWh (${Formatters.fmt(maxY, 1)} $currencySymbol)",
                style = MaterialTheme.typography.labelMedium,
                color = Slate400
            )
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Slate400
        )
    }
}
