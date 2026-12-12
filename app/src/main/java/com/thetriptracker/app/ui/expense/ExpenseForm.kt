package com.thetriptracker.app.ui.expense

import android.net.Uri
import com.thetriptracker.app.data.receipts.Receipts
import com.thetriptracker.app.domain.model.ReceiptSizing
import java.io.File
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.thetriptracker.app.data.auth.AuthRepository
import com.thetriptracker.app.data.expenses.ExpenseEdit
import com.thetriptracker.app.data.expenses.ExpenseRepository
import com.thetriptracker.app.data.expenses.NewExpense
import com.thetriptracker.app.data.location.LocationCapture
import com.thetriptracker.app.data.trips.TripRepository
import com.thetriptracker.app.data.trips.UserFacingException
import com.thetriptracker.app.domain.model.Categories
import com.thetriptracker.app.domain.model.Category
import com.thetriptracker.app.domain.model.GeoFix
import com.thetriptracker.app.domain.model.TripExpense
import com.thetriptracker.app.domain.model.TripInfo
import com.thetriptracker.app.domain.model.TripMember
import com.thetriptracker.app.domain.model.TripState
import com.thetriptracker.app.domain.model.toMoney
import com.thetriptracker.app.domain.money.EqualSplit
import com.thetriptracker.app.domain.money.MinorUnits
import com.thetriptracker.app.ui.TripRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

/** The add/edit expense sheet (docs/expenses-and-splits.md, "Adding an expense"). */
data class ExpenseForm(
    val open: Boolean = false,
    /** The expense being edited; null when adding. */
    val editing: TripExpense? = null,
    val amountText: String = "",
    val categoryId: String? = null,
    val note: String = "",
    val selected: Set<String> = emptySet(),
    /** The newest position found since the sheet opened (docs/location.md). */
    val fix: GeoFix? = null,
    val place: String? = null,
    val lookingForLocation: Boolean = false,
    /** The shrunk receipt photo waiting for this expense (a file in the cache), if any. */
    val receiptDraft: String? = null,
    val preparingReceipt: Boolean = false,
    val error: String? = null,
)

data class NewCategoryForm(
    val open: Boolean = false,
    val name: String = "",
    val colorKey: String? = null,
    val iconKey: String? = null,
    val busy: Boolean = false,
    val error: String? = null,
)

/** How the split reads under the chips: "3 of 5 · ₹1,500 each". */
data class SplitPreview(val chosen: Int, val of: Int, val lowShare: Long?, val highShare: Long?)

