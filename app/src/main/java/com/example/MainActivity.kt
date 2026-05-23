package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.CameraScanScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.NutriScanViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Supports full edge-to-edge draw behind status/navigation bars safely
        enableEdgeToEdge()

        // Create the centralized ViewModel using our customized Application Factory
        val viewModel = ViewModelProvider(
            this,
            NutriScanViewModel.provideFactory(application)
        )[NutriScanViewModel::class.java]

        setContent {
            MyApplicationTheme {
                val navController = rememberNavController()
                
                // Observe states from ViewModel reactively
                val selectedGoal by viewModel.selectedGoal.collectAsState()
                val historyScans by viewModel.historyScans.collectAsState()
                val isAnalyzing by viewModel.isAnalyzing.collectAsState()
                val analysisError by viewModel.analysisError.collectAsState()
                val currentScan by viewModel.currentScan.collectAsState()

                // Automatically transition to 'result' screen when a food scan completes successfully
                LaunchedEffect(currentScan) {
                    if (currentScan != null) {
                        navController.navigate("result")
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = "home",
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Home Dashboard Screen
                    composable("home") {
                        HomeScreen(
                            selectedGoal = selectedGoal,
                            historyScans = historyScans,
                            isAnalyzing = isAnalyzing,
                            analysisError = analysisError,
                            onGoalSelected = { goal -> viewModel.setSelectedGoal(goal) },
                            onNavigateToScan = { navController.navigate("camera") },
                            onSubmitTextQuery = { foodName -> 
                                viewModel.analyzeFoodProduct(foodName, null)
                            },
                            onViewScanDetail = { scan ->
                                viewModel.setViewingScan(scan)
                            },
                            onDeleteScan = { id -> viewModel.deleteScan(id) },
                            onClearAllHistory = { viewModel.clearHistory() }
                        )
                    }

                    // Camera/Barcode Scan Live Screen
                    composable("camera") {
                        CameraScanScreen(
                            onScanCaptured = { bitmap ->
                                navController.popBackStack()
                                viewModel.analyzeFoodProduct(null, bitmap)
                            },
                            onSimulateScan = { simulatedQueryKey ->
                                navController.popBackStack()
                                viewModel.analyzeFoodProduct(simulatedQueryKey, null)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // Food Nutritional Analysis detailed Results Screen
                    composable("result") {
                        currentScan?.let { scan ->
                            ResultScreen(
                                scan = scan,
                                onBack = {
                                    viewModel.clearActiveScan()
                                    navController.popBackStack("home", false)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
