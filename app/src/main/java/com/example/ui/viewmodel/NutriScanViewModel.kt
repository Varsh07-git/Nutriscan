package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.api.GeminiClient
import com.example.data.local.AppDatabase
import com.example.data.model.ProductScan
import com.example.data.repository.ProductRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NutriScanViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ProductRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = ProductRepository(database.productDao())
    }

    // User settings
    private val _selectedGoal = MutableStateFlow("general health")
    val selectedGoal: StateFlow<String> = _selectedGoal.asStateFlow()

    // Scanning States
    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    private val _analysisError = MutableStateFlow<String?>(null)
    val analysisError: StateFlow<String?> = _analysisError.asStateFlow()

    private val _currentScan = MutableStateFlow<ProductScan?>(null)
    val currentScan: StateFlow<ProductScan?> = _currentScan.asStateFlow()

    // History Scans
    val historyScans: StateFlow<List<ProductScan>> = repository.allScans
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun setSelectedGoal(goal: String) {
        _selectedGoal.value = goal
    }

    fun setViewingScan(scan: ProductScan?) {
        _currentScan.value = scan
        _analysisError.value = null
    }

    fun clearActiveScan() {
        _currentScan.value = null
        _analysisError.value = null
    }

    // Trigger analysis with Gemini API
    fun analyzeFoodProduct(query: String?, bitmap: Bitmap?) {
        viewModelScope.launch {
            _isAnalyzing.value = true
            _analysisError.value = null
            _currentScan.value = null
            try {
                val goal = _selectedGoal.value
                val result = GeminiClient.analyzeProduct(query, bitmap, goal)
                
                // Save to Room database history
                val insertedId = repository.insert(result)
                val persistedResult = result.copy(id = insertedId.toInt())
                
                _currentScan.value = persistedResult
            } catch (e: Exception) {
                _analysisError.value = e.localizedMessage ?: "Failed to process product scan. Check connection."
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    // Delete a scan
    fun deleteScan(id: Int) {
        viewModelScope.launch {
            repository.deleteById(id)
            if (_currentScan.value?.id == id) {
                _currentScan.value = null
            }
        }
    }

    // Clear all history
    fun clearHistory() {
        viewModelScope.launch {
            repository.clearAll()
            _currentScan.value = null
        }
    }

    companion object {
        fun provideFactory(application: Application): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(NutriScanViewModel::class.java)) {
                        @Suppress("UNCHECKED_CAST")
                        return NutriScanViewModel(application) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class")
                }
            }
        }
    }
}
