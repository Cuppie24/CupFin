package com.cuppie.cupfin.ui.add

import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import com.cuppie.cupfin.ui.layer.SheetMotion
import androidx.compose.ui.geometry.Rect
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Category
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.QuickTiles
import com.cuppie.cupfin.data.Subscription
import com.cuppie.cupfin.data.Template
import com.cuppie.cupfin.data.Transaction
import java.time.LocalDate

const val MAX_DIGITS = 9
const val MAX_NAME = 28

/** HANDOFF §11a.1: the comment of an operation made from a template. */
fun templateComment(name: String): String = "Шаблон: $name"

/** One form for four cases (HANDOFF §9, §10, §11.3): a new or edited transaction, a new or edited subscription. */
enum class FormMode { Transaction, Subscription, Template }

/**
 * Everything the add form shows. Lives in the ViewModel, so a half-typed amount survives closing
 * the form, as in the prototype. Expense and income each remember their own selected category and
 * quick tiles; the quick tiles are also saved through [saveQuick].
 */
@Stable
class AddFormState(
    private val today: LocalDate,
    private val saveQuick: (Direction, QuickTiles) -> Unit = { _, _ -> },
    private val mainAccount: () -> Long = { 0L },
) {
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

    /** The "Все категории" sheet's position, also read by the "×" button, which hides while it is up. */
    val sheetMotion = SheetMotion()

    /** The form's open transform, shared with "+" (HANDOFF §9); here so a widget can open it at once. */
    val motion = FormMotion()

    /** Quick-tile edit mode's progress; the "×" button hides while it is up too (HANDOFF §9). */
    val tileMotion = TileEditMotion()
    val sheetQuery = TextFieldState()

    /** Subscription mode: the subscription being edited (null = new), its name and charge day. */
    var editing by mutableStateOf<Subscription?>(null)
        private set
    val subName = TextFieldState()
    var subDay by mutableIntStateOf(today.dayOfMonth)
        private set
    var confirmDelete by mutableStateOf(false)
        private set

    /** Template mode (HANDOFF §11a.3): the template being edited (null = new) and its name. */
    var editingTemplate by mutableStateOf<Template?>(null)
        private set

    /** Something new (not an edit) is being filled in: the button says "Создать", not "Сохранить". */
    val creating: Boolean get() = when (mode) {
        FormMode.Transaction -> editingTx == null
        FormMode.Subscription -> editing == null
        FormMode.Template -> editingTemplate == null
    }
    val templateName = TextFieldState()

    /** Transaction mode: the transaction being edited from its details sheet (null = new). */
    var editingTx by mutableStateOf<Transaction?>(null)
        private set

    /** Closing an edit without saving leaves edited values behind: the next "+" starts clean. */
    private var stale = false

    /** A new operation started by "Повторить" on a details sheet: saving it closes that sheet. */
    var repeating by mutableStateOf(false)
        private set

    /** HANDOFF §9: the optional comment and its floating field. */
    val comment = TextFieldState()
    var noteOpen by mutableStateOf(false)
        private set

    /** HANDOFF §10a: the account the operation goes to (new: always the main one) and its list. */
    var account by mutableLongStateOf(0L)
        private set
    var accountsOpen by mutableStateOf(false)
        private set

    /** HANDOFF §9: quick-category edit mode. */
    var editTiles by mutableStateOf(false)
        private set

    /** Where the form grows from: null = the "+" button, else a row or button (in root pixels). */
    var origin by mutableStateOf<Rect?>(null)
        private set

    /** The black "Повторить" button grows into the form; rows and the pencil grow from white. */
    var originDark by mutableStateOf(false)
        private set

    private val selected = mutableStateMapOf(Direction.Out to "food", Direction.In to "salary")
    private val quickTiles = mutableStateMapOf(Direction.Out to QuickTiles.defaultOut, Direction.In to QuickTiles.defaultIn)

    val category: String get() = selected.getValue(dir)
    val quick: QuickTiles get() = quickTiles.getValue(dir)
    val visibleTiles: List<String> get() = quick.visible
    val categories: List<Category> get() = Categories.of(dir)
    val moreCount: Int get() = (categories.size - visibleTiles.size).coerceAtLeast(0)

    /** Quick tiles as stored; called whenever the database's copy changes. */
    fun loadQuick(map: Map<Direction, QuickTiles>) {
        map.forEach { (d, q) -> if (quickTiles[d] != q) quickTiles[d] = q }
    }

    fun setQuick(q: QuickTiles) {
        quickTiles[dir] = q
        saveQuick(dir, q)
    }

    /** A category chosen from outside the pinned ones becomes the last-used tile (HANDOFF §9). */
    private fun useCategory(d: Direction, id: String) {
        val q = quickTiles.getValue(d)
        if (id !in q.pins && q.lastId != id) {
            val next = q.copy(lastId = id)
            quickTiles[d] = next
            saveQuick(d, next)
        }
    }

    /** "+" on Главная or История. */
    fun showTransaction() {
        if (mode != FormMode.Transaction || stale) {
            // Coming back from a subscription or an abandoned edit: start a clean transaction.
            mode = FormMode.Transaction
            stale = false
            amount = ""
            date = today
            selected[Direction.Out] = "food"
            comment.clearText()
        }
        // A new entry always starts as an expense (prototype); the amount and date are kept.
        account = mainAccount()
        dir = Direction.Out
        editingTx = null
        origin = null
        originDark = false
        open = true
    }

    /** The pencil on a transaction's details sheet: the form, filled, grows from that button. */
    fun showEditTransaction(t: Transaction, from: Rect?) {
        mode = FormMode.Transaction
        editingTx = t
        dir = t.direction
        account = t.accountId.takeIf { it != 0L } ?: mainAccount()
        val cat = Categories.pickable(t.categoryId, t.direction)
        selected[t.direction] = cat
        useCategory(t.direction, cat)
        date = t.date
        amount = t.amount.toString().take(MAX_DIGITS)
        comment.setTextAndPlaceCursorAtEnd(t.comment)
        origin = from
        originDark = false // the pencil sits on the white sheet
        open = true
    }

    /** "+" on Подписки ([sub] = null), or a tap on a subscription row, which the form grows from. */
    fun showSubscription(sub: Subscription?, from: Rect?) {
        mode = FormMode.Subscription
        dir = Direction.Out
        editing = sub
        editingTx = null
        account = sub?.accountId?.takeIf { it != 0L } ?: mainAccount()
        subName.setTextAndPlaceCursorAtEnd(sub?.name ?: "")
        subDay = sub?.dayOfMonth ?: today.dayOfMonth
        amount = sub?.amount?.toString()?.take(MAX_DIGITS) ?: ""
        val cat = sub?.categoryId?.let { Categories.pickable(it, Direction.Out) } ?: "fun"
        selected[Direction.Out] = cat
        useCategory(Direction.Out, cat)
        origin = from
        originDark = false
        open = true
    }

    /** Настройки → Шаблоны: "+" ([t] = null) or a tap on a template row, which the form grows from. */
    fun showTemplate(t: Template?, from: Rect?) {
        mode = FormMode.Template
        editingTemplate = t
        editing = null
        editingTx = null
        val d = t?.direction ?: Direction.Out
        dir = d
        account = t?.accountId?.takeIf { it != 0L } ?: mainAccount()
        templateName.setTextAndPlaceCursorAtEnd(t?.name ?: "")
        amount = t?.amount?.takeIf { it > 0 }?.toString()?.take(MAX_DIGITS) ?: ""
        val cat = t?.categoryId?.let { Categories.pickable(it, d) } ?: selected.getValue(d)
        selected[d] = cat
        useCategory(d, cat)
        comment.clearText()
        origin = from
        originDark = false
        open = true
    }

    /**
     * HANDOFF §11a.1: a template picked from the "+" menu or the list opens a new operation, prefilled,
     * dated today. Closing it without saving leaves nothing behind.
     */
    fun showFromTemplate(t: Template, from: Rect?) {
        mode = FormMode.Transaction
        editingTx = null
        editing = null
        editingTemplate = null
        dir = t.direction
        account = t.accountId.takeIf { it != 0L } ?: mainAccount()
        val cat = Categories.pickable(t.categoryId, t.direction)
        selected[t.direction] = cat
        useCategory(t.direction, cat)
        amount = t.amount.takeIf { it > 0 }?.toString()?.take(MAX_DIGITS) ?: ""
        date = today
        // The operation says where it came from; templates have no comment of their own.
        comment.setTextAndPlaceCursorAtEnd(templateComment(t.name))
        stale = true
        origin = from
        originDark = false
        open = true
    }

    /**
     * "Повторить" on a transaction's details sheet: a new operation with its direction, category,
     * amount, account and comment, dated today; everything can be changed. Grows from that black button.
     */
    fun showRepeat(t: Transaction, from: Rect?) {
        mode = FormMode.Transaction
        editingTx = null
        editing = null
        editingTemplate = null
        dir = t.direction
        account = t.accountId.takeIf { it != 0L } ?: mainAccount()
        val cat = Categories.pickable(t.categoryId, t.direction)
        selected[t.direction] = cat
        useCategory(t.direction, cat)
        amount = t.amount.toString().take(MAX_DIGITS)
        date = today
        comment.setTextAndPlaceCursorAtEnd(t.comment)
        repeating = true
        origin = from
        originDark = from != null
        open = true
    }

    /**
     * HANDOFF §12 back-return rule: a shortcut to a settings page puts the form away with its draft and
     * edit target intact; [restore] brings it back, as it was, with the category sheet on top.
     */
    fun hide() {
        open = false
        dateOpen = false
        sheetOpen = false
        confirmDelete = false
        closeNote()
        accountsOpen = false
        editTiles = false
    }

    fun restore() {
        open = true
    }

    fun close() {
        open = false
        dateOpen = false
        sheetOpen = false
        confirmDelete = false
        closeNote()
        accountsOpen = false
        editTiles = false
        if (editingTx != null) {
            editingTx = null
            stale = true
        }
        if (repeating) {
            // An abandoned repeat leaves its prefill behind: the next "+" starts clean.
            repeating = false
            stale = true
        }
    }

    /** The X and the back gesture close the innermost layer first. */
    fun back() {
        when {
            confirmDelete -> confirmDelete = false
            noteOpen -> closeNote()
            accountsOpen -> accountsOpen = false
            editTiles -> editTiles = false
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

    fun pickFromSheet(id: String) {
        selected[dir] = id
        useCategory(dir, id)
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

    fun openNote() {
        noteOpen = true
    }

    /** An empty or whitespace-only comment is discarded (HANDOFF §9). */
    fun closeNote() {
        noteOpen = false
        if (comment.text.isBlank()) comment.clearText()
    }

    fun openAccounts() {
        accountsOpen = true
    }

    fun closeAccounts() {
        accountsOpen = false
    }

    fun pickAccount(id: Long) {
        account = id
        accountsOpen = false
    }

    fun openTileEditor() {
        editTiles = true
    }

    fun closeTileEditor() {
        editTiles = false
    }

    fun askDelete() {
        confirmDelete = true
    }

    fun cancelDelete() {
        confirmDelete = false
    }

    /** After a save: a fresh amount, back to today, no comment. */
    fun reset() {
        amount = ""
        date = today
        comment.clearText()
        editingTx = null
        stale = false
    }
}