@HiltViewModel
class ExpenseFormViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val expenses: ExpenseRepository,
    private val trips: TripRepository,
    private val location: LocationCapture,
    private val receipts: Receipts,
    private val clock: Clock,
    auth: AuthRepository,
) : ViewModel() {
    private val tripId = savedState.toRoute<TripRoute>().tripId
    private val myUid = auth.currentUser?.uid.orEmpty()

    private val _form = MutableStateFlow(ExpenseForm())
    val form: StateFlow<ExpenseForm> = _form.asStateFlow()

    private val _newCategory = MutableStateFlow(NewCategoryForm())
    val newCategory: StateFlow<NewCategoryForm> = _newCategory.asStateFlow()

    private var locationJob: Job? = null
    private var askedForPermission = false

    fun startNew(members: List<TripMember>) {
        _form.value = ExpenseForm(open = true, selected = members.filterNot { it.removed }.map { it.uid }.toSet())
        startLocation()
    }

    fun startEdit(expense: TripExpense, currency: String) {
        locationJob?.cancel()
        _form.value = ExpenseForm(
            open = true,
            editing = expense,
            amountText = MinorUnits.format(expense.amountMinor, MinorUnits.decimalsFor(currency)),
            categoryId = expense.categoryId,
            note = expense.note,
            selected = expense.participants.toSet(),
        )
    }

    // Receipt photo (new expenses only for now; attaching on edit comes with Phase 7).

    fun cameraUri(): Uri = receipts.newCameraUri()

    fun onPhoto(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            _form.update { it.copy(preparingReceipt = true, error = null) }
            try {
                val draft = receipts.prepare(uri)
                _form.value.receiptDraft?.let { receipts.discard(File(it)) }
                _form.update { it.copy(receiptDraft = draft.path, preparingReceipt = false) }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _form.update { it.copy(preparingReceipt = false, error = "Couldn't read that photo. Try another one.") }
            }
        }
    }

    fun removeReceipt() {
        _form.value.receiptDraft?.let { receipts.discard(File(it)) }
        _form.update { it.copy(receiptDraft = null) }
    }

    fun close() {
        _form.value.receiptDraft?.let { receipts.discard(File(it)) }
        locationJob?.cancel()
        _form.value = ExpenseForm()
        _newCategory.value = NewCategoryForm()
    }

    /**
     * Who can be in this expense: current members for a new one; for an edit, the members who had
     * joined when it was added (late joiners never join older expenses, docs/money-math.md §7).
     */
    fun eligible(members: List<TripMember>): List<TripMember> {
        val editing = _form.value.editing ?: return members.filterNot { it.removed }
        return members.filter { m ->
            m.uid in editing.participants || (!m.removed && (m.joinedAt ?: 0) <= editing.createdAt)
        }
    }

    fun onAmount(text: String) = _form.update { it.copy(amountText = text.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(18), error = null) }
    fun onCategory(id: String) = _form.update { it.copy(categoryId = id, error = null) }
    fun onNote(text: String) = _form.update { it.copy(note = text.take(MAX_NOTE), error = null) }
    fun toggle(uid: String) = _form.update {
        it.copy(selected = if (uid in it.selected) it.selected - uid else it.selected + uid, error = null)
    }

    /** Ask once per session; a refusal never blocks saving (docs/location.md). */
    fun shouldAskForLocation(): Boolean {
        if (askedForPermission || _form.value.editing != null || location.hasPermission()) return false
        askedForPermission = true
        return true
    }

    fun onLocationPermissionResult() {
        if (_form.value.open && _form.value.editing == null) startLocation()
    }

    fun splitPreview(currency: String, members: List<TripMember>): SplitPreview {
        val f = _form.value
        val pool = eligible(members)
        val chosen = pool.filter { it.uid in f.selected }
        val amount = MinorUnits.parse(f.amountText, MinorUnits.decimalsFor(currency))?.takeIf { it > 0 }
        if (amount == null || chosen.isEmpty()) return SplitPreview(chosen.size, pool.size, null, null)
        val shares = EqualSplit.split(f.editing?.id ?: "preview", amount, chosen.map { it.toMoney() }).values
        return SplitPreview(chosen.size, pool.size, shares.min(), shares.max())
    }

    /** Saves on the phone at once (it syncs later if offline). Returns false and shows why if it can't. */
    fun save(trip: TripInfo, members: List<TripMember>): Boolean {
        val f = _form.value
        fun fail(message: String): Boolean {
            _form.update { it.copy(error = message) }
            return false
        }
        if (f.preparingReceipt) return fail("The receipt photo is still being prepared.")
        if (trip.state != TripState.ACTIVE) return fail("This trip has ended, so expenses can't change.")
        val amount = MinorUnits.parse(f.amountText, MinorUnits.decimalsFor(trip.currency))
        if (amount == null || amount <= 0) return fail("Enter an amount.")
        if (amount > MAX_AMOUNT) return fail("That amount is too large.")
        val categoryId = f.categoryId ?: return fail("Pick a category.")
        val chosen = eligible(members).filter { it.uid in f.selected }
        if (chosen.isEmpty()) return fail("Pick at least one person to split with.")
        val note = f.note.trim().replace(Regex("\\s+"), " ")
        val participants = chosen.map { it.uid }

        val editing = f.editing
        if (editing == null) {
            val id = expenses.newExpenseId()
            val fix = f.fix?.takeIf { clock.millis() - it.capturedAt <= GeoFix.MAX_AGE_MS }
            expenses.add(
                tripId,
                NewExpense(
                    id = id,
                    paidBy = myUid,
                    amountMinor = amount,
                    categoryId = categoryId,
                    note = note,
                    participants = participants,
                    sharesMinor = EqualSplit.split(id, amount, chosen.map { it.toMoney() }),
                    location = fix,
                    place = if (fix != null) f.place else null,
                    // Every member document is one join, so this is never behind the trip document.
                    joinSeq = maxOf(trip.joinedCount, members.size),
                    receipt = if (f.receiptDraft != null) ReceiptSizing.FILE_NAME else null,
                ),
            )
            f.receiptDraft?.let { draft ->
                receipts.queueUpload(tripId, id, File(draft))
                _form.update { it.copy(receiptDraft = null) }
            }
        } else {
            val unchanged = editing.amountMinor == amount && editing.categoryId == categoryId && editing.note == note &&
                editing.participants.toSet() == participants.toSet()
            if (!unchanged) {
                val shares = EqualSplit.split(editing.id, amount, chosen.map { it.toMoney() })
                expenses.edit(tripId, editing.id, ExpenseEdit(amount, categoryId, note, participants, shares))
            }
        }
        close()
        return true
    }

    fun delete(expense: TripExpense) = expenses.delete(tripId, expense)

    // Custom categories (needs a connection; the server checks the name, colour and icon are free).

    fun openNewCategory(custom: List<Category>) {
        _newCategory.value = NewCategoryForm(
            open = true,
            colorKey = Categories.freeColors(custom).firstOrNull(),
            iconKey = Categories.freeIcons(custom).firstOrNull(),
        )
    }

    fun closeNewCategory() {
        _newCategory.value = NewCategoryForm()
    }

    fun onCategoryName(name: String) = _newCategory.update { it.copy(name = name.take(Categories.MAX_NAME + 5), error = null) }
    fun onCategoryColor(key: String) = _newCategory.update { it.copy(colorKey = key, error = null) }
    fun onCategoryIcon(key: String) = _newCategory.update { it.copy(iconKey = key, error = null) }

    fun addCategory(custom: List<Category>) {
        val n = _newCategory.value
        if (n.busy) return
        Categories.nameProblem(n.name, custom)?.let { problem ->
            _newCategory.update { it.copy(error = problem) }
            return
        }
        val color = n.colorKey ?: return _newCategory.update { it.copy(error = "Pick a colour.") }
        val icon = n.iconKey ?: return _newCategory.update { it.copy(error = "Pick an icon.") }
        _newCategory.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val id = trips.addCategory(tripId, Categories.cleanName(n.name), color, icon)
                _form.update { it.copy(categoryId = id, error = null) }
                _newCategory.value = NewCategoryForm()
            } catch (e: UserFacingException) {
                _newCategory.update { it.copy(busy = false, error = e.message) }
            }
        }
    }

    /** Last known position if under two minutes old, then a fresh one if it comes. Saving never waits. */
    private fun startLocation() {
        locationJob?.cancel()
        if (!location.hasPermission()) {
            _form.update { it.copy(lookingForLocation = false) }
            return
        }
        _form.update { it.copy(lookingForLocation = true) }
        locationJob = viewModelScope.launch {
            location.lastKnown()?.takeIf { clock.millis() - it.capturedAt <= GeoFix.MAX_AGE_MS }?.let { useFix(it) }
            location.current()?.let { useFix(it) }
            _form.update { it.copy(lookingForLocation = false) }
        }
    }

    private fun useFix(fix: GeoFix) {
        _form.update { it.copy(fix = fix) }
        viewModelScope.launch {
            val place = location.placeName(fix) ?: return@launch
            _form.update { if (it.open && it.editing == null) it.copy(place = place) else it }
        }
    }

    private companion object {
        const val MAX_NOTE = 200
        const val MAX_AMOUNT = 100_000_000_000_000L
    }
}
