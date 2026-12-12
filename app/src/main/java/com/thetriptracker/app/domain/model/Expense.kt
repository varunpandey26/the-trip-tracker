package com.thetriptracker.app.domain.model

import com.thetriptracker.app.domain.money.Expense

/** Where an expense was added (docs/location.md). Coordinates are not money, so Double is fine. */
data class GeoFix(val lat: Double, val lng: Double, val accuracyM: Float, val capturedAt: Long) {
    companion object {
        /** A fix older than this is not used; the expense saves with "location not captured". */
        const val MAX_AGE_MS = 2 * 60 * 1000L
    }
}

/** An expense in a live trip (docs/data-model.md, "expenses"). Amounts are minor units. */
data class TripExpense(
    val id: String,
    val paidBy: String,
    val amountMinor: Long,
    val categoryId: String,
    val note: String,
    val participants: List<String>,
    val sharesMinor: Map<String, Long>,
    /** Server time (an estimate until it reaches the server); decides ordering. Epoch millis. */
    val createdAt: Long,
    val createdAtDevice: Long,
    val updatedAtDevice: Long?,
    val location: GeoFix?,
    val place: String?,
    val deleted: Boolean,
    /** Not on the server yet. */
    val pending: Boolean,
    /** File name of the receipt photo in Storage, if one was attached. */
    val receipt: String? = null,
) {
    fun toMoney() = Expense(id = id, paidBy = paidBy, amount = amountMinor, participants = participants, createdAt = createdAt, deleted = deleted)
}

/** One line of the activity log (docs/expenses-and-splits.md, "Audit log"). Written by the server. */
data class AuditEntry(
    val id: String,
    /** e.g. expense_added, expense_edited, member_joined. */
    val type: String,
    val actorUid: String,
    /** Server time; null until it arrives. */
    val at: Long?,
    /** When the person made the change on their phone, if it was recorded. */
    val deviceAt: Long?,
    /** The rest of the entry as stored: amountMinor, categoryId, note, changes, name, oldValue, newValue… */
    val fields: Map<String, Any?>,
)

/** What a member is called in lists: the nickname if set, otherwise the first name. */
val TripMember.shortName: String
    get() = nickname.ifBlank { displayName.substringBefore(' ').ifBlank { displayName } }.ifBlank { "Someone" }
