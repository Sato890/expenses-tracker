package com.example.expensesmanager.ui.add

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.expensesmanager.data.NewExpense
import java.math.BigDecimal
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AddExpenseState(
    val amount: String = "",
    val category: String = "",
    val payer: String = "",
    val date: String = "",
    val receivers: List<String> = emptyList(),
    val error: String? = null,
)

sealed interface AddExpenseAction {
    data class SetAmount(val value: String) : AddExpenseAction
    data class SetCategory(val value: String) : AddExpenseAction
    data class SetPayer(val value: String) : AddExpenseAction
    data class SetDate(val value: String) : AddExpenseAction
    data class ToggleReceiver(val id: String) : AddExpenseAction
}

class AddExpenseViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    private val mutableState = MutableStateFlow(
        AddExpenseState(
            amount = savedStateHandle[AMOUNT_KEY] ?: "",
            category = savedStateHandle[CATEGORY_KEY] ?: "",
            payer = savedStateHandle[PAYER_KEY] ?: "",
            date = savedStateHandle[DATE_KEY] ?: today(),
            receivers = savedStateHandle.get<ArrayList<String>>(RECEIVERS_KEY).orEmpty(),
        ),
    )
    val state = mutableState.asStateFlow()
    fun initialize(members: List<String>, selectedMemberId: String) {
        if (savedStateHandle.contains(INITIALIZED_KEY)) return
        savedStateHandle[INITIALIZED_KEY] = true
        update(mutableState.value.copy(payer = selectedMemberId, receivers = members))
    }

    fun onAction(action: AddExpenseAction) {
        val current = mutableState.value
        val next = when (action) {
            is AddExpenseAction.SetAmount -> current.copy(amount = action.value)

            is AddExpenseAction.SetCategory -> current.copy(category = action.value)

            is AddExpenseAction.SetPayer -> current.copy(payer = action.value)

            is AddExpenseAction.SetDate -> current.copy(date = action.value)

            is AddExpenseAction.ToggleReceiver -> current.copy(
                receivers = if (action.id in current.receivers) {
                    current.receivers - action.id
                } else {
                    current.receivers + action.id
                },
            )
        }
        update(next.copy(error = null))
    }

    fun submit(onValid: (NewExpense) -> Unit) {
        val form = mutableState.value
        val amount = form.amount.replace(',', '.')
        val validAmount = amount.matches(Regex("[0-9]+(\\.[0-9]+)?")) &&
            amount.length <= 18 && amount.toBigDecimalOrNull()?.let { it > BigDecimal.ZERO } == true
        val error = when {
            !validAmount -> "Enter an amount greater than zero."
            form.category.isEmpty() -> "Choose a category."
            form.payer.isEmpty() -> "Choose who paid."
            form.receivers.isEmpty() -> "Choose at least one person to split with."
            else -> null
        }
        if (error != null) {
            mutableState.value = form.copy(error = error)
            return
        }
        onValid(NewExpense(amount, form.category, form.payer, form.date, form.receivers))
    }

    private fun update(value: AddExpenseState) {
        mutableState.value = value
        savedStateHandle[AMOUNT_KEY] = value.amount
        savedStateHandle[CATEGORY_KEY] = value.category
        savedStateHandle[PAYER_KEY] = value.payer
        savedStateHandle[DATE_KEY] = value.date
        savedStateHandle[RECEIVERS_KEY] = ArrayList(value.receivers)
    }

    private companion object {
        const val AMOUNT_KEY = "amount"
        const val CATEGORY_KEY = "category"
        const val PAYER_KEY = "payer"
        const val DATE_KEY = "date"
        const val RECEIVERS_KEY = "receivers"
        const val INITIALIZED_KEY = "initialized"

        fun today(): String {
            val now = Calendar.getInstance()
            return String.format(
                Locale.US,
                "%04d-%02d-%02d",
                now.get(Calendar.YEAR),
                now.get(Calendar.MONTH) + 1,
                now.get(Calendar.DAY_OF_MONTH),
            )
        }
    }
}
