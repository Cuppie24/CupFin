package com.cuppie.cupfin.ui.add

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Category
import com.cuppie.cupfin.data.Direction
import java.time.LocalDate

const val MAX_DIGITS = 9
const val QUICK_TILES = 7

/**
 * Everything the add form shows (HANDOFF §9). Lives in the ViewModel, so a half-typed amount
 * survives closing the form, as in the prototype. Expense and income each remember their own
 * selected category and quick tiles.
 */
@Stable
class AddFormState(private val today: LocalDate) {
    var open by mutableStateOf(false)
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

    private val selected = mutableStateMapOf(Direction.Out to "food", Direction.In to "salary")
    private val quick = mutableStateMapOf(
        Direction.Out to listOf("food", "cafe", "taxi", "net", "fun", "home", "health"),
        Direction.In to listOf("salary", "freelance", "gift_in", "refund", "interest", "sale", "cashback"),
    )

    val category: String get() = selected.getValue(dir)
    val quickTiles: List<String> get() = quick.getValue(dir)
    val categories: List<Category> get() = if (dir == Direction.Out) Categories.expense else Categories.income
    val moreCount: Int get() = categories.size - quickTiles.size

    fun show() {
        // A new entry always starts as an expense (prototype); the amount and date are kept.
        dir = Direction.Out
        open = true
    }

    fun close() {
        open = false
        dateOpen = false
        sheetOpen = false
    }

    /** The X and the back gesture close the innermost layer first. */
    fun back() {
        when {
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

    /** After a save: a fresh amount, back to today. */
    fun reset() {
        amount = ""
        date = today
    }
}
