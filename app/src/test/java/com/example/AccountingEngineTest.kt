package com.example

import com.example.domain.*
import org.junit.Assert.*
import org.junit.Test

class AccountingEngineTest {

    @Test
    fun `account balance equals sum of debt minus sum of pay`() {
        val ops = listOf(
            VoucherModel("1", "a", VoucherType.DEBT, 500.0, "YER"),
            VoucherModel("2", "a", VoucherType.PAY, 150.0, "YER"),
            VoucherModel("3", "a", VoucherType.DEBT, 100.0, "SAR")
        )
        assertEquals(350.0, AccountingEngine.computeAccountBalance(ops, "YER"), 0.0001)
        assertEquals(100.0, AccountingEngine.computeAccountBalance(ops, "SAR"), 0.0001)
    }

    @Test
    fun `calculator handles arithmetic percentage and 8 decimal precision`() {
        assertEquals(25.0, AccountingEngine.evaluateCalculatorExpression("250 * 10%")!!, 1e-8)
        assertEquals(100.1, AccountingEngine.evaluateCalculatorExpression("100 + 10%")!!, 1e-8)
        assertEquals(30.0, AccountingEngine.evaluateCalculatorExpression("(5 + 10) * 2")!!, 1e-8)
        assertNull(AccountingEngine.evaluateCalculatorExpression("10 / 0"))
    }

    @Test
    fun `invoice recalc computes remaining qty cash after out and net cash balance`() {
        val inv = DailyInvoiceModel(
            id = "inv",
            folderId = "f",
            enteredQty = 100.0,
            salesColumnsCount = 2,
            salesRows = listOf(SalesRow("1", s1n = 40.0, s1m = 80000.0, s2n = 20.0, s2m = 42000.0)),
            debtRows = listOf(NamedQtyAmountRow("d1", "عميل", 15.0, 30000.0)),
            outQtyRows = listOf(NamedQtyAmountRow("o1", "توصيل", 5.0, 4000.0)),
            receivedRows = listOf(CashFlowRow("r1", "تحصيل", 10000.0)),
            outCashRows = listOf(CashFlowRow("oc1", "مصروف", 5000.0)),
            withdrawRows = listOf(CashFlowRow("w1", "سحب", 12000.0)),
            weeklyRows = listOf(CashFlowRow("wk1", "أسبوعي", 3000.0)),
            currencyRows = listOf(InvoiceCurrencyRow("c1", "SAR", "سعودي", 100.0, 140.0))
        )
        val summary = AccountingEngine.recalcInvoice(inv)
        assertEquals(60.0, summary.totalCashQty, 0.001)
        assertEquals(20.0, summary.remainingQty, 0.001) // 100 - 60 - 15 - 5
        assertEquals(122000.0, summary.totalSalesAmount, 0.001)
        assertEquals(117000.0, summary.cashAfterOut, 0.001) // 122000 - 5000
        assertEquals(118000.0, summary.netCashBalance, 0.001) // 117000 + 3000 + 10000 - 12000
        assertEquals(14000.0, summary.totalConvertedCurrencies, 0.001)
    }

    @Test
    fun `fx diff and purchase profit split calculate accurately`() {
        val fx = AccountingEngine.computeFxDiff(1000.0, buyRate = 138.0, sellRate = 140.0)
        assertEquals(2000.0, fx.fxDiff, 0.001)

        val pw = PurchaseWeekModel(
            id = "pw1",
            weekLabel = "w1",
            dateLabel = "2026-11-22",
            purchaseAmount = 100000.0,
            expenseAmount = 10000.0,
            weeklySalesAmount = 150000.0,
            sellerSharePercent = 50.0
        )
        assertEquals(40000.0, pw.diffProfitLoss, 0.001)
        assertEquals(20000.0, pw.sellerProfitShare, 0.001)
        assertEquals(20000.0, pw.supplierProfitShare, 0.001)
    }
}
