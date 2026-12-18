package com.voltfair.app.core.export

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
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
import com.voltfair.app.ui.theme.Slate100
import com.voltfair.app.ui.theme.Slate400
import com.voltfair.app.ui.theme.Slate700
import com.voltfair.app.ui.theme.Slate950
import java.util.concurrent.Executors

@Composable
fun QrScannerPanel() {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var decodedReceipt by remember { mutableStateOf<ReceiptQrPayload?>(null) }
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

    val executor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    EngineeringCard(borderColor = Cyan900) {
        SectionHeader(
            title = if (strings.isArabic) "مسح إيصال QR (التحقق الشفاف)" else "Scan Receipt QR (Audit Proof)",
            icon = Icons.Default.QrCodeScanner
        )

        val receipt = decodedReceipt
        if (receipt != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${receipt.sub} • ${receipt.cycle}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Cyan500,
                    fontWeight = FontWeight.Bold
                )
                PillBadge(
                    text = if (strings.isArabic) "إيصال موثّق" else "Verified",
                    color = Emerald500
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricTile(
                    label = if (strings.isArabic) "الاستهلاك" else "Measured",
                    value = Formatters.fmt(receipt.kwh, 2),
                    unit = "kWh",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = if (strings.isArabic) "الأساسي" else "Base",
                    value = Formatters.fmt(receipt.base, 2),
                    unit = receipt.cur,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = if (strings.isArabic) "الفاقد" else "Losses",
                    value = Formatters.fmt(receipt.lossCost, 2),
                    unit = receipt.cur,
                    valueColor = Amber500,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricTile(
                    label = if (strings.isArabic) "فاقد العداد" else "Meter Loss",
                    value = Formatters.fmt(receipt.meterLoss, 3),
                    unit = "kWh",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = if (strings.isArabic) "فاقد السلك" else "Wire Loss",
                    value = Formatters.fmt(receipt.wireLoss, 3),
                    unit = "kWh",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = if (strings.isArabic) "الصافي" else "Net Due",
                    value = Formatters.fmt(receipt.netDue, 2),
                    unit = receipt.cur,
                    valueColor = Emerald500,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedButton(
                onClick = { decodedReceipt = null },
                border = BorderStroke(1.dp, Slate700),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = Slate400)
                Spacer(Modifier.width(6.dp))
                Text(if (strings.isArabic) "مسح إيصال آخر" else "Scan Another Receipt", color = Slate400)
            }
        } else if (!hasCameraPermission) {
            Button(
                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = Slate950),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (strings.isArabic) "تفعيل الكاميرا لمسح رمز QR" else "Grant Camera Permission",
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
                                    ia.setAnalyzer(executor) { imageProxy ->
                                        val yPlane = imageProxy.planes[0]
                                        val buf = yPlane.buffer
                                        val bytes = ByteArray(buf.remaining())
                                        buf.get(bytes)
                                        val decoded = QrCodec.decodeFromYuv(bytes, imageProxy.width, imageProxy.height)
                                        if (decoded != null) {
                                            val parsed = QrCodec.decodePayload(decoded)
                                            if (parsed != null) {
                                                previewView.post { decodedReceipt = parsed }
                                            }
                                        }
                                        imageProxy.close()
                                    }
                                }
                            runCatching {
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    analysis
                                )
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    }
                )
            }
            Text(
                text = if (strings.isArabic) "وجّه الكاميرا نحو رمز QR الموجود أسفل بطاقة الإيصال" else "Point camera at the QR code on any VoltFair receipt card",
                style = MaterialTheme.typography.bodyMedium,
                color = Slate400
            )
        }
    }
}
