package com.cuppie.cupfin.data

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
 * The single source of truth (HANDOFF §13): one transaction list, newest first, plus subscriptions,
 * limits, the category catalogue and the quick tiles, kept in Room and mirrored here as state.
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

    /** Monthly limit per ring segment, in [Categories.ringSlots] order. */
    private val _limits = MutableStateFlow(Categories.defaultLimits)
    val limits: StateFlow<List<Long>> = _limits.asStateFlow()

    private val _quick = MutableStateFlow(mapOf(Direction.Out to QuickTiles.defaultOut, Direction.In to QuickTiles.defaultIn))
    val quick: StateFlow<Map<Direction, QuickTiles>> = _quick.asStateFlow()

    private val writes = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    init {
        scope.launch {
            if (dao.limitCount() == 0) {
                if (BuildConfig.DEMO_DATA) {
                    // Demo entries later today than "now" would be in the future: drop them.
                    val demo = SampleData.transactions(today).filterNot { it.date == today && it.time > now }
                    dao.seed(Categories.defaultLimits, demo.map { it.toEntity() }, SampleData.subscriptions().map { it.toEntity() })
                } else {
                    dao.seed(Categories.defaultLimits, emptyList(), emptyList())
                }
            }
            // Fresh installs and databases from before categories were editable.
            if (dao.categoryCount() == 0) dao.upsertCategories(positions(Categories.defaults))
            // One consistent first snapshot; transactions last, since the screens wait for them.
            Categories.replace(dao.categories().first().map { it.toModel() })
            _subscriptions.value = dao.subscriptions().first().map { it.toModel() }
            _limits.value = dao.limits().first()
            applyQuick(dao.quickTiles().first().map { Direction.valueOf(it.direction) to it.toModel() })
            _transactions.value = dao.transactions().first().map { it.toModel() }

            launch { dao.transactions().collect { list -> _transactions.value = list.map { it.toModel() } } }
            launch { dao.subscriptions().collect { list -> _subscriptions.value = list.map { it.toModel() } } }
            launch { dao.limits().collect { _limits.value = it } }
            launch { dao.categories().collect { list -> Categories.replace(list.map { it.toModel() }) } }
            launch { dao.quickTiles().collect { list -> applyQuick(list.map { Direction.valueOf(it.direction) to it.toModel() }) } }
            for (write in writes) write()
        }
    }

    private fun applyQuick(saved: List<Pair<Direction, QuickTiles>>) {
        if (saved.isNotEmpty()) _quick.update { it + saved }
    }

    private fun write(block: suspend () -> Unit) {
        writes.trySend(block)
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
    fun stepLimit(slot: Int, delta: Long, min: Long) = write { dao.stepLimit(slot, delta, min) }

    /** Id 0 adds a new subscription; any other id replaces that one. */
    fun upsertSubscription(s: Subscription) {
        if (s.id != 0L) _subscriptions.update { list -> list.map { if (it.id == s.id) s else it } }
        write { dao.upsert(s.toEntity()) }
    }

    fun deleteSubscription(id: Long) {
        _subscriptions.update { list -> list.filterNot { it.id == id } }
        write { dao.deleteSubscription(id) }
    }

    /**
     * HANDOFF §12a: saves an edited category everywhere at once (transactions titled with its old name
     * are renamed with it), or adds a new one just before its direction's "Другое".
     */
    fun saveCategory(c: Category) {
        val old = Categories.all.firstOrNull { it.id == c.id }
        val list = if (old != null) {
            Categories.all.map { if (it.id == c.id) c else it }
        } else {
            val same = Categories.of(c.direction)
            val other = Categories.all - same.toSet()
            val withNew = same.dropLast(1) + c + same.takeLast(1)
            if (c.direction == Direction.Out) withNew + other else other + withNew
        }
        Categories.replace(list)
        val renamed = if (old != null && old.name != c.name) Triple(c.id, old.name, c.name) else null
        if (renamed != null) {
            _transactions.update { l -> l?.map { if (it.categoryId == c.id && it.title == old!!.name) it.copy(title = c.name) else it } }
        }
        write { dao.saveCategories(positions(list), renamed) }
    }

    fun setQuick(dir: Direction, q: QuickTiles) {
        if (_quick.value[dir] == q) return
        _quick.update { it + (dir to q) }
        write { dao.upsertQuickTiles(q.toEntity(dir)) }
    }

    /**
     * Удалить все данные (HANDOFF §12): operations and subscriptions go; categories, limits and quick
     * tiles return to the defaults. The screens empty on the tap, the database follows.
     */
    fun wipe() {
        Categories.replace(Categories.defaults)
        _transactions.value = emptyList()
        _subscriptions.value = emptyList()
        _limits.value = Categories.defaultLimits
        _quick.value = mapOf(Direction.Out to QuickTiles.defaultOut, Direction.In to QuickTiles.defaultIn)
        write { dao.wipe(Categories.defaultLimits, positions(Categories.defaults)) }
    }

    private fun positions(list: List<Category>) =
        Direction.entries.flatMap { d -> list.filter { it.direction == d }.mapIndexed { i, c -> c.toEntity(i) } }
}
