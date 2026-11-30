package com.example.expensesmanager.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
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
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val homeSideMargin = 24.dp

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
    onCreateGroup: (String) -> Unit,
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
            contentPadding = PaddingValues(start = homeSideMargin, top = 18.dp, end = homeSideMargin, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item(key = "home_header") { HomeHeader(session.hideAmounts, onTogglePrivacy) }
            if (session.isLoading) item { CircularProgressIndicator() }
            if (session.loadFailed) item { LoadIssue(onGroupsRetry) }
            if (!session.isLoading && !session.loadFailed) {
                item(key = "group_pager") {
                    GroupPager(session, state.data, onSelectGroup, onCreateGroup)
                }
            }
            if (state.data?.members?.isEmpty() == true) {
                item { Text("This group has no participants yet.", color = AppMuted) }
            }
            if (session.groupId != null) {
                item(key = "recent_activity") {
                    RecentActivityCard(
                        expenses = state.data?.expenses.orEmpty().take(2),
                        hideAmounts = session.hideAmounts,
                        isLoading = state.isLoading,
                        loadFailed = state.loadFailed,
                        onSeeAll = onSeeAll,
                    )
                }
            }
            if (session.saveStatus != SaveStatus.Idle && session.saveStatus != SaveStatus.Confirmed) {
                item {
                    SaveNotice(session, onCheckHistory, onDismissSaveStatus)
                }
            }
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
@Suppress("CyclomaticComplexMethod", "LongMethod", "ComplexCondition")
private fun GroupPager(
    session: SessionState,
    data: GroupOverview?,
    onSelectGroup: (String) -> Unit,
    onCreateGroup: (String) -> Unit,
) {
    val groups = session.groups
    val selectedIndex = groups.indexOfFirst { it.id == session.groupId }
    var showCreate by rememberSaveable { mutableStateOf(false) }
    var groupName by rememberSaveable { mutableStateOf("") }
    var dragPx by remember { mutableFloatStateOf(0f) }
    val settle = remember { Animatable(0f) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    var settling by remember { mutableStateOf(false) }
    val drag = if (settling) settle.value else dragPx
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val revealLimit = with(density) { 112.dp.toPx() }
    val openThreshold = revealLimit * 0.6f
    val stretchLimit = with(density) { 22.dp.toPx() }
    LaunchedEffect(session.groupId, groups) {
        if (showCreate && selectedIndex >= 0 && !session.isCreatingGroup) showCreate = false
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(170.dp)) {
        val cardWidth = with(density) { maxWidth.toPx() }
        val cardStep = cardWidth + with(density) { (homeSideMargin * 2).toPx() }
        val nextIndex = if (drag < 0f) selectedIndex + 1 else selectedIndex - 1
        val addPull = selectedIndex == groups.lastIndex && drag < 0f
        val startStretch = selectedIndex == 0 && drag > 0f
        if (groups.isEmpty()) {
            AddGroupPrompt(modifier = Modifier.fillMaxSize(), onClick = { showCreate = true })
        } else {
            if (addPull) {
                AddGroupPrompt(
                    modifier = Modifier.align(Alignment.CenterEnd).width(112.dp).fillMaxHeight()
                        .alpha((-drag / revealLimit).coerceIn(0f, 1f)),
                )
            } else if (nextIndex in groups.indices && drag != 0f) {
                Box(
                    modifier = Modifier.fillMaxSize().offset {
                        IntOffset((drag + if (drag < 0f) cardStep else -cardStep).roundToInt(), 0)
                    },
                ) {
                    GroupCardPlaceholder(groups[nextIndex].name)
                }
            }
            Box(
                modifier = Modifier.fillMaxSize().offset { IntOffset(if (startStretch) 0 else drag.roundToInt(), 0) }
                    .graphicsLayer {
                        if (startStretch) {
                            scaleX = 1f + drag / cardWidth
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                    }
                    .pointerInput(selectedIndex, groups.size, cardStep) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                settleJob?.cancel()
                                dragPx = if (settling) settle.value else 0f
                                settling = false
                            },
                            onHorizontalDrag = { change, amount ->
                                change.consume()
                                val minDrag = if (selectedIndex == groups.lastIndex) -revealLimit else -cardStep
                                val maxDrag = if (selectedIndex == 0) stretchLimit else cardStep
                                val resistedAmount = if (selectedIndex == 0 && amount > 0f) amount * 0.35f else amount
                                dragPx = (dragPx + resistedAmount).coerceIn(minDrag, maxDrag)
                            },
                            onDragEnd = {
                                val releasedAt = dragPx
                                val target = when {
                                    dragPx <= -openThreshold && selectedIndex == groups.lastIndex -> null
                                    dragPx <= -cardWidth * 0.4f -> groups.getOrNull(selectedIndex + 1)?.id
                                    dragPx >= cardWidth * 0.4f -> groups.getOrNull(selectedIndex - 1)?.id
                                    else -> null
                                }
                                settleJob = scope.launch {
                                    settle.snapTo(releasedAt)
                                    settling = true
                                    val destination = when {
                                        target != null && releasedAt < 0f -> -cardStep
                                        target != null -> cardStep
                                        else -> 0f
                                    }
                                    if (selectedIndex == 0 && releasedAt > 0f) {
                                        settle.animateTo(0f, spring())
                                    } else {
                                        settle.animateTo(destination, tween(180))
                                    }
                                    if (releasedAt <= -openThreshold && selectedIndex == groups.lastIndex) {
                                        showCreate = true
                                    }
                                    target?.let(onSelectGroup)
                                    dragPx = 0f
                                    settling = false
                                    settle.snapTo(0f)
                                }
                            },
                            onDragCancel = {
                                settleJob?.cancel()
                                dragPx = 0f
                                settling = false
                            },
                        )
                    },
            ) {
                if (data?.groupId == groups[selectedIndex.coerceAtLeast(0)].id) {
                    GroupCard(data, session.hideAmounts)
                } else {
                    GroupCardPlaceholder(groups[selectedIndex.coerceAtLeast(0)].name)
                }
            }
        }
    }
    if (showCreate) {
        AlertDialog(
            onDismissRequest = { if (!session.isCreatingGroup) showCreate = false },
            title = { Text("New group") },
            text = {
                Column {
                    OutlinedTextField(value = groupName, onValueChange = {
                        groupName = it
                    }, label = { Text("Group name") })
                    session.createGroupError?.let { Text(it, color = AppOwe) }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onCreateGroup(groupName) },
                    enabled =
                        groupName.isNotBlank() && !session.isCreatingGroup,
                ) {
                    Text(if (session.isCreatingGroup) "Creating…" else "Create")
                }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun AddGroupPrompt(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (onClick == null) {
                Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, tint = AppPrimary)
            } else {
                IconButton(onClick = onClick) {
                    Icon(Icons.Outlined.AddCircleOutline, contentDescription = "Add group", tint = AppPrimary)
                }
            }
            Text("Add group", color = AppMuted)
        }
    }
}

