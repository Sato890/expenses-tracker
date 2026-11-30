package com.example.expensesmanager.ui

import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.expensesmanager.data.ApiFailure
import com.example.expensesmanager.data.Group
import com.example.expensesmanager.data.GroupRepository
import com.example.expensesmanager.data.NewExpense
import com.example.expensesmanager.ui.home.HomeState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class SaveStatus { Idle, Pending, Confirmed, ReloadFailed, Uncertain, Rejected, ConnectionFailed }

private const val DEVELOPMENT_GROUP_ID = "group-1"
private const val DEVELOPMENT_MEMBER_ID = "member-1"
private const val DEVELOPMENT_MEMBER_NAME = "Satoshi"

data class SessionState(
    val groups: List<Group> = emptyList(),
    val groupId: String? = null,
    val memberId: String? = null,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val saveStatus: SaveStatus = SaveStatus.Idle,
    val saveMessage: String? = null,
    val historyChecked: Boolean = false,
    val hideAmounts: Boolean = false,
    val isCreatingGroup: Boolean = false,
    val createGroupError: String? = null,
)

class AppViewModel(private val repository: GroupRepository, private val preferences: SharedPreferences) : ViewModel() {
    private val mutableSession = MutableStateFlow(
        SessionState(
            saveStatus = if (preferences.contains("pending_save_group")) SaveStatus.Uncertain else SaveStatus.Idle,
        ),
    )
    val session = mutableSession.asStateFlow()
    private val mutableHome = MutableStateFlow(HomeState())
    val home = mutableHome.asStateFlow()

