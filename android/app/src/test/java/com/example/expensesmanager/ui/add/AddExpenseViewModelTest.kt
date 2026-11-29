package com.example.expensesmanager.ui.add

import androidx.lifecycle.SavedStateHandle
import org.junit.Assert.assertEquals
import org.junit.Test

class AddExpenseViewModelTest {
    @Test
    fun amountSurvivesSavedStateRestoration() {
        val handle = SavedStateHandle()
        AddExpenseViewModel(handle).setAmount("12.50")

        val restored = AddExpenseViewModel(SavedStateHandle(mapOf("amount" to handle.get<String>("amount"))))

        assertEquals("12.50", restored.amount.value)
    }

    @Test
    fun newFormStartsWithEmptyAmount() {
        assertEquals("", AddExpenseViewModel(SavedStateHandle()).amount.value)
    }
}
