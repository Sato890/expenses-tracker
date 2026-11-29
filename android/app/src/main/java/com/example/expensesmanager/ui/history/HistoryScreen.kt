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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
    val expenses = state.data?.expenses.orEmpty()
    val days = expenses.sortedByDescending { it.date }.groupBy { it.date }.entries.toList()
    Column(
        modifier = Modifier.fillMaxSize().padding(start = 24.dp, top = 18.dp, end = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        ScreenHeader(stringResource(R.string.history), onBack)
        state.data?.let { data -> Text(data.groupName, color = AppMuted, fontSize = 14.sp) }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (state.isLoading) item { CircularProgressIndicator() }
            if (state.loadFailed) item { LoadIssue(onRetry) }
            if (expenses.isEmpty() && !state.isLoading && !state.loadFailed) {
                item { Text(stringResource(R.string.no_expenses), color = AppMuted) }
            }
            items(days, key = { it.key }) { day -> DaySection(day.key, day.value, hideAmounts) }
        }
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
