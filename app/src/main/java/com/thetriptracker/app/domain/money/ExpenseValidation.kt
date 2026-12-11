package com.thetriptracker.app.domain.money

/** Why an expense cannot be saved. The server rules enforce the same checks. */
enum class ExpenseProblem(val wire: String) {
    NON_POSITIVE_AMOUNT("non_positive_amount"),
    NO_PARTICIPANTS("no_participants"),
    DUPLICATE_PARTICIPANT("duplicate_participant"),
    PAYER_NOT_MEMBER("payer_not_member"),
    PARTICIPANT_NOT_MEMBER("participant_not_member"),

    /** A late joiner cannot be added to an expense from before they joined (docs/money-math.md §7). */
    PARTICIPANT_JOINED_LATER("participant_joined_later"),

    /** A removed member can neither pay nor be included after their removal. */
    MEMBER_REMOVED("member_removed"),
    ;

    companion object {
        fun fromWire(value: String): ExpenseProblem =
            entries.firstOrNull { it.wire == value } ?: throw IllegalArgumentException("Unknown expense problem $value")
    }
}

object ExpenseValidation {

    /** The first problem with [expense] against the trip's [members], or null if it can be saved. */
    fun check(expense: Expense, members: List<Member>): ExpenseProblem? {
        val byUid = members.associateBy { it.uid }
        fun removedBy(m: Member) = m.removal != null && m.removal.at <= expense.createdAt

        if (expense.amount <= 0) return ExpenseProblem.NON_POSITIVE_AMOUNT
        if (expense.participants.isEmpty()) return ExpenseProblem.NO_PARTICIPANTS
        if (expense.participants.toSet().size != expense.participants.size) return ExpenseProblem.DUPLICATE_PARTICIPANT

        val payer = byUid[expense.paidBy] ?: return ExpenseProblem.PAYER_NOT_MEMBER
        if (removedBy(payer)) return ExpenseProblem.MEMBER_REMOVED

        for (uid in expense.participants) {
            val m = byUid[uid] ?: return ExpenseProblem.PARTICIPANT_NOT_MEMBER
            if (removedBy(m)) return ExpenseProblem.MEMBER_REMOVED
            if (m.joinedAt > expense.createdAt) return ExpenseProblem.PARTICIPANT_JOINED_LATER
        }
        return null
    }
}
