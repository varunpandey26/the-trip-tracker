package com.thetriptracker.app.data.expenses

import android.util.Log
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.thetriptracker.app.domain.model.AuditEntry
import com.thetriptracker.app.domain.model.Category
import com.thetriptracker.app.domain.model.DocState
import com.thetriptracker.app.domain.model.OutboxEntry
import com.thetriptracker.app.domain.model.OutboxKind
import com.thetriptracker.app.domain.model.GeoFix
import com.thetriptracker.app.domain.model.TripExpense
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.time.Clock

/** A new expense as the add-expense sheet hands it over. Shares come from the money engine. */
data class NewExpense(
    val id: String,
    val paidBy: String,
    val amountMinor: Long,
    val categoryId: String,
    val note: String,
    val participants: List<String>,
    val sharesMinor: Map<String, Long>,
    val location: GeoFix?,
    val place: String?,
    /**
     * How many people had joined when the expense was made. The server uses it so later joiners
     * can never be added to this expense (firebase/firestore.rules).
     */
    val joinSeq: Int,
    /** [com.thetriptracker.app.domain.model.ReceiptSizing.FILE_NAME] when a photo is attached; it uploads separately. */
    val receipt: String? = null,
)

/** What an edit may change. Where, when and who paid stay as they were (docs/location.md). */
data class ExpenseEdit(
    val amountMinor: Long,
    val categoryId: String,
    val note: String,
    val participants: List<String>,
    val sharesMinor: Map<String, Long>,
)

/**
 * Expenses, custom categories and the activity log of a live trip (docs/data-model.md).
 * Phones write their own expenses straight to Firestore so it works offline: writes are queued
 * locally and the listeners show them at once. The security rules decide what the server keeps.
 */
class ExpenseRepository(private val db: FirebaseFirestore, private val clock: Clock, private val outbox: Outbox) {

    /** My changes not confirmed yet, including refused ones kept until dismissed. */
    fun outbox(tripId: String): Flow<List<OutboxEntry>> = outbox.entries(tripId)

    fun dismissRejected(tripId: String, entry: OutboxEntry) = outbox.dismiss(tripId, entry.expenseId, entry.at)

    /** A new random expense ID (made on the phone, no network needed). */
    fun newExpenseId(): String = db.collection("ids").document().id

