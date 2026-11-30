package com.example.expensesmanager.data

data class GroupOverview(
    val groupId: String,
    val groupName: String,
    val currentMemberId: String?,
    val memberNames: List<String>,
    val expenses: List<ExpenseSummary>,
    val settlementAmounts: List<MemberAmount>,
    val members: List<Member> = emptyList(),
    val categories: List<Category> = emptyList(),
)

data class Group(val id: String, val name: String)
data class Member(val id: String, val name: String)
data class Category(val id: String, val name: String)
data class NewExpense(
    val amount: String,
    val categoryId: String,
    val payerId: String,
    val date: String,
    val receiverIds: List<String>,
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
    suspend fun loadGroups(): List<Group>
    suspend fun loadGroupOverview(groupId: String): GroupOverview
    suspend fun createExpense(groupId: String, expense: NewExpense): String
    suspend fun createGroup(name: String): Group
    suspend fun createMember(groupId: String, name: String): Member
}
