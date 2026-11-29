package com.example.expensesmanager.data

class SampleGroupRepository : GroupRepository {
    override suspend fun loadGroupOverview(groupId: String): GroupOverview {
        require(groupId == SAMPLE_GROUP_ID)
        return sampleOverview()
    }

    companion object {
        const val SAMPLE_GROUP_ID = "sample-group"

        fun sampleOverview() = GroupOverview(
            groupId = SAMPLE_GROUP_ID,
            groupName = "Sample household",
            currentMemberId = "sample-member-1",
            memberNames = listOf("Satoshi", "Ilaria"),
            expenses = listOf(
                ExpenseSummary(
                    id = "sample-expense-3",
                    amount = "8.00",
                    currency = "EUR",
                    payerName = "Satoshi",
                    date = "2026-11-29",
                    categoryName = "Coffee",
                ),
                ExpenseSummary(
                    id = "sample-expense-1",
                    amount = "10.00",
                    currency = "EUR",
                    payerName = "Satoshi",
                    date = "2026-11-28",
                    categoryName = "Groceries",
                ),
                ExpenseSummary(
                    id = "sample-expense-2",
                    amount = "6.00",
                    currency = "EUR",
                    payerName = "Ilaria",
                    date = "2026-11-28",
                    categoryName = "Coffee",
                ),
            ),
            settlementAmounts = listOf(
                MemberAmount(memberId = "sample-member-1", memberName = "Satoshi", amount = "6.00"),
                MemberAmount(memberId = "sample-member-2", memberName = "Ilaria", amount = "-6.00"),
            ),
        )
    }
}
