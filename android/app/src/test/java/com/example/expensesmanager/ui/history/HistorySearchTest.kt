package com.example.expensesmanager.ui.history

import com.example.expensesmanager.data.ExpenseSummary
import org.junit.Assert.assertEquals
import org.junit.Test

class HistorySearchTest {
    private val groceries = ExpenseSummary("1", "10.00", "EUR", "Satoshi", "2026-11-28", "Groceries")
    private val transport = ExpenseSummary("2", "7.50", "EUR", "Ilaria", "2026-11-29", "Transport")
    private val expenses = listOf(groceries, transport)

    @Test fun searchMatchesCategoryPayerAndDateWithoutCaseSensitivity() {
        assertEquals(listOf(groceries), filterHistory(expenses, " groceries ", hideAmounts = false))
        assertEquals(listOf(transport), filterHistory(expenses, "ILARIA", hideAmounts = false))
        assertEquals(listOf(transport), filterHistory(expenses, "2026-11-29", hideAmounts = false))
    }

    @Test fun hiddenAmountsAreNotSearchable() {
        assertEquals(listOf(groceries), filterHistory(expenses, "10.00", hideAmounts = false))
        assertEquals(emptyList<ExpenseSummary>(), filterHistory(expenses, "10.00", hideAmounts = true))
    }
}
