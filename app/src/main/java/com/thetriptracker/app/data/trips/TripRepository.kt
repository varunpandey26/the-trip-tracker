package com.thetriptracker.app.data.trips

import com.google.firebase.firestore.FieldValue
import android.util.Log
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.functions.FirebaseFunctions
import com.thetriptracker.app.data.network.ConnectivityMonitor
import com.google.firebase.functions.FirebaseFunctionsException
import com.google.firebase.functions.FirebaseFunctionsException.Code
import com.thetriptracker.app.domain.model.MemberRole
import com.thetriptracker.app.domain.model.TripInfo
import com.thetriptracker.app.domain.model.TripMember
import com.thetriptracker.app.domain.model.TripState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/** A message that can be shown to the person as it is. */
class UserFacingException(message: String, cause: Throwable? = null) : Exception(message, cause)

data class CreatedTrip(val tripId: String, val code: String)

/**
 * Live trips in Firestore (docs/data-model.md). Phones only read trips and members; every change goes
 * through the callable Cloud Functions in functions/src/index.ts, which do the real checks.
 * Expenses are written by the phone itself (see ExpenseRepository).
 */
class TripRepository(
    private val db: FirebaseFirestore,
    private val functions: FirebaseFunctions,
    private val connectivity: ConnectivityMonitor,
) {

    /** The trips [uid] is a current member of, newest first. Removed memberships are left out for now. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun myTrips(uid: String): Flow<List<TripInfo>> =
        snapshots(db.collectionGroup("members").whereEqualTo("uid", uid)) { docs ->
            docs.filter { it.get("removedAt") == null }.mapNotNull { it.reference.parent.parent?.id }
        }
            .map { it.orEmpty().sorted() }
            .distinctUntilChanged()
            .flatMapLatest { ids ->
                if (ids.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    combine(ids.map(::trip)) { trips ->
                        trips.filterNotNull().sortedByDescending { it.createdAt ?: Long.MAX_VALUE }
                    }
                }
            }

    /** One trip, live. Null if it doesn't exist or this person can no longer read it. */
    fun trip(tripId: String): Flow<TripInfo?> = callbackFlow {
        val reg = db.document("trips/$tripId").addSnapshotListener { snap, error ->
            trySend(if (error != null || snap == null || !snap.exists()) null else snap.toTrip())
        }
        awaitClose { reg.remove() }
    }

    /** Current members of a trip in join order. */
    fun members(tripId: String): Flow<List<TripMember>> =
        snapshots(db.collection("trips/$tripId/members")) { docs ->
            docs.map { it.toMember() }.sortedWith(compareBy<TripMember> { it.joinedAt ?: Long.MAX_VALUE }.thenBy { it.uid })
        }.map { it.orEmpty() }

    /** The person's one nickname for all trips ("" if none). */
    fun nickname(uid: String): Flow<String> = callbackFlow {
        val reg = db.document("users/$uid").addSnapshotListener { snap, _ ->
            trySend(snap?.getString("nickname").orEmpty())
        }
        awaitClose { reg.remove() }
    }

    suspend fun createTrip(name: String, budgetMinor: Long, currency: String): CreatedTrip {
        val data = call("createTrip", mapOf("name" to name, "budgetMinor" to budgetMinor, "currency" to currency))
        return CreatedTrip(tripId = data["tripId"] as String, code = data["code"] as String)
    }

    /** Joins by code; returns the trip ID. */
    suspend fun joinTrip(code: String): String = call("joinTrip", mapOf("code" to code))["tripId"] as String

    suspend fun setJoining(tripId: String, open: Boolean) {
        call("setJoining", mapOf("tripId" to tripId, "open" to open))
    }

    suspend fun setNickname(nickname: String) {
        call("setNickname", mapOf("nickname" to nickname))
    }

    /**
     * Tells the group how many of my changes are still waiting (the end-trip sync gate). Written only
     * when online, so the time says when this phone was last in touch.
     */
    fun reportSync(tripId: String, uid: String, pending: Int) {
        db.document("trips/$tripId/members/$uid")
            .update("sync", mapOf("pending" to pending, "at" to FieldValue.serverTimestamp()))
            .addOnFailureListener { Log.w(TAG, "Sync report refused", it) }
    }

    /** Ends the trip (active → closing). Admin only; needs a connection. */
    suspend fun endTrip(tripId: String) {
        call("endTrip", mapOf("tripId" to tripId))
    }

    /** Adds a custom category (needs a connection: the server checks the name, colour and icon are free). */
    suspend fun addCategory(tripId: String, name: String, colorKey: String, iconKey: String): String =
        call("addCategory", mapOf("tripId" to tripId, "name" to name, "colorKey" to colorKey, "iconKey" to iconKey))["categoryId"] as String

    /** Online-only actions (docs/offline-and-sync.md) fail at once when offline instead of waiting for a timeout. */
    private suspend fun call(name: String, data: Map<String, Any>): Map<*, *> = try {
        if (!connectivity.online.value) throw UserFacingException(NEEDS_CONNECTION)
        functions.getHttpsCallable(name).call(data).await().getData() as? Map<*, *> ?: emptyMap<String, Any>()
    } catch (e: FirebaseFunctionsException) {
        // The server's own messages are written for people; anything else is a connection problem.
        val readable = e.code in setOf(
            Code.NOT_FOUND, Code.INVALID_ARGUMENT, Code.PERMISSION_DENIED,
            Code.FAILED_PRECONDITION, Code.RESOURCE_EXHAUSTED, Code.UNAUTHENTICATED,
        )
        throw UserFacingException(if (readable && !e.message.isNullOrBlank()) e.message!! else OFFLINE, e)
    } catch (e: Exception) {
        if (e is kotlinx.coroutines.CancellationException || e is UserFacingException) throw e
        throw UserFacingException(OFFLINE, e)
    }

    private fun <T> snapshots(query: Query, transform: (List<DocumentSnapshot>) -> T): Flow<T?> = callbackFlow {
        val reg: ListenerRegistration = query.addSnapshotListener { snap, error ->
            trySend(if (error != null || snap == null) null else transform(snap.documents))
        }
        awaitClose { reg.remove() }
    }

    private fun DocumentSnapshot.toTrip() = TripInfo(
        id = id,
        name = getString("name").orEmpty(),
        state = TripState.fromWire(getString("state")),
        currency = getString("currency") ?: "INR",
        budgetMinor = getLong("estimatedBudgetMinor") ?: 0,
        memberCount = (getLong("memberCount") ?: 1).toInt(),
        code = getString("code").orEmpty(),
        adminUid = getString("adminUid").orEmpty(),
        joiningOpen = getBoolean("joiningOpen") ?: false,
        createdAt = millis("createdAt"),
        joinedCount = (get("joinOrder") as? List<*>)?.size ?: 0,
    )

    private fun DocumentSnapshot.toMember() = TripMember(
        uid = getString("uid") ?: id,
        displayName = getString("displayName").orEmpty(),
        nickname = getString("nickname").orEmpty(),
        photoUrl = getString("photoUrl"),
        role = if (getString("role") == "admin") MemberRole.ADMIN else MemberRole.MEMBER,
        joinedAt = millis("joinedAt"),
        removed = get("removedAt") != null,
        syncPending = (get("sync.pending") as? Number)?.toInt(),
        syncReportedAt = millis("sync.at"),
    )

    private fun DocumentSnapshot.millis(field: String): Long? =
        getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time

    companion object {
        private const val TAG = "TripRepository"
        const val OFFLINE = "Couldn't reach the server. Check your connection and try again."
        const val NEEDS_CONNECTION = "You're offline. This needs a connection, so try again when you have signal."
    }
}
