package com.example.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

object AccountingEngine {

    private val latinLocale = Locale.US

    fun formatAmount(value: Double, decimals: Int = 2): String {
        val pattern = if (decimals <= 0) "#,##0" else "#,##0." + "#".repeat(decimals)
        val df = DecimalFormat(pattern, DecimalFormatSymbols(latinLocale))
        val normalized = if (abs(value) < 1e-9) 0.0 else value
        return df.format(normalized)
    }

    fun formatPrecise(value: Double): String {
        val rounded = round(value * 100_000_000.0) / 100_000_000.0
        val df = DecimalFormat("0.########", DecimalFormatSymbols(latinLocale))
        return df.format(if (abs(rounded) < 1e-10) 0.0 else rounded)
    }

    fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", latinLocale)
        return sdf.format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", latinLocale)
        return sdf.format(Date(millis))
    }

    fun dayNameArabic(millis: Long): String {
        val sdf = SimpleDateFormat("EEEE", Locale("ar"))
        return sdf.format(Date(millis))
    }

    fun balanceStatusText(balance: Double): String = when {
        balance > 0.0001 -> "عليه"
        balance < -0.0001 -> "له"
        else -> "متعادل"
    }

    fun computeAccountBalance(
        vouchers: List<VoucherModel>,
        currencyCode: String? = null
    ): Double {
        val filtered = if (currencyCode.isNullOrBlank()) vouchers
        else vouchers.filter { it.currencyCode.equals(currencyCode, ignoreCase = true) }
        return filtered.sumOf { if (it.type == VoucherType.DEBT) it.amount else -it.amount }
    }

    fun computeBalancesByCurrency(vouchers: List<VoucherModel>): Map<String, Double> {
        val grouped = linkedMapOf<String, Double>()
        vouchers.forEach { v ->
            val current = grouped[v.currencyCode] ?: 0.0
            grouped[v.currencyCode] = current + if (v.type == VoucherType.DEBT) v.amount else -v.amount
        }
        return grouped
    }

    fun computeRunningVouchers(
        vouchers: List<VoucherModel>,
        openingBalance: Double = 0.0
    ): List<VoucherWithRunningBalance> {
        var running = openingBalance
        return vouchers.sortedBy { it.timestamp }.map { voucher ->
            running += if (voucher.type == VoucherType.DEBT) voucher.amount else -voucher.amount
            VoucherWithRunningBalance(voucher = voucher, runningBalance = running)
        }.reversed()
    }

    /**
     * Safe arithmetic expression parser for the voucher calculator.
     * Supports +, -, *, /, %, parentheses, and decimal numbers.
     * Converts N% to (N / 100.0). Rounds result to 8 decimal places.
     */
    fun evaluateCalculatorExpression(raw: String): Double? {
        val cleaned = raw
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(",", "")
            .replace(" ", "")
        if (cleaned.isBlank()) return null

        return try {
            val parser = object {
                var pos = -1
                var ch = 0

                fun nextChar() {
                    pos++
                    ch = if (pos < cleaned.length) cleaned[pos].code else -1
                }

                fun eat(charToEat: Int): Boolean {
                    while (ch == ' '.code) nextChar()
                    if (ch == charToEat) {
                        nextChar()
                        return true
                    }
                    return false
                }

                fun parse(): Double {
                    nextChar()
                    val x = parseExpression()
                    if (pos < cleaned.length) throw IllegalArgumentException("Unexpected char")
                    return x
                }

                fun parseExpression(): Double {
                    var x = parseTerm()
                    while (true) {
                        x = when {
                            eat('+'.code) -> x + parseTerm()
                            eat('-'.code) -> x - parseTerm()
                            else -> return x
                        }
                    }
                }

                fun parseTerm(): Double {
                    var x = parseFactor()
                    while (true) {
                        x = when {
                            eat('*'.code) -> x * parseFactor()
                            eat('/'.code) -> {
                                val divisor = parseFactor()
                                if (abs(divisor) < 1e-12) throw ArithmeticException("Division by zero")
                                x / divisor
                            }
                            else -> return x
                        }
                    }
                }

                fun parseFactor(): Double {
                    if (eat('+'.code)) return parseFactor()
                    if (eat('-'.code)) return -parseFactor()

                    var x: Double
                    val startPos = pos
                    if (eat('('.code)) {
                        x = parseExpression()
                        if (!eat(')'.code)) throw IllegalArgumentException("Missing closing parenthesis")
                    } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                        while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                        x = cleaned.substring(startPos, pos).toDouble()
                    } else {
                        throw IllegalArgumentException("Unexpected factor")
                    }

                    while (eat('%'.code)) {
                        x /= 100.0
                    }
                    return x
                }
            }
            val result = parser.parse()
            if (result.isNaN() || result.isInfinite()) null
            else round(result * 100_000_000.0) / 100_000_000.0
        } catch (_: Exception) {
            null
        }
    }

    fun recalcInvoice(invoice: DailyInvoiceModel): InvoiceCalculationSummary {
        val col1Qty = invoice.salesRows.sumOf { it.s1n }
        val col1Amount = invoice.salesRows.sumOf { it.s1m }
        val col2Qty = if (invoice.salesColumnsCount >= 2) invoice.salesRows.sumOf { it.s2n } else 0.0
        val col2Amount = if (invoice.salesColumnsCount >= 2) invoice.salesRows.sumOf { it.s2m } else 0.0
        val col3Qty = if (invoice.salesColumnsCount >= 3) invoice.salesRows.sumOf { it.s3n } else 0.0
        val col3Amount = if (invoice.salesColumnsCount >= 3) invoice.salesRows.sumOf { it.s3m } else 0.0

        val totalCashQty = col1Qty + col2Qty + col3Qty
        val totalSalesAmount = col1Amount + col2Amount + col3Amount

        val totalDebtQty = invoice.debtRows.sumOf { it.qty }
        val totalDebtAmount = invoice.debtRows.sumOf { it.amount }
        val totalOutQty = invoice.outQtyRows.sumOf { it.qty }
        val totalOutQtyAmount = invoice.outQtyRows.sumOf { it.amount }

        val remainingQty = invoice.enteredQty - totalCashQty - totalDebtQty - totalOutQty

        val totalReceived = invoice.receivedRows.sumOf { it.amount }
        val totalOutCash = invoice.outCashRows.sumOf { it.amount }
        val totalWithdraw = invoice.withdrawRows.sumOf { it.amount }
        val totalWeekly = invoice.weeklyRows.sumOf { it.amount }

        val cashAfterOut = totalSalesAmount - totalOutCash
        val netCashBalance = cashAfterOut + totalWeekly + totalReceived - totalWithdraw
        val totalConvertedCurrencies = invoice.currencyRows.sumOf { it.convertedAmount }

        return InvoiceCalculationSummary(
            enteredQty = invoice.enteredQty,
            totalCashQty = totalCashQty,
            totalSalesAmount = totalSalesAmount,
            col1Qty = col1Qty,
            col1Amount = col1Amount,
            col2Qty = col2Qty,
            col2Amount = col2Amount,
            col3Qty = col3Qty,
            col3Amount = col3Amount,
            totalDebtQty = totalDebtQty,
            totalDebtAmount = totalDebtAmount,
            totalOutQty = totalOutQty,
            totalOutQtyAmount = totalOutQtyAmount,
            remainingQty = remainingQty,
            totalReceived = totalReceived,
            totalOutCash = totalOutCash,
            totalWithdraw = totalWithdraw,
            totalWeekly = totalWeekly,
            cashAfterOut = cashAfterOut,
            netCashBalance = netCashBalance,
            totalConvertedCurrencies = totalConvertedCurrencies
        )
    }

    data class ParsedInvoiceLines(
        val salesRows: List<SalesRow>,
        val debtRows: List<NamedQtyAmountRow>,
        val outQtyRows: List<NamedQtyAmountRow>,
        val receivedRows: List<CashFlowRow>,
        val outCashRows: List<CashFlowRow>,
        val withdrawRows: List<CashFlowRow>
    )

    /**
     * Parses pasted/imported text lines into structured invoice rows per Section 6.4.
     * Example prefixes: "بيع 10 5000", "دين أحمد 2 1200", "خرج سائق 1 500", "مقبوض 3000", "سحب 1000".
     */
    fun parseInvoiceTextLines(rawText: String): ParsedInvoiceLines {
        val sales = mutableListOf<SalesRow>()
        val debts = mutableListOf<NamedQtyAmountRow>()
        val outs = mutableListOf<NamedQtyAmountRow>()
        val received = mutableListOf<CashFlowRow>()
        val outCash = mutableListOf<CashFlowRow>()
        val withdraw = mutableListOf<CashFlowRow>()

        val numRegex = Regex("""-?\d+(?:\.\d+)?""")
        rawText.lines().map { it.trim() }.filter { it.isNotBlank() }.forEachIndexed { idx, line ->
            val numbers = numRegex.findAll(line).mapNotNull { it.value.toDoubleOrNull() }.toList()
            val labelPart = line.replace(numRegex, "").trim()
            val idSuffix = "${System.currentTimeMillis()}_$idx"
            when {
                line.contains("دين") || line.contains("آجل") -> {
                    val qty = numbers.getOrElse(0) { 0.0 }
                    val amt = numbers.getOrElse(1) { numbers.getOrElse(0) { 0.0 } }
                    debts += NamedQtyAmountRow("d_$idSuffix", labelPart.ifBlank { "دين" }, qty, amt)
                }
                line.contains("خرج نقد") || line.contains("مصروف") -> {
                    val amt = numbers.lastOrNull() ?: 0.0
                    outCash += CashFlowRow("oc_$idSuffix", labelPart.ifBlank { "خرج نقدي" }, amt)
                }
                line.contains("خرج") -> {
                    val qty = numbers.getOrElse(0) { 0.0 }
                    val amt = numbers.getOrElse(1) { 0.0 }
                    outs += NamedQtyAmountRow("o_$idSuffix", labelPart.ifBlank { "خرج" }, qty, amt)
                }
                line.contains("مقبوض") || line.contains("قبض") -> {
                    val amt = numbers.lastOrNull() ?: 0.0
                    received += CashFlowRow("r_$idSuffix", labelPart.ifBlank { "مقبوض" }, amt)
                }
                line.contains("سحب") -> {
                    val amt = numbers.lastOrNull() ?: 0.0
                    withdraw += CashFlowRow("w_$idSuffix", labelPart.ifBlank { "سحب" }, amt)
                }
                numbers.size >= 2 -> {
                    sales += SalesRow("s_$idSuffix", s1n = numbers[0], s1m = numbers[1])
                }
            }
        }

        return ParsedInvoiceLines(sales, debts, outs, received, outCash, withdraw)
    }

    fun rebuildWeeklyFilter(
        filter: WeeklyFilterModel,
        folderInvoices: List<DailyInvoiceModel>
    ): WeeklyFilterModel {
        val matchingInvoices = folderInvoices
            .filter { inv ->
                (inv.weeklyFilterId == filter.id || inv.weekLocation.equals(filter.name, ignoreCase = true)) &&
                    inv.dateMillis in filter.startDateMillis..filter.endDateMillis
            }
            .sortedBy { it.dateMillis }

        val rows = matchingInvoices.map { inv ->
            val summary = recalcInvoice(inv)
            val sarOrig = inv.currencyRows.filter { it.currencyCode == "SAR" }.sumOf { it.amount }
            val sarConv = inv.currencyRows.filter { it.currencyCode == "SAR" }.sumOf { it.convertedAmount }
            val omrOrig = inv.currencyRows.filter { it.currencyCode == "OMR" }.sumOf { it.amount }
            val omrConv = inv.currencyRows.filter { it.currencyCode == "OMR" }.sumOf { it.convertedAmount }
            val aedOrig = inv.currencyRows.filter { it.currencyCode == "AED" }.sumOf { it.amount }
            val aedConv = inv.currencyRows.filter { it.currencyCode == "AED" }.sumOf { it.convertedAmount }
            val yerConv = inv.currencyRows.filter { it.currencyCode == "YER" }.sumOf { it.convertedAmount }

            WeeklyDayRow(
                dateLabel = inv.dateLabel.ifBlank { formatDate(inv.dateMillis) },
                dayName = dayNameArabic(inv.dateMillis),
                invoiceId = inv.id,
                sellerName = inv.sellerName,
                qty = summary.enteredQty,
                cashQty = summary.totalCashQty,
                debtQty = summary.totalDebtQty,
                expenseQty = summary.totalOutQty,
                saleGross = summary.totalSalesAmount,
                outAmt = summary.totalOutCash,
                cashNet = summary.cashAfterOut,
                weeklyAmt = summary.totalReceived,
                weeklySalesAmt = summary.totalWeekly,
                prevAmt = summary.totalWithdraw,
                sarOriginal = sarOrig,
                sarConverted = sarConv,
                omrOriginal = omrOrig,
                omrConverted = omrConv,
                aedOriginal = aedOrig,
                aedConverted = aedConv,
                yerConverted = yerConv
            )
        }
        return filter.copy(rows = rows)
    }

    fun computeAnnualPurchaseSummary(weeks: List<PurchaseWeekModel>): AnnualPurchaseSummary {
        return AnnualPurchaseSummary(
            totalPurchase = weeks.sumOf { it.purchaseAmount },
            totalExpense = weeks.sumOf { it.expenseAmount },
            totalSales = weeks.sumOf { it.weeklySalesAmount },
            netAnnualProfitLoss = weeks.sumOf { it.diffProfitLoss },
            totalSellerShare = weeks.sumOf { it.sellerProfitShare },
            totalSupplierShare = weeks.sumOf { it.supplierProfitShare }
        )
    }

    data class FxCalculationResult(
        val sellValue: Double,
        val costValue: Double,
        val fxDiff: Double
    )

    fun computeFxDiff(amount: Double, buyRate: Double, sellRate: Double): FxCalculationResult {
        val sellVal = amount * sellRate
        val costVal = amount * buyRate
        return FxCalculationResult(
            sellValue = sellVal,
            costValue = costVal,
            fxDiff = sellVal - costVal
        )
    }

    fun computeCashboxBalance(cashboxId: String, txs: List<CashboxTxModel>): Map<String, Double> {
        val map = linkedMapOf<String, Double>()
        txs.forEach { tx ->
            if (tx.cashboxId == cashboxId) {
                val delta = when (tx.txType) {
                    CashboxTxType.RECEIPT -> tx.amount
                    CashboxTxType.DISBURSE -> -tx.amount
                    CashboxTxType.TRANSFER -> -(tx.amount + tx.commission)
                    CashboxTxType.FX_EXCHANGE -> -tx.amount
                    CashboxTxType.FX_DIFF -> tx.amount
                }
                map[tx.currencyCode] = (map[tx.currencyCode] ?: 0.0) + delta
            }
            if (tx.targetCashboxId == cashboxId && tx.txType == CashboxTxType.TRANSFER) {
                map[tx.currencyCode] = (map[tx.currencyCode] ?: 0.0) + tx.amount
            }
            if (tx.targetCashboxId == cashboxId && tx.txType == CashboxTxType.FX_EXCHANGE) {
                // Converted credit into base YER
                map["YER"] = (map["YER"] ?: 0.0) + (tx.amount * tx.sellRate)
            }
        }
        return map
    }
}
