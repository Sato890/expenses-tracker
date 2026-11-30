package com.example.expensesmanager.ui

import java.math.BigDecimal
import java.math.RoundingMode

fun displayEuros(value: String): String = "€" + BigDecimal(value).setScale(2, RoundingMode.HALF_EVEN).toPlainString()
