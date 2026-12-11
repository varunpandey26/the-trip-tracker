package com.thetriptracker.app.domain.model

import com.thetriptracker.app.domain.money.Member
import org.junit.Assert.assertEquals
import org.junit.Test

class TripSummaryTest {

    private val members = listOf(Member("a", joinedAt = 1), Member("b", joinedAt = 2), Member("c", joinedAt = 3))

    private fun expense(id: String, paidBy: String, amount: Long, category: String, deleted: Boolean = false) = TripExpense(
        id = id, paidBy = paidBy, amountMinor = amount, categoryId = category, note = "", participants = listOf("a", "b", "c"),
        sharesMinor = emptyMap(), createdAt = 10, createdAtDevice = 10, updatedAtDevice = null, location = null,
        place = null, deleted = deleted, pending = false,
    )

    @Test
    fun `with no expenses everything is zero`() {
        val s = TripSummary.of(budget = 30_000_00, members = members, expenses = emptyList())
        assertEquals(0, s.total)
        assertEquals(0L, s.percentOfBudget)
        assertEquals(10_000_00, s.budgetShare)
        assertEquals(emptyList<Pair<String, Long>>(), s.byCategory)
        assertEquals(listOf(0L, 0L, 0L), s.people.map { it.paid })
    }

    @Test
    fun `totals, categories biggest first, and paid against each person's share`() {
        val s = TripSummary.of(
            budget = 30_000_00,
            members = members,
            expenses = listOf(
                expense("1", "a", 12_000_00, "fuel"),
                expense("2", "b", 3_000_00, "food"),
                expense("3", "a", 3_000_00, "stay"),
                expense("4", "c", 9_999_00, "fun", deleted = true),
            ),
        )
        assertEquals(18_000_00, s.total)
        assertEquals(60L, s.percentOfBudget)
        assertEquals(3, s.expenseCount)
        // Food and Stay tie; the id breaks the tie so every phone shows the same order.
        assertEquals(listOf("fuel" to 12_000_00L, "food" to 3_000_00L, "stay" to 3_000_00L), s.byCategory)
        // a paid 15,000 of a 10,000 share: 150% (shown in a neutral colour, not red).
        assertEquals(listOf(150L, 30L, 0L), s.people.map { it.percentOfShare })
        assertEquals(listOf("a", "b", "c"), s.people.map { it.uid })
    }
}
