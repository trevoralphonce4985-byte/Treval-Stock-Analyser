package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.data.StockDatabase
import com.example.data.StockRepository
import com.example.ui.StockAppNavigation
import com.example.ui.StockViewModel
import com.example.ui.StockViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize Room DB & Repository
        val database = StockDatabase.getDatabase(applicationContext)
        val repository = StockRepository(database.stockDao())
        
        // Initialize ViewModel using Factory
        val viewModel: StockViewModel by viewModels {
            StockViewModelFactory(repository)
        }
        
        // Load target price thresholds from SharedPreferences
        viewModel.loadThresholds(applicationContext)

        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    StockAppNavigation(
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
