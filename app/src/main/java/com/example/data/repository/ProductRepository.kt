package com.example.data.repository

import com.example.data.local.ProductDao
import com.example.data.model.ProductScan
import kotlinx.coroutines.flow.Flow

class ProductRepository(private val productDao: ProductDao) {
    val allScans: Flow<List<ProductScan>> = productDao.getAllScans()

    suspend fun insert(scan: ProductScan): Long {
        return productDao.insertScan(scan)
    }

    suspend fun deleteById(id: Int) {
        productDao.deleteScanById(id)
    }

    suspend fun clearAll() {
        productDao.clearAllScans()
    }
}
