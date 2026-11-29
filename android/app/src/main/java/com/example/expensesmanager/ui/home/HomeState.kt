package com.example.expensesmanager.ui.home

import com.example.expensesmanager.data.GroupOverview

data class HomeState(val data: GroupOverview? = null, val isLoading: Boolean = true, val loadFailed: Boolean = false)
