package com.thetriptracker.app.domain.money

/**
 * Paid, fair share, settlements and net balance per member (docs/money-math.md §3, §8).
 * Deleted expenses and unconfirmed settlements are ignored.
 */
object Balances {

    /**
     * Balances for every member (removed ones included), keyed by uid in join order.
     * Throws [IllegalArgumentException] if an expense or settlement names someone not in [members].
     */
    fun compute(
        members: List<Member>,
        expenses: List<Expense>,
        settlements: List<Settlement>,
    ): Map<String, MemberBalance> {
        val byUid = members.associateBy { it.uid }
        require(byUid.size == members.size) { "A member is listed twice" }
        fun member(uid: String) = byUid[uid] ?: throw IllegalArgumentException("Unknown member $uid")

        val paid = HashMap<String, Long>()
        val fairShare = HashMap<String, Long>()
        val sent = HashMap<String, Long>()
        val received = HashMap<String, Long>()

        for (expense in expenses) {
            if (expense.deleted) continue
            member(expense.paidBy)
            paid.merge(expense.paidBy, expense.amount, Long::plus)
            val shares = EqualSplit.split(expense.id, expense.amount, effectiveParticipants(expense, ::member))
            shares.forEach { (uid, share) -> fairShare.merge(uid, share, Long::plus) }
        }
        for (s in settlements) {
            if (!s.status.countsInBalances) continue
            member(s.from)
            member(s.to)
            sent.merge(s.from, s.amount, Long::plus)
            received.merge(s.to, s.amount, Long::plus)
        }

        val result = LinkedHashMap<String, MemberBalance>(members.size)
        for (m in members.sortedWith(JoinOrder)) {
            result[m.uid] = MemberBalance(
                paid = paid[m.uid] ?: 0,
                fairShare = fairShare[m.uid] ?: 0,
                sent = sent[m.uid] ?: 0,
                received = received[m.uid] ?: 0,
            )
        }
        return result
    }

    /**
     * Who shares the expense now. A member removed with "split between others" drops out, so the
     * whole expense is re-split among its remaining participants with the same rounding rule.
     * PROPOSED (not yet confirmed by the owner): if nobody would be left, the share stays where it was.
     */
    private fun effectiveParticipants(expense: Expense, member: (String) -> Member): List<Member> {
        val all = expense.participants.map(member)
        val remaining = all.filterNot { it.removal?.mode == RemovalMode.SPLIT_BETWEEN_OTHERS }
        return remaining.ifEmpty { all }
    }
}
