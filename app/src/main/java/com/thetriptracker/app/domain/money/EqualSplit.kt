package com.thetriptracker.app.domain.money

/** FNV-1a, 32-bit, over UTF-8 bytes. Must match the server's TypeScript copy bit for bit. */
object Fnv1a {
    private const val OFFSET_BASIS = 0x811c9dc5L
    private const val PRIME = 0x01000193L
    private const val MASK = 0xffffffffL

    /** The hash as an unsigned 32-bit value held in a Long. */
    fun hash32(text: String): Long {
        var h = OFFSET_BASIS
        for (b in text.encodeToByteArray()) {
            h = h xor (b.toLong() and 0xff)
            h = (h * PRIME) and MASK
        }
        return h
    }
}

/**
 * Equal split with deterministic rounding (docs/money-math.md §2):
 * everyone gets `amount / n`; the `amount % n` leftover units go one each to consecutive
 * participants in join order, starting at `fnv1a32(expenseId) % n` and wrapping round.
 */
object EqualSplit {

    /** Shares by uid, in join order. Throws [IllegalArgumentException] for an amount ≤ 0, no participants or a repeated uid. */
    fun split(expenseId: String, amount: Long, participants: List<Member>): Map<String, Long> {
        require(amount > 0) { "Amount must be more than zero" }
        require(participants.isNotEmpty()) { "An expense needs at least one participant" }
        require(participants.map { it.uid }.toSet().size == participants.size) { "A participant is listed twice" }

        val ordered = participants.sortedWith(JoinOrder)
        val n = ordered.size
        val base = amount / n
        val remainder = (amount % n).toInt()
        val start = (Fnv1a.hash32(expenseId) % n).toInt()

        val shares = LinkedHashMap<String, Long>(n)
        ordered.forEach { shares[it.uid] = base }
        for (i in 0 until remainder) {
            val uid = ordered[(start + i) % n].uid
            shares[uid] = shares.getValue(uid) + 1
        }
        return shares
    }
}
