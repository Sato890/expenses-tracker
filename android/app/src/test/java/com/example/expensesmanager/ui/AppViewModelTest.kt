package com.example.expensesmanager.ui

import android.content.SharedPreferences
import com.example.expensesmanager.data.Category
import com.example.expensesmanager.data.Group
import com.example.expensesmanager.data.GroupOverview
import com.example.expensesmanager.data.GroupRepository
import com.example.expensesmanager.data.Member
import com.example.expensesmanager.data.NewExpense
import java.io.IOException
import java.lang.reflect.Proxy
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun localParticipantIsSelectedByIdWithoutAViewerControl() = runTest(dispatcher) {
        val prefs = preferences()
        val model = AppViewModel(FakeRepository(), prefs)
        advanceUntilIdle()

        assertEquals("member-1", model.session.value.memberId)
        assertEquals("member-1", prefs.getString("member:group-1", null))
        model.togglePrivacy()
        assertEquals(true, model.session.value.hideAmounts)
    }

    @Test
    fun pendingSaveCannotBeSubmittedTwiceAndSurvivesFormRemoval() = runTest(dispatcher) {
        val repository = FakeRepository()
        val model = AppViewModel(repository, preferences())
        advanceUntilIdle()
        val expense = NewExpense("10", "category-1", "member-1", "2026-11-29", listOf("member-1", "member-2"))

        model.save(expense)
        model.save(expense)
        runCurrent()
        assertEquals(SaveStatus.Pending, model.session.value.saveStatus)
        assertEquals(1, repository.saveCalls)

        repository.saveResult.complete("expense-1")
        advanceUntilIdle()
        assertEquals(SaveStatus.Confirmed, model.session.value.saveStatus)
        assertEquals(2, repository.loadCalls)
    }

    @Test
    fun uncertainSaveRequiresHistoryCheckBeforeDismissal() = runTest(dispatcher) {
        val repository = FakeRepository()
        val model = AppViewModel(repository, preferences())
        advanceUntilIdle()
        model.save(NewExpense("10", "category-1", "member-1", "2026-11-29", listOf("member-1")))
        runCurrent()
        repository.saveResult.completeExceptionally(IOException("lost response"))
        advanceUntilIdle()

        assertEquals(SaveStatus.Uncertain, model.session.value.saveStatus)
        model.dismissSaveStatus()
        assertEquals(SaveStatus.Uncertain, model.session.value.saveStatus)
        model.checkHistory()
        advanceUntilIdle()
        model.dismissSaveStatus()
        assertEquals(SaveStatus.Idle, model.session.value.saveStatus)
    }

    @Test
    fun interruptedSaveIsRecoveredAsUnknownWithoutReposting() = runTest(dispatcher) {
        val prefs = preferences()
        prefs.edit().putString("group", "group-1").putString("pending_save_group", "group-1").apply()
        val repository = FakeRepository()
        val model = AppViewModel(repository, prefs)
        advanceUntilIdle()

        assertEquals(SaveStatus.Uncertain, model.session.value.saveStatus)
        assertEquals(0, repository.saveCalls)
        model.checkHistory()
        advanceUntilIdle()
        model.dismissSaveStatus()
        assertEquals(SaveStatus.Idle, model.session.value.saveStatus)
        assertEquals(false, prefs.contains("pending_save_group"))
    }

    @Test
    fun failedHistoryCheckKeepsUnknownSaveBlocked() = runTest(dispatcher) {
        val prefs = preferences()
        prefs.edit().putString("group", "group-1").putString("pending_save_group", "group-1").apply()
        val repository = FakeRepository()
        val model = AppViewModel(repository, prefs)
        advanceUntilIdle()
        repository.failLoad = true

        model.checkHistory()
        advanceUntilIdle()
        model.dismissSaveStatus()

        assertEquals(SaveStatus.Uncertain, model.session.value.saveStatus)
        assertEquals(false, model.session.value.historyChecked)
    }

    @Test
    fun emptyGroupHasNoActingParticipant() = runTest(dispatcher) {
        val repository = FakeRepository()
        repository.members = emptyList()
        val model = AppViewModel(repository, preferences())
        advanceUntilIdle()

        assertEquals(emptyList<Member>(), model.home.value.data?.members)
        assertNull(model.session.value.memberId)
    }

    @Test
    fun connectionFailureAllowsARealRetry() = runTest(dispatcher) {
        val repository = FakeRepository()
        val model = AppViewModel(repository, preferences())
        advanceUntilIdle()
        repository.saveResult.completeExceptionally(
            com.example.expensesmanager.data.ApiFailure.Connection(IOException("refused")),
        )
        model.save(NewExpense("10", "category-1", "member-1", "2026-11-29", listOf("member-1")))
        advanceUntilIdle()

        assertEquals(SaveStatus.ConnectionFailed, model.session.value.saveStatus)
    }

    @Test
    fun removedParticipantIsNotSelectedAfterReload() = runTest(dispatcher) {
        val prefs = preferences()
        prefs.edit().putString("member:group-1", "deleted-member").apply()
        val model = AppViewModel(FakeRepository(), prefs)
        advanceUntilIdle()

        assertEquals("member-1", model.session.value.memberId)
        assertEquals("member-1", prefs.getString("member:group-1", null))
    }

    @Test
    fun groupRequestFailureIsShownAsRetryableState() = runTest(dispatcher) {
        val repository = FakeRepository()
        repository.failGroups = true
        val model = AppViewModel(repository, preferences())
        advanceUntilIdle()

        assertEquals(true, model.session.value.loadFailed)
        repository.failGroups = false
        model.loadGroups()
        advanceUntilIdle()
        assertEquals(false, model.session.value.loadFailed)
    }

    @Test
    fun confirmedSaveWithFailedReloadNeverOffersAnotherPost() = runTest(dispatcher) {
        val repository = FakeRepository()
        val model = AppViewModel(repository, preferences())
        advanceUntilIdle()
        repository.failLoad = true
        model.save(NewExpense("10", "category-1", "member-1", "2026-11-29", listOf("member-1")))
        runCurrent()
        repository.saveResult.complete("expense-1")
        advanceUntilIdle()

        assertEquals(SaveStatus.ReloadFailed, model.session.value.saveStatus)
        assertEquals(1, repository.saveCalls)
    }

    @Test
    fun creatingGroupAddsLocalParticipantAndSelectsNewCard() = runTest(dispatcher) {
        val repository = FakeRepository()
        val model = AppViewModel(repository, preferences())
        advanceUntilIdle()
        model.createGroup("Trips")
        advanceUntilIdle()

        assertEquals("new-group", model.session.value.groupId)
        assertEquals("new-member", model.session.value.memberId)
        assertEquals("Trips", model.home.value.data?.groupName)
    }

    private class FakeRepository : GroupRepository {
        var groups = mutableListOf(Group("group-1", "Household"))
        override suspend fun createGroup(name: String): Group = Group("new-group", name).also { groups.add(it) }

        override suspend fun createMember(groupId: String, name: String) = Member("new-member", name)
        var loadCalls = 0
        var saveCalls = 0
        var failLoad = false
        var failGroups = false
        var members = listOf(Member("member-1", "Satoshi"), Member("member-2", "Ilaria"))
        val saveResult = CompletableDeferred<String>()

        override suspend fun loadGroups(): List<Group> {
            if (failGroups) throw IOException("Offline")
            return groups
        }

        override suspend fun loadGroupOverview(groupId: String): GroupOverview {
            if (failLoad) throw IOException("Offline")
            loadCalls++
            val currentMembers = if (groupId == "new-group") listOf(Member("new-member", "Satoshi")) else members
            return GroupOverview(
                groupId,
                groups.first { it.id == groupId }.name,
                null,
                currentMembers.map { it.name },
                emptyList(),
                emptyList(),
                currentMembers,
                listOf(Category("category-1", "Groceries")),
            )
        }

        override suspend fun createExpense(groupId: String, expense: NewExpense): String {
            saveCalls++
            return saveResult.await()
        }
    }

    private fun preferences(): SharedPreferences {
        val values = mutableMapOf<String, String>()
        val loader = javaClass.classLoader
        lateinit var editor: SharedPreferences.Editor
        editor =
            Proxy.newProxyInstance(loader, arrayOf(SharedPreferences.Editor::class.java)) {
                    _,
                    method,
                    args,
                ->
                when (method.name) {
                    "putString" -> {
                        values[args!![0] as String] = args[1] as String
                        editor
                    }

                    "remove" -> {
                        values.remove(args!![0] as String)
                        editor
                    }

                    "apply" -> null

                    "commit" -> true

                    else -> error(method.name)
                }
            } as SharedPreferences.Editor
        return Proxy.newProxyInstance(loader, arrayOf(SharedPreferences::class.java)) {
                _,
                method,
                args,
            ->
            when (method.name) {
                "getString" -> values[args!![0] as String] ?: args[1]
                "contains" -> values.containsKey(args!![0] as String)
                "edit" -> editor
                else -> error(method.name)
            }
        } as SharedPreferences
    }
}
