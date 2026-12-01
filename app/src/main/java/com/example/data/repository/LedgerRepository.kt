package com.example.data.repository

import android.content.Context
import com.example.data.local.*
import com.example.data.local.JsonMappers.toDomain
import com.example.data.local.JsonMappers.toEntity
import com.example.domain.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class LedgerRepository(
    private val dao: LedgerDao,
    private val appContext: Context
) {
    val currencies: Flow<List<CurrencyItem>> = dao.observeCurrencies().map { list -> list.map { it.toDomain() } }
    val folders: Flow<List<FolderModel>> = dao.observeFolders().map { list -> list.map { it.toDomain() } }
    val accounts: Flow<List<AccountModel>> = dao.observeAccounts().map { list -> list.map { it.toDomain() } }
    val vouchers: Flow<List<VoucherModel>> = dao.observeVouchers().map { list -> list.map { it.toDomain() } }
    val invoices: Flow<List<DailyInvoiceModel>> = dao.observeInvoices().map { list -> list.map { it.toDomain() } }
    val weeklyFilters: Flow<List<WeeklyFilterModel>> = dao.observeWeeklyFilters().map { list -> list.map { it.toDomain() } }
    val purchaseWeeks: Flow<List<PurchaseWeekModel>> = dao.observePurchaseWeeks().map { list -> list.map { it.toDomain() } }
    val cashboxes: Flow<List<CashboxModel>> = dao.observeCashboxes().map { list -> list.map { it.toDomain() } }
    val cashboxTxs: Flow<List<CashboxTxModel>> = dao.observeCashboxTxs().map { list -> list.map { it.toDomain() } }
    val trashItems: Flow<List<TrashItemModel>> = dao.observeTrash().map { list -> list.map { it.toDomain() } }
    val settings: Flow<AppSettingsModel> = dao.observeSettings().map { it?.toDomain() ?: AppSettingsModel() }

    private fun newId(prefix: String): String = "${prefix}_${UUID.randomUUID().toString().take(8)}"

    suspend fun ensureSeedData() {
        val existingCurrencies = dao.getAllCurrencies()
        if (existingCurrencies.isEmpty()) {
            dao.upsertCurrencies(
                listOf(
                    CurrencyItem("YER", "ريال يمني", "ر.ي", "فلس", 1.0, 1.0, isDefault = true),
                    CurrencyItem("SAR", "ريال سعودي", "ر.س", "هللة", 140.0, 138.0, isDefault = false),
                    CurrencyItem("OMR", "ريال عماني", "ر.ع", "بيسة", 1360.0, 1345.0, isDefault = false),
                    CurrencyItem("AED", "درهم إماراتي", "د.إ", "فلس", 143.0, 141.0, isDefault = false),
                    CurrencyItem("USD", "دولار أمريكي", "$", "سنت", 530.0, 525.0, isDefault = false)
                ).map { it.toEntity() }
            )
        }
        if (dao.getSettings() == null) {
            dao.upsertSettings(AppSettingsModel().toEntity())
        }
        if (dao.getAllFolders().isEmpty()) {
            val now = System.currentTimeMillis()
            val f1 = FolderModel("fld_wholesale", "عملاء الجملة", "حسابات التجار والمناديب", sortOrder = 0, kind = FolderKind.SALES_WEEKLY, createdAt = now - 86_400_000L * 7)
            val f2 = FolderModel("fld_suppliers", "الموردون والوكلاء", "حسابات الشراء والتوريد", sortOrder = 1, kind = FolderKind.GENERAL, createdAt = now - 86_400_000L * 5)
            val fPriv = FolderModel("fld_private_main", "الحسابات الشخصية", "دفتر خاص مستقل", sortOrder = 2, kind = FolderKind.GENERAL, createdAt = now - 86_400_000L * 3)
            dao.upsertFolders(listOf(f1, f2, fPriv).map { it.toEntity() })

            val a1 = AccountModel("acc_1", f1.id, "أحمد محمد العامري", "777123456", limitEnabled = true, limitAmount = 250000.0, isPrivate = false, createdAt = now - 86_400_000L * 4)
            val a2 = AccountModel("acc_2", f1.id, "مؤسسة النجم التجارية", "771987654", limitEnabled = false, limitAmount = 0.0, isPrivate = false, createdAt = now - 86_400_000L * 3)
            val a3 = AccountModel("acc_3", f2.id, "شركة الوادي للتوريد", "733456789", limitEnabled = false, limitAmount = 0.0, isPrivate = false, createdAt = now - 86_400_000L * 2)
            val ap1 = AccountModel("acc_p1", fPriv.id, "حساب الادخار الخاص", "770001122", isPrivate = true, createdAt = now - 86_400_000L * 2)
            dao.upsertAccounts(listOf(a1, a2, a3, ap1).map { it.toEntity() })

            dao.upsertVouchers(
                listOf(
                    VoucherModel("v_1", a1.id, VoucherType.DEBT, 180000.0, "YER", "بضاعة جملة دفعة أولى", timestamp = now - 86_400_000L * 3),
                    VoucherModel("v_2", a1.id, VoucherType.PAY, 55000.0, "YER", "سداد نقدي", timestamp = now - 86_400_000L * 2),
                    VoucherModel("v_3", a1.id, VoucherType.DEBT, 95000.0, "YER", "طلبية إضافية", timestamp = now - 86_400_000L),
                    VoucherModel("v_4", a2.id, VoucherType.DEBT, 1200.0, "SAR", "فاتورة مبيعات سعودي", timestamp = now - 86_400_000L * 2),
                    VoucherModel("v_5", a3.id, VoucherType.PAY, 310000.0, "YER", "مستحقات توريد سابقة", timestamp = now - 86_400_000L),
                    VoucherModel("v_6", ap1.id, VoucherType.PAY, 2500.0, "SAR", "رصيد مخصص للطوارئ", timestamp = now - 86_400_000L)
                ).map { it.toEntity() }
            )

            val wfStart = now - 86_400_000L * 6
            val wfEnd = now + 86_400_000L * 2
            val wf = WeeklyFilterModel("wf_1", f1.id, "أسبوع السوق الرئيسي", wfStart, wfEnd)
            val inv1 = DailyInvoiceModel(
                id = "inv_1",
                folderId = f1.id,
                weeklyFilterId = wf.id,
                dateMillis = now - 86_400_000L,
                dateLabel = AccountingEngine.formatDate(now - 86_400_000L),
                sellerName = "خالد المنصور",
                tableNumber = "101",
                weekLocation = wf.name,
                enteredQty = 120.0,
                salesColumnsCount = 2,
                salesRows = listOf(
                    SalesRow("sr_1", s1n = 45.0, s1m = 90000.0, s2n = 30.0, s2m = 63000.0),
                    SalesRow("sr_2", s1n = 20.0, s1m = 40000.0, s2n = 10.0, s2m = 21000.0)
                ),
                debtRows = listOf(NamedQtyAmountRow("dr_1", "أحمد العامري", 8.0, 16000.0)),
                outQtyRows = listOf(NamedQtyAmountRow("or_1", "توصيل ونقل", 7.0, 5000.0)),
                receivedRows = listOf(CashFlowRow("rr_1", "تحصيل متأخر", 25000.0)),
                outCashRows = listOf(CashFlowRow("ocr_1", "مصروف يومي", 8000.0)),
                withdrawRows = listOf(CashFlowRow("wr_1", "سحب مالك", 15000.0)),
                weeklyRows = listOf(CashFlowRow("wkr_1", "رصيد أسبوعي مرحل", 12000.0)),
                currencyRows = listOf(
                    InvoiceCurrencyRow("cr_1", "SAR", "ريال سعودي", 500.0, 140.0),
                    InvoiceCurrencyRow("cr_2", "YER", "ريال يمني", 148000.0, 1.0)
                )
            )
            dao.upsertInvoice(inv1.toEntity())
            val rebuiltWf = AccountingEngine.rebuildWeeklyFilter(wf, listOf(inv1))
            dao.upsertWeeklyFilter(rebuiltWf.toEntity())

            dao.upsertPurchaseWeek(
                PurchaseWeekModel(
                    id = "pw_1",
                    weekLabel = "الأسبوع الأول - نوفمبر",
                    dateLabel = AccountingEngine.formatDate(now - 86_400_000L * 2),
                    purchaseAmount = 165000.0,
                    expenseAmount = 15000.0,
                    weeklySalesAmount = 228000.0,
                    sellerSharePercent = 50.0,
                    notes = "ترحيل تلقائي من مبيعات الأسبوع"
                ).toEntity()
            )

            val cb1 = CashboxModel("cb_main", "الصندوق الرئيسي", "YER", "صندوق الحركة اليومية")
            val cb2 = CashboxModel("cb_sar", "صندوق السعودي", "SAR", "تحويلات وصرافة السعودي")
            dao.upsertCashboxes(listOf(cb1.toEntity(), cb2.toEntity()))
            dao.upsertCashboxTxs(
                listOf(
                    CashboxTxModel("ctx_1", cb1.id, null, CashboxTxType.RECEIPT, 500000.0, "YER", note = "رصيد افتتاحي للصندوق", timestamp = now - 86_400_000L * 2),
                    CashboxTxModel("ctx_2", cb2.id, null, CashboxTxType.RECEIPT, 4500.0, "SAR", note = "رصيد افتتاحي سعودي", timestamp = now - 86_400_000L * 2)
                ).map { it.toEntity() }
            )
        }
    }

    // --- Currencies ---
    suspend fun saveCurrency(item: CurrencyItem) {
        if (item.isDefault) {
            dao.getAllCurrencies().forEach { existing ->
                if (existing.isDefault && existing.code != item.code) {
                    dao.upsertCurrency(existing.copy(isDefault = false))
                }
            }
        }
        dao.upsertCurrency(item.toEntity())
    }

    suspend fun deleteCurrency(code: String) {
        dao.deleteCurrency(code)
    }

    // --- Folders ---
    suspend fun saveFolder(name: String, note: String, kind: FolderKind, imageUri: String? = null, existingId: String? = null) {
        val current = dao.getAllFolders()
        val folder = if (existingId != null) {
            current.find { it.id == existingId }?.toDomain()?.copy(
                name = name, note = note, kind = kind, imageUri = imageUri
            ) ?: FolderModel(existingId, name, note, imageUri, current.size, kind)
        } else {
            FolderModel(newId("fld"), name, note, imageUri, current.size, kind)
        }
        dao.upsertFolder(folder.toEntity())
    }

    suspend fun moveFolderToTrash(folderId: String) {
        val folder = dao.getAllFolders().find { it.id == folderId }?.toDomain() ?: return
        val payload = JsonMappers.folderToJson(folder).toString()
        dao.upsertTrash(TrashItemModel(newId("tr"), TrashEntityType.FOLDER, folder.name, null, payload).toEntity())
        dao.deleteFolderById(folderId)
    }

    // --- Accounts ---
    suspend fun saveAccount(account: AccountModel) {
        val toSave = if (account.id.isBlank()) account.copy(id = newId("acc")) else account
        dao.upsertAccount(toSave.toEntity())
    }

    suspend fun moveAccountToTrash(accountId: String) {
        val acc = dao.getAllAccounts().find { it.id == accountId }?.toDomain() ?: return
        val payload = JsonMappers.accountToJson(acc).toString()
        dao.upsertTrash(TrashItemModel(newId("tr"), TrashEntityType.ACCOUNT, acc.name, acc.folderId, payload).toEntity())
        dao.deleteAccountById(accountId)
    }

    // --- Vouchers ---
    suspend fun saveVoucher(voucher: VoucherModel) {
        val toSave = if (voucher.id.isBlank()) voucher.copy(id = newId("v")) else voucher
        dao.upsertVoucher(toSave.toEntity())
    }

    suspend fun createDualEntryVoucher(
        sourceAccountId: String,
        targetAccountId: String,
        sourceType: VoucherType,
        amount: Double,
        currencyCode: String,
        note: String,
        timestamp: Long = System.currentTimeMillis()
    ) {
        val groupId = newId("grp")
        val targetType = if (sourceType == VoucherType.DEBT) VoucherType.PAY else VoucherType.DEBT
        val v1 = VoucherModel(newId("v"), sourceAccountId, sourceType, amount, currencyCode, note, timestamp = timestamp, linkedGroupId = groupId)
        val v2 = VoucherModel(newId("v"), targetAccountId, targetType, amount, currencyCode, "$note (قيد مقابل)", timestamp = timestamp, linkedGroupId = groupId)
        dao.upsertVouchers(listOf(v1.toEntity(), v2.toEntity()))
    }

    suspend fun moveVouchersToAccount(voucherIds: Set<String>, targetAccountId: String) {
        val all = dao.getAllVouchers().map { it.toDomain() }
        val moved = all.filter { it.id in voucherIds }.map { it.copy(accountId = targetAccountId).toEntity() }
        dao.upsertVouchers(moved)
    }

    suspend fun copyVouchersToAccount(voucherIds: Set<String>, targetAccountId: String) {
        val all = dao.getAllVouchers().map { it.toDomain() }
        val copied = all.filter { it.id in voucherIds }.map {
            it.copy(id = newId("v"), accountId = targetAccountId, linkedGroupId = null).toEntity()
        }
        dao.upsertVouchers(copied)
    }

    suspend fun moveVouchersToTrash(voucherIds: Set<String>) {
        val all = dao.getAllVouchers().map { it.toDomain() }
        all.filter { it.id in voucherIds }.forEach { v ->
            val payload = JsonMappers.voucherToJson(v).toString()
            val title = "${v.type.labelAr}: ${AccountingEngine.formatAmount(v.amount)} ${v.currencyCode}"
            dao.upsertTrash(TrashItemModel(newId("tr"), TrashEntityType.VOUCHER, title, v.accountId, payload).toEntity())
            dao.deleteVoucherById(v.id)
        }
    }

    // --- Daily Invoices & Weekly Filter Auto-Sync ---
    suspend fun saveInvoiceWithValidation(invoice: DailyInvoiceModel): Result<DailyInvoiceModel> {
        if (invoice.dateLabel.isBlank()) return Result.failure(IllegalArgumentException("يرجى تحديد تاريخ الفاتورة"))
        if (invoice.sellerName.isBlank()) return Result.failure(IllegalArgumentException("يرجى إدخال اسم البياع"))

        val allInvoices = dao.getAllInvoices().map { it.toDomain() }
        val allFilters = dao.getAllWeeklyFilters().map { it.toDomain() }
        val targetFilter = invoice.weeklyFilterId?.let { id -> allFilters.find { it.id == id } }

        if (targetFilter != null) {
            if (invoice.dateMillis !in targetFilter.startDateMillis..targetFilter.endDateMillis) {
                return Result.failure(IllegalArgumentException("تاريخ الفاتورة خارج نطاق فترة الأسبوع المختار (${targetFilter.name})"))
            }
            val duplicate = allInvoices.any {
                it.id != invoice.id &&
                    it.weeklyFilterId == targetFilter.id &&
                    it.dateLabel == invoice.dateLabel
            }
            if (duplicate) {
                return Result.failure(IllegalArgumentException("توجد فاتورة أخرى مسجلة بنفس التاريخ (${invoice.dateLabel}) في هذا الأسبوع"))
            }
        }

        val toSave = if (invoice.id.isBlank()) invoice.copy(id = newId("inv"), updatedAt = System.currentTimeMillis())
        else invoice.copy(updatedAt = System.currentTimeMillis())
        dao.upsertInvoice(toSave.toEntity())
        rebuildWeeklyFiltersForFolder(toSave.folderId)
        return Result.success(toSave)
    }

    suspend fun moveInvoiceToTrash(invoiceId: String) {
        val inv = dao.getAllInvoices().find { it.id == invoiceId }?.toDomain() ?: return
        val payload = JsonMappers.invoiceToJson(inv).toString()
        dao.upsertTrash(TrashItemModel(newId("tr"), TrashEntityType.INVOICE, "${inv.sellerName} - ${inv.dateLabel}", inv.folderId, payload).toEntity())
        dao.deleteInvoiceById(invoiceId)
        rebuildWeeklyFiltersForFolder(inv.folderId)
    }

    suspend fun saveWeeklyFilter(filter: WeeklyFilterModel) {
        val toSave = if (filter.id.isBlank()) filter.copy(id = newId("wf")) else filter
        val folderInvoices = dao.getAllInvoices().map { it.toDomain() }.filter { it.folderId == toSave.folderId }
        val rebuilt = AccountingEngine.rebuildWeeklyFilter(toSave, folderInvoices)
        dao.upsertWeeklyFilter(rebuilt.toEntity())
    }

    suspend fun rebuildWeeklyFiltersForFolder(folderId: String) {
        val folderInvoices = dao.getAllInvoices().map { it.toDomain() }.filter { it.folderId == folderId }
        val filters = dao.getAllWeeklyFilters().map { it.toDomain() }.filter { it.folderId == folderId }
        filters.forEach { wf ->
            val rebuilt = AccountingEngine.rebuildWeeklyFilter(wf, folderInvoices)
            dao.upsertWeeklyFilter(rebuilt.toEntity())
        }
    }

    suspend fun deleteWeeklyFilter(filterId: String) {
        dao.deleteWeeklyFilterById(filterId)
    }

    // --- Purchase Weeks ---
    suspend fun savePurchaseWeek(week: PurchaseWeekModel) {
        val toSave = if (week.id.isBlank()) week.copy(id = newId("pw")) else week
        dao.upsertPurchaseWeek(toSave.toEntity())
    }

    suspend fun deletePurchaseWeek(id: String) {
        dao.deletePurchaseWeekById(id)
    }

    // --- Cashboxes & FX ---
    suspend fun saveCashbox(cashbox: CashboxModel) {
        val toSave = if (cashbox.id.isBlank()) cashbox.copy(id = newId("cb")) else cashbox
        dao.upsertCashbox(toSave.toEntity())
    }

    suspend fun saveCashboxTx(tx: CashboxTxModel) {
        val txId = if (tx.id.isBlank()) newId("ctx") else tx.id
        val mainTx = tx.copy(id = txId)
        dao.deleteCashboxTxAndAutoFx(txId)
        dao.upsertCashboxTx(mainTx.toEntity())

        if (mainTx.txType == CashboxTxType.FX_EXCHANGE) {
            val fx = AccountingEngine.computeFxDiff(mainTx.amount, mainTx.buyRate, mainTx.sellRate)
            if (kotlin.math.abs(fx.fxDiff) > 0.001) {
                val label = if (fx.fxDiff >= 0) "ربح فرق صرف (تلقائي)" else "خسارة فرق صرف (تلقائي)"
                val fxTx = CashboxTxModel(
                    id = newId("fx"),
                    cashboxId = mainTx.targetCashboxId ?: mainTx.cashboxId,
                    txType = CashboxTxType.FX_DIFF,
                    amount = fx.fxDiff,
                    currencyCode = "YER",
                    buyRate = mainTx.buyRate,
                    sellRate = mainTx.sellRate,
                    note = "$label • ${mainTx.amount} ${mainTx.currencyCode}",
                    isAutoFx = true,
                    sourceTxId = txId,
                    timestamp = mainTx.timestamp + 1
                )
                dao.upsertCashboxTx(fxTx.toEntity())
            }
        }
    }

    suspend fun deleteCashboxTx(txId: String) {
        dao.deleteCashboxTxAndAutoFx(txId)
    }

    // --- Trash Bin Restore & Delete ---
    suspend fun restoreFromTrash(trashId: String): Result<String> {
        val item = dao.getAllTrash().find { it.id == trashId }?.toDomain()
            ?: return Result.failure(IllegalArgumentException("العنصر غير موجود في السلة"))

        return when (item.entityType) {
            TrashEntityType.FOLDER -> {
                val folder = JsonMappers.jsonToFolder(JSONObject(item.payloadJson))
                dao.upsertFolder(folder.toEntity())
                dao.deleteTrashById(trashId)
                Result.success("تمت استعادة المجلد: ${folder.name}")
            }
            TrashEntityType.ACCOUNT -> {
                val acc = JsonMappers.jsonToAccount(JSONObject(item.payloadJson))
                val parentExists = dao.getAllFolders().any { it.id == acc.folderId }
                if (!parentExists) {
                    return Result.failure(IllegalStateException("لا يمكن الاستعادة لأن المجلد الأب غير موجود، استعد المجلد أولاً"))
                }
                dao.upsertAccount(acc.toEntity())
                dao.deleteTrashById(trashId)
                Result.success("تمت استعادة الحساب: ${acc.name}")
            }
            TrashEntityType.VOUCHER -> {
                val v = JsonMappers.jsonToVoucher(JSONObject(item.payloadJson))
                val parentExists = dao.getAllAccounts().any { it.id == v.accountId }
                if (!parentExists) {
                    return Result.failure(IllegalStateException("لا يمكن الاستعادة لأن الحساب الأب غير موجود، استعد الحساب أولاً"))
                }
                dao.upsertVoucher(v.toEntity())
                dao.deleteTrashById(trashId)
                Result.success("تمت استعادة السند")
            }
            TrashEntityType.INVOICE -> {
                val inv = JsonMappers.jsonToInvoice(JSONObject(item.payloadJson))
                val parentExists = dao.getAllFolders().any { it.id == inv.folderId }
                if (!parentExists) {
                    return Result.failure(IllegalStateException("لا يمكن الاستعادة لأن المجلد الأب غير موجود"))
                }
                dao.upsertInvoice(inv.toEntity())
                rebuildWeeklyFiltersForFolder(inv.folderId)
                dao.deleteTrashById(trashId)
                Result.success("تمت استعادة الفاتورة")
            }
            else -> {
                dao.deleteTrashById(trashId)
                Result.success("تمت الإزالة")
            }
        }
    }

    suspend fun permanentlyDeleteTrashItem(trashId: String) = dao.deleteTrashById(trashId)
    suspend fun emptyTrash() = dao.clearTrash()

    // --- Settings ---
    suspend fun saveSettings(settings: AppSettingsModel) = dao.upsertSettings(settings.toEntity())

    // --- Unified JSON Backup & Restore (smart-admin-unified-backup v2) ---
    suspend fun exportUnifiedBackupJson(): String {
        val root = JSONObject()
        root.put("format", "smart-admin-unified-backup")
        root.put("version", 2)
        root.put("createdAt", AccountingEngine.formatDateTime(System.currentTimeMillis()))

        val storage = JSONObject()
        storage.put("currencies", JSONArray().apply {
            dao.getAllCurrencies().forEach { c ->
                put(JSONObject().apply {
                    put("code", c.code); put("name", c.name); put("symbol", c.symbol)
                    put("subUnit", c.subUnit); put("sellRate", c.sellRate); put("buyRate", c.buyRate)
                    put("isDefault", c.isDefault)
                })
            }
        })
        storage.put("folders", JSONArray().apply {
            dao.getAllFolders().forEach { put(JsonMappers.folderToJson(it.toDomain())) }
        })
        storage.put("accounts", JSONArray().apply {
            dao.getAllAccounts().forEach { put(JsonMappers.accountToJson(it.toDomain())) }
        })
        storage.put("vouchers", JSONArray().apply {
            dao.getAllVouchers().forEach { put(JsonMappers.voucherToJson(it.toDomain())) }
        })
        storage.put("invoices", JSONArray().apply {
            dao.getAllInvoices().forEach { put(JsonMappers.invoiceToJson(it.toDomain())) }
        })
        storage.put("weeklyFilters", JSONArray().apply {
            dao.getAllWeeklyFilters().forEach { wf ->
                put(JSONObject().apply {
                    put("id", wf.id); put("folderId", wf.folderId); put("name", wf.name)
                    put("startDateMillis", wf.startDateMillis); put("endDateMillis", wf.endDateMillis)
                    put("rowsJson", wf.rowsJson); put("createdAt", wf.createdAt)
                })
            }
        })
        storage.put("purchaseWeeks", JSONArray().apply {
            dao.getAllPurchaseWeeks().forEach { pw ->
                put(JSONObject().apply {
                    put("id", pw.id); put("weekLabel", pw.weekLabel); put("dateLabel", pw.dateLabel)
                    put("purchaseAmount", pw.purchaseAmount); put("expenseAmount", pw.expenseAmount)
                    put("weeklySalesAmount", pw.weeklySalesAmount); put("sellerSharePercent", pw.sellerSharePercent)
                    put("notes", pw.notes); put("createdAt", pw.createdAt)
                })
            }
        })
        storage.put("cashboxes", JSONArray().apply {
            dao.getAllCashboxes().forEach { cb ->
                put(JSONObject().apply {
                    put("id", cb.id); put("name", cb.name); put("currencyCode", cb.currencyCode)
                    put("notes", cb.notes); put("createdAt", cb.createdAt)
                })
            }
        })
        storage.put("cashboxTxs", JSONArray().apply {
            dao.getAllCashboxTxs().forEach { ctx ->
                put(JSONObject().apply {
                    put("id", ctx.id); put("cashboxId", ctx.cashboxId); put("targetCashboxId", ctx.targetCashboxId ?: "")
                    put("txType", ctx.txType); put("amount", ctx.amount); put("currencyCode", ctx.currencyCode)
                    put("buyRate", ctx.buyRate); put("sellRate", ctx.sellRate); put("commission", ctx.commission)
                    put("note", ctx.note); put("isAutoFx", ctx.isAutoFx); put("sourceTxId", ctx.sourceTxId ?: "")
                    put("timestamp", ctx.timestamp)
                })
            }
        })

        root.put("storage", storage)
        return root.toString(2)
    }

    suspend fun restoreUnifiedBackupJson(rawJson: String): Result<String> {
        return try {
            val root = JSONObject(rawJson)
            if (root.optString("format") != "smart-admin-unified-backup") {
                return Result.failure(IllegalArgumentException("صيغة ملف النسخة الاحتياطية غير مدعومة"))
            }
            val storage = root.getJSONObject("storage")

            // Step 1: Save safety snapshot before overwriting (Section 14)
            val snapshotDir = File(appContext.filesDir, "exports").apply { mkdirs() }
            File(snapshotDir, "pre_restore_snapshot.json").writeText(exportUnifiedBackupJson())

            // Step 2: Clear & import
            dao.clearVouchers(); dao.clearAccounts(); dao.clearFolders()
            dao.clearInvoices(); dao.clearWeeklyFilters(); dao.clearPurchaseWeeks()
            dao.clearCashboxTxs(); dao.clearCashboxes(); dao.clearCurrencies()

            storage.optJSONArray("currencies")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    CurrencyEntity(
                        o.getString("code"), o.getString("name"), o.optString("symbol"),
                        o.optString("subUnit"), o.optDouble("sellRate", 1.0),
                        o.optDouble("buyRate", 1.0), o.optBoolean("isDefault", false)
                    )
                }
                dao.upsertCurrencies(list)
            }
            storage.optJSONArray("folders")?.let { arr ->
                val list = (0 until arr.length()).map { JsonMappers.jsonToFolder(arr.getJSONObject(it)).toEntity() }
                dao.upsertFolders(list)
            }
            storage.optJSONArray("accounts")?.let { arr ->
                val list = (0 until arr.length()).map { JsonMappers.jsonToAccount(arr.getJSONObject(it)).toEntity() }
                dao.upsertAccounts(list)
            }
            storage.optJSONArray("vouchers")?.let { arr ->
                val list = (0 until arr.length()).map { JsonMappers.jsonToVoucher(arr.getJSONObject(it)).toEntity() }
                dao.upsertVouchers(list)
            }
            storage.optJSONArray("invoices")?.let { arr ->
                val list = (0 until arr.length()).map { JsonMappers.jsonToInvoice(arr.getJSONObject(it)).toEntity() }
                dao.upsertInvoices(list)
            }
            storage.optJSONArray("weeklyFilters")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    WeeklyFilterEntity(
                        o.getString("id"), o.getString("folderId"), o.getString("name"),
                        o.getLong("startDateMillis"), o.getLong("endDateMillis"),
                        o.optString("rowsJson", "[]"), o.optLong("createdAt", System.currentTimeMillis())
                    )
                }
                dao.upsertWeeklyFilters(list)
            }
            storage.optJSONArray("purchaseWeeks")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    PurchaseWeekEntity(
                        o.getString("id"), o.getString("weekLabel"), o.getString("dateLabel"),
                        o.optDouble("purchaseAmount", 0.0), o.optDouble("expenseAmount", 0.0),
                        o.optDouble("weeklySalesAmount", 0.0), o.optDouble("sellerSharePercent", 50.0),
                        o.optString("notes"), o.optLong("createdAt", System.currentTimeMillis())
                    )
                }
                dao.upsertPurchaseWeeks(list)
            }
            storage.optJSONArray("cashboxes")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    CashboxEntity(
                        o.getString("id"), o.getString("name"), o.optString("currencyCode", "YER"),
                        o.optString("notes"), o.optLong("createdAt", System.currentTimeMillis())
                    )
                }
                dao.upsertCashboxes(list)
            }
            storage.optJSONArray("cashboxTxs")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    CashboxTxEntity(
                        o.getString("id"), o.getString("cashboxId"),
                        o.optString("targetCashboxId").takeIf { it.isNotBlank() },
                        o.getString("txType"), o.optDouble("amount", 0.0),
                        o.optString("currencyCode", "YER"), o.optDouble("buyRate", 1.0),
                        o.optDouble("sellRate", 1.0), o.optDouble("commission", 0.0),
                        o.optString("note"), o.optBoolean("isAutoFx", false),
                        o.optString("sourceTxId").takeIf { it.isNotBlank() },
                        o.optLong("timestamp", System.currentTimeMillis())
                    )
                }
                dao.upsertCashboxTxs(list)
            }

            Result.success("تمت استعادة النسخة الاحتياطية بنجاح (مع حفظ لقطة أمان مسبقة)")
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("فشل استعادة النسخة: ${e.message}"))
        }
    }
}