@Composable
private fun GroupCardPlaceholder(name: String) {
    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.linearGradient(listOf(Color(0xFF243C5C), Color(0xFF1E314B))),
            RoundedCornerShape(20.dp),
        ).padding(22.dp),
    ) {
        Text(name, color = AppText, fontWeight = FontWeight.Bold, fontSize = 20.sp)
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
    Row(
        modifier = Modifier.fillMaxWidth().height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(48.dp).background(Color(0xFF2B4260), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text("SG", color = AppText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        Text(
            stringResource(R.string.home_title),
            modifier = Modifier.weight(1f),
            color = AppText,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
        )
        IconButton(onClick = onTogglePrivacy) {
            Icon(
                if (hideAmounts) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                contentDescription = if (hideAmounts) "Show amounts" else "Hide amounts",
                tint = AppText,
            )
        }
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
        modifier = Modifier.fillMaxSize()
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
private fun RecentActivityCard(
    expenses: List<ExpenseSummary>,
    hideAmounts: Boolean,
    isLoading: Boolean,
    loadFailed: Boolean,
    onSeeAll: () -> Unit,
) {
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
            if (isLoading) {
                CircularProgressIndicator()
            } else if (loadFailed) {
                Text(stringResource(R.string.history_request_failed), color = AppMuted)
            } else if (expenses.isEmpty()) {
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
