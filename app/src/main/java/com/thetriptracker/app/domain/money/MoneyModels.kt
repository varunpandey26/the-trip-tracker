package com.thetriptracker.app.domain.money

/*
 * Inputs and outputs of the money engine (docs/money-math.md). Pure Kotlin: no Android imports.
 * All amounts are Long minor units (paise/cents). Times are epoch millis.
 */

/** Join order everywhere in the money math: earlier joiner first, then the lower uid. */
internal val JoinOrder: Comparator<Member> = compareBy<Member> { it.joinedAt }.thenBy { it.uid }

data class Member(
    val uid: String,
    val joinedAt: Long,
    /** Set once the admin removed this member; removed members never come back as the same record. */
    val removal: Removal? = null,
) {
    val isRemoved: Boolean get() = removal != null
}

data class Removal(val at: Long, val mode: RemovalMode)

/** The admin's choice when removing a member (docs/trip-lifecycle.md, "Removing a member"). */
enum class RemovalMode(val wire: String) {
    /** Their share of every expense they were in is re-split among that expense's other participants. */
    SPLIT_BETWEEN_OTHERS("split_between_others"),

    /** They are owed money: shares stay, the others pay them back through settlements. */
    PAY_BACK_THROUGH_SETTLEMENTS("pay_back_through_settlements"),

    /** Settled outside the app: their lines are recorded as force-settled settlements. */
    SETTLED_OUTSIDE("settled_outside"),
    ;

    companion object {
        fun fromWire(value: String): RemovalMode =
            entries.firstOrNull { it.wire == value } ?: throw IllegalArgumentException("Unknown removal mode $value")
    }
}

data class Expense(
    val id: String,
    val paidBy: String,
    val amount: Long,
    val participants: List<String>,
    val createdAt: Long,
    /** Soft delete: gone from totals and balances, kept in the audit log. */
    val deleted: Boolean = false,
)

enum class SettlementStatus(val wire: String, val countsInBalances: Boolean) {
    /** Debtor tapped "I've paid"; waits for the person owed. Does not change balances. */
    CLAIMED("claimed", false),
    CONFIRMED("confirmed", true),
    REJECTED("rejected", false),

    /** Admin force-settled it, or it was settled outside the app on removal. */
    FORCE_SETTLED("force_settled", true),
    ;

    companion object {
        fun fromWire(value: String): SettlementStatus =
            entries.firstOrNull { it.wire == value } ?: throw IllegalArgumentException("Unknown settlement status $value")
    }
}

data class Settlement(
    val id: String,
    val from: String,
    val to: String,
    val amount: Long,
    val status: SettlementStatus,
)

/** One member's numbers. Positive [net] = owed money; negative = owes money. */
data class MemberBalance(
    val paid: Long,
    val fairShare: Long,
    val sent: Long,
    val received: Long,
) {
    val net: Long get() = paid - fairShare + sent - received
}

/** "[from] owes [to] [amount]". */
data class SettlementLine(val from: String, val to: String, val amount: Long)
