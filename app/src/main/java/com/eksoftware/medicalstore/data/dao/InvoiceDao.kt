package com.eksoftware.medicalstore.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.eksoftware.medicalstore.data.entity.InvoiceEntity
import com.eksoftware.medicalstore.data.entity.InvoiceItemEntity
import com.eksoftware.medicalstore.data.model.InvoiceWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface InvoiceDao {
    @Transaction
    @Query("SELECT * FROM invoices ORDER BY createdAt DESC, id DESC")
    fun observeAllWithItems(): Flow<List<InvoiceWithItems>>

    @Transaction
    @Query("SELECT * FROM invoices WHERE id = :invoiceId LIMIT 1")
    suspend fun getInvoiceWithItemsById(invoiceId: Long): InvoiceWithItems?

    @Transaction
    @Query("SELECT * FROM invoices WHERE id = :invoiceId LIMIT 1")
    fun observeInvoiceWithItemsById(invoiceId: Long): Flow<InvoiceWithItems?>

    @Transaction
    @Query("SELECT * FROM invoices WHERE createdAt BETWEEN :startMillis AND :endMillis ORDER BY createdAt DESC, id DESC")
    suspend fun getInvoicesBetween(startMillis: Long, endMillis: Long): List<InvoiceWithItems>

    @Query("SELECT COUNT(*) FROM invoices")
    suspend fun getInvoiceCount(): Int

    @Query("SELECT COALESCE(MAX(id), 0) FROM invoices")
    suspend fun getMaxInvoiceId(): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInvoice(invoice: InvoiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertItems(items: List<InvoiceItemEntity>)

    @Delete
    suspend fun deleteInvoice(invoice: InvoiceEntity)
}
