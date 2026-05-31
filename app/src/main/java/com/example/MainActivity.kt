package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.data.AppDatabase
import com.example.data.InvoiceRepository
import com.example.ui.AppContent
import com.example.ui.InvoiceViewModel
import com.example.ui.InvoiceViewModelFactory
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize offline data layer components
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = InvoiceRepository(database)
        val factory = InvoiceViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, factory)[InvoiceViewModel::class.java]

        enableEdgeToEdge()

        // Observe custom alerts/toasts from the ViewModel inside lifecycle coroutines
        lifecycleScope.launch {
            viewModel.toastMessage.collect { message ->
                Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
            }
        }

        setContent {
            // Establish intuitive user-controlled theme modes
            val systemDarkTheme = isSystemInDarkTheme()
            var isDarkMode by remember { mutableStateOf(systemDarkTheme) }

            MyApplicationTheme(darkTheme = isDarkMode) {
                AppContent(
                    viewModel = viewModel,
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = { isDarkMode = !isDarkMode }
                )
            }
        }
    }
}
