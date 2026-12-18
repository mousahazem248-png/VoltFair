package com.voltfair.app.feature.opticalmeter

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.voltfair.app.ui.components.EngineeringCard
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
import java.util.concurrent.Executors

@Composable
fun OpticalMeterPanel(
    tariffPerKwh: Double,
    currencySymbol: String
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

    var impPerKwh by remember { mutableIntStateOf(1600) }
    var useManualFallback by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    val detector = remember { PulseSignalDetector() }
    var snapshot by remember { mutableStateOf(PulseDetectorSnapshot()) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    EngineeringCard(borderColor = Cyan900) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(
                title = if (strings.isArabic) "عداد الواط البصري (Camera LED)" else "Optical LED Pulse Wattmeter",
                icon = Icons.Default.CameraAlt,
                modifier = Modifier.weight(1f)
            )
            PillBadge(
                text = if (strings.isArabic) "استقرار ${snapshot.stabilityPercent}%" else "Stability ${snapshot.stabilityPercent}%",
                color = when {
                    snapshot.stabilityPercent >= 80 -> Emerald500
                    snapshot.stabilityPercent >= 45 -> Amber500
                    else -> Slate400
                }
            )
        }

        // imp/kWh constant presets + mode toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(800, 1600, 3200).forEach { constant ->
                FilterChip(
                    selected = impPerKwh == constant,
                    onClick = {
                        impPerKwh = constant
                        detector.reset()
                        snapshot = PulseDetectorSnapshot()
                    },
                    label = { Text("$constant") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Cyan900,
                        selectedLabelColor = Slate100,
                        containerColor = Slate850,
                        labelColor = Slate400
                    )
                )
            }
            Spacer(Modifier.weight(1f))
            FilterChip(
                selected = useManualFallback,
                onClick = {
                    useManualFallback = !useManualFallback
                    detector.reset()
                    snapshot = PulseDetectorSnapshot()
                },
                label = { Text(if (strings.isArabic) "يدوي" else "Manual") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Amber500.copy(alpha = 0.25f),
                    selectedLabelColor = Amber500
                )
            )
        }

        if (!useManualFallback) {
            if (!hasCameraPermission) {
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = Slate950),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (strings.isArabic) "تفعيل الكاميرا لقراءة وميض العداد" else "Grant Camera Permission",
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val providerFuture = ProcessCameraProvider.getInstance(ctx)
                            providerFuture.addListener({
                                val provider = providerFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val analysis = ImageAnalysis.Builder()
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                    .also { ia ->
                                        ia.setAnalyzer(analysisExecutor) { imageProxy ->
                                            val redMean = extractCenterRoiRedLuminance(imageProxy)
                                            val nowMs = SystemClock.elapsedRealtime()
                                            val nextSnap = detector.processSample(
                                                redLuminance = redMean,
                                                timestampMs = nowMs,
                                                impPerKwh = impPerKwh,
                                                tariffPerKwh = tariffPerKwh
                                            )
                                            previewView.post { snapshot = nextSnap }
                                            imageProxy.close()
                                        }
                                    }
                                runCatching {
                                    provider.unbindAll()
                                    val cam = provider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        analysis
                                    )
                                    cameraRef = cam
                                    cam.cameraControl.enableTorch(torchEnabled)
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        },
                        update = {
                            cameraRef?.cameraControl?.enableTorch(torchEnabled)
                        }
                    )

                    // Centered Target Reticle Overlay
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val reticleSize = 68.dp.toPx()
                        val left = (size.width - reticleSize) / 2f
                        val top = (size.height - reticleSize) / 2f
                        val reticleColor = if (snapshot.isFlashActive) Rose500 else Cyan500
                        drawRect(
                            color = reticleColor,
                            topLeft = Offset(left, top),
                            size = Size(reticleSize, reticleSize),
                            style = Stroke(width = 3.dp.toPx())
                        )
                        drawCircle(
                            color = reticleColor,
                            radius = 4.dp.toPx(),
                            center = Offset(size.width / 2f, size.height / 2f)
                        )
                    }

                    // Torch Toggle overlay button
                    Surface(
                        onClick = { torchEnabled = !torchEnabled },
                        shape = RoundedCornerShape(10.dp),
                        color = Slate950.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, if (torchEnabled) Amber500 else Slate700),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = null,
                                tint = if (torchEnabled) Amber500 else Slate100,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (strings.isArabic) "فلاش" else "Torch",
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate100
                            )
                        }
                    }
                }
            }
        } else {
            // Manual Tap Fallback Mode
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    snapshot = detector.recordManualTap(
                        timestampMs = SystemClock.elapsedRealtime(),
                        impPerKwh = impPerKwh,
                        tariffPerKwh = tariffPerKwh
                    )
                },
                shape = RoundedCornerShape(16.dp),
                color = Cyan500.copy(alpha = 0.14f),
                border = BorderStroke(1.5.dp, Cyan500),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.TouchApp, contentDescription = null, tint = Cyan500, modifier = Modifier.size(32.dp))
                    Text(
                        text = if (strings.isArabic) "اضغط مع كل ومضة LED للعداد (${snapshot.pulseCount})" else "Tap on each meter LED flash (${snapshot.pulseCount})",
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate100,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Live Wattage & Cost Readouts
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricTile(
                label = if (strings.isArabic) "القدرة الحية" else "Live Power",
                value = Formatters.fmt(snapshot.averagedWatts, 0),
                unit = "W",
                valueColor = Cyan500,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = if (strings.isArabic) "التكلفة / ساعة" else "Cost / Hour",
                value = Formatters.fmt(snapshot.costPerHour, 2),
                unit = currencySymbol,
                valueColor = Emerald500,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = if (strings.isArabic) "الومضات" else "Pulses",
                value = "${snapshot.pulseCount}",
                unit = "imp",
                valueColor = Amber500,
                modifier = Modifier.weight(0.8f)
            )
        }

        OutlinedButton(
            onClick = {
                detector.reset()
                snapshot = PulseDetectorSnapshot()
            },
            border = BorderStroke(1.dp, Slate700),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, tint = Slate400, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.resetLab, color = Slate400)
        }
    }
}

