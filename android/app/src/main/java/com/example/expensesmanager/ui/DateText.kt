package com.example.expensesmanager.ui

import java.text.DateFormatSymbols
import java.util.Locale

internal fun displayDate(isoDate: String): String {
    val parts = isoDate.split('-').map(String::toInt)
    val month = DateFormatSymbols(Locale.ENGLISH).shortMonths[parts[1] - 1]
    return "${parts[2]} $month ${parts[0]}"
}
