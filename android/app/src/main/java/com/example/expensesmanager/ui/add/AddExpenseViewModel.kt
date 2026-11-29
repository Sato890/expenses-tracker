package com.example.expensesmanager.ui.add

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel

class AddExpenseViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    val amount = savedStateHandle.getStateFlow(AMOUNT_KEY, "")

    fun setAmount(value: String) {
        savedStateHandle[AMOUNT_KEY] = value
    }

    private companion object {
        const val AMOUNT_KEY = "amount"
    }
}
