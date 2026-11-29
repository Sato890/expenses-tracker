package com.example.expensesmanager.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.expensesmanager.R
import com.example.expensesmanager.ui.ScreenHeader
import com.example.expensesmanager.ui.home.ActivityRow
import com.example.expensesmanager.ui.home.HomeState
import com.example.expensesmanager.ui.theme.AppText

@Composable
fun HistoryScreen(state: HomeState, onBack: () -> Unit) {
    val expenses = state.data?.expenses.orEmpty()
    Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        ScreenHeader(stringResource(R.string.history), onBack)
        if (state.isLoading && expenses.isEmpty()) CircularProgressIndicator()
        if (state.loadFailed) Text(stringResource(R.string.group_request_failed), color = AppText)
        if (expenses.isEmpty() && !state.isLoading && !state.loadFailed) {
            Text(stringResource(R.string.no_expenses), color = AppText)
        }
        if (expenses.isNotEmpty()) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(expenses, key = { it.id }) { expense -> ActivityRow(expense) }
            }
        }
    }
}
