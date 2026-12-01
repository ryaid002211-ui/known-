package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import com.example.domain.*
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder

object PrintShareHelper {

    fun sharePlainText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة عبر"))
    }

    fun openWhatsApp(context: Context, phone: String, message: String) {
        val cleanPhone = phone.replace(Regex("""[^\d+]"""), "")
        val encoded = URLEncoder.encode(message, "UTF-8")
        val url = if (cleanPhone.isNotBlank()) {
            "https://wa.me/$cleanPhone?text=$encoded"
        } else {
            "https://wa.me/?text=$encoded"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        runCatching { context.startActivity(intent) }.onFailure {
            sharePlainText(context, "ملخص الحساب", message)
        }
    }

    fun openSms(context: Context, phone: String, message: String) {
        val uri = Uri.parse("smsto:${phone.trim()}")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", message)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            sharePlainText(context, "رسالة SMS", message)
        }
    }

    fun buildAccountSummaryText(
        account: AccountModel,
        vouchers: List<VoucherWithRunningBalance>,
        settings: AppSettingsModel,
        currencyFilter: String?
    ): String {
        val sb = StringBuilder()
        sb.appendLine(settings.companyName)
        sb.appendLine("كشف حساب: ${account.name}")
        if (account.phone.isNotBlank()) sb.appendLine("الهاتف: ${account.phone}")
        sb.appendLine("التاريخ: ${AccountingEngine.formatDateTime(System.currentTimeMillis())}")
        sb.appendLine("--------------------------------")
        val balances = AccountingEngine.computeBalancesByCurrency(vouchers.map { it.voucher })
        if (currencyFilter != null) {
            val bal = balances[currencyFilter] ?: 0.0
            sb.appendLine("الرصيد ($currencyFilter): ${AccountingEngine.formatAmount(kotlin.math.abs(bal))} (${AccountingEngine.balanceStatusText(bal)})")
        } else {
            balances.forEach { (cur, bal) ->
                sb.appendLine("رصيد $cur: ${AccountingEngine.formatAmount(kotlin.math.abs(bal))} (${AccountingEngine.balanceStatusText(bal)})")
            }
        }
        sb.appendLine("--------------------------------")
        vouchers.take(15).forEach { row ->
            val v = row.voucher
            sb.appendLine("• ${AccountingEngine.formatDate(v.timestamp)} | ${v.type.labelAr} ${AccountingEngine.formatAmount(v.amount)} ${v.currencyCode} | ${v.note}")
        }
        return sb.toString()
    }

    fun exportAndShareStatementPdf(
        context: Context,
        title: String,
        subtitle: String,
        lines: List<String>,
        settings: AppSettingsModel
    ) {
        val isA3 = settings.paperSize == "A3"
        val width = if (isA3) 842 else 595
        val height = if (isA3) 1191 else 842
        val isColor = settings.printColor == "COLOR"

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(width, height, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerPaint = Paint().apply {
            color = if (isColor) Color.rgb(12, 66, 66) else Color.BLACK
            textSize = 18f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        val subPaint = Paint().apply {
            color = if (isColor) Color.rgb(80, 95, 95) else Color.DKGRAY
            textSize = 12f
            textAlign = Paint.Align.RIGHT
        }
        val bodyPaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
            textAlign = Paint.Align.RIGHT
        }
        val linePaint = Paint().apply {
            color = if (isColor) Color.rgb(183, 134, 40) else Color.GRAY
            strokeWidth = 2f
        }

        val rightX = (width - 36).toFloat()
        var y = 48f
        canvas.drawText(settings.companyName, rightX, y, headerPaint)
        y += 22f
        canvas.drawText(settings.headerSubtitle, rightX, y, subPaint)
        y += 14f
        canvas.drawLine(36f, y, rightX, y, linePaint)
        y += 26f
        canvas.drawText(title, rightX, y, headerPaint)
        y += 20f
        canvas.drawText(subtitle, rightX, y, subPaint)
        y += 24f

        lines.take(36).forEach { line ->
            canvas.drawText(line, rightX, y, bodyPaint)
            y += 19f
        }

        y = (height - 44).toFloat()
        canvas.drawLine(36f, y - 16f, rightX, y - 16f, linePaint)
        canvas.drawText(settings.signatureText, rightX, y, subPaint)

        doc.finishPage(page)
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "statement_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "مشاركة / حفظ كشف PDF"))
    }

    fun printHtmlReport(context: Context, jobTitle: String, htmlBody: String) {
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                val adapter = webView.createPrintDocumentAdapter(jobTitle)
                printManager?.print(jobTitle, adapter, PrintAttributes.Builder().build())
            }
        }
        webView.loadDataWithBaseURL(null, htmlBody, "text/HTML", "UTF-8", null)
    }
}
