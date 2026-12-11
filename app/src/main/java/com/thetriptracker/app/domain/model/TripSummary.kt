package com.thetriptracker.app.domain.model

import com.thetriptracker.app.domain.money.BudgetMath
import com.thetriptracker.app.domain.money.JoinOrder
import com.thetriptracker.app.domain.money.Member

/** One person's line on the dashboard: what they paid and that as a percentage of their budget share. */
data class PersonPaid(val uid: String, val paid: Long, val percentOfShare: Long?)

/**
 * The live dashboard numbers (docs/ui-screens.md, "Live dashboard"), computed on the phone from the
 * synced expenses so they update instantly, offline too. Deleted expenses don't count.
 */
data class TripSummary(
    val total: Long,
    /** Total ÷ budget in whole percent; null without a budget. */
    val percentOfBudget: Long?,
    /** Budget ÷ current members, rounded down. */
    val budgetShare: Long,
    /** Spending per category id, biggest first (ties by id, so every phone shows the same order). */
    val byCategory: List<Pair<String, Long>>,
    /** Current members in join order. */
    val people: List<PersonPaid>,
    val expenseCount: Int,
) {
    companion object {
        fun of(budget: Long, members: List<Member>, expenses: List<TripExpense>): TripSummary {
            val live = expenses.filterNot { it.deleted }
            val paid = live.groupBy { it.paidBy }.mapValues { (_, list) -> list.sumOf { it.amountMinor } }
            val budgetSummary = BudgetMath.summary(budget, members, paid)
            val byCategory = live.groupBy { it.categoryId }
                .map { (id, list) -> id to list.sumOf { it.amountMinor } }
                .sortedWith(compareByDescending<Pair<String, Long>> { it.second }.thenBy { it.first })
            val people = members.filterNot { it.isRemoved }.sortedWith(JoinOrder).map { m ->
                PersonPaid(m.uid, paid[m.uid] ?: 0, budgetSummary.personPercent[m.uid])
            }
            return TripSummary(
                total = paid.values.sum(),
                percentOfBudget = budgetSummary.groupPercent,
                budgetShare = budgetSummary.share,
                byCategory = byCategory,
                people = people,
                expenseCount = live.size,
            )
        }
    }
}
