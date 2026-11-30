package com.example.expensesmanager.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTextTest {
    @Test
    fun displayRoundsHalfEvenToTwoDecimals() {
        assertEquals("€1.00", displayEuros("1.005"))
        assertEquals("€1.02", displayEuros("1.015"))
    }
}
