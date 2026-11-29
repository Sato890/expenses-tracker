package com.example.expensesmanager.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.expensesmanager.HealthState
import com.example.expensesmanager.R
import com.example.expensesmanager.data.ExpenseSummary
import com.example.expensesmanager.data.GroupOverview
import com.example.expensesmanager.ui.CategoryIcon
import com.example.expensesmanager.ui.SaveStatus
import com.example.expensesmanager.ui.SessionState
import com.example.expensesmanager.ui.displayEuros
import com.example.expensesmanager.ui.theme.AppBackground
import com.example.expensesmanager.ui.theme.AppCard
import com.example.expensesmanager.ui.theme.AppMuted
import com.example.expensesmanager.ui.theme.AppOwe
import com.example.expensesmanager.ui.theme.AppPrimary
import com.example.expensesmanager.ui.theme.AppReceive
import com.example.expensesmanager.ui.theme.AppSurface
import com.example.expensesmanager.ui.theme.AppText

@Composable
@Suppress("CyclomaticComplexMethod", "ComplexCondition")
fun HomeScreen(
    state: HomeState,
    session: SessionState,
    healthState: HealthState,
    onRetry: () -> Unit,
    onGroupsRetry: () -> Unit,
    onHealthRetry: () -> Unit,
    onSelectGroup: (String) -> Unit,
    onSelectMember: (String) -> Unit,
    onCheckHistory: () -> Unit,
    onDismissSaveStatus: () -> Unit,
    onTogglePrivacy: () -> Unit,
    onAddExpense: () -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(AppBackground)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, top = 18.dp, end = 24.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item { HomeHeader(session.hideAmounts, onTogglePrivacy) }
            if (session.isLoading) item { CircularProgressIndicator() }
            if (session.loadFailed) item { LoadIssue(onGroupsRetry) }
            if (!session.isLoading && !session.loadFailed && session.groups.isEmpty()) {
                item { Text("No groups yet. Create and seed a development group on the server.", color = AppMuted) }
            }
            if (session.groups.isNotEmpty()) {
                item {
                    SelectionMenu(
                        label = "Group",
                        placeholder = "Select group",
                        selected = session.groups.firstOrNull { it.id == session.groupId }?.name,
                        options = session.groups.map { it.id to it.name },
                        onSelect = onSelectGroup,
                    )
                }
            }
            state.data?.let { data ->
                item {
                    SelectionMenu(
                        label = "Viewing as",
                        placeholder = "Select participant",
                        selected = data.members.firstOrNull { it.id == session.memberId }?.name,
                        options = data.members.map { it.id to it.name },
                        onSelect = onSelectMember,
                    )
                }
                if (data.members.isEmpty()) item { Text("This group has no participants yet.", color = AppMuted) }
                item { GroupCard(data, session.hideAmounts) }
                item { RecentActivityCard(data.expenses.take(2), session.hideAmounts, onSeeAll) }
            }
            if (session.saveStatus != SaveStatus.Idle) {
                item {
                    SaveNotice(session, onCheckHistory, onDismissSaveStatus)
                }
            }
            if (state.isLoading) item { CircularProgressIndicator() }
            if (state.loadFailed) item { LoadIssue(onRetry) }
            if (healthState != HealthState.Connected) item { ServerStatus(healthState, onHealthRetry) }
        }
        if (state.data != null && session.memberId != null &&
            session.saveStatus != SaveStatus.Pending && session.saveStatus != SaveStatus.Uncertain
        ) {
            FloatingActionButton(
                onClick = onAddExpense,
                modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
                containerColor = AppPrimary,
                contentColor = AppBackground,
                shape = CircleShape,
            ) { Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_expense)) }
        }
    }
}

@Composable
private fun SelectionMenu(
    label: String,
    placeholder: String,
    selected: String?,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label, color = AppMuted, fontSize = 14.sp)
        TextButton(onClick = { expanded = true }) { Text(selected ?: placeholder) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (id, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = {
                    onSelect(id)
                    expanded = false
                })
            }
        }
    }
}

