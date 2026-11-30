package com.example.expensesmanager.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.expensesmanager.HealthViewModel
import com.example.expensesmanager.ui.add.AddExpenseScreen
import com.example.expensesmanager.ui.add.AddExpenseViewModel
import com.example.expensesmanager.ui.history.HistoryScreen
import com.example.expensesmanager.ui.home.HomeScreen
import com.example.expensesmanager.ui.theme.AppBackground
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
private data object Home : NavKey

@Serializable
private data object Add : NavKey

@Serializable
private data object History : NavKey

@Composable
@Suppress("LongMethod")
fun AppNavigation(healthModel: HealthViewModel, appModel: AppViewModel) {
    val backStack = rememberNavBackStack(Home)
    val session by appModel.session.collectAsStateWithLifecycle()
    val home by appModel.home.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(session.saveStatus) {
        if (session.saveStatus == SaveStatus.Confirmed || session.saveStatus == SaveStatus.ReloadFailed) {
            if (backStack.lastOrNull() == Add) backStack.removeLastOrNull()
            if (session.saveStatus == SaveStatus.Confirmed) {
                scope.launch {
                    snackbar.showSnackbar("Successfully added")
                    if (appModel.session.value.saveStatus == SaveStatus.Confirmed) appModel.dismissSaveStatus()
                }
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = AppBackground) {
        Box {
            NavDisplay(
                backStack = backStack,
                onBack = { backStack.removeLastOrNull() },
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                modifier = Modifier.safeDrawingPadding(),
                entryProvider = entryProvider {
                    entry<Home> {
                        HomeScreen(
                            state = home,
                            session = session,
                            healthState = healthModel.state,
                            onRetry = appModel::refreshGroup,
                            onGroupsRetry = appModel::loadGroups,
                            onHealthRetry = healthModel::refreshHealthStatus,
                            onSelectGroup = appModel::selectGroup,
                            onCreateGroup = appModel::createGroup,
                            onCheckHistory = appModel::checkHistory,
                            onDismissSaveStatus = appModel::dismissSaveStatus,
                            onTogglePrivacy = appModel::togglePrivacy,
                            onAddExpense = { backStack.add(Add) },
                            onSeeAll = { backStack.add(History) },
                        )
                    }
                    entry<Add> {
                        val data = home.data
                        val model: AddExpenseViewModel = viewModel()
                        if (data == null || session.memberId == null) {
                            Text("No local participant is available in this group.")
                        } else {
                            model.initialize(data.members.map { it.id }, session.memberId!!)
                            val state by model.state.collectAsStateWithLifecycle()
                            AddExpenseScreen(
                                state = state,
                                members = data.members,
                                categories = data.categories,
                                saveStatus = session.saveStatus,
                                saveMessage = session.saveMessage,
                                onAction = model::onAction,
                                onSave = { model.submit(appModel::save) },
                                onBack = { backStack.removeLastOrNull() },
                            )
                        }
                    }
                    entry<History> {
                        HistoryScreen(
                            state = home,
                            hideAmounts = session.hideAmounts,
                            onBack = { backStack.removeLastOrNull() },
                            onRetry = appModel::refreshGroup,
                        )
                    }
                },
            )
            SnackbarHost(
                hostState = snackbar,
                modifier = Modifier.align(Alignment.BottomCenter).padding(start = 24.dp, end = 24.dp, bottom = 72.dp),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(14.dp),
                    containerColor = Color(0xFF25272D),
                    contentColor = Color.White,
                )
            }
        }
    }
}
