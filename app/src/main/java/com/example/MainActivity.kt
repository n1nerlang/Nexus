package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppDatabase
import com.example.data.NexusRepository
import com.example.ui.NexusViewModel
import com.example.ui.NexusViewModelFactory
import com.example.ui.screens.MainScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // Initialize Database & Repository Singletons
    val database = AppDatabase.getDatabase(applicationContext)
    val repository = NexusRepository(database.nexusDao)

    // Instantiate State ViewModel via Factory
    val factory = NexusViewModelFactory(application, repository)
    val viewModel : NexusViewModel = ViewModelProvider(this, factory)[NexusViewModel::class.java]

    setContent {
      MyApplicationTheme {
        MainScreen(viewModel = viewModel)
      }
    }
  }
}

