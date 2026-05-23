package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.ProductScan
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM product_scans ORDER BY timestamp DESC")
    fun getAllScans(): Flow<List<ProductScan>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScan(scan: ProductScan): Long

    @Query("DELETE FROM product_scans WHERE id = :id")
    suspend fun deleteScanById(id: Int)

    @Query("DELETE FROM product_scans")
    suspend fun clearAllScans()
}
