package com.example.expensesmanager.ui.add

import androidx.lifecycle.SavedStateHandle
import com.example.expensesmanager.ui.displayDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AddExpenseViewModelTest {
    @Test
    fun formValuesSurviveSavedStateRestoration() {
        val handle = SavedStateHandle()
        val model = AddExpenseViewModel(handle)
        model.initialize(listOf("member-1", "member-2"), "member-1")
        model.onAction(AddExpenseAction.SetAmount("12.50"))
        model.onAction(AddExpenseAction.SetCategory("Groceries"))
        model.onAction(AddExpenseAction.ToggleReceiver("member-2"))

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
        restored.initialize(listOf("member-1", "member-2"), "member-1")

        assertEquals("12.50", restored.state.value.amount)
        assertEquals("Groceries", restored.state.value.category)
        assertEquals("member-1", restored.state.value.payer)
        assertEquals(listOf("member-1"), restored.state.value.receivers)
    }

    @Test
    fun newFormStartsWithSelectedPayerAndEqualSplit() {
        val model = AddExpenseViewModel(SavedStateHandle())
        model.initialize(listOf("member-1", "member-2"), "member-1")

        assertEquals("", model.state.value.amount)
        assertEquals("", model.state.value.category)
        assertEquals("member-1", model.state.value.payer)
        assertEquals(listOf("member-1", "member-2"), model.state.value.receivers)
    }

    @Test
    fun receiverChipsCanToggleIndividually() {
        val model = AddExpenseViewModel(SavedStateHandle())
        model.initialize(listOf("member-1", "member-2"), "member-1")
        model.onAction(AddExpenseAction.ToggleReceiver("member-1"))

        assertEquals(listOf("member-2"), model.state.value.receivers)

        model.onAction(AddExpenseAction.ToggleReceiver("member-1"))

        assertEquals(listOf("member-2", "member-1"), model.state.value.receivers)
    }

    @Test
    fun dateDisplaysAbbreviatedMonth() {
        assertEquals("29 Nov 2026", displayDate("2026-11-29"))
    }

    @Test
    fun submissionNormalizesDecimalCommaAndKeepsReceiverOrder() {
        val model = AddExpenseViewModel(SavedStateHandle())
        model.initialize(listOf("member-1", "member-2"), "member-1")
        model.onAction(AddExpenseAction.SetAmount("10,50"))
        model.onAction(AddExpenseAction.SetCategory("category-1"))
        var submitted: com.example.expensesmanager.data.NewExpense? = null

        model.submit { submitted = it }

        assertEquals("10.50", submitted?.amount)
        assertEquals("category-1", submitted?.categoryId)
        assertEquals(listOf("member-1", "member-2"), submitted?.receiverIds)
    }

    @Test
    fun invalidAmountAndNoReceiversDoNotSubmit() {
        val model = AddExpenseViewModel(SavedStateHandle())
        model.initialize(listOf("member-1"), "member-1")
        var submitted: com.example.expensesmanager.data.NewExpense? = null
        model.submit { submitted = it }
        assertEquals("Enter an amount greater than zero.", model.state.value.error)
        model.onAction(AddExpenseAction.SetAmount("10"))
        model.onAction(AddExpenseAction.SetCategory("category-1"))
        model.onAction(AddExpenseAction.ToggleReceiver("member-1"))
        model.submit { submitted = it }
        assertEquals("Choose at least one person to split with.", model.state.value.error)
        assertNull(submitted)
    }
}