/**
 * Extracts mean red-channel luminance inside the centered 16% ROI from YUV_420_888 without allocating bitmaps.
 * R = clamp(Y + 1.402 * (V - 128), 0, 255)
 */
private fun extractCenterRoiRedLuminance(image: ImageProxy): Double {
    val yPlane = image.planes[0]
    val vPlane = image.planes[2]
    val yBuffer = yPlane.buffer
    val vBuffer = vPlane.buffer

    val width = image.width
    val height = image.height
    val roiHalfW = (width * 0.08).toInt().coerceAtLeast(8)
    val roiHalfH = (height * 0.08).toInt().coerceAtLeast(8)
    val startX = (width / 2 - roiHalfW).coerceAtLeast(0)
    val endX = (width / 2 + roiHalfW).coerceAtMost(width - 1)
    val startY = (height / 2 - roiHalfH).coerceAtLeast(0)
    val endY = (height / 2 + roiHalfH).coerceAtMost(height - 1)

    val yRowStride = yPlane.rowStride
    val yPixelStride = yPlane.pixelStride
    val vRowStride = vPlane.rowStride
    val vPixelStride = vPlane.pixelStride

    var sumRed = 0.0
    var count = 0

    var y = startY
    while (y <= endY) {
        var x = startX
        while (x <= endX) {
            val yIdx = y * yRowStride + x * yPixelStride
            val vIdx = (y / 2) * vRowStride + (x / 2) * vPixelStride
            if (yIdx < yBuffer.limit() && vIdx < vBuffer.limit()) {
                val yVal = (yBuffer.get(yIdx).toInt() and 0xFF).toDouble()
                val vVal = (vBuffer.get(vIdx).toInt() and 0xFF).toDouble()
                val red = (yVal + 1.402 * (vVal - 128.0)).coerceIn(0.0, 255.0)
                sumRed += red
                count++
            }
            x += 2
        }
        y += 2
    }

    return if (count > 0) sumRed / count else 0.0
}