    /** Every expense of the trip, deleted ones included (the caller decides), newest first. */
    fun expenses(tripId: String): Flow<List<TripExpense>> = callbackFlow {
        // Metadata changes too, so an expense stops showing as pending once the server has it.
        val reg = db.collection("trips/$tripId/expenses").addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
            if (error != null) {
                Log.w(TAG, "Expenses listener failed", error)
                return@addSnapshotListener
            }
            if (snap != null) {
                trySend(snap.documents.mapNotNull { it.toExpense() }.sortedByDescending { it.createdAt })
                outbox.reconcile(tripId, snap.documents.associate { it.id to DocState(it.metadata.hasPendingWrites(), it.getLong("updatedAtDevice")) })
            }
        }
        awaitClose { reg.remove() }
    }

    /** The trip's custom categories in the order they were added. */
    fun customCategories(tripId: String): Flow<List<Category>> = callbackFlow {
        val reg = db.collection("trips/$tripId/categories").addSnapshotListener { snap, error ->
            if (error != null || snap == null) return@addSnapshotListener
            trySend(
                snap.documents
                    .sortedBy { it.millis("createdAt") ?: Long.MAX_VALUE }
                    .map {
                        Category(
                            id = it.id,
                            name = it.getString("name").orEmpty(),
                            colorKey = it.getString("colorKey") ?: "slate",
                            iconKey = it.getString("iconKey") ?: "sparkle",
                            custom = true,
                        )
                    },
            )
        }
        awaitClose { reg.remove() }
    }

    /** The newest [limit] activity entries. Only listen while the Activity screen is open (cost rule). */
    fun auditLog(tripId: String, limit: Long = 300): Flow<List<AuditEntry>> = callbackFlow {
        val query = db.collection("trips/$tripId/auditLog").orderBy("at", Query.Direction.DESCENDING).limit(limit)
        val reg = query.addSnapshotListener { snap, error ->
            if (error != null || snap == null) return@addSnapshotListener
            trySend(snap.documents.map { it.toAuditEntry() })
        }
        awaitClose { reg.remove() }
    }

    /** Saves at once on the phone; it reaches the server when there is a connection. */
    fun add(tripId: String, expense: NewExpense) {
        val now = clock.millis()
        outbox.record(tripId, OutboxEntry(expense.id, OutboxKind.ADD, now, expense.amountMinor, expense.categoryId, expense.note))
        val data = hashMapOf<String, Any?>(
            "paidBy" to expense.paidBy,
            "amountMinor" to expense.amountMinor,
            "categoryId" to expense.categoryId,
            "note" to expense.note,
            "participants" to expense.participants,
            "sharesMinor" to expense.sharesMinor,
            "createdAt" to FieldValue.serverTimestamp(),
            "createdAtDevice" to now,
            "updatedAtDevice" to null,
            "location" to expense.location?.let {
                mapOf("lat" to it.lat, "lng" to it.lng, "accuracyM" to it.accuracyM.toDouble(), "capturedAt" to it.capturedAt)
            },
            "locationNote" to if (expense.location == null) LOCATION_NOT_CAPTURED else null,
            "place" to expense.place,
            "deleted" to false,
            "joinSeq" to expense.joinSeq,
        )
        if (expense.receipt != null) data["receipt"] = expense.receipt
        // Not awaited: the task finishes only when the server confirms, which may be much later.
        db.document("trips/$tripId/expenses/${expense.id}").set(data).addOnFailureListener {
            Log.w(TAG, "Expense rejected", it)
            outbox.markRejected(tripId, expense.id, now)
        }
    }

    fun edit(tripId: String, expenseId: String, edit: ExpenseEdit) {
        val now = clock.millis()
        outbox.record(tripId, OutboxEntry(expenseId, OutboxKind.EDIT, now, edit.amountMinor, edit.categoryId, edit.note))
        db.document("trips/$tripId/expenses/$expenseId")
            .update(
                mapOf(
                    "amountMinor" to edit.amountMinor,
                    "categoryId" to edit.categoryId,
                    "note" to edit.note,
                    "participants" to edit.participants,
                    "sharesMinor" to edit.sharesMinor,
                    "updatedAtDevice" to now,
                ),
            )
            .addOnFailureListener {
                Log.w(TAG, "Edit rejected", it)
                outbox.markRejected(tripId, expenseId, now)
            }
    }

    /** Soft delete: gone from totals and balances, kept in the activity log. */
    fun delete(tripId: String, expense: TripExpense) {
        val now = clock.millis()
        outbox.record(tripId, OutboxEntry(expense.id, OutboxKind.DELETE, now, expense.amountMinor, expense.categoryId, expense.note))
        db.document("trips/$tripId/expenses/${expense.id}")
            .update(mapOf("deleted" to true, "updatedAtDevice" to now))
            .addOnFailureListener {
                Log.w(TAG, "Delete rejected", it)
                outbox.markRejected(tripId, expense.id, now)
            }
    }

    private fun DocumentSnapshot.toExpense(): TripExpense? {
        val amount = getLong("amountMinor") ?: return null
        val device = getLong("createdAtDevice") ?: 0L
        @Suppress("UNCHECKED_CAST")
        val location = (get("location") as? Map<String, Any?>)?.let { m ->
            val lat = (m["lat"] as? Number)?.toDouble()
            val lng = (m["lng"] as? Number)?.toDouble()
            if (lat == null || lng == null) {
                null
            } else {
                GeoFix(lat, lng, (m["accuracyM"] as? Number)?.toFloat() ?: 0f, (m["capturedAt"] as? Number)?.toLong() ?: device)
            }
        }
        @Suppress("UNCHECKED_CAST")
        val shares = (get("sharesMinor") as? Map<String, Any?>).orEmpty().mapNotNull { (k, v) -> (v as? Number)?.let { k to it.toLong() } }.toMap()
        @Suppress("UNCHECKED_CAST")
        val participants = (get("participants") as? List<String>).orEmpty()
        return TripExpense(
            id = id,
            paidBy = getString("paidBy").orEmpty(),
            amountMinor = amount,
            categoryId = getString("categoryId") ?: "other",
            note = getString("note").orEmpty(),
            participants = participants,
            sharesMinor = shares,
            createdAt = millis("createdAt") ?: device,
            createdAtDevice = device,
            updatedAtDevice = getLong("updatedAtDevice"),
            location = location,
            place = getString("place"),
            deleted = getBoolean("deleted") ?: false,
            pending = metadata.hasPendingWrites(),
            receipt = getString("receipt"),
        )
    }

    private fun DocumentSnapshot.toAuditEntry(): AuditEntry {
        val all = data.orEmpty()
        return AuditEntry(
            id = id,
            type = getString("type").orEmpty(),
            actorUid = getString("actorUid").orEmpty(),
            at = millis("at"),
            deviceAt = (all["deviceAt"] as? Number)?.toLong(),
            fields = all - setOf("type", "actorUid", "at", "deviceAt"),
        )
    }

    private fun DocumentSnapshot.millis(field: String): Long? =
        getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time

    companion object {
        const val LOCATION_NOT_CAPTURED = "not captured"
        private const val TAG = "ExpenseRepository"
    }
}
