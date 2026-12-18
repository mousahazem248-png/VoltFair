package com.voltfair.app.core.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.voltfair.app.domain.model.SplitMethod
import com.voltfair.app.domain.model.SubUserSplitResult
import com.voltfair.app.ui.components.Formatters
import java.io.File
import java.io.FileOutputStream

data class ReceiptCardRequest(
    val userResult: SubUserSplitResult,
    val cycleLabel: String,
    val tariffPerKwh: Double,
    val currency: String,
    val splitMethod: SplitMethod,
    val previousDebt: Double = 0.0,
    val isDarkStyle: Boolean = true,
    val isArabic: Boolean = true,
    val prevMeterPhotoUri: Uri? = null,
    val currMeterPhotoUri: Uri? = null
)

object ReceiptCardRenderer {

    fun renderPngBitmap(context: Context, req: ReceiptCardRequest): Bitmap {
        val width = 1080
        val hasPhotos = req.prevMeterPhotoUri != null || req.currMeterPhotoUri != null
        val height = if (hasPhotos) 1680 else 1380

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgColor = if (req.isDarkStyle) Color.parseColor("#0B1120") else Color.parseColor("#F8FAFC")
        val cardColor = if (req.isDarkStyle) Color.parseColor("#111827") else Color.WHITE
        val borderColor = if (req.isDarkStyle) Color.parseColor("#1E293B") else Color.parseColor("#CBD5E1")
        val primaryText = if (req.isDarkStyle) Color.parseColor("#F1F5F9") else Color.parseColor("#0F172A")
        val secondaryText = if (req.isDarkStyle) Color.parseColor("#94A3B8") else Color.parseColor("#475569")
        val accentCyan = Color.parseColor("#06B6D4")
        val accentEmerald = Color.parseColor("#10B981")
        val accentAmber = Color.parseColor("#F59E0B")

        canvas.drawColor(bgColor)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardColor }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }

        // Main outer card
        val outerRect = RectF(44f, 44f, width - 44f, height - 44f)
        canvas.drawRoundRect(outerRect, 36f, 36f, cardPaint)
        canvas.drawRoundRect(outerRect, 36f, 36f, strokePaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentCyan
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (req.isArabic) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryText
            textSize = 28f
            textAlign = if (req.isArabic) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryText
            textSize = 30f
            textAlign = if (req.isArabic) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryText
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (req.isArabic) Paint.Align.LEFT else Paint.Align.RIGHT
        }

        val rightX = width - 92f
        val leftX = 92f
        val headerX = if (req.isArabic) rightX else leftX

        var y = 128f
        canvas.drawText(
            if (req.isArabic) "⚡ إيصال ميزان الكهرباء — VoltFair" else "⚡ VoltFair Electricity Receipt",
            headerX,
            y,
            titlePaint
        )
        y += 46f
        canvas.drawText(
            if (req.isArabic) "الدورة: ${req.cycleLabel}" else "Cycle: ${req.cycleLabel}",
            headerX,
            y,
            subtitlePaint
        )

        y += 38f
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            strokeWidth = 2f
        }
        canvas.drawLine(leftX, y, rightX, y, dividerPaint)

        fun drawRow(label: String, value: String, valColor: Int = primaryText) {
            y += 58f
            valuePaint.color = valColor
            if (req.isArabic) {
                canvas.drawText(label, rightX, y, labelPaint)
                canvas.drawText(value, leftX, y, valuePaint)
            } else {
                canvas.drawText(label, leftX, y, labelPaint)
                canvas.drawText(value, rightX, y, valuePaint)
            }
        }

        val u = req.userResult
        val netDue = u.finalBillCost + req.previousDebt

        drawRow(
            if (req.isArabic) "المشترك" else "Subscriber",
            u.name,
            accentCyan
        )
        drawRow(
            if (req.isArabic) "القراءة السابقة ← الحالية" else "Previous → Current",
            "${Formatters.fmt(u.previousReadingKwh, 2)} → ${Formatters.fmt(u.currentReadingKwh, 2)} kWh"
        )
        drawRow(
            if (req.isArabic) "استهلاك العداد" else "Measured Usage",
            "${Formatters.fmt(u.measuredKwh, 2)} kWh  (${Formatters.fmt(u.baseCost, 2)} ${req.currency})"
        )
        drawRow(
            if (req.isArabic) "استهلاك العداد الذاتي" else "Meter Self-Loss",
            "${Formatters.fmt(u.meterLossKwh, 3)} kWh",
            accentAmber
        )
        drawRow(
            if (req.isArabic) "حصة فاقد الأسلاك" else "Wire Loss Share",
            "${Formatters.fmt(u.wireLossShareKwh, 3)} kWh  (${Formatters.fmt(u.lossCost, 2)} ${req.currency})",
            accentAmber
        )
        if (req.previousDebt > 0.0) {
            drawRow(
                if (req.isArabic) "رصيد / دين سابق" else "Previous Debt",
                "${Formatters.fmt(req.previousDebt, 2)} ${req.currency}",
                Color.parseColor("#F43F5E")
            )
        }

        // Optional side-by-side miniature thumbnails of attached meter photos
        if (hasPhotos) {
            y += 40f
            val thumbW = ((rightX - leftX) - 24f) / 2f
            val thumbH = 220f
            drawThumbnail(context, canvas, req.prevMeterPhotoUri, RectF(leftX, y, leftX + thumbW, y + thumbH), borderColor)
            drawThumbnail(context, canvas, req.currMeterPhotoUri, RectF(leftX + thumbW + 24f, y, rightX, y + thumbH), borderColor)
            y += thumbH + 16f
        }

        // Net Due Highlight Banner
        y += 42f
        val bannerRect = RectF(leftX, y, rightX, y + 112f)
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(42, 16, 185, 129)
        }
        val bannerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentEmerald
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(bannerRect, 20f, 20f, bannerPaint)
        canvas.drawRoundRect(bannerRect, 20f, 20f, bannerStroke)

        val netLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryText
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (req.isArabic) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        val netValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentEmerald
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (req.isArabic) Paint.Align.LEFT else Paint.Align.RIGHT
        }
        if (req.isArabic) {
            canvas.drawText("الصافي المستحق للدفع", rightX - 28f, y + 70f, netLabelPaint)
            canvas.drawText("${Formatters.fmt(netDue, 2)} ${req.currency}", leftX + 28f, y + 72f, netValuePaint)
        } else {
            canvas.drawText("Net Due", leftX + 28f, y + 70f, netLabelPaint)
            canvas.drawText("${Formatters.fmt(netDue, 2)} ${req.currency}", rightX - 28f, y + 72f, netValuePaint)
        }

        // Offline QR Audit Proof
        y += 156f
        val qrPayload = ReceiptQrPayload(
            sub = u.name,
            cycle = req.cycleLabel,
            prev = u.previousReadingKwh,
            curr = u.currentReadingKwh,
            kwh = u.measuredKwh,
            tariff = req.tariffPerKwh,
            cur = req.currency,
            base = u.baseCost,
            meterLoss = u.meterLossKwh,
            wireLoss = u.wireLossShareKwh,
            lossCost = u.lossCost,
            debt = req.previousDebt,
            netDue = netDue,
            method = req.splitMethod.name
        )
        val qrSize = 270
        val qrBitmap = QrCodec.generateQrBitmap(
            content = QrCodec.encodePayload(qrPayload),
            sizePx = qrSize
        )
        val qrLeft = (width - qrSize) / 2f
        val qrBgRect = RectF(qrLeft - 14f, y - 14f, qrLeft + qrSize + 14f, y + qrSize + 14f)
        canvas.drawRoundRect(qrBgRect, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawBitmap(qrBitmap, qrLeft, y, null)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryText
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (req.isArabic) "امسح رمز QR داخل تطبيق ميزان الكهرباء لمراجعة تفاصيل الحساب بشفافية"
            else "Scan QR in VoltFair app to verify full transparent math breakdown",
            width / 2f,
            y + qrSize + 54f,
            footerPaint
        )

        return bitmap
    }

    private fun drawThumbnail(
        context: Context,
        canvas: Canvas,
        uri: Uri?,
        dest: RectF,
        borderColor: Int
    ) {
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.let { bmp ->
                        canvas.drawBitmap(bmp, Rect(0, 0, bmp.width, bmp.height), dest, null)
                        bmp.recycle()
                    }
                }
            }
        }
        canvas.drawRoundRect(dest, 14f, 14f, stroke)
    }

    fun exportAndSharePng(context: Context, req: ReceiptCardRequest) {
        val bmp = renderPngBitmap(context, req)
        val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val file = File(dir, "voltfair_receipt_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()
        shareFile(context, file, "image/png", if (req.isArabic) "مشاركة بطاقة الإيصال" else "Share Receipt Card")
    }

    fun exportAndSharePdf(context: Context, req: ReceiptCardRequest) {
        val bmp = renderPngBitmap(context, req)
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, 1).create()
        val page = pdf.startPage(pageInfo)
        page.canvas.drawBitmap(bmp, 0f, 0f, null)
        pdf.finishPage(page)

        val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val file = File(dir, "voltfair_invoice_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out ->
            pdf.writeTo(out)
        }
        pdf.close()
        bmp.recycle()
        shareFile(context, file, "application/pdf", if (req.isArabic) "مشاركة فاتورة PDF" else "Share PDF Invoice")
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
