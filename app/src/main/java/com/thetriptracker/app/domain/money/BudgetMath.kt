package com.thetriptracker.app.domain.money

/**
 * Budget share, percentages and alerts (docs/budget-and-alerts.md, docs/money-math.md §9).
 * The budget is only an estimate: nothing here blocks or limits anything.
 */
object BudgetMath {

    val THRESHOLDS = listOf(80, 100)

    data class Summary(
        /** Budget ÷ current members, rounded down (for display). 0 when there is no budget. */
        val share: Long,
        /** Everything paid (removed members included) ÷ budget, in whole percent; null with no budget. */
        val groupPercent: Long?,
        /** Paid ÷ share per current member, in whole percent, rounded down; null with no budget. */
        val personPercent: Map<String, Long?>,
    )

    /** An alert that is due. [uid] is null for the group alert. */
    data class Alert(val uid: String?, val threshold: Int) {
        /** Stable key for "already fired" bookkeeping, e.g. `group:80` or `person:<uid>:100`. */
        val key: String get() = if (uid == null) "group:$threshold" else "person:$uid:$threshold"
    }

    fun summary(budget: Long, members: List<Member>, paid: Map<String, Long>): Summary {
        val current = currentMembers(members)
        val n = current.size.toLong()
        val hasBudget = budget > 0
        return Summary(
            share = if (hasBudget && n > 0) budget / n else 0,
            groupPercent = if (hasBudget) percent(paid.values.sum(), 1, budget) else null,
            personPercent = current.associate { m ->
                m.uid to if (hasBudget) percent(paid[m.uid] ?: 0, n, budget) else null
            },
        )
    }

    /**
     * Every threshold reached and not in [alreadyFired]: group 80 and 100, then each current
     * member in join order, 80 before 100. Changing or resetting the budget re-arms them all
     * (the caller clears its fired set).
     */
    fun dueAlerts(budget: Long, members: List<Member>, paid: Map<String, Long>, alreadyFired: Set<String>): List<Alert> {
        if (budget <= 0) return emptyList()
        val current = currentMembers(members)
        val n = current.size.toLong()
        val due = ArrayList<Alert>()
        val total = paid.values.sum()
        for (t in THRESHOLDS) if (reached(total, 1, budget, t)) due += Alert(null, t)
        for (m in current) {
            val p = paid[m.uid] ?: 0
            for (t in THRESHOLDS) if (reached(p, n, budget, t)) due += Alert(m.uid, t)
        }
        return due.filterNot { it.key in alreadyFired }
    }

    /** "Reset the budget meter": the new budget is what has been spent so far, so the meter reads 100%. */
    fun resetToCurrentSpend(paid: Map<String, Long>): Long = paid.values.sum()

    private fun currentMembers(members: List<Member>) = members.filterNot { it.isRemoved }.sortedWith(JoinOrder)

    /** paid × members × 100 ÷ budget, rounded down, without going through a rounded share. */
    private fun percent(paid: Long, members: Long, budget: Long): Long =
        Math.multiplyExact(Math.multiplyExact(paid, members), 100L) / budget

    private fun reached(paid: Long, members: Long, budget: Long, threshold: Int): Boolean =
        Math.multiplyExact(Math.multiplyExact(paid, members), 100L) >= Math.multiplyExact(budget, threshold.toLong())
}
