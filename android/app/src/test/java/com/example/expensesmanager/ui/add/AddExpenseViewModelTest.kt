package com.example.expensesmanager.ui.add

import androidx.lifecycle.SavedStateHandle
import com.example.expensesmanager.ui.displayDate
import org.junit.Assert.assertEquals
import org.junit.Test

class AddExpenseViewModelTest {
    @Test
    fun formValuesSurviveSavedStateRestoration() {
        val handle = SavedStateHandle()
        val model = AddExpenseViewModel(handle)
        model.initialize(listOf("Satoshi", "Ilaria"))
        model.onAction(AddExpenseAction.SetAmount("12.50"))
        model.onAction(AddExpenseAction.SetCategory("Groceries"))
        model.onAction(AddExpenseAction.ToggleReceiver("Ilaria"))

        val restored = AddExpenseViewModel(
            SavedStateHandle(
                mapOf(
                    "amount" to handle.get<String>("amount"),
                    "category" to handle.get<String>("category"),
                    "payer" to handle.get<String>("payer"),
                    "date" to handle.get<String>("date"),
                    "receivers" to handle.get<ArrayList<String>>("receivers"),
                    "initialized" to true,
                ),
            ),
        )
        restored.initialize(listOf("Satoshi", "Ilaria"))

        assertEquals("12.50", restored.state.value.amount)
        assertEquals("Groceries", restored.state.value.category)
        assertEquals("Satoshi", restored.state.value.payer)
        assertEquals(listOf("Satoshi"), restored.state.value.receivers)
    }

    @Test
    fun newFormStartsWithSelectedPayerAndEqualSplit() {
        val model = AddExpenseViewModel(SavedStateHandle())
        model.initialize(listOf("Satoshi", "Ilaria"))

        assertEquals("", model.state.value.amount)
        assertEquals("", model.state.value.category)
        assertEquals("Satoshi", model.state.value.payer)
        assertEquals(listOf("Satoshi", "Ilaria"), model.state.value.receivers)
    }

    @Test
    fun receiverChipsCanToggleIndividually() {
        val model = AddExpenseViewModel(SavedStateHandle())
        model.initialize(listOf("Satoshi", "Ilaria"))
        model.onAction(AddExpenseAction.ToggleReceiver("Satoshi"))

        assertEquals(listOf("Ilaria"), model.state.value.receivers)

        model.onAction(AddExpenseAction.ToggleReceiver("Satoshi"))

        assertEquals(listOf("Ilaria", "Satoshi"), model.state.value.receivers)
    }

    @Test
    fun dateDisplaysAbbreviatedMonth() {
        assertEquals("29 Nov 2026", displayDate("2026-11-29"))
    }
}
