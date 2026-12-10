package com.cuppie.cupfin.ui

import com.cuppie.cupfin.ui.settings.WipeCounts
import com.cuppie.cupfin.data.Account
import com.cuppie.cupfin.data.DELETED_ACCOUNT
import com.cuppie.cupfin.data.Transfer
import com.cuppie.cupfin.domain.accountBalances
import com.cuppie.cupfin.domain.visibleTransactions
import com.cuppie.cupfin.domain.visibleTransfers
import com.cuppie.cupfin.data.Category
import com.cuppie.cupfin.data.FinanceStore
import java.time.DayOfWeek
import com.cuppie.cupfin.domain.WeekStart
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.cuppie.cupfin.CupFinApp
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.domain.DirFilter
import com.cuppie.cupfin.domain.HistoryFilter
import com.cuppie.cupfin.domain.HistoryResult
import com.cuppie.cupfin.domain.HomeStats
import com.cuppie.cupfin.domain.filterHistory
import com.cuppie.cupfin.domain.Period
import com.cuppie.cupfin.domain.defaultPeriod
import com.cuppie.cupfin.domain.encode
import com.cuppie.cupfin.domain.homeStats
import com.cuppie.cupfin.domain.monthSpending
import com.cuppie.cupfin.domain.nextCharge
import com.cuppie.cupfin.domain.periodShortcuts
import com.cuppie.cupfin.domain.range
import com.cuppie.cupfin.data.Transaction
import com.cuppie.cupfin.ui.layer.ToastKind
import com.cuppie.cupfin.ui.layer.Toasts
import com.cuppie.cupfin.ui.add.AddFormState
import com.cuppie.cupfin.ui.add.FormMode
import com.cuppie.cupfin.data.Subscription
import com.cuppie.cupfin.data.Template
import com.cuppie.cupfin.notify.LimitWarnings
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate

enum class Tab { Home, History, Accounts }

