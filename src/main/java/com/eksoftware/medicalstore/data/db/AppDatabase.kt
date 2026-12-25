package com.eksoftware.medicalstore.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.eksoftware.medicalstore.data.dao.InvoiceDao
import com.eksoftware.medicalstore.data.dao.MedicineDao
import com.eksoftware.medicalstore.data.entity.InvoiceEntity
import com.eksoftware.medicalstore.data.entity.InvoiceItemEntity
import com.eksoftware.medicalstore.data.entity.MedicineEntity

@Database(
    entities = [
        MedicineEntity::class,
        InvoiceEntity::class,
        InvoiceItemEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun medicineDao(): MedicineDao
    abstract fun invoiceDao(): InvoiceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE medicines ADD COLUMN purchaseDiscountPercent REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE invoice_items ADD COLUMN purchaseDiscountPercent REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE invoice_items ADD COLUMN pricePerBoxAfterDiscount REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    """
                    UPDATE invoice_items
                    SET pricePerBoxAfterDiscount = CASE
                        WHEN quantityBoxes > 0 THEN afterDiscountAmount / quantityBoxes
                        ELSE sellingPricePerBox
                    END
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "medical_store_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
