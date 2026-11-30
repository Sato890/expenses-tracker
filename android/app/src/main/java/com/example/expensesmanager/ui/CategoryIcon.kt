package com.example.expensesmanager.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalBar
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.expensesmanager.ui.theme.AppPrimary

@Composable
internal fun CategoryIcon(category: String, modifier: Modifier = Modifier) {
    Icon(categoryIcon(category), contentDescription = null, modifier = modifier, tint = AppPrimary)
}

@Suppress("CyclomaticComplexMethod")
internal fun categoryIcon(category: String): ImageVector = when (category) {
    "Groceries" -> Icons.Outlined.ShoppingCart
    "Dining Out", "Coffee" -> Icons.Outlined.Restaurant
    "Bars & Drinks" -> Icons.Outlined.LocalBar
    "Travel" -> Icons.Outlined.Flight
    "Transport" -> Icons.Outlined.DirectionsCar
    "Health" -> Icons.Outlined.LocalHospital
    "Rent" -> Icons.Outlined.Home
    "Utilities" -> Icons.Outlined.Bolt
    "Gaming" -> Icons.Outlined.SportsEsports
    "Gifts" -> Icons.Outlined.CardGiftcard
    "Education" -> Icons.Outlined.School
    "Clothing" -> Icons.Outlined.Checkroom
    "Sports & Fitness" -> Icons.Outlined.FitnessCenter
    "Pets" -> Icons.Outlined.Pets
    "Phone" -> Icons.Outlined.Phone
    else -> Icons.Outlined.Category
}
