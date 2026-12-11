package com.thetriptracker.app.domain.money

/** Who pays whom, and whether the trip may close (docs/money-math.md §4–5, docs/settlements.md). */
object SettlementPlan {

    /**
     * Greedy matching: the person who owes the most pays the person owed the most, for the smaller
     * of the two amounts, until every balance is zero. At most (people with a balance − 1) lines.
     * Ties go to the earlier joiner, then the lower uid, so every phone shows the same list.
     */
    fun whoPaysWhom(members: List<Member>, balances: Map<String, MemberBalance>): List<SettlementLine> {
        val byUid = members.associateBy { it.uid }
        val left = balances.entries
            .filter { it.value.net != 0L }
            .map { (uid, b) -> Open(byUid[uid] ?: throw IllegalArgumentException("Unknown member $uid"), b.net) }

        val creditors = left.filter { it.amount > 0 }.toMutableList()
        val debtors = left.filter { it.amount < 0 }.onEach { it.amount = -it.amount }.toMutableList()
        val lines = ArrayList<SettlementLine>()
        while (debtors.isNotEmpty() && creditors.isNotEmpty()) {
            val debtor = debtors.minWith(MostFirst)
            val creditor = creditors.minWith(MostFirst)
            val amount = minOf(debtor.amount, creditor.amount)
            lines += SettlementLine(from = debtor.member.uid, to = creditor.member.uid, amount = amount)
            debtor.amount -= amount
            creditor.amount -= amount
            if (debtor.amount == 0L) debtors.remove(debtor)
            if (creditor.amount == 0L) creditors.remove(creditor)
        }
        check(debtors.isEmpty() && creditors.isEmpty()) { "Net balances do not sum to zero" }
        return lines
    }

    /** The lines that would close [uid]'s balance: recorded as force-settled when the admin picks "Already settled, remove!". */
    fun linesFor(uid: String, members: List<Member>, balances: Map<String, MemberBalance>): List<SettlementLine> =
        whoPaysWhom(members, balances).filter { it.from == uid || it.to == uid }

    /** The trip can close only when every balance is exactly zero and no "I've paid" claim is still waiting. */
    fun canClose(balances: Map<String, MemberBalance>, settlements: List<Settlement>): Boolean =
        balances.values.all { it.net == 0L } && settlements.none { it.status == SettlementStatus.CLAIMED }

    private class Open(val member: Member, var amount: Long)

    private val MostFirst: Comparator<Open> =
        compareByDescending<Open> { it.amount }.thenComparator { a, b -> JoinOrder.compare(a.member, b.member) }
}
