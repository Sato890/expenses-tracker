package com.example.expensesmanager.ui.home

import com.example.expensesmanager.data.ExpenseSummary
import com.example.expensesmanager.data.GroupOverview
import com.example.expensesmanager.data.GroupRepository
import com.example.expensesmanager.data.MemberAmount
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialRequestShowsLoadingUntilDataArrives() = runTest(dispatcher) {
        val response = CompletableDeferred<GroupOverview>()
        val model = HomeViewModel("group-1", FakeGroupRepository { response.await() })

        assertEquals(HomeState(), model.state.value)
        runCurrent()
        assertEquals(HomeState(), model.state.value)

        response.complete(overview())
        runCurrent()
        assertEquals(HomeState(data = overview(), isLoading = false), model.state.value)
    }

    @Test
    fun failedRequestCanBeRetried() = runTest(dispatcher) {
        var fail = true
        val model = HomeViewModel(
            "group-1",
            FakeGroupRepository {
                if (fail) throw IOException("Offline")
                overview()
            },
        )
        runCurrent()
        assertEquals(HomeState(isLoading = false, loadFailed = true), model.state.value)

        fail = false
        model.refreshGroup()
        assertEquals(HomeState(), model.state.value)
        runCurrent()
        assertEquals(HomeState(data = overview(), isLoading = false), model.state.value)
    }

    @Test
    fun failedRefreshKeepsPreviouslyLoadedData() = runTest(dispatcher) {
        var fail = false
        val data = overview()
        val model = HomeViewModel(
            "group-1",
            FakeGroupRepository {
                if (fail) throw IOException("Offline")
                data
            },
        )
        runCurrent()

        fail = true
        model.refreshGroup()
        assertEquals(HomeState(data = data), model.state.value)
        runCurrent()
        assertEquals(
            HomeState(data = data, isLoading = false, loadFailed = true),
            model.state.value,
        )
    }

    private fun overview() = GroupOverview(
        "group-1",
        "Household",
        "member-1",
        listOf("Satoshi", "Ilaria"),
        listOf(ExpenseSummary("expense-1", "10.00", "EUR", "Satoshi", "2026-11-29", "Groceries")),
        listOf(MemberAmount("member-1", "Satoshi", "5.00")),
    )

    private class FakeGroupRepository(private val load: suspend () -> GroupOverview) : GroupRepository {
        override suspend fun loadGroupOverview(groupId: String): GroupOverview = load()
    }
}
