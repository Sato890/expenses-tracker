package com.example.expensesmanager.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.expensesmanager.data.GroupOverview
import com.example.expensesmanager.data.GroupRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomeState(val data: GroupOverview? = null, val isLoading: Boolean = true, val loadFailed: Boolean = false)

class HomeViewModel(private val groupId: String, private val groups: GroupRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(HomeState())
    val state = mutableState.asStateFlow()
    init {
        refreshGroup()
    }

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    fun refreshGroup() {
        mutableState.value = mutableState.value.copy(isLoading = true, loadFailed = false)
        viewModelScope.launch {
            try {
                val overview = groups.loadGroupOverview(groupId)
                mutableState.value = HomeState(
                    data = overview,
                    isLoading = false,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.value = mutableState.value.copy(
                    isLoading = false,
                    loadFailed = true,
                )
            }
        }
    }
}
