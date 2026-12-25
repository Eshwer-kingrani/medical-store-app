package com.eksoftware.medicalstore.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.eksoftware.medicalstore.data.entity.MedicineEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicineDao {
    @Query("SELECT * FROM medicines ORDER BY serialNo ASC")
    fun observeAll(): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicines ORDER BY serialNo ASC")
    suspend fun getAll(): List<MedicineEntity>

    @Query("SELECT * FROM medicines WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MedicineEntity?

    @Query("SELECT COALESCE(MAX(serialNo), 0) FROM medicines")
    suspend fun getMaxSerialNo(): Int

    @Query(
        """
        SELECT * FROM medicines
        WHERE LOWER(name) LIKE '%' || LOWER(:query) || '%'
           OR LOWER(code) LIKE '%' || LOWER(:query) || '%'
        ORDER BY name ASC
        """
    )
    suspend fun search(query: String): List<MedicineEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(medicine: MedicineEntity): Long

    @Update
    suspend fun update(medicine: MedicineEntity)

    @Delete
    suspend fun delete(medicine: MedicineEntity)

    @Query(
        """
        UPDATE medicines
        SET quantityBoxes = quantityBoxes - :soldQty, updatedAt = :updatedAt
        WHERE id = :medicineId AND quantityBoxes >= :soldQty
        """
    )
    suspend fun deductStock(medicineId: Long, soldQty: Int, updatedAt: Long): Int

    @Query(
        """
        UPDATE medicines
        SET quantityBoxes = quantityBoxes + :qty, updatedAt = :updatedAt
        WHERE id = :medicineId
        """
    )
    suspend fun restoreStock(medicineId: Long, qty: Int, updatedAt: Long)
}
