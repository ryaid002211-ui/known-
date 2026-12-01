package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {
    // Currencies
    @Query("SELECT * FROM currencies ORDER BY isDefault DESC, code ASC")
    fun observeCurrencies(): Flow<List<CurrencyEntity>>

    @Query("SELECT * FROM currencies")
    suspend fun getAllCurrencies(): List<CurrencyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCurrency(item: CurrencyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCurrencies(items: List<CurrencyEntity>)

    @Query("DELETE FROM currencies WHERE code = :code")
    suspend fun deleteCurrency(code: String)

    // Folders
    @Query("SELECT * FROM folders ORDER BY sortOrder ASC, createdAt DESC")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders")
    suspend fun getAllFolders(): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(item: FolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolders(items: List<FolderEntity>)

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteFolderById(id: String)

    // Accounts
    @Query("SELECT * FROM accounts ORDER BY createdAt DESC")
    fun observeAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts")
    suspend fun getAllAccounts(): List<AccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(item: AccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccounts(items: List<AccountEntity>)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteAccountById(id: String)

    @Query("DELETE FROM accounts WHERE folderId = :folderId")
    suspend fun deleteAccountsByFolder(folderId: String)

    // Vouchers
    @Query("SELECT * FROM vouchers ORDER BY timestamp DESC")
    fun observeVouchers(): Flow<List<VoucherEntity>>

    @Query("SELECT * FROM vouchers")
    suspend fun getAllVouchers(): List<VoucherEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVoucher(item: VoucherEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVouchers(items: List<VoucherEntity>)

    @Query("DELETE FROM vouchers WHERE id = :id")
    suspend fun deleteVoucherById(id: String)

    @Query("DELETE FROM vouchers WHERE accountId = :accountId")
    suspend fun deleteVouchersByAccount(accountId: String)

    // Daily Invoices
    @Query("SELECT * FROM daily_invoices ORDER BY dateMillis DESC, updatedAt DESC")
    fun observeInvoices(): Flow<List<DailyInvoiceEntity>>

    @Query("SELECT * FROM daily_invoices")
    suspend fun getAllInvoices(): List<DailyInvoiceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvoice(item: DailyInvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvoices(items: List<DailyInvoiceEntity>)

    @Query("DELETE FROM daily_invoices WHERE id = :id")
    suspend fun deleteInvoiceById(id: String)

    // Weekly Filters
    @Query("SELECT * FROM weekly_filters ORDER BY startDateMillis DESC")
    fun observeWeeklyFilters(): Flow<List<WeeklyFilterEntity>>

    @Query("SELECT * FROM weekly_filters")
    suspend fun getAllWeeklyFilters(): List<WeeklyFilterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeeklyFilter(item: WeeklyFilterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeeklyFilters(items: List<WeeklyFilterEntity>)

    @Query("DELETE FROM weekly_filters WHERE id = :id")
    suspend fun deleteWeeklyFilterById(id: String)

    // Purchase Weeks
    @Query("SELECT * FROM purchase_weeks ORDER BY createdAt DESC")
    fun observePurchaseWeeks(): Flow<List<PurchaseWeekEntity>>

    @Query("SELECT * FROM purchase_weeks")
    suspend fun getAllPurchaseWeeks(): List<PurchaseWeekEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPurchaseWeek(item: PurchaseWeekEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPurchaseWeeks(items: List<PurchaseWeekEntity>)

    @Query("DELETE FROM purchase_weeks WHERE id = :id")
    suspend fun deletePurchaseWeekById(id: String)

    // Cashboxes
    @Query("SELECT * FROM cashboxes ORDER BY createdAt DESC")
    fun observeCashboxes(): Flow<List<CashboxEntity>>

    @Query("SELECT * FROM cashboxes")
    suspend fun getAllCashboxes(): List<CashboxEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCashbox(item: CashboxEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCashboxes(items: List<CashboxEntity>)

    @Query("DELETE FROM cashboxes WHERE id = :id")
    suspend fun deleteCashboxById(id: String)

    // Cashbox Transactions
    @Query("SELECT * FROM cashbox_txs ORDER BY timestamp DESC")
    fun observeCashboxTxs(): Flow<List<CashboxTxEntity>>

    @Query("SELECT * FROM cashbox_txs")
    suspend fun getAllCashboxTxs(): List<CashboxTxEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCashboxTx(item: CashboxTxEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCashboxTxs(items: List<CashboxTxEntity>)

    @Query("DELETE FROM cashbox_txs WHERE id = :id OR sourceTxId = :id")
    suspend fun deleteCashboxTxAndAutoFx(id: String)

    // Trash
    @Query("SELECT * FROM trash_items ORDER BY deletedAt DESC")
    fun observeTrash(): Flow<List<TrashItemEntity>>

    @Query("SELECT * FROM trash_items")
    suspend fun getAllTrash(): List<TrashItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrash(item: TrashItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrashItems(items: List<TrashItemEntity>)

    @Query("DELETE FROM trash_items WHERE id = :id")
    suspend fun deleteTrashById(id: String)

    @Query("DELETE FROM trash_items")
    suspend fun clearTrash()

    // Settings
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getSettings(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(item: AppSettingsEntity)

    // Full Wipe for Backup Restore
    @Query("DELETE FROM currencies")
    suspend fun clearCurrencies()
    @Query("DELETE FROM folders")
    suspend fun clearFolders()
    @Query("DELETE FROM accounts")
    suspend fun clearAccounts()
    @Query("DELETE FROM vouchers")
    suspend fun clearVouchers()
    @Query("DELETE FROM daily_invoices")
    suspend fun clearInvoices()
    @Query("DELETE FROM weekly_filters")
    suspend fun clearWeeklyFilters()
    @Query("DELETE FROM purchase_weeks")
    suspend fun clearPurchaseWeeks()
    @Query("DELETE FROM cashboxes")
    suspend fun clearCashboxes()
    @Query("DELETE FROM cashbox_txs")
    suspend fun clearCashboxTxs()
}
