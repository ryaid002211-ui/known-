package com.example.domain

enum class VoucherType(val labelAr: String) {
    DEBT("عليه"),
    PAY("له")
}

enum class SendMethod(val labelAr: String) {
    WHATSAPP("واتساب"),
    SMS("رسالة SMS"),
    NONE("بدون")
}

enum class SendMode(val labelAr: String) {
    AUTO("تلقائي"),
    CONFIRM("بعد التأكيد"),
    OFF("إيقاف")
}

enum class FolderKind(val labelAr: String) {
    GENERAL("حسابات عامة"),
    SALES_WEEKLY("مبيعات وفواتير أسبوعية")
}

enum class CashboxTxType(val labelAr: String) {
    RECEIPT("سند قبض"),
    DISBURSE("سند صرف"),
    TRANSFER("ترحيل / حوالة"),
    FX_EXCHANGE("صرافة عملات"),
    FX_DIFF("فرق صرف")
}

enum class TrashEntityType(val labelAr: String) {
    FOLDER("مجلد"),
    ACCOUNT("حساب"),
    VOUCHER("سند"),
    INVOICE("فاتورة"),
    WEEKLY_FILTER("فلتر أسبوعي"),
    PURCHASE_WEEK("أسبوع شراء"),
    CASHBOX("صندوق"),
    CASHBOX_TX("حركة صندوق")
}

data class CurrencyItem(
    val code: String,
    val name: String,
    val symbol: String,
    val subUnit: String = "",
    val sellRate: Double = 1.0,
    val buyRate: Double = 1.0,
    val isDefault: Boolean = false
)

data class FolderModel(
    val id: String,
    val name: String,
    val note: String = "",
    val imageUri: String? = null,
    val sortOrder: Int = 0,
    val kind: FolderKind = FolderKind.GENERAL,
    val createdAt: Long = System.currentTimeMillis()
)

