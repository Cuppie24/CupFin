package com.cuppie.cupfin.data

import com.cuppie.cupfin.domain.merge
import com.cuppie.cupfin.domain.subscriptionCharges
import com.cuppie.cupfin.domain.withoutAccount
import com.cuppie.cupfin.data.db.LimitEntity
import com.cuppie.cupfin.BuildConfig
import com.cuppie.cupfin.data.db.FinanceDao
import com.cuppie.cupfin.data.db.toEntity
import com.cuppie.cupfin.data.db.toModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

/**
 * The single source of truth: one transaction list, newest first, plus subscriptions,
 * limits, the category catalogue, the quick tiles, accounts, transfers and templates, kept in Room and
 * mirrored here as state.
 *
 * Writes go through one queue, so they reach the database in the order they were made. Edits that a
 * control shows at once (switches, deletes, categories, quick tiles) also update the mirror on the tap
 * rather than a database round trip later; the database then confirms the same value.
 */
class FinanceStore(private val dao: FinanceDao, scope: CoroutineScope, today: LocalDate, now: LocalTime = LocalTime.now()) {
    private val _transactions = MutableStateFlow<List<Transaction>?>(null)

    /** Emits only once the database has loaded, so nothing is ever computed from an empty placeholder. */
    val transactions: Flow<List<Transaction>> = _transactions.filterNotNull()

    /** The current list for one-off reads (empty until loaded). */
    val transactionsNow: List<Transaction> get() = _transactions.value.orEmpty()

    private val _subscriptions = MutableStateFlow<List<Subscription>>(emptyList())
    val subscriptions: StateFlow<List<Subscription>> = _subscriptions.asStateFlow()

    /** Monthly limits in the order they were added; the monthly budget is their sum. */
    private val _limits = MutableStateFlow(Categories.defaultLimits)
    val limits: StateFlow<List<Limit>> = _limits.asStateFlow()

    private val _quick = MutableStateFlow(mapOf(Direction.Out to QuickTiles.defaultOut, Direction.In to QuickTiles.defaultIn))
    val quick: StateFlow<Map<Direction, QuickTiles>> = _quick.asStateFlow()

    /** In the order they were added; never empty once loaded. */
    private val _accounts = MutableStateFlow<List<Account>>(emptyList())
    val accounts: StateFlow<List<Account>> = _accounts.asStateFlow()

    /** Newest first, like [transactions]. */
    private val _transfers = MutableStateFlow<List<Transfer>>(emptyList())
    val transfers: StateFlow<List<Transfer>> = _transfers.asStateFlow()

    private val _templates = MutableStateFlow<List<Template>>(emptyList())
    val templates: StateFlow<List<Template>> = _templates.asStateFlow()

