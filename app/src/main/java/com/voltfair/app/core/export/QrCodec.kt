package com.voltfair.app.core.export

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class ReceiptQrPayload(
    val app: String = "VoltFair",
    val v: Int = 2,
    val sub: String,
    val cycle: String,
    val prev: Double,
    val curr: Double,
    val kwh: Double,
    val tariff: Double,
    val cur: String,
    val base: Double,
    val meterLoss: Double,
    val wireLoss: Double,
    val lossCost: Double,
    val debt: Double = 0.0,
    val netDue: Double,
    val method: String
)

object QrCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodePayload(payload: ReceiptQrPayload): String = json.encodeToString(payload)

    fun decodePayload(rawText: String): ReceiptQrPayload? {
        return runCatching { json.decodeFromString<ReceiptQrPayload>(rawText) }.getOrNull()
    }

    fun generateQrBitmap(
        content: String,
        sizePx: Int = 340,
        darkColor: Int = Color.BLACK,
        lightColor: Int = Color.WHITE
    ): Bitmap {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 1
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix[x, y]) darkColor else lightColor
            }
        }
        return Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }

    fun decodeFromYuv(
        yBytes: ByteArray,
        width: Int,
        height: Int
    ): String? {
        return runCatching {
            val source = PlanarYUVLuminanceSource(
                yBytes,
                width,
                height,
                0,
                0,
                width,
                height,
                false
            )
            val bitmap = BinaryBitmap(HybridBinarizer(source))
            MultiFormatReader().decode(bitmap).text
        }.getOrNull()
    }
}