data class AccountModel(
    val id: String,
    val folderId: String,
    val name: String,
    val phone: String = "",
    val limitEnabled: Boolean = false,
    val limitAmount: Double = 0.0,
    val sendMethod: SendMethod = SendMethod.WHATSAPP,
    val sendMode: SendMode = SendMode.CONFIRM,
    val isPrivate: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class VoucherModel(
    val id: String,
    val accountId: String,
    val type: VoucherType,
    val amount: Double,
    val currencyCode: String = "YER",
    val note: String = "",
    val imageUri: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val linkedGroupId: String? = null,
    val isAutoFx: Boolean = false
)

data class VoucherWithRunningBalance(
    val voucher: VoucherModel,
    val runningBalance: Double
)

data class SalesRow(
    val id: String,
    val s1n: Double = 0.0,
    val s1m: Double = 0.0,
    val s2n: Double = 0.0,
    val s2m: Double = 0.0,
    val s3n: Double = 0.0,
    val s3m: Double = 0.0
)

data class NamedQtyAmountRow(
    val id: String,
    val label: String = "",
    val qty: Double = 0.0,
    val amount: Double = 0.0
)

data class CashFlowRow(
    val id: String,
    val label: String = "",
    val amount: Double = 0.0
)

data class InvoiceCurrencyRow(
    val id: String,
    val currencyCode: String = "SAR",
    val currencyName: String = "ريال سعودي",
    val amount: Double = 0.0,
    val exchangeRate: Double = 1.0
) {
    val convertedAmount: Double get() = amount * exchangeRate
}

data class DailyInvoiceModel(
    val id: String,
    val folderId: String,
    val weeklyFilterId: String? = null,
    val dateMillis: Long = System.currentTimeMillis(),
    val dateLabel: String = "",
    val sellerName: String = "",
    val tableNumber: String = "",
    val weekLocation: String = "",
    val enteredQty: Double = 0.0,
    val salesColumnsCount: Int = 2,
    val photoUri: String? = null,
    val salesRows: List<SalesRow> = emptyList(),
    val debtRows: List<NamedQtyAmountRow> = emptyList(),
    val outQtyRows: List<NamedQtyAmountRow> = emptyList(),
    val receivedRows: List<CashFlowRow> = emptyList(),
    val outCashRows: List<CashFlowRow> = emptyList(),
    val withdrawRows: List<CashFlowRow> = emptyList(),
    val weeklyRows: List<CashFlowRow> = emptyList(),
    val currencyRows: List<InvoiceCurrencyRow> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class InvoiceCalculationSummary(
    val enteredQty: Double,
    val totalCashQty: Double,
    val totalSalesAmount: Double,
    val col1Qty: Double,
    val col1Amount: Double,
    val col2Qty: Double,
    val col2Amount: Double,
    val col3Qty: Double,
    val col3Amount: Double,
    val totalDebtQty: Double,
    val totalDebtAmount: Double,
    val totalOutQty: Double,
    val totalOutQtyAmount: Double,
    val remainingQty: Double,
    val totalReceived: Double,
    val totalOutCash: Double,
    val totalWithdraw: Double,
    val totalWeekly: Double,
    val cashAfterOut: Double,
    val netCashBalance: Double,
    val totalConvertedCurrencies: Double
)

data class WeeklyDayRow(
    val dateLabel: String,
    val dayName: String,
    val invoiceId: String? = null,
    val sellerName: String = "",
    // Quantities table
    val qty: Double = 0.0,
    val cashQty: Double = 0.0,
    val debtQty: Double = 0.0,
    val expenseQty: Double = 0.0,
    // Sales table
    val saleGross: Double = 0.0,
    val outAmt: Double = 0.0,
    val cashNet: Double = 0.0,
    val weeklyAmt: Double = 0.0,
    val weeklySalesAmt: Double = 0.0,
    val prevAmt: Double = 0.0,
    // Currencies table
    val sarOriginal: Double = 0.0,
    val sarConverted: Double = 0.0,
    val omrOriginal: Double = 0.0,
    val omrConverted: Double = 0.0,
    val aedOriginal: Double = 0.0,
    val aedConverted: Double = 0.0,
    val yerConverted: Double = 0.0
)

data class WeeklyFilterModel(
    val id: String,
    val folderId: String,
    val name: String,
    val startDateMillis: Long,
    val endDateMillis: Long,
    val rows: List<WeeklyDayRow> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

data class PurchaseWeekModel(
    val id: String,
    val weekLabel: String,
    val dateLabel: String,
    val purchaseAmount: Double,
    val expenseAmount: Double,
    val weeklySalesAmount: Double,
    val sellerSharePercent: Double = 50.0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val totalPurchaseWithExpense: Double get() = purchaseAmount + expenseAmount
    val diffProfitLoss: Double get() = weeklySalesAmount - totalPurchaseWithExpense
    val sellerProfitShare: Double get() = diffProfitLoss * (sellerSharePercent / 100.0)
    val supplierProfitShare: Double get() = diffProfitLoss - sellerProfitShare
}

data class AnnualPurchaseSummary(
    val totalPurchase: Double,
    val totalExpense: Double,
    val totalSales: Double,
    val netAnnualProfitLoss: Double,
    val totalSellerShare: Double,
    val totalSupplierShare: Double
)

data class CashboxModel(
    val id: String,
    val name: String,
    val currencyCode: String = "YER",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class CashboxTxModel(
    val id: String,
    val cashboxId: String,
    val targetCashboxId: String? = null,
    val txType: CashboxTxType,
    val amount: Double,
    val currencyCode: String = "YER",
    val buyRate: Double = 1.0,
    val sellRate: Double = 1.0,
    val commission: Double = 0.0,
    val note: String = "",
    val isAutoFx: Boolean = false,
    val sourceTxId: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class TrashItemModel(
    val id: String,
    val entityType: TrashEntityType,
    val title: String,
    val parentId: String? = null,
    val payloadJson: String,
    val deletedAt: Long = System.currentTimeMillis()
)

data class AppSettingsModel(
    val companyName: String = "مؤسسة الإداري برو التجارية",
    val headerSubtitle: String = "كشف حساب ومستندات مالية معتمدة",
    val specialty: String = "تجارة عامة • مبيعات جملة • حسابات",
    val themeMode: String = "SYSTEM",
    val fontScale: Float = 1.0f,
    val paperSize: String = "A4",
    val printColor: String = "COLOR",
    val showBalanceInPrint: Boolean = true,
    val signatureText: String = "توقيع المحاسب / الختم المعتمد",
    val defaultSendMethod: SendMethod = SendMethod.WHATSAPP,
    val defaultSendMode: SendMode = SendMode.CONFIRM,
    val appPinEnabled: Boolean = false,
    val appPinCode: String = "0000",
    val autoBackupEnabled: Boolean = false,
    val lastAutoBackupAt: Long = 0L
)
