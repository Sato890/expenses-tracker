package com.example.expensesmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.expensesmanager.data.HttpGroupRepository
import com.example.expensesmanager.ui.AppNavigation
import com.example.expensesmanager.ui.AppViewModel
import com.example.expensesmanager.ui.theme.ExpensesManagerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val healthModel = ViewModelProvider(this)[HealthViewModel::class.java]
        val appModel = ViewModelProvider(
            this,
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass == AppViewModel::class.java)
                    @Suppress("UNCHECKED_CAST")
                    return AppViewModel(HttpGroupRepository(), getSharedPreferences("selection", MODE_PRIVATE)) as T
                }
            },
        )[AppViewModel::class.java]
        enableEdgeToEdge()
        setContent {
            ExpensesManagerTheme {
                AppNavigation(healthModel, appModel)
            }
        }
    }
}
