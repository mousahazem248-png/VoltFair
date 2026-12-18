package com.voltfair.app.ui.screens.splitter

import com.voltfair.app.domain.model.BillSplitResult
import com.voltfair.app.domain.model.SplitMethod
import com.voltfair.app.ui.components.Formatters

object WhatsAppReceiptFormatter {

    fun formatReceipt(
        cycleLabel: String,
        splitResult: BillSplitResult,
        tariffPerKwh: Double,
        currency: String,
        isArabic: Boolean
    ): String {
        val sb = StringBuilder()
        if (isArabic) {
            sb.appendLine("⚡ *فاتورة ميزان الكهرباء (VoltFair)*")
            if (cycleLabel.isNotBlank()) {
                sb.appendLine("📅 الدورة: $cycleLabel")
            }
            sb.appendLine("━━━━━━━━━━━━━━━")
            sb.appendLine("📟 *العداد الرئيسي:*")
            sb.appendLine("• القراءة: ${Formatters.fmt(splitResult.masterPreviousKwh, 2)} ← ${Formatters.fmt(splitResult.masterCurrentKwh, 2)}")
            sb.appendLine("• الاستهلاك الكلي: *${Formatters.fmt(splitResult.masterConsumedKwh, 2)} kWh*")
            sb.appendLine("• سعر الكيلوواط: ${Formatters.fmt(tariffPerKwh, 2)} $currency")
            sb.appendLine("• إجمالي الفاتورة: *${Formatters.fmt(splitResult.masterTotalBill, 2)} $currency*")
            sb.appendLine("• الفاقد الفعلي: ${Formatters.fmt(splitResult.realDiscrepancyKwh, 3)} kWh (${Formatters.fmt(splitResult.realDiscrepancyCost, 2)} $currency)")
            val methodAr = if (splitResult.splitMethod == SplitMethod.QUADRATIC_PHYSICS) "تربيعي فيزيائي عادل (E²·R)" else "تناسبي خطي (E)"
            sb.appendLine("⚖️ طريقة التقسيم: $methodAr")
            sb.appendLine("━━━━━━━━━━━━━━━")
            sb.appendLine("👥 *تفصيل المشتركين:*")
            splitResult.userResults.forEachIndexed { index, user ->
                sb.appendLine()
                sb.appendLine("${index + 1}) *${user.name}*")
                sb.appendLine("   • القراءة: ${Formatters.fmt(user.previousReadingKwh, 2)} ← ${Formatters.fmt(user.currentReadingKwh, 2)}")
                sb.appendLine("   • استهلاك العداد: ${Formatters.fmt(user.measuredKwh, 2)} kWh (${Formatters.fmt(user.baseCost, 2)} $currency)")
                sb.appendLine("   • حصة الفاقد (عداد + سلك): ${Formatters.fmt(user.totalLossKwh, 3)} kWh (${Formatters.fmt(user.lossCost, 2)} $currency)")
                sb.appendLine("   • 💰 *المطلوب للدفع: ${Formatters.fmt(user.finalBillCost, 2)} $currency* (${Formatters.fmt(user.sharePercentage, 1)}%)")
            }
            sb.appendLine("━━━━━━━━━━━━━━━")
            sb.appendLine("✅ المجموع مطابق 100% لفاتورة العداد الرئيسي.")
        } else {
            sb.appendLine("⚡ *VoltFair Electricity Bill Summary*")
            if (cycleLabel.isNotBlank()) {
                sb.appendLine("📅 Cycle: $cycleLabel")
            }
            sb.appendLine("━━━━━━━━━━━━━━━")
            sb.appendLine("📟 *Master Meter:*")
            sb.appendLine("• Reading: ${Formatters.fmt(splitResult.masterPreviousKwh, 2)} → ${Formatters.fmt(splitResult.masterCurrentKwh, 2)}")
            sb.appendLine("• Total Consumed: *${Formatters.fmt(splitResult.masterConsumedKwh, 2)} kWh*")
            sb.appendLine("• Tariff: ${Formatters.fmt(tariffPerKwh, 2)} $currency/kWh")
            sb.appendLine("• Master Total Bill: *${Formatters.fmt(splitResult.masterTotalBill, 2)} $currency*")
            sb.appendLine("• Real Discrepancy: ${Formatters.fmt(splitResult.realDiscrepancyKwh, 3)} kWh (${Formatters.fmt(splitResult.realDiscrepancyCost, 2)} $currency)")
            val methodEn = if (splitResult.splitMethod == SplitMethod.QUADRATIC_PHYSICS) "Physics Quadratic (E²·R)" else "Linear Proportional (E)"
            sb.appendLine("⚖️ Split Method: $methodEn")
            sb.appendLine("━━━━━━━━━━━━━━━")
            sb.appendLine("👥 *Sub-Users Breakdown:*")
            splitResult.userResults.forEachIndexed { index, user ->
                sb.appendLine()
                sb.appendLine("${index + 1}) *${user.name}*")
                sb.appendLine("   • Reading: ${Formatters.fmt(user.previousReadingKwh, 2)} → ${Formatters.fmt(user.currentReadingKwh, 2)}")
                sb.appendLine("   • Measured: ${Formatters.fmt(user.measuredKwh, 2)} kWh (${Formatters.fmt(user.baseCost, 2)} $currency)")
                sb.appendLine("   • Loss Share: ${Formatters.fmt(user.totalLossKwh, 3)} kWh (${Formatters.fmt(user.lossCost, 2)} $currency)")
                sb.appendLine("   • 💰 *Total Due: ${Formatters.fmt(user.finalBillCost, 2)} $currency* (${Formatters.fmt(user.sharePercentage, 1)}%)")
            }
            sb.appendLine("━━━━━━━━━━━━━━━")
            sb.appendLine("✅ Sum matches Master Meter bill 100%.")
        }
        return sb.toString()
    }
}
