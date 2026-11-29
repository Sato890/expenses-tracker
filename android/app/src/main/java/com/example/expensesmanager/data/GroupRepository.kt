package com.example.expensesmanager.data

data class GroupOverview(
    val groupId: String,
    val groupName: String,
    val currentMemberId: String?,
    val memberNames: List<String>,
    val expenses: List<ExpenseSummary>,
    val settlementAmounts: List<MemberAmount>,
)

data class ExpenseSummary(
    val id: String,
    val amount: String,
    val currency: String,
    val payerName: String,
    val date: String,
    val categoryName: String,
)

data class MemberAmount(val memberId: String, val memberName: String, val amount: String)

interface GroupRepository {
    suspend fun loadGroupOverview(groupId: String): GroupOverview
}
