package com.cuppie.cupfin.ui.add

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Category
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.Subscription
import java.time.LocalDate

const val MAX_DIGITS = 9
const val QUICK_TILES = 7
const val MAX_NAME = 28

/** One form for three cases (HANDOFF §9, §11.3): a transaction, a new subscription, editing one. */
enum class FormMode { Transaction, Subscription }

/**
 * Everything the add form shows. Lives in the ViewModel, so a half-typed amount survives closing
 * the form, as in the prototype. Expense and income each remember their own selected category and
 * quick tiles.
 */
@Stable
class AddFormState(private val today: LocalDate) {
    var open by mutableStateOf(false)
        private set
    var mode by mutableStateOf(FormMode.Transaction)
        private set
    var dir by mutableStateOf(Direction.Out)
        private set

    /** Digits only, no leading zero, at most [MAX_DIGITS]. */
    var amount by mutableStateOf("")
        private set
    var date by mutableStateOf(today)
        private set
    var dateOpen by mutableStateOf(false)
        private set
    var sheetOpen by mutableStateOf(false)
        private set
    val sheetQuery = TextFieldState()

    /** Subscription mode: the subscription being edited (null = new), its name and charge day. */
    var editing by mutableStateOf<Subscription?>(null)
        private set
    val subName = TextFieldState()
    var subDay by mutableIntStateOf(today.dayOfMonth)
        private set
    var confirmDelete by mutableStateOf(false)
        private set

    /** Where the form grows from: null = the "+" button, else a subscription row (in root pixels). */
    var origin by mutableStateOf<Rect?>(null)
        private set

    private val selected = mutableStateMapOf(Direction.Out to "food", Direction.In to "salary")
    private val quick = mutableStateMapOf(
        Direction.Out to listOf("food", "cafe", "taxi", "net", "fun", "home", "health"),
        Direction.In to listOf("salary", "freelance", "gift_in", "refund", "interest", "sale", "cashback"),
    )

    val category: String get() = selected.getValue(dir)
    val quickTiles: List<String> get() = quick.getValue(dir)
    val categories: List<Category> get() = if (dir == Direction.Out) Categories.expense else Categories.income
    val moreCount: Int get() = categories.size - quickTiles.size

    /** "+" on Главная or История. */
    fun showTransaction() {
        if (mode != FormMode.Transaction) {
            // Coming back from a subscription: start a clean transaction.
            mode = FormMode.Transaction
            amount = ""
            date = today
            selected[Direction.Out] = "food"
        }
        // A new entry always starts as an expense (prototype); the amount and date are kept.
        dir = Direction.Out
        origin = null
        open = true
    }

    /** "+" on Подписки ([sub] = null), or a tap on a subscription row, which the form grows from. */
    fun showSubscription(sub: Subscription?, from: Rect?) {
        mode = FormMode.Subscription
        dir = Direction.Out
        editing = sub
        subName.setTextAndPlaceCursorAtEnd(sub?.name ?: "")
        subDay = sub?.dayOfMonth ?: today.dayOfMonth
        amount = sub?.amount?.toString()?.take(MAX_DIGITS) ?: ""
        val cat = sub?.categoryId ?: "fun"
        selected[Direction.Out] = cat
        if (cat !in quickTiles) quick[Direction.Out] = (listOf(cat) + quickTiles).take(QUICK_TILES)
        origin = from
        open = true
    }

    fun close() {
        open = false
        dateOpen = false
        sheetOpen = false
        confirmDelete = false
    }

    /** The X and the back gesture close the innermost layer first. */
    fun back() {
        when {
            confirmDelete -> confirmDelete = false
            dateOpen -> dateOpen = false
            sheetOpen -> sheetOpen = false
            else -> close()
        }
    }

    fun setDirection(d: Direction) {
        dir = d
    }

    fun type(key: String) {
        if (amount.isEmpty() && key.all { it == '0' }) return
        amount = (amount + key).take(MAX_DIGITS)
    }

    /** false when there was nothing left to delete. */
    fun backspace(): Boolean {
        if (amount.isEmpty()) return false
        amount = amount.dropLast(1)
        return true
    }

    fun pick(id: String) {
        selected[dir] = id
    }

    /** A category picked in "Ещё" moves to the front of the quick tiles. */
    fun pickFromSheet(id: String) {
        selected[dir] = id
        quick[dir] = (listOf(id) + quickTiles.filter { it != id }).take(QUICK_TILES)
        sheetOpen = false
    }

    fun openSheet() {
        sheetQuery.clearText()
        sheetOpen = true
    }

    fun closeSheet() {
        sheetOpen = false
    }

    fun openDate() {
        dateOpen = true
    }

    fun closeDate() {
        dateOpen = false
    }

    fun pickDate(d: LocalDate) {
        date = d
        dateOpen = false
    }

    fun pickDay(day: Int) {
        subDay = day
        dateOpen = false
    }

    fun askDelete() {
        confirmDelete = true
    }

    fun cancelDelete() {
        confirmDelete = false
    }

    /** After a saved transaction: a fresh amount, back to today. */
    fun reset() {
        amount = ""
        date = today
    }
}
