package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.repository.LedgerRepository
import com.example.domain.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class DashboardMetrics(
    val folderCount: Int = 0,
    val accountCount: Int = 0,
    val totalDebtsDefault: Double = 0.0,
    val totalPaysDefault: Double = 0.0,
    val netBalanceDefault: Double = 0.0,
    val defaultCurrencySymbol: String = "ر.ي",
    val defaultCurrencyCode: String = "YER"
)

data class AppUiState(
    val currencies: List<CurrencyItem> = emptyList(),
    val folders: List<FolderModel> = emptyList(),
    val accounts: List<AccountModel> = emptyList(),
    val vouchers: List<VoucherModel> = emptyList(),
    val invoices: List<DailyInvoiceModel> = emptyList(),
    val weeklyFilters: List<WeeklyFilterModel> = emptyList(),
    val purchaseWeeks: List<PurchaseWeekModel> = emptyList(),
    val cashboxes: List<CashboxModel> = emptyList(),
    val cashboxTxs: List<CashboxTxModel> = emptyList(),
    val trashItems: List<TrashItemModel> = emptyList(),
    val settings: AppSettingsModel = AppSettingsModel(),
    val dashboard: DashboardMetrics = DashboardMetrics(),
    val isLoaded: Boolean = false
)

class LedgerViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val repository = LedgerRepository(db.ledgerDao(), application)

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeedData()
        }
    }

    val uiState: StateFlow<AppUiState> = combine(
        repository.currencies,
        repository.folders,
        repository.accounts,
        repository.vouchers,
        repository.invoices,
        repository.weeklyFilters,
        repository.purchaseWeeks,
        repository.cashboxes,
        repository.cashboxTxs,
        repository.trashItems,
        repository.settings
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val currencies = arr[0] as List<CurrencyItem>
        @Suppress("UNCHECKED_CAST")
        val folders = arr[1] as List<FolderModel>
        @Suppress("UNCHECKED_CAST")
        val accounts = arr[2] as List<AccountModel>
        @Suppress("UNCHECKED_CAST")
        val vouchers = arr[3] as List<VoucherModel>
        @Suppress("UNCHECKED_CAST")
        val invoices = arr[4] as List<DailyInvoiceModel>
        @Suppress("UNCHECKED_CAST")
        val weeklyFilters = arr[5] as List<WeeklyFilterModel>
        @Suppress("UNCHECKED_CAST")
        val purchaseWeeks = arr[6] as List<PurchaseWeekModel>
        @Suppress("UNCHECKED_CAST")
        val cashboxes = arr[7] as List<CashboxModel>
        @Suppress("UNCHECKED_CAST")
        val cashboxTxs = arr[8] as List<CashboxTxModel>
        @Suppress("UNCHECKED_CAST")
        val trashItems = arr[9] as List<TrashItemModel>
        val settings = arr[10] as AppSettingsModel

        val defaultCurr = currencies.find { it.isDefault } ?: CurrencyItem("YER", "ريال يمني", "ر.ي")
        val mainAccounts = accounts.filter { !it.isPrivate }
        val mainAccountIds = mainAccounts.map { it.id }.toSet()
        val mainVouchersDefault = vouchers.filter {
            it.accountId in mainAccountIds && it.currencyCode == defaultCurr.code
        }
        val totalDebts = mainVouchersDefault.filter { it.type == VoucherType.DEBT }.sumOf { it.amount }
        val totalPays = mainVouchersDefault.filter { it.type == VoucherType.PAY }.sumOf { it.amount }

        val metrics = DashboardMetrics(
            folderCount = folders.size,
            accountCount = mainAccounts.size,
            totalDebtsDefault = totalDebts,
            totalPaysDefault = totalPays,
            netBalanceDefault = totalDebts - totalPays,
            defaultCurrencySymbol = defaultCurr.symbol,
            defaultCurrencyCode = defaultCurr.code
        )

        AppUiState(
            currencies = currencies,
            folders = folders,
            accounts = accounts,
            vouchers = vouchers,
            invoices = invoices,
            weeklyFilters = weeklyFilters,
            purchaseWeeks = purchaseWeeks,
            cashboxes = cashboxes,
            cashboxTxs = cashboxTxs,
            trashItems = trashItems,
            settings = settings,
            dashboard = metrics,
            isLoaded = true
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppUiState())

    fun unlockWithPin(pin: String): Boolean {
        val correct = uiState.value.settings.appPinCode
        return if (pin == correct) {
            _isUnlocked.value = true
            true
        } else {
            _events.tryEmit("رمز PIN غير صحيح")
            false
        }
    }

    fun lockApp() {
        _isUnlocked.value = false
    }

    // --- Folder Operations ---
    fun saveFolder(name: String, note: String, kind: FolderKind, imageUri: String? = null, existingId: String? = null) {
        if (name.isBlank()) {
            _events.tryEmit("يرجى إدخال اسم المجلد")
            return
        }
        viewModelScope.launch {
            repository.saveFolder(name.trim(), note.trim(), kind, imageUri, existingId)
            _events.tryEmit("تم حفظ المجلد")
        }
    }

    fun deleteFolderToTrash(folderId: String) {
        viewModelScope.launch {
            repository.moveFolderToTrash(folderId)
            _events.tryEmit("تم نقل المجلد إلى سلة المحذوفات")
        }
    }

    // --- Account Operations ---
    fun saveAccount(account: AccountModel) {
        if (account.name.isBlank()) {
            _events.tryEmit("يرجى إدخال اسم الحساب")
            return
        }
        viewModelScope.launch {
            repository.saveAccount(account.copy(name = account.name.trim()))
            _events.tryEmit("تم حفظ الحساب")
        }
    }

    fun deleteAccountToTrash(accountId: String) {
        viewModelScope.launch {
            repository.moveAccountToTrash(accountId)
            _events.tryEmit("تم نقل الحساب إلى سلة المحذوفات")
        }
    }

    // --- Voucher Operations ---
    fun saveVoucher(voucher: VoucherModel) {
        if (voucher.amount <= 0.0) {
            _events.tryEmit("يرجى إدخال مبلغ صحيح أكبر من صفر")
            return
        }
        viewModelScope.launch {
            repository.saveVoucher(voucher)
            _events.tryEmit("تم حفظ السند (${voucher.type.labelAr})")
        }
    }

    fun createDualEntry(
        sourceAccountId: String,
        targetAccountId: String,
        sourceType: VoucherType,
        amount: Double,
        currencyCode: String,
        note: String
    ) {
        if (sourceAccountId == targetAccountId) {
            _events.tryEmit("يجب اختيار حسابين مختلفين للقيد المزدوج")
            return
        }
        if (amount <= 0.0) {
            _events.tryEmit("يرجى إدخال مبلغ صحيح")
            return
        }
        viewModelScope.launch {
            repository.createDualEntryVoucher(sourceAccountId, targetAccountId, sourceType, amount, currencyCode, note)
            _events.tryEmit("تم إنشاء القيد المترابط بين الحسابين")
        }
    }

    fun moveVouchers(ids: Set<String>, targetAccountId: String) {
        viewModelScope.launch {
            repository.moveVouchersToAccount(ids, targetAccountId)
            _events.tryEmit("تم نقل ${ids.size} سند")
        }
    }

    fun copyVouchers(ids: Set<String>, targetAccountId: String) {
        viewModelScope.launch {
            repository.copyVouchersToAccount(ids, targetAccountId)
            _events.tryEmit("تم نسخ ${ids.size} سند")
        }
    }

    fun deleteVouchersToTrash(ids: Set<String>) {
        viewModelScope.launch {
            repository.moveVouchersToTrash(ids)
            _events.tryEmit("تم نقل ${ids.size} سند إلى سلة المحذوفات")
        }
    }

    // --- Invoices & Weekly Filters ---
    fun saveInvoice(invoice: DailyInvoiceModel, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.saveInvoiceWithValidation(invoice)
            result.onSuccess {
                _events.tryEmit("تم حفظ الفاتورة وترحيلها للأسبوع")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "تعذر حفظ الفاتورة")
            }
        }
    }

    fun deleteInvoiceToTrash(invoiceId: String) {
        viewModelScope.launch {
            repository.moveInvoiceToTrash(invoiceId)
            _events.tryEmit("تم نقل الفاتورة إلى السلة وإعادة بناء الأسبوع")
        }
    }

    fun saveWeeklyFilter(filter: WeeklyFilterModel) {
        if (filter.name.isBlank()) {
            _events.tryEmit("يرجى إدخال اسم الفلتر الأسبوعي")
            return
        }
        viewModelScope.launch {
            repository.saveWeeklyFilter(filter)
            _events.tryEmit("تم حفظ الفلتر الأسبوعي")
        }
    }

    fun rebuildWeeklyFilter(folderId: String) {
        viewModelScope.launch {
            repository.rebuildWeeklyFiltersForFolder(folderId)
            _events.tryEmit("تم إعادة بناء جداول الأسبوع من الفواتير")
        }
    }

    fun deleteWeeklyFilter(filterId: String) {
        viewModelScope.launch {
            repository.deleteWeeklyFilter(filterId)
            _events.tryEmit("تم حذف الفلتر الأسبوعي")
        }
    }

    // --- Purchases ---
    fun savePurchaseWeek(week: PurchaseWeekModel) {
        if (week.weekLabel.isBlank()) {
            _events.tryEmit("يرجى إدخال اسم الأسبوع")
            return
        }
        viewModelScope.launch {
            repository.savePurchaseWeek(week)
            _events.tryEmit("تم حفظ أسبوع الشراء وتحديث الأرباح")
        }
    }

    fun deletePurchaseWeek(id: String) {
        viewModelScope.launch {
            repository.deletePurchaseWeek(id)
            _events.tryEmit("تم حذف أسبوع الشراء")
        }
    }

    // --- Cashboxes ---
    fun saveCashbox(cashbox: CashboxModel) {
        if (cashbox.name.isBlank()) {
            _events.tryEmit("يرجى إدخال اسم الصندوق")
            return
        }
        viewModelScope.launch {
            repository.saveCashbox(cashbox)
            _events.tryEmit("تم حفظ الصندوق")
        }
    }

    fun saveCashboxTx(tx: CashboxTxModel) {
        if (tx.amount <= 0.0) {
            _events.tryEmit("يرجى إدخال مبلغ صحيح")
            return
        }
        viewModelScope.launch {
            repository.saveCashboxTx(tx)
            _events.tryEmit("تم تسجيل حركة الصندوق")
        }
    }

    fun deleteCashboxTx(txId: String) {
        viewModelScope.launch {
            repository.deleteCashboxTx(txId)
            _events.tryEmit("تم حذف الحركة")
        }
    }

    // --- Currencies ---
    fun saveCurrency(currency: CurrencyItem) {
        if (currency.code.isBlank() || currency.name.isBlank()) {
            _events.tryEmit("يرجى إدخال رمز واسم العملة")
            return
        }
        viewModelScope.launch {
            repository.saveCurrency(currency.copy(code = currency.code.uppercase().trim()))
            _events.tryEmit("تم حفظ العملة")
        }
    }

    fun deleteCurrency(code: String) {
        viewModelScope.launch {
            repository.deleteCurrency(code)
            _events.tryEmit("تم حذف العملة")
        }
    }

    // --- Trash ---
    fun restoreTrashItem(id: String) {
        viewModelScope.launch {
            val res = repository.restoreFromTrash(id)
            _events.tryEmit(res.getOrElse { it.message ?: "تعذر الاستعادة" })
        }
    }

    fun permanentDeleteTrash(id: String) {
        viewModelScope.launch {
            repository.permanentlyDeleteTrashItem(id)
            _events.tryEmit("تم الحذف النهائي")
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash()
            _events.tryEmit("تم إفراغ سلة المحذوفات")
        }
    }

    // --- Settings & Backup ---
    fun updateSettings(transform: (AppSettingsModel) -> AppSettingsModel) {
        viewModelScope.launch {
            repository.saveSettings(transform(uiState.value.settings))
        }
    }

    suspend fun generateUnifiedBackup(): String = repository.exportUnifiedBackupJson()

    fun restoreBackupJson(rawJson: String) {
        viewModelScope.launch {
            val res = repository.restoreUnifiedBackupJson(rawJson)
            _events.tryEmit(res.getOrElse { it.message ?: "فشل الاستعادة" })
        }
    }
}
