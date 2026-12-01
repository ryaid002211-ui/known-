package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CurrencyEntity::class,
        FolderEntity::class,
        AccountEntity::class,
        VoucherEntity::class,
        DailyInvoiceEntity::class,
        WeeklyFilterEntity::class,
        PurchaseWeekEntity::class,
        CashboxEntity::class,
        CashboxTxEntity::class,
        TrashItemEntity::class,
        AppSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ledgerDao(): LedgerDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "al_idari_pro.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
