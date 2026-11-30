package com.example.expensesmanager.ui.add

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.expensesmanager.R
import com.example.expensesmanager.data.Category
import com.example.expensesmanager.data.Member
import com.example.expensesmanager.ui.CategoryIcon
import com.example.expensesmanager.ui.SaveStatus
import com.example.expensesmanager.ui.ScreenHeader
import com.example.expensesmanager.ui.categoryIcon
import com.example.expensesmanager.ui.displayDate
import com.example.expensesmanager.ui.theme.AppMuted
import com.example.expensesmanager.ui.theme.AppPrimary
import com.example.expensesmanager.ui.theme.AppSurface
import com.example.expensesmanager.ui.theme.AppText
import java.util.Locale

@Composable
fun AddExpenseScreen(
    state: AddExpenseState,
    members: List<Member>,
    categories: List<Category>,
    saveStatus: SaveStatus,
    saveMessage: String?,
    onAction: (AddExpenseAction) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 24.dp, top = 18.dp, end = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        ScreenHeader(stringResource(R.string.add_expense), onBack)
        AmountField(state.amount, focusRequester) { onAction(AddExpenseAction.SetAmount(it)) }
        ChoiceField(
            label = stringResource(R.string.category),
            value = categories.firstOrNull { it.id == state.category }?.name.orEmpty(),
            placeholder = stringResource(R.string.select_category),
            options = categories.map { it.id to it.name },
            showCategoryIcons = true,
            onSelect = { onAction(AddExpenseAction.SetCategory(it)) },
        )
        ChoiceField(
            label = stringResource(R.string.paid_by_label),
            value = members.firstOrNull { it.id == state.payer }?.name.orEmpty(),
            placeholder = stringResource(R.string.select_participant),
            options = members.map { it.id to it.name },
            onSelect = { onAction(AddExpenseAction.SetPayer(it)) },
        )
        DateField(state.date) { onAction(AddExpenseAction.SetDate(it)) }
        SplitSection(state, members, onAction)
        state.error?.let { Text(it, color = com.example.expensesmanager.ui.theme.AppOwe) }
        saveMessage?.let { Text(it, color = com.example.expensesmanager.ui.theme.AppOwe) }
        if (saveStatus == SaveStatus.Uncertain) {
            Text(
                "The server may have saved this expense. Close this form and check history before trying again.",
                color = AppText,
            )
        }
        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth(),
            enabled = saveStatus != SaveStatus.Pending && saveStatus != SaveStatus.Uncertain,
            shape = RoundedCornerShape(14.dp),
        ) { Text(if (saveStatus == SaveStatus.Pending) "Saving…" else stringResource(R.string.save_expense)) }
    }
}

@Composable
private fun AmountField(value: String, focusRequester: FocusRequester, onValueChange: (String) -> Unit) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
        label = { Text(stringResource(R.string.amount)) },
        prefix = { Text("€") },
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = {
            focusManager.clearFocus()
            keyboard?.hide()
        }),
        shape = RoundedCornerShape(14.dp),
    )
}

@Composable
private fun SplitSection(state: AddExpenseState, members: List<Member>, onAction: (AddExpenseAction) -> Unit) {
    val focusManager = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.split), color = AppText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.equal_split_description), color = AppMuted, fontSize = 14.sp)
        Text(stringResource(R.string.split_with), color = AppMuted, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            members.forEach { member ->
                FilterChip(
                    selected = member.id in state.receivers,
                    onClick = {
                        focusManager.clearFocus()
                        onAction(AddExpenseAction.ToggleReceiver(member.id))
                    },
                    label = { Text(member.name) },
                )
            }
        }
    }
}

@Composable
private fun ChoiceField(
    label: String,
    value: String,
    placeholder: String,
    options: List<Pair<String, String>>,
    showCategoryIcons: Boolean = false,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        FormPickerRow(
            label = label,
            value = value.ifEmpty { placeholder },
            isPlaceholder = value.isEmpty(),
            icon = if (showCategoryIcons && value.isNotEmpty()) categoryIcon(value) else null,
            onClick = { expanded = true },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.second) },
                    leadingIcon = if (showCategoryIcons) {
                        { CategoryIcon(option.second) }
                    } else {
                        null
                    },
                    onClick = {
                        onSelect(option.first)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun DateField(value: String, onSelect: (String) -> Unit) {
    val context = LocalContext.current
    val parts = value.split('-').map(String::toInt)
    FormPickerRow(
        label = stringResource(R.string.date),
        value = displayDate(value),
        onClick = {
            DatePickerDialog(
                context,
                { _, year, month, day ->
                    onSelect(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day))
                },
                parts[0],
                parts[1] - 1,
                parts[2],
            ).show()
        },
    )
}

@Composable
private fun FormPickerRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    isPlaceholder: Boolean = false,
    icon: ImageVector? = null,
) {
    val focusManager = LocalFocusManager.current
    Surface(
        onClick = {
            focusManager.clearFocus()
            onClick()
        },
        modifier = Modifier.fillMaxWidth(),
        color = AppSurface,
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(label, modifier = Modifier.weight(1f), color = AppMuted, fontSize = 14.sp)
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = AppPrimary)
            }
            Text(
                value,
                color = if (isPlaceholder) AppMuted else AppText,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = AppMuted)
        }
    }
}
