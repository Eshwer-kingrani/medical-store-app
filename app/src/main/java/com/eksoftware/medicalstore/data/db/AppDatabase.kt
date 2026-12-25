package com.eksoftware.medicalstore.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun medicineDao(): MedicineDao
    abstract fun invoiceDao(): InvoiceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "medical_store_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
