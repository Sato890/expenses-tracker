package com.example.expensesmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.expensesmanager.ui.AppNavigation
import com.example.expensesmanager.ui.theme.ExpensesManagerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val healthModel = ViewModelProvider(this)[HealthViewModel::class.java]
        enableEdgeToEdge()
        setContent {
            ExpensesManagerTheme {
                AppNavigation(healthModel)
            }
        }
    }
}
