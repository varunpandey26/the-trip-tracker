package com.thetriptracker.app.domain.model

/** Trip lifecycle (docs/trip-lifecycle.md). */
enum class TripState(val wire: String) {
    ACTIVE("active"),
    CLOSING("closing"),
    CLOSED("closed"),
    ;

    companion object {
        fun fromWire(value: String?): TripState = entries.firstOrNull { it.wire == value } ?: ACTIVE
    }
}

enum class MemberRole { ADMIN, MEMBER }

data class TripInfo(
    val id: String,
    val name: String,
    val state: TripState,
    /** ISO 4217 code, from the creator's region. */
    val currency: String,
    val budgetMinor: Long,
    val memberCount: Int,
    /** Six characters, shown as XXX-XXX. */
    val code: String,
    val adminUid: String,
    val joiningOpen: Boolean,
    /** Epoch millis; null until the server time arrives. */
    val createdAt: Long?,
    /** How many people have ever joined (removed ones included); new expenses record it as joinSeq. */
    val joinedCount: Int = 0,
)

data class TripMember(
    val uid: String,
    /** The Google account name. */
    val displayName: String,
    /** The person's one nickname for all trips; empty if none. */
    val nickname: String,
    val photoUrl: String?,
    val role: MemberRole,
    val joinedAt: Long?,
    val removed: Boolean,
    /** What this member's phone last reported for the end-trip gate: entries waiting, and when. Null if never. */
    val syncPending: Int? = null,
    val syncReportedAt: Long? = null,
)

/** The six-character trip code (docs/data-model.md, "Trip code"). Mirrors functions/src/rules.ts. */
object TripCode {
    const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    const val LENGTH = 6

    /** "abc-def" → "ABCDEF"; null if it can't be a code. */
    fun normalize(input: String): String? {
        val code = input.filterNot { it == '-' || it.isWhitespace() }.uppercase()
        return code.takeIf { it.length == LENGTH && it.all { ch -> ch in ALPHABET } }
    }

    /** "ABCDEF" → "ABC-DEF". */
    fun format(code: String): String = if (code.length == LENGTH) "${code.take(3)}-${code.drop(3)}" else code

    /** What the code box shows while typing: capitals, only code characters, dash after three. */
    fun typing(input: String): String {
        val raw = input.filterNot { it == '-' || it.isWhitespace() }.uppercase().filter { it in ALPHABET }.take(LENGTH)
        return if (raw.length > 3) "${raw.take(3)}-${raw.drop(3)}" else raw
    }
}

/**
 * The member as the money engine sees them. Removal details (time and mode) arrive with member
 * removal in Phase 4; until then nobody can be removed, so there is none to pass on.
 */
fun TripMember.toMoney() = com.thetriptracker.app.domain.money.Member(uid = uid, joinedAt = joinedAt ?: 0L)