    init {
        loadGroups()
    }

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    fun loadGroups() {
        mutableSession.value = mutableSession.value.copy(isLoading = true, loadFailed = false)
        viewModelScope.launch {
            try {
                val groups = repository.loadGroups()
                val preferred = preferences.getString("group", null)
                val selected = groups.firstOrNull { it.id == preferred } ?: groups.firstOrNull()
                mutableSession.value = mutableSession.value.copy(
                    groups = groups,
                    groupId = selected?.id,
                    isLoading = false,
                )
                if (selected != null) selectGroup(selected.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableSession.value = mutableSession.value.copy(isLoading = false, loadFailed = true)
            }
        }
    }

    fun selectGroup(groupId: String) {
        if (mutableSession.value.saveStatus == SaveStatus.Pending ||
            (
                mutableSession.value.saveStatus == SaveStatus.Uncertain &&
                    groupId != preferences.getString("pending_save_group", null)
                )
        ) {
            return
        }
        if (mutableSession.value.groups.none { it.id == groupId }) return
        preferences.edit().putString("group", groupId).apply()
        mutableSession.value =
            mutableSession.value.copy(groupId = groupId, memberId = preferences.getString("member:$groupId", null))
        refreshGroup()
    }

    fun togglePrivacy() {
        mutableSession.value = mutableSession.value.copy(hideAmounts = !mutableSession.value.hideAmounts)
    }

    fun refreshGroup() = loadGroup(markHistoryChecked = false)

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    private fun loadGroup(markHistoryChecked: Boolean) {
        val groupId = mutableSession.value.groupId ?: return
        mutableHome.value = HomeState(isLoading = true)
        viewModelScope.launch {
            try {
                val data = repository.loadGroupOverview(groupId)
                if (mutableSession.value.groupId != groupId) return@launch
                val storedId = mutableSession.value.memberId?.takeIf { id -> data.members.any { it.id == id } }
                val memberId = storedId ?: DEVELOPMENT_MEMBER_ID.takeIf {
                    groupId == DEVELOPMENT_GROUP_ID && data.members.any { member -> member.id == it }
                }
                if (memberId == null) {
                    preferences.edit().remove("member:$groupId").apply()
                } else {
                    preferences.edit().putString("member:$groupId", memberId).apply()
                }
                mutableSession.value = mutableSession.value.copy(
                    memberId = memberId,
                    historyChecked = mutableSession.value.historyChecked || markHistoryChecked,
                )
                mutableHome.value = HomeState(data = data.copy(currentMemberId = memberId), isLoading = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (mutableSession.value.groupId ==
                    groupId
                ) {
                    mutableHome.value = HomeState(isLoading = false, loadFailed = true)
                }
            }
        }
    }

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    fun createGroup(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || mutableSession.value.isCreatingGroup) return
        mutableSession.value = mutableSession.value.copy(isCreatingGroup = true, createGroupError = null)
        viewModelScope.launch {
            try {
                val group = repository.createGroup(trimmed)
                val member = repository.createMember(group.id, DEVELOPMENT_MEMBER_NAME)
                preferences.edit().putString("member:${group.id}", member.id).apply()
                val groups = repository.loadGroups()
                mutableSession.value = mutableSession.value.copy(groups = groups, isCreatingGroup = false)
                selectGroup(group.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableSession.value = mutableSession.value.copy(
                    isCreatingGroup = false,
                    createGroupError = "Could not finish creating the group. Refresh groups before trying again.",
                )
            }
        }
    }

    @Suppress("TooGenericExceptionCaught", "SwallowedException", "CyclomaticComplexMethod", "ReturnCount")
    fun save(expense: NewExpense) {
        val groupId = mutableSession.value.groupId ?: return
        if (mutableSession.value.saveStatus == SaveStatus.Pending ||
            mutableSession.value.saveStatus == SaveStatus.Uncertain
        ) {
            return
        }
        if (!preferences.edit().putString("pending_save_group", groupId).commit()) {
            mutableSession.value = mutableSession.value.copy(
                saveStatus = SaveStatus.ConnectionFailed,
                saveMessage = "Could not prepare a safe save. Try again.",
            )
            return
        }
        mutableSession.value =
            mutableSession.value.copy(saveStatus = SaveStatus.Pending, saveMessage = null, historyChecked = false)
        viewModelScope.launch {
            try {
                repository.createExpense(groupId, expense)
                preferences.edit().remove("pending_save_group").apply()
                mutableSession.value = mutableSession.value.copy(saveStatus = SaveStatus.Confirmed)
                try {
                    val data = repository.loadGroupOverview(groupId)
                    if (mutableSession.value.groupId == groupId) {
                        mutableHome.value =
                            HomeState(
                                data = data.copy(currentMemberId = mutableSession.value.memberId),
                                isLoading = false,
                            )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    mutableSession.value = mutableSession.value.copy(saveStatus = SaveStatus.ReloadFailed)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiFailure.Uncertain) {
                mutableSession.value = mutableSession.value.copy(saveStatus = SaveStatus.Uncertain)
            } catch (e: ApiFailure.Connection) {
                preferences.edit().remove("pending_save_group").apply()
                mutableSession.value = mutableSession.value.copy(saveStatus = SaveStatus.ConnectionFailed)
            } catch (e: ApiFailure.Rejected) {
                preferences.edit().remove("pending_save_group").apply()
                val message = when (e.code) {
                    "GROUP_TRANSACTION_LIMIT_REACHED" -> "This group is full."
                    "INVALID_CATEGORY", "INVALID_PARTICIPANT", "INVALID_REQUEST" -> "Check the selected fields."
                    else -> "The server rejected this expense (${e.code})."
                }
                mutableSession.value =
                    mutableSession.value.copy(saveStatus = SaveStatus.Rejected, saveMessage = message)
            } catch (e: Exception) {
                mutableSession.value = mutableSession.value.copy(saveStatus = SaveStatus.Uncertain)
            }
        }
    }

    fun checkHistory() {
        if (mutableSession.value.saveStatus != SaveStatus.Uncertain &&
            mutableSession.value.saveStatus != SaveStatus.ReloadFailed
        ) {
            return
        }
        loadGroup(markHistoryChecked = true)
    }

    fun dismissSaveStatus() {
        if (mutableSession.value.saveStatus != SaveStatus.Pending &&
            (mutableSession.value.saveStatus != SaveStatus.Uncertain || mutableSession.value.historyChecked)
        ) {
            preferences.edit().remove("pending_save_group").apply()
            mutableSession.value = mutableSession.value.copy(saveStatus = SaveStatus.Idle, saveMessage = null)
        }
    }
}
