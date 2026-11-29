package com.example.expensesmanager.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.example.expensesmanager.R
import com.example.expensesmanager.ui.theme.AppPrimary

@Composable
internal fun CategoryIcon(category: String, modifier: Modifier = Modifier) {
    val icon = categoryIconRes(category)
    if (icon == null) {
        Text(category.take(1).uppercase(), modifier = modifier, color = AppPrimary, fontWeight = FontWeight.Bold)
    } else {
        Icon(painterResource(icon), contentDescription = null, modifier = modifier, tint = AppPrimary)
    }
}

internal fun categoryIconRes(category: String): Int? = when (category) {
    "Groceries" -> R.drawable.ic_category_groceries
    "Coffee" -> R.drawable.ic_category_coffee
    else -> null
}
