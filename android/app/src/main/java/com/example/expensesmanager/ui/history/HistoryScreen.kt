package com.example.expensesmanager.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.expensesmanager.R
import com.example.expensesmanager.data.ExpenseSummary
import com.example.expensesmanager.ui.ScreenHeader
import com.example.expensesmanager.ui.displayDate
import com.example.expensesmanager.ui.home.ActivityRow
import com.example.expensesmanager.ui.home.HomeState
import com.example.expensesmanager.ui.theme.AppMuted
import com.example.expensesmanager.ui.theme.AppSurface
import com.example.expensesmanager.ui.theme.AppText

@Composable
fun HistoryScreen(state: HomeState, hideAmounts: Boolean, onBack: () -> Unit, onRetry: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val expenses = filterHistory(state.data?.expenses.orEmpty(), query, hideAmounts)
    val days = expenses.sortedByDescending { it.date }.groupBy { it.date }.entries.toList()
    Column(
        modifier = Modifier.fillMaxSize().padding(start = 24.dp, top = 18.dp, end = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        ScreenHeader(stringResource(R.string.history), onBack)
        state.data?.let { data -> Text(data.groupName, color = AppMuted, fontSize = 14.sp) }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.search_history)) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            overscrollEffect = rememberOverscrollEffect(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (state.isLoading) item { CircularProgressIndicator() }
            if (state.loadFailed) item { LoadIssue(onRetry) }
            if (expenses.isEmpty() && !state.isLoading && !state.loadFailed) {
                item {
                    Text(
                        stringResource(if (query.isBlank()) R.string.no_expenses else R.string.no_search_results),
                        color = AppMuted,
                    )
                }
            }
            items(days, key = { it.key }) { day -> DaySection(day.key, day.value, hideAmounts) }
        }
    }
}

internal fun filterHistory(expenses: List<ExpenseSummary>, query: String, hideAmounts: Boolean): List<ExpenseSummary> {
    val term = query.trim()
    if (term.isEmpty()) return expenses
    return expenses.filter { expense ->
        expense.categoryName.contains(term, ignoreCase = true) ||
            expense.payerName.contains(term, ignoreCase = true) ||
            expense.date.contains(term, ignoreCase = true) ||
            displayDate(expense.date).contains(term, ignoreCase = true) ||
            (!hideAmounts && expense.amount.contains(term, ignoreCase = true))
    }
}

@Composable
private fun DaySection(date: String, expenses: List<ExpenseSummary>, hideAmounts: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(displayDate(date), color = AppMuted, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Column(
            modifier = Modifier.fillMaxWidth().background(AppSurface, RoundedCornerShape(16.dp)).padding(14.dp),
        ) {
            expenses.forEach { expense -> ActivityRow(expense, hideAmounts) }
        }
    }
}

@Composable
private fun LoadIssue(onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.history_request_failed), color = AppText)
        Button(onClick = onRetry) { Text(stringResource(R.string.health_retry)) }
    }
}
