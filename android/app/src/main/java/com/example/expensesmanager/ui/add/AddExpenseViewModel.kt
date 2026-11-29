package com.example.expensesmanager.ui.add

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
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
)

sealed interface AddExpenseAction {
    data class SetAmount(val value: String) : AddExpenseAction
    data class SetCategory(val value: String) : AddExpenseAction
    data class SetPayer(val value: String) : AddExpenseAction
    data class SetDate(val value: String) : AddExpenseAction
    data class ToggleReceiver(val name: String) : AddExpenseAction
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
    fun initialize(members: List<String>) {
        if (savedStateHandle.contains(INITIALIZED_KEY)) return
        savedStateHandle[INITIALIZED_KEY] = true
        update(mutableState.value.copy(payer = members.firstOrNull().orEmpty(), receivers = members))
    }

    fun onAction(action: AddExpenseAction) {
        val current = mutableState.value
        val next = when (action) {
            is AddExpenseAction.SetAmount -> current.copy(amount = action.value)

            is AddExpenseAction.SetCategory -> current.copy(category = action.value)

            is AddExpenseAction.SetPayer -> current.copy(payer = action.value)

            is AddExpenseAction.SetDate -> current.copy(date = action.value)

            is AddExpenseAction.ToggleReceiver -> current.copy(
                receivers = if (action.name in current.receivers) {
                    current.receivers - action.name
                } else {
                    current.receivers + action.name
                },
            )
        }
        update(next)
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