const val LIMIT_STEP = 50_000L * com.cuppie.cupfin.domain.CENTS

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val today: LocalDate = LocalDate.now()
    val store = (app as CupFinApp).store
    val lock = (app as CupFinApp).lock
    val settings = (app as CupFinApp).settings
    val drive = (app as CupFinApp).drive
    val files = (app as CupFinApp).files
    val updater = (app as CupFinApp).updater

    /** Toasts that confirm a save or a delete. */
    val toasts = Toasts()

    private val _tab = MutableStateFlow(Tab.Home)
    val tab: StateFlow<Tab> = _tab.asStateFlow()

    /** Tabs visited before the current one, oldest first; each at most once, so back never loops. */
    private val tabHistory = mutableStateListOf<Tab>()

    /** Where back goes from the tabs: the last visited tab, else Главная; null = leave the app. */
    fun backTab(): Tab? = tabHistory.lastOrNull() ?: Tab.Home.takeIf { _tab.value != Tab.Home }

    fun goBackTab() {
        val t = backTab() ?: return
        tabHistory.remove(t)
        _tab.value = t
    }

    /** Shared by Главная and История. */
    private val _period = MutableStateFlow(defaultPeriod(today))
    val period: StateFlow<Period> = _period.asStateFlow()

    /** The operations every statistic counts: none of a hidden account. */
    private val visible = combine(store.transactions, store.accounts) { t, a -> visibleTransactions(a, t) }

    /** Recomputed off the main thread whenever the history, the period or the week start changes. */
    val home: StateFlow<HomeStats?> = combine(visible, _period, snapshotFlow { settings.weekStart }) { list, p, _ ->
        homeStats(list, p, today)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Each account's current balance; the home balance and Счета read it. */
    val balances: StateFlow<Map<Long, Long>> = combine(store.accounts, store.transactions, store.transfers) { a, t, tr ->
        accountBalances(a, t, tr)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** This month's expenses and income, for the current month whatever the period. */
    /** История's category filter; empty means all. Insertion order is the summary order. */
    private val _historyCategories = MutableStateFlow<Set<String>>(emptySet())
    val historyCategories: StateFlow<Set<String>> = _historyCategories.asStateFlow()

    private val _historyDir = MutableStateFlow(DirFilter.All)
    val historyDir: StateFlow<DirFilter> = _historyDir.asStateFlow()

    /** The search field's text; owned here so a ring tap can clear it. */
    val historyQuery = TextFieldState()

    private val operations = combine(store.transactions, store.transfers, store.accounts) { t, tr, a ->
        Triple(visibleTransactions(a, t), visibleTransfers(a, tr), a)
    }

    val history: StateFlow<HistoryResult?> = combine(
        operations, _period, _historyDir, _historyCategories, snapshotFlow { historyQuery.text.toString() },
    ) { (list, transfers, accounts), p, dir, cats, q ->
        val names = accounts.associate { it.id to it.name }
        filterHistory(list, HistoryFilter(p, dir, cats, q), today, transfers) { names[it] ?: DELETED_ACCOUNT }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Categories offered by the filter: only those that occur in the history, in catalogue order. */
    val historyCategoryIds: StateFlow<List<String>> = visible
        .map { list ->
            val used = list.mapTo(HashSet()) { it.categoryId }
            // Без категории closes its direction's group.
            (Categories.expense.map { it.id } + Categories.NONE_OUT + Categories.income.map { it.id } + Categories.NONE_IN).filter { it in used }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Net result (income minus expenses) of each period shortcut, for the period list. */
    fun shortcutTotals(): List<Long> {
        val list = visibleTransactions(store.accounts.value, store.transactionsNow)
        return periodShortcuts(today).map { (_, p) ->
            val r = p.range(today)
            list.sumOf { if (it.date !in r) 0L else if (it.direction == Direction.In) it.amount else -it.amount }
        }
    }

    /** This month's spending per category, for Месячные лимиты. */
    val monthSpent: StateFlow<Map<String, Long>?> = visible
        .map { monthSpending(it, today).spentBy }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /**
     * Начало недели: a selected week moves to the week that starts on or before its old
     * first day, so it stays a whole week.
     */
    fun changeWeekStart(day: DayOfWeek) {
        settings.changeWeekStart(day)
        (_period.value as? Period.Week)?.let { selectPeriod(Period.Week(WeekStart.of(it.start))) }
    }

    /** Steps a limit by [delta], never below [LIMIT_STEP]. */
    fun changeLimit(categoryId: String, delta: Long) {
        store.stepLimit(categoryId, delta, LIMIT_STEP)
    }

    /** "Удалить лимит «…»?": the category whose limit would go. */
    var confirmLimitDelete by mutableStateOf<String?>(null)

    fun deleteLimit() {
        val id = confirmLimitDelete ?: return
        confirmLimitDelete = null
        store.deleteLimit(id)
        toasts.show("Лимит удалён", ToastKind.Deleted)
    }

    val form = AddFormState(today, store::setQuick) { store.mainAccount?.id ?: 0L }

    /** Id of the transaction just saved, until Главная has played its pop for it. */
    var justSaved by mutableStateOf<Long?>(null)
        private set

    /** The transaction whose details sheet is open (its id, so an edit shows at once). */
    var detailsId by mutableStateOf<Long?>(null)
        private set

    /** The last one shown, kept while the sheet slides away. */
    var detailsShown by mutableStateOf<Transaction?>(null)
        private set

    /** The transfer whose details sheet is open (it can only be deleted). */
    var transferOpen by mutableStateOf(false)
        private set
    var transferShown by mutableStateOf<Transfer?>(null)
        private set
    var confirmTransferDelete by mutableStateOf(false)

    fun openTransfer(t: Transfer) {
        transferShown = t
        transferOpen = true
    }

    fun closeTransfer() {
        transferOpen = false
    }

    fun deleteTransfer() {
        confirmTransferDelete = false
        transferOpen = false
        transferShown?.let { store.deleteTransfer(it.id) }
        toasts.show("Перевод удалён", ToastKind.Deleted)
    }

    /** A tap on a subscription notification: that expense's details, or История for several. */
    fun openCharge(id: Long) {
        viewModelScope.launch {
            if (id < 0) {
                selectTab(Tab.History)
                return@launch
            }
            val t = withTimeoutOrNull(3_000) { store.transactions.first { list -> list.any { it.id == id } } }?.firstOrNull { it.id == id }
            if (t != null) openDetails(t)
        }
    }

    fun openDetails(t: Transaction) {
        detailsShown = t
        detailsId = t.id
    }

    fun closeDetails() {
        detailsId = null
    }

    /** Keeps the open sheet on the current version of its transaction. */
    fun refreshDetails(list: List<Transaction>) {
        val id = detailsId ?: return
        list.firstOrNull { it.id == id }?.let { if (it != detailsShown) detailsShown = it } ?: run { detailsId = null }
    }

    /** "Удалить операцию?" over the details sheet. */
    var confirmTxDelete by mutableStateOf(false)

    // After the state above: on the main dispatcher these collectors run at once, inside the constructor.
    init {
        viewModelScope.launch { store.quick.collect { form.loadQuick(it) } }
        viewModelScope.launch { store.transactions.collect { refreshDetails(it) } }
    }

    /** "Удалить «…»?" for the category open in the editor. */
    var confirmCategoryDelete by mutableStateOf<Category?>(null)

    fun deleteCategory() {
        val c = confirmCategoryDelete ?: return
        confirmCategoryDelete = null
        store.deleteCategory(c)
        _historyCategories.value -= c.id
        toasts.show("Категория удалена", ToastKind.Deleted)
    }

    /** A new category whose name matches operations left by a deleted one, waiting for Привязать / Не надо. */
    var relinkOffer by mutableStateOf<Pair<Category, FinanceStore.LostMatch>?>(null)
        private set

    /** Saves a category from the editor; a new one may first ask to take back lost operations. */
    fun saveCategory(c: Category) {
        val match = if (Categories.exists(c.id)) null else store.lostMatch(c.name, c.direction)
        if (match != null) {
            relinkOffer = c to match
            return
        }
        if (!Categories.exists(c.id)) toasts.show("Категория добавлена") else if (c != Categories[c.id]) toasts.show("Категория изменена")
        store.saveCategory(c)
    }

    /** The category is created either way; [link] moves the lost operations and subscriptions to it. */
    fun answerRelink(link: Boolean) {
        val (c, match) = relinkOffer ?: return
        relinkOffer = null
        if (link) store.saveCategoryRelinked(c, match) else store.saveCategory(c)
        toasts.show("Категория добавлена")
    }

    /** "Удалить все данные?" in Настройки. */
    var confirmWipe by mutableStateOf(false)

    /** What the wipe sheet lists, counted as it opens so the closing sheet keeps its text. */
    var wipeCounts by mutableStateOf(WipeCounts(0, 0, 0, 0))
        private set

    fun askWipe() {
        wipeCounts = WipeCounts(
            operations = store.transactionsNow.size + store.transfers.value.size,
            accounts = store.accounts.value.size,
            subscriptions = store.subscriptions.value.size,
            templates = store.templates.value.size,
        )
        confirmWipe = true
    }

    /** Confirmed wipe: the history and its filters are cleared; the page stays on Настройки. */
    fun wipeAll() {
        confirmWipe = false
        detailsId = null
        store.wipe()
        _historyCategories.value = emptySet()
        _historyDir.value = DirFilter.All
        toasts.show("Все данные удалены", ToastKind.Deleted)
        historyQuery.clearText()
    }

    /** Confirmed delete from the details sheet: the sheet closes and every screen recomputes. */
    fun deleteDetails() {
        confirmTxDelete = false
        val id = detailsId ?: return
        detailsId = null
        store.deleteTransaction(id)
        toasts.show("Операция удалена", ToastKind.Deleted)
    }

    /** Перевод: dated today, now; it moves money between balances and is no expense. */
    fun addTransfer(from: Long, to: Long, amount: Long) {
        store.addTransfer(Transfer(0, LocalDate.now(), LocalTime.now().withSecond(0).withNano(0), from, to, amount))
        toasts.show("Перевод выполнен")
    }

    /**
     * Closes the form; a non-zero amount becomes a transaction on the main account, inserted by date.
     * Every screen recalculates from the history. An edit replaces its record and keeps its
     * time; picking another category lets go of a deleted category's name.
     */
    fun saveForm() {
        val f = form
        val sum = com.cuppie.cupfin.domain.parseAmount(f.amount)
        val edited = f.editingTx
        val repeat = f.repeating
        val note = f.comment.text.toString().trim().take(com.cuppie.cupfin.data.COMMENT_MAX)
        val account = f.account.takeIf { id -> store.accounts.value.any { it.id == id } } ?: store.mainAccount?.id ?: 0L
        f.close()
        if (f.mode == FormMode.Template) {
            // No amount is fine (the template then fills everything else); an empty name
            // takes the category's.
            val name = f.templateName.text.toString().trim().ifEmpty { Categories[f.category].name }
            val base = f.editingTemplate ?: Template(0, name, f.dir, f.category, 0, account, "", used = 0)
            val saved = base.copy(name = name, direction = f.dir, categoryId = f.category, amount = sum, accountId = account, comment = "")
            store.saveTemplate(saved)
            // An edit that changed nothing saves quietly.
            if (f.editingTemplate == null) toasts.show("Шаблон добавлен") else if (saved != f.editingTemplate) toasts.show("Шаблон изменён")
            return
        }
        if (sum <= 0L) return
        if (edited != null && f.mode == FormMode.Transaction) {
            val moved = f.category != edited.categoryId
            val t = edited.copy(
                date = f.date, categoryId = f.category, amount = sum, direction = f.dir, comment = note, accountId = account,
                lostId = if (moved) null else edited.lostId, lostName = if (moved) null else edited.lostName,
            )
            val before = store.transactionsNow
            store.update(t)
            LimitWarnings.check(getApplication(), before, before.map { if (it.id == t.id) t else it })
            if (detailsId == t.id) detailsShown = t
            if (t != edited) toasts.show("Операция изменена")
            f.reset()
            return
        }
        if (f.mode == FormMode.Subscription) {
            // Name falls back to the category's; editing keeps the pause state.
            val name = f.subName.text.toString().trim().ifEmpty { Categories[f.category].name }
            val base = f.editing ?: Subscription(0, name, sum, f.subDay, f.category, active = true)
            val moved = f.category != base.categoryId
            // A new subscription never records today; a new day starts over from the next future date.
            val next = if (f.editing == null || base.dayOfMonth != f.subDay || base.nextDate == null) nextCharge(f.subDay, LocalDate.now()) else base.nextDate
            val saved = base.copy(
                name = name, amount = sum, dayOfMonth = f.subDay, categoryId = f.category, accountId = account, nextDate = next,
                lostId = if (moved) null else base.lostId, lostName = if (moved) null else base.lostName,
            )
            store.upsertSubscription(saved)
            if (f.editing == null) toasts.show("Подписка добавлена") else if (saved != f.editing) toasts.show("Подписка изменена")
            return
        }
        val now = LocalTime.now().withSecond(0).withNano(0)
        val t = Transaction(0, f.date, now, f.category, sum, f.dir, note, accountId = account)
        val before = store.transactionsNow
        viewModelScope.launch { justSaved = store.add(t) }
        LimitWarnings.check(getApplication(), before, before + t)
        toasts.show(if (f.dir == Direction.Out) "Расход добавлен" else "Доход добавлен")
        // A repeat from a details sheet is done with that sheet too.
        if (repeat) closeDetails()
        f.reset()
    }

    fun popPlayed() { justSaved = null }

    /** The eye in Счета. */
    fun toggleHidden(a: Account) {
        store.toggleHidden(a.id)
        toasts.show(if (a.hidden) "Счёт снова учитывается" else "Счёт скрыт из баланса и истории")
    }

    /** Confirmed delete of the subscription or template open in the form. */
    fun deleteEdited() {
        val sub = form.editing?.id
        val tpl = form.editingTemplate?.id
        val mode = form.mode
        form.close()
        when {
            mode == FormMode.Template && tpl != null -> {
                store.deleteTemplate(tpl)
                toasts.show("Шаблон удалён", ToastKind.Deleted)
            }
            mode == FormMode.Subscription && sub != null -> {
                store.deleteSubscription(sub)
                toasts.show("Подписка удалена", ToastKind.Deleted)
            }
        }
    }

    /** A template from the "+" menu or the list opens a new, prefilled operation. */
    fun useTemplate(t: Template, from: Rect?) {
        store.useTemplate(t.id)
        form.showFromTemplate(t, from)
    }

    /** Resuming starts again from the next future date: paused months are not caught up. */
    fun toggleSubscription(s: Subscription) = store.upsertSubscription(
        if (s.active) s.copy(active = false) else s.copy(active = true, nextDate = nextCharge(s.dayOfMonth, LocalDate.now())),
    )

    fun selectTab(t: Tab) {
        val cur = _tab.value
        if (t == cur) return
        tabHistory.remove(t)
        tabHistory.remove(cur)
        tabHistory.add(cur)
        _tab.value = t
    }
    fun selectPeriod(p: Period) {
        _period.value = p
        // The ring widget shows the period last picked here.
        settings.savePeriod(p.encode(today))
    }
    fun setHistoryDir(d: DirFilter) { _historyDir.value = d }

    /** "Готово" in the filter sheet applies its draft. */
    fun applyHistoryFilter(dir: DirFilter, cats: Set<String>) {
        _historyDir.value = dir
        _historyCategories.value = cats
    }

    fun removeHistoryCategory(id: String) { _historyCategories.value -= id }

    fun clearHistoryFilters() {
        _historyDir.value = DirFilter.All
        _historyCategories.value = emptySet()
    }

    /** Главная's Расходы / Доходы switch over the ring; kept while the app runs. */
    var ringDir by mutableStateOf(Direction.Out)

    /** A tap on a legend row opens История filtered to that category, keeping the period. */
    fun openCategoryInHistory(id: String) {
        _historyCategories.value = setOf(id)
        _historyDir.value = DirFilter.All
        historyQuery.clearText()
        selectTab(Tab.History)
    }

    /** A tap on Главная's Расходы or Доходы line: История with that direction only, keeping the period. */
    fun openDirectionInHistory(dir: DirFilter) {
        _historyCategories.value = emptySet()
        _historyDir.value = dir
        historyQuery.clearText()
        selectTab(Tab.History)
    }

    /**
     * A tap on one of Главная's recent transactions: История, unfiltered so the row is
     * in its list (the period is shared, so it is near the top); История scrolls to the row and
     * highlights it for a moment ([historyFlash]).
     */
    fun openInHistory(t: Transaction) {
        clearHistoryFilters()
        historyQuery.clearText()
        historyFlash = t.id
        selectTab(Tab.History)
    }

    /** The История row to scroll to and highlight, until История has started that. */
    var historyFlash by mutableStateOf<Long?>(null)
        private set

    fun flashPlayed() { historyFlash = null }
}
