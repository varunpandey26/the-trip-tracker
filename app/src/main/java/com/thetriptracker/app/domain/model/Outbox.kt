package com.thetriptracker.app.domain.model

/** What kind of change to one of my expenses is waiting for the server. */
enum class OutboxKind { ADD, EDIT, DELETE }

/**
 * One of my own expense changes, kept on the phone until the server has it (docs/offline-and-sync.md).
 * Firestore drops a refused write from the phone, so this is what lets a refused entry stay visible.
 */
data class OutboxEntry(
    val expenseId: String,
    val kind: OutboxKind,
    /** Device time of the change; an edit or delete also writes it as `updatedAtDevice`. */
    val at: Long,
    val amountMinor: Long,
    val categoryId: String,
    val note: String,
    /** The phone has shown the change as waiting to sync, so a later absence means something. */
    val seen: Boolean = false,
    val rejected: Boolean = false,
)

/** What the phone currently knows about one expense document. */
data class DocState(val pending: Boolean, val updatedAtDevice: Long?)

object OutboxRules {

    /**
     * Updates the waiting changes against the latest expense snapshot ([docs] by expense ID).
     * Confirmed changes are dropped; refused ones are marked rejected and kept until dismissed.
     *
     * - Add: confirmed once the document is there and not pending; refused if it was seen and is now gone.
     * - Edit or delete: confirmed once the server copy carries this change's time; refused if it
     *   was seen and the server copy (no longer pending) carries a different time.
     */
    fun reconcile(entries: List<OutboxEntry>, docs: Map<String, DocState>): List<OutboxEntry> =
        entries.mapNotNull { e ->
            if (e.rejected) return@mapNotNull e
            val doc = docs[e.expenseId]
            when {
                doc != null && doc.pending -> e.copy(seen = true)
                e.kind == OutboxKind.ADD -> when {
                    doc != null -> null
                    e.seen -> e.copy(rejected = true)
                    else -> e
                }
                doc == null -> if (e.seen) e.copy(rejected = true) else e
                doc.updatedAtDevice == e.at -> null
                e.seen -> e.copy(rejected = true)
                else -> e
            }
        }
}
