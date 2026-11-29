package com.example.expensesmanager.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.expensesmanager.HealthViewModel
import com.example.expensesmanager.data.GroupRepository
import com.example.expensesmanager.data.SampleGroupRepository
import com.example.expensesmanager.ui.add.AddExpenseScreen
import com.example.expensesmanager.ui.add.AddExpenseViewModel
import com.example.expensesmanager.ui.history.HistoryScreen
import com.example.expensesmanager.ui.home.HomeScreen
import com.example.expensesmanager.ui.home.HomeViewModel
import com.example.expensesmanager.ui.theme.AppBackground
import kotlinx.serialization.Serializable

@Serializable
private data class Home(val groupId: String) : NavKey

@Serializable
private data class Add(val groupId: String) : NavKey

@Serializable
private data class History(val groupId: String) : NavKey

@Composable
fun AppNavigation(healthModel: HealthViewModel) {
    val backStack = rememberNavBackStack(Home(SampleGroupRepository.SAMPLE_GROUP_ID))
    val groups = androidx.compose.runtime.remember { SampleGroupRepository() }
    val sample = androidx.compose.runtime.remember { SampleGroupRepository.sampleOverview() }

    Surface(modifier = Modifier.fillMaxSize(), color = AppBackground) {
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            modifier = Modifier.safeDrawingPadding(),
            entryProvider = entryProvider {
                entry<Home> { key ->
                    val model: HomeViewModel = viewModel(factory = HomeFactory(key.groupId, groups))
                    val state by model.state.collectAsStateWithLifecycle()
                    HomeScreen(
                        state = state,
                        healthState = healthModel.state,
                        onRetry = model::refreshGroup,
                        onHealthRetry = healthModel::refreshHealthStatus,
                        onAddExpense = { backStack.add(Add(key.groupId)) },
                        onSeeAll = { backStack.add(History(key.groupId)) },
                    )
                }
                entry<Add> {
                    val model: AddExpenseViewModel = viewModel()
                    model.initialize(sample.memberNames)
                    val state by model.state.collectAsStateWithLifecycle()
                    AddExpenseScreen(
                        state = state,
                        members = sample.memberNames,
                        categories = sample.expenses.map { it.categoryName }.distinct(),
                        onAction = model::onAction,
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                entry<History> { key ->
                    val model: HomeViewModel = viewModel(factory = HomeFactory(key.groupId, groups))
                    val state by model.state.collectAsStateWithLifecycle()
                    HistoryScreen(
                        state = state,
                        onBack = { backStack.removeLastOrNull() },
                        onRetry = model::refreshGroup,
                    )
                }
            },
        )
    }
}

private class HomeFactory(private val id: String, private val groups: GroupRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass == HomeViewModel::class.java)
        @Suppress("UNCHECKED_CAST")
        return HomeViewModel(id, groups) as T
    }
}