@Composable
@Suppress("CyclomaticComplexMethod")
private fun SaveNotice(session: SessionState, onCheckHistory: () -> Unit, onDismiss: () -> Unit) {
    val status = session.saveStatus
    val message = session.saveMessage ?: when (status) {
        SaveStatus.Pending -> "Saving expense…"
        SaveStatus.Confirmed -> "Expense saved. History and balances updated."
        SaveStatus.ReloadFailed -> "Expense saved, but the latest history could not load."
        SaveStatus.Uncertain -> "Save outcome unknown. Check history before adding it again."
        SaveStatus.Rejected -> "Expense was not saved."
        SaveStatus.ConnectionFailed -> "Could not connect. Expense was not sent."
        SaveStatus.Idle -> return
    }
    Column {
        Text(message, color = AppText)
        if (status == SaveStatus.Uncertain || status == SaveStatus.ReloadFailed) {
            TextButton(onClick = onCheckHistory) { Text("Check history") }
        }
        if (status != SaveStatus.Pending && (status != SaveStatus.Uncertain || session.historyChecked)) {
            TextButton(onClick = onDismiss) { Text(if (status == SaveStatus.Uncertain) "Done checking" else "Dismiss") }
        }
    }
}

@Composable
private fun HomeHeader(hideAmounts: Boolean, onTogglePrivacy: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier.size(40.dp).background(Color(0xFF2B4260), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("SG", color = AppText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        Text(stringResource(R.string.home_title), color = AppText, fontWeight = FontWeight.Bold, fontSize = 22.sp)
        TextButton(onClick = onTogglePrivacy) { Text(if (hideAmounts) "Show amounts" else "Hide amounts") }
    }
}

@Composable
private fun GroupCard(data: GroupOverview, hideAmounts: Boolean) {
    val balance = data.settlementAmounts.firstOrNull { it.memberId == data.currentMemberId }
        ?.amount?.toBigDecimal()
    val balanceLabel = when (balance?.signum()) {
        1 -> R.string.you_are_owed
        -1 -> R.string.you_owe
        0 -> R.string.all_settled
        else -> R.string.your_balance
    }
    val balanceColor = when (balance?.signum()) {
        1 -> AppReceive
        -1 -> AppOwe
        else -> AppText
    }
    Column(
        modifier = Modifier.fillMaxWidth()
            .background(
                Brush.linearGradient(listOf(Color(0xFF243C5C), Color(0xFF1E314B))),
                RoundedCornerShape(20.dp),
            )
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column {
            Text(data.groupName, color = AppText, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text(data.memberNames.joinToString(), color = AppMuted, fontSize = 14.sp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(balanceLabel), color = AppMuted, fontSize = 14.sp)
            Text(
                if (balance == null) {
                    stringResource(R.string.no_member_selected)
                } else if (hideAmounts) {
                    "••••"
                } else {
                    displayEuros(balance.abs().toPlainString())
                },
                color = balanceColor,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
            )
        }
    }
}

@Composable
private fun RecentActivityCard(expenses: List<ExpenseSummary>, hideAmounts: Boolean, onSeeAll: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.recent_activity_title),
                modifier = Modifier.weight(1f),
                color = AppText,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
            )
            TextButton(onClick = onSeeAll) { Text(stringResource(R.string.see_all)) }
        }
        Column(
            modifier = Modifier.fillMaxWidth().background(AppSurface, RoundedCornerShape(16.dp)).padding(14.dp),
        ) {
            if (expenses.isEmpty()) {
                Text(stringResource(R.string.no_expenses), color = AppMuted)
            } else {
                expenses.forEach { expense -> ActivityRow(expense, hideAmounts) }
            }
        }
    }
}

@Composable
internal fun ActivityRow(expense: ExpenseSummary, hideAmounts: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        Box(
            modifier = Modifier.size(36.dp).background(Color(0xFF2B4260), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) { CategoryIcon(expense.categoryName, modifier = Modifier.size(22.dp)) }
        Column(modifier = Modifier.weight(1f)) {
            Text(expense.categoryName, color = AppText, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(stringResource(R.string.paid_by, expense.payerName), color = AppMuted, fontSize = 14.sp)
        }
        Text(
            if (hideAmounts) "••••" else displayEuros(expense.amount),
            color = AppText,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
        )
    }
}

@Composable
private fun LoadIssue(onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.group_request_failed), color = AppText)
        Button(onClick = onRetry) { Text(stringResource(R.string.health_retry)) }
    }
}

@Composable
private fun ServerStatus(state: HealthState, onRetry: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().background(AppCard, RoundedCornerShape(12.dp)).padding(15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            stringResource(
                when (state) {
                    HealthState.Connecting -> R.string.health_connecting
                    HealthState.Connected -> R.string.health_connected
                    HealthState.Failed -> R.string.health_failed
                },
            ),
            color = AppMuted,
            fontSize = 14.sp,
        )
        if (state == HealthState.Failed) {
            Button(onClick = onRetry) { Text(stringResource(R.string.health_retry)) }
        }
    }
}
