package com.thetriptracker.app.data.expenses

import android.util.Log
import com.thetriptracker.app.data.json.JsonFileStore
import com.thetriptracker.app.data.json.OutboxEntryJson
import com.thetriptracker.app.data.json.OutboxFile
import com.thetriptracker.app.domain.model.DocState
import com.thetriptracker.app.domain.model.OutboxEntry
import com.thetriptracker.app.domain.model.OutboxKind
import com.thetriptracker.app.domain.model.OutboxRules
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * My expense changes that the server hasn't confirmed, kept in `outbox/<tripId>.json` so a refused
 * one stays visible after the app restarts (docs/offline-and-sync.md). The rules are in [OutboxRules].
 * Changes run one at a time, in the order they were asked for.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class Outbox(private val store: JsonFileStore, io: CoroutineDispatcher) {

    private val scope = CoroutineScope(SupervisorJob() + io.limitedParallelism(1))
    private val byTrip = MutableStateFlow<Map<String, List<OutboxEntry>>>(emptyMap())

    fun entries(tripId: String): Flow<List<OutboxEntry>> =
        byTrip.map { it[tripId].orEmpty() }.distinctUntilChanged().onStart { change(tripId) { it } }

    fun record(tripId: String, entry: OutboxEntry) =
        change(tripId) { list -> list.filterNot { it.expenseId == entry.expenseId && it.kind == entry.kind && !it.rejected } + entry }

    /** The write failed while the app was watching it. */
    fun markRejected(tripId: String, expenseId: String, at: Long) =
        change(tripId) { list -> list.map { if (it.expenseId == expenseId && it.at == at) it.copy(rejected = true) else it } }

    fun dismiss(tripId: String, expenseId: String, at: Long) =
        change(tripId) { list -> list.filterNot { it.expenseId == expenseId && it.at == at } }

    fun reconcile(tripId: String, docs: Map<String, DocState>) = change(tripId) { OutboxRules.reconcile(it, docs) }

    private fun change(tripId: String, f: (List<OutboxEntry>) -> List<OutboxEntry>) = scope.launch {
        val current = byTrip.value[tripId] ?: load(tripId)
        val next = f(current)
        if (next != current || tripId !in byTrip.value) {
            if (next != current) save(tripId, next)
            byTrip.update { it + (tripId to next) }
        }
    }

    private fun file(tripId: String) = "outbox/$tripId.json"

    private fun load(tripId: String): List<OutboxEntry> = try {
        store.read(file(tripId), OutboxFile.serializer())?.entries.orEmpty().mapNotNull { it.toEntry() }
    } catch (e: Exception) {
        Log.w(TAG, "Couldn't read the outbox", e)
        emptyList()
    }

    private fun save(tripId: String, entries: List<OutboxEntry>) = try {
        if (entries.isEmpty()) store.delete(file(tripId)) else store.write(file(tripId), OutboxFile.serializer(), OutboxFile(entries = entries.map { it.toJson() }))
    } catch (e: Exception) {
        Log.w(TAG, "Couldn't save the outbox", e)
    }

    private fun OutboxEntryJson.toEntry(): OutboxEntry? {
        val k = when (kind) {
            "add" -> OutboxKind.ADD
            "edit" -> OutboxKind.EDIT
            "delete" -> OutboxKind.DELETE
            else -> return null
        }
        return OutboxEntry(expenseId, k, at, amountMinor, categoryId, note, seen, rejected)
    }

    private fun OutboxEntry.toJson() = OutboxEntryJson(
        expenseId = expenseId,
        kind = kind.name.lowercase(),
        at = at,
        amountMinor = amountMinor,
        categoryId = categoryId,
        note = note,
        seen = seen,
        rejected = rejected,
    )

    private companion object {
        const val TAG = "Outbox"
    }
}
