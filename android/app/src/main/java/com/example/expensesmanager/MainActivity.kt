package com.example.expensesmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensesmanager.data.GroupRepository
import com.example.expensesmanager.data.SampleGroupRepository
import com.example.expensesmanager.ui.home.HomeScreen
import com.example.expensesmanager.ui.home.HomeViewModel
import com.example.expensesmanager.ui.theme.AppBackground
import com.example.expensesmanager.ui.theme.ExpensesManagerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val healthModel = ViewModelProvider(this)[HealthViewModel::class.java]
        val homeModel = ViewModelProvider(
            this,
            HomeViewModelFactory(SampleGroupRepository()),
        )[HomeViewModel::class.java]
        enableEdgeToEdge()
        setContent {
            val homeState by homeModel.state.collectAsStateWithLifecycle()
            ExpensesManagerTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = AppBackground) {
                    HomeScreen(
                        state = homeState,
                        healthState = healthModel.state,
                        onRetry = homeModel::refreshGroup,
                        onHealthRetry = healthModel::refreshHealthStatus,
                        modifier = Modifier.safeDrawingPadding(),
                    )
                }
            }
        }
    }
}

private class HomeViewModelFactory(private val groups: GroupRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass == HomeViewModel::class.java)
        @Suppress("UNCHECKED_CAST")
        return HomeViewModel(SampleGroupRepository.SAMPLE_GROUP_ID, groups) as T
    }
}