    private val writes = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    init {
        scope.launch {
            if (dao.accountCount() == 0) {
                if (BuildConfig.DEMO_DATA) {
                    val demo = SampleData.build(today, now)
                    dao.seed(
                        limitEntities(Categories.defaultLimits),
                        demo.accounts.map { it.toEntity() },
                        demo.transactions.map { it.toEntity() },
                        demo.subscriptions.map { it.toEntity() },
                        demo.transfers.map { it.toEntity() },
                        demo.templates.map { it.toEntity() },
                    )
                } else {
                    dao.seed(limitEntities(Categories.defaultLimits), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
                }
            }
            // Fresh installs and databases from before categories were editable.
            if (dao.categoryCount() == 0) dao.upsertCategories(positions(Categories.defaults))
            // One consistent first snapshot; transactions last, since the screens wait for them.
            Categories.replace(dao.categories().first().map { it.toModel() })
            _accounts.value = dao.accounts().first().map { it.toModel() }
            _subscriptions.value = dao.subscriptions().first().map { it.toModel() }
            _limits.value = dao.limits().first().map { Limit(it.categoryId, it.value) }
            applyQuick(dao.quickTiles().first().map { Direction.valueOf(it.direction) to it.toModel() })
            _transfers.value = dao.transfers().first().map { it.toModel() }
            _templates.value = dao.templates().first().map { it.toModel() }
            _transactions.value = dao.transactions().first().map { it.toModel() }

            launch { dao.transactions().collect { list -> _transactions.value = list.map { it.toModel() } } }
            launch { dao.subscriptions().collect { list -> _subscriptions.value = list.map { it.toModel() } } }
            launch { dao.limits().collect { list -> _limits.value = list.map { Limit(it.categoryId, it.value) } } }
            launch { dao.categories().collect { list -> Categories.replace(list.map { it.toModel() }) } }
            launch { dao.quickTiles().collect { list -> applyQuick(list.map { Direction.valueOf(it.direction) to it.toModel() }) } }
            launch { dao.accounts().collect { list -> _accounts.value = list.map { it.toModel() } } }
            launch { dao.transfers().collect { list -> _transfers.value = list.map { it.toModel() } } }
            launch { dao.templates().collect { list -> _templates.value = list.map { it.toModel() } } }
            for (write in writes) write()
        }
    }

    private fun applyQuick(saved: List<Pair<Direction, QuickTiles>>) {
        if (saved.isNotEmpty()) _quick.update { it + saved }
    }

    private fun write(block: suspend () -> Unit) {
        writes.trySend(block)
    }

    /** Runs [block] in the write queue, with no other write in flight (the Drive backup copies the file). */
    suspend fun <T> exclusive(block: suspend () -> T): T {
        val done = CompletableDeferred<T>()
        write { done.complete(block()) }
        return done.await()
    }

    /** The main account: new operations go to it, and so does anything whose account is gone. */
    val mainAccount: Account? get() = _accounts.value.let { list -> list.firstOrNull { it.main } ?: list.firstOrNull() }

    /** [id] if that account exists, otherwise the main one. */
    fun accountOf(id: Long): Account? = _accounts.value.firstOrNull { it.id == id } ?: mainAccount

    /**
     * Records every subscription charge due by [today] and moves the next dates on, in
     * the write queue (so after loading, and never twice for the same date). Returns the new expenses.
     */
    suspend fun chargeSubscriptions(today: LocalDate): List<Transaction> {
        val done = CompletableDeferred<List<Transaction>>()
        write {
            val plan = subscriptionCharges(dao.subscriptions().first().map { it.toModel() }, today)
            if (plan.changed.isEmpty()) {
                done.complete(emptyList())
            } else {
                val ids = dao.recordCharges(plan.charges.map { it.toEntity() }, plan.changed.map { it.toEntity() })
                done.complete(plan.charges.zip(ids) { t, id -> t.copy(id = id) })
            }
        }
        return done.await()
    }

    /** Saves a transaction and returns its new id once it is stored. */
    suspend fun add(t: Transaction): Long {
        val id = CompletableDeferred<Long>()
        write { id.complete(dao.insert(t.copy(id = 0).toEntity())) }
        return id.await()
    }

    /** Replaces a stored transaction; it moves in the list if its date changed. */
    fun update(t: Transaction) {
        _transactions.update { list -> list?.map { if (it.id == t.id) t else it } }
        write { dao.update(t.toEntity()) }
    }

    fun deleteTransaction(id: Long) {
        _transactions.update { list -> list?.filterNot { it.id == id } }
        write { dao.deleteTransaction(id) }
    }

    /** Steps a limit by [delta], never below [min]; done in SQL so quick taps all count. */
    fun stepLimit(categoryId: String, delta: Long, min: Long) {
        _limits.update { list -> list.map { if (it.categoryId == categoryId) it.copy(amount = maxOf(min, it.amount + delta)) else it } }
        write { dao.stepLimit(categoryId, delta, min) }
    }

    /** A new limit, at the end of the list. */
    fun addLimit(l: Limit) {
        _limits.update { list -> list.filterNot { it.categoryId == l.categoryId } + l }
        write { dao.addLimit(l.categoryId, l.amount) }
    }

    fun deleteLimit(categoryId: String) {
        _limits.update { list -> list.filterNot { it.categoryId == categoryId } }
        write { dao.deleteLimit(categoryId) }
    }

    /** Id 0 adds a new subscription; any other id replaces that one. */
    fun upsertSubscription(s: Subscription) {
        if (s.id != 0L) _subscriptions.update { list -> list.map { if (it.id == s.id) s else it } }
        write { dao.upsert(s.toEntity()) }
    }

    fun deleteSubscription(id: Long) {
        _subscriptions.update { list -> list.filterNot { it.id == id } }
        write { dao.deleteSubscription(id) }
    }

    /** Saves an edited category, or adds a new one just before its direction's "Другое". */
    fun saveCategory(c: Category) {
        val list = withCategory(c)
        Categories.replace(list)
        write { dao.upsertCategories(positions(list)) }
    }

    private fun withCategory(c: Category): List<Category> =
        if (Categories.exists(c.id)) {
            Categories.all.map { if (it.id == c.id) c else it }
        } else {
            val same = Categories.of(c.direction)
            val other = Categories.all - same.toSet()
            val withNew = same.dropLast(1) + c + same.takeLast(1)
            if (c.direction == Direction.Out) withNew + other else other + withNew
        }

    /**
     * The category leaves the catalogue, the quick tiles and the last-used slot; its
     * operations and subscriptions show "Без категории" and keep its id and name.
     */
    fun deleteCategory(c: Category) {
        val list = Categories.all.filterNot { it.id == c.id }
        val none = Categories.none(c.direction).id
        Categories.replace(list)
        fun Transaction.orphan() = if (categoryId == c.id) copy(categoryId = none, lostId = c.id, lostName = c.name) else this
        fun Subscription.orphan() = if (categoryId == c.id) copy(categoryId = none, lostId = c.id, lostName = c.name) else this
        _transactions.update { l -> l?.map { it.orphan() } }
        _subscriptions.update { l -> l.map { it.orphan() } }
        // Templates of a deleted category fall back to "Другое".
        val other = Categories.pickable(c.id, c.direction)
        _templates.update { l -> l.map { if (it.categoryId == c.id) it.copy(categoryId = other) else it } }
        _limits.update { l -> l.filterNot { it.categoryId == c.id } }
        _quick.value[c.direction]?.let { q ->
            setQuick(c.direction, q.copy(pins = q.pins - c.id, lastId = q.lastId.takeIf { it != c.id }))
        }
        write { dao.deleteCategory(c.id, c.name, none, none, positions(list)) }
        write { dao.moveTemplateCategory(c.id, other) }
    }

    /** What a deleted category of some name left on "Без категории": its ids, operations and subscriptions. */
    class LostMatch(val lostIds: Set<String>, val operations: Int, val subscriptions: Int)

    /** The lost operations and subscriptions a new category named [name] in [dir] could take back, if any. */
    fun lostMatch(name: String, dir: Direction): LostMatch? {
        val key = name.trim().lowercase()
        val none = Categories.none(dir).id
        val ops = transactionsNow.filter { it.categoryId == none && it.lostName?.trim()?.lowercase() == key }
        val subs = _subscriptions.value.filter { it.categoryId == none && it.lostName?.trim()?.lowercase() == key }
        if (ops.isEmpty() && subs.isEmpty()) return null
        return LostMatch((ops.mapNotNull { it.lostId } + subs.mapNotNull { it.lostId }).toSet(), ops.size, subs.size)
    }

    /**
     * Привязать: saves the new category and moves to it what [match] found. If the
     * deleted category was one of [Categories.coreIds], the new one gets its id back, and with it
     * its monthly limit.
     */
    fun saveCategoryRelinked(c: Category, match: LostMatch) {
        val ringId = match.lostIds.firstOrNull { it in Categories.coreIds && !Categories.exists(it) }
        val cat = if (ringId != null) c.copy(id = ringId) else c
        val list = withCategory(cat)
        val none = Categories.none(c.direction).id
        Categories.replace(list)
        fun Transaction.relink() = if (categoryId == none && lostId in match.lostIds) copy(categoryId = cat.id, lostId = null, lostName = null) else this
        fun Subscription.relink() = if (categoryId == none && lostId in match.lostIds) copy(categoryId = cat.id, lostId = null, lostName = null) else this
        _transactions.update { l -> l?.map { it.relink() } }
        _subscriptions.update { l -> l.map { it.relink() } }
        write { dao.saveCategoryRelinked(positions(list), none, none, match.lostIds.toList(), cat.id) }
    }

    fun setQuick(dir: Direction, q: QuickTiles) {
        if (_quick.value[dir] == q) return
        _quick.update { it + (dir to q) }
        write { dao.upsertQuickTiles(q.toEntity(dir)) }
    }

    /** Id 0 adds a template at the end; any other id replaces that one. */
    fun saveTemplate(t: Template) {
        if (t.id != 0L) _templates.update { list -> list.map { if (it.id == t.id) t else it } }
        write { dao.upsertTemplate(t.toEntity()) }
    }

    /** A template picked from the menu or the list moves to the front ("used" = a counter). */
    fun useTemplate(id: Long) {
        val next = (_templates.value.maxOfOrNull { it.used } ?: 0L) + 1
        val t = _templates.value.firstOrNull { it.id == id } ?: return
        saveTemplate(t.copy(used = next))
    }

    fun deleteTemplate(id: Long) {
        _templates.update { list -> list.filterNot { it.id == id } }
        write { dao.deleteTemplate(id) }
    }

    /**
     * An id of 0 adds an account at the end. [Account.main] on makes it the main one; off on the
     * current main hands the role to the first other account.
     */
    fun saveAccount(a: Account) {
        val old = _accounts.value
        val acc = if (a.id == 0L) a.copy(id = (old.maxOfOrNull { it.id } ?: 0L) + 1) else a
        var list = if (old.any { it.id == acc.id }) old.map { if (it.id == acc.id) acc else it } else old + acc
        list = when {
            acc.main -> list.map { if (it.id != acc.id && it.main) it.copy(main = false) else it }
            list.none { it.main } -> {
                val heir = (list.firstOrNull { it.id != acc.id } ?: acc).id
                list.map { if (it.id == heir) it.copy(main = true) else it }
            }
            else -> list
        }
        _accounts.value = list
        write { dao.upsertAccounts(list.map { it.toEntity() }) }
    }

    /** The eye in Счета: hides the account from the balance and its operations from the statistics and История, or brings it back. */
    fun toggleHidden(id: Long) {
        val list = _accounts.value.map { if (it.id == id) it.copy(hidden = !it.hidden) else it }
        _accounts.value = list
        write { dao.upsertAccounts(list.map { it.toEntity() }) }
    }

    /** Перенести и удалить. */
    fun mergeAccount(source: Account, target: Account) {
        val m = merge(source, target, _accounts.value, transactionsNow, _transfers.value)
        val moved = m.transactionIds.toHashSet()
        val changed = m.transfers.associateBy { it.id }
        _transactions.update { l -> l?.map { if (it.id in moved) it.copy(accountId = target.id) else it } }
        _transfers.update { l -> l.filterNot { it.id in m.droppedTransfers }.map { changed[it.id] ?: it } }
        _subscriptions.update { l -> l.map { if (it.accountId == source.id) it.copy(accountId = target.id) else it } }
        _templates.update { l -> l.map { if (it.accountId == source.id) it.copy(accountId = target.id) else it } }
        _accounts.value = m.accounts
        write { dao.mergeAccount(source.id, target.id, m.accounts.map { it.toEntity() }) }
    }

    /** Удалить навсегда. */
    fun deleteAccountForever(source: Account) {
        val list = withoutAccount(source, _accounts.value)
        val main = (list.firstOrNull { it.main } ?: list.first()).id
        val ids = list.map { it.id }.toHashSet()
        _transactions.update { l -> l?.filterNot { it.accountId == source.id } }
        _transfers.update { l -> l.filter { it.from in ids || it.to in ids } }
        _subscriptions.update { l -> l.map { if (it.accountId == source.id) it.copy(accountId = main) else it } }
        _templates.update { l -> l.map { if (it.accountId == source.id) it.copy(accountId = main) else it } }
        _accounts.value = list
        write { dao.deleteAccountForever(source.id, main, list.map { it.toEntity() }) }
    }

    fun addTransfer(t: Transfer) {
        write { dao.insertTransfer(t.copy(id = 0).toEntity()) }
    }

    fun deleteTransfer(id: Long) {
        _transfers.update { list -> list.filterNot { it.id == id } }
        write { dao.deleteTransfer(id) }
    }

    /**
     * Удалить все данные: operations, transfers, subscriptions, templates and
     * monthly limits go; categories and quick tiles return to the defaults; one cash account remains. The screens empty on the
     * tap, the database follows.
     */
    fun wipe() {
        Categories.replace(Categories.defaults)
        _transactions.value = emptyList()
        _subscriptions.value = emptyList()
        _transfers.value = emptyList()
        _templates.value = emptyList()
        _accounts.value = listOf(Account(1, CASH_NAME, "cash", 0, true))
        _limits.value = emptyList()
        _quick.value = mapOf(Direction.Out to QuickTiles.defaultOut, Direction.In to QuickTiles.defaultIn)
        write { dao.wipe(positions(Categories.defaults)) }
    }

    private fun limitEntities(list: List<Limit>) = list.mapIndexed { i, l -> LimitEntity(l.categoryId, l.amount, i) }

    private fun positions(list: List<Category>) =
        Direction.entries.flatMap { d -> list.filter { it.direction == d }.mapIndexed { i, c -> c.toEntity(i) } }
}
