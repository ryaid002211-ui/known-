package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "currencies")
data class CurrencyEntity(
    @PrimaryKey val code: String,
    val name: String,
    val symbol: String,
    val subUnit: String,
    val sellRate: Double,
    val buyRate: Double,
    val isDefault: Boolean
)

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val note: String,
    val imageUri: String?,
    val sortOrder: Int,
    val kind: String,
    val createdAt: Long
)

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val folderId: String,
    val name: String,
    val phone: String,
    val limitEnabled: Boolean,
    val limitAmount: Double,
    val sendMethod: String,
    val sendMode: String,
    val isPrivate: Boolean,
    val createdAt: Long
)

@Entity(tableName = "vouchers")
data class VoucherEntity(
    @PrimaryKey val id: String,
    val accountId: String,
    val type: String,
    val amount: Double,
    val currencyCode: String,
    val note: String,
    val imageUri: String?,
    val timestamp: Long,
    val linkedGroupId: String?,
    val isAutoFx: Boolean
)

@Entity(tableName = "daily_invoices")
data class DailyInvoiceEntity(
    @PrimaryKey val id: String,
    val folderId: String,
    val weeklyFilterId: String?,
    val dateMillis: Long,
    val dateLabel: String,
    val sellerName: String,
    val tableNumber: String,
    val weekLocation: String,
    val enteredQty: Double,
    val salesColumnsCount: Int,
    val photoUri: String?,
    val salesRowsJson: String,
    val debtRowsJson: String,
    val outQtyRowsJson: String,
    val receivedRowsJson: String,
    val outCashRowsJson: String,
    val withdrawRowsJson: String,
    val weeklyRowsJson: String,
    val currencyRowsJson: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "weekly_filters")
data class WeeklyFilterEntity(
    @PrimaryKey val id: String,
    val folderId: String,
    val name: String,
    val startDateMillis: Long,
    val endDateMillis: Long,
    val rowsJson: String,
    val createdAt: Long
)

@Entity(tableName = "purchase_weeks")
data class PurchaseWeekEntity(
    @PrimaryKey val id: String,
    val weekLabel: String,
    val dateLabel: String,
    val purchaseAmount: Double,
    val expenseAmount: Double,
    val weeklySalesAmount: Double,
    val sellerSharePercent: Double,
    val notes: String,
    val createdAt: Long
)

@Entity(tableName = "cashboxes")
data class CashboxEntity(
    @PrimaryKey val id: String,
    val name: String,
    val currencyCode: String,
    val notes: String,
    val createdAt: Long
)

@Entity(tableName = "cashbox_txs")
data class CashboxTxEntity(
    @PrimaryKey val id: String,
    val cashboxId: String,
    val targetCashboxId: String?,
    val txType: String,
    val amount: Double,
    val currencyCode: String,
    val buyRate: Double,
    val sellRate: Double,
    val commission: Double,
    val note: String,
    val isAutoFx: Boolean,
    val sourceTxId: String?,
    val timestamp: Long
)

@Entity(tableName = "trash_items")
data class TrashItemEntity(
    @PrimaryKey val id: String,
    val entityType: String,
    val title: String,
    val parentId: String?,
    val payloadJson: String,
    val deletedAt: Long
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val companyName: String,
    val headerSubtitle: String,
    val specialty: String,
    val themeMode: String,
    val fontScale: Float,
    val paperSize: String,
    val printColor: String,
    val showBalanceInPrint: Boolean,
    val signatureText: String,
    val defaultSendMethod: String,
    val defaultSendMode: String,
    val appPinEnabled: Boolean,
    val appPinCode: String,
    val autoBackupEnabled: Boolean,
    val lastAutoBackupAt: Long
)
