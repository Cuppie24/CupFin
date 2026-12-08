package com.cuppie.cupfin.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf

/**
 * A spending or income category. [icon] is SVG path data on a 24×24 grid, drawn as a 2.2 px stroke;
 * [color] is ARGB, one of [Categories.palette], and tints the icon wherever the category appears
 * (HANDOFF §4.2).
 */
data class Category(val id: String, val name: String, val icon: String, val direction: Direction, val color: Int)

enum class Direction { Out, In }

/**
 * The category catalogue (HANDOFF §13, §12a). The user can rename, recolour and add categories, so the
 * list is state: the store loads it from the database and every screen that reads it follows changes.
 * Order is the order of the "Ещё" grid and the Категории page.
 */
object Categories {
    /** HANDOFF §4.2: the seven category colours (also the ring's). */
    val palette: List<Int> = listOf(0xFF257DE0, 0xFFF47230, 0xFF00B894, 0xFFF2A600, 0xFFEE7FAC, 0xFF008A17, 0xFF6A4CE2).map { it.toInt() }

    /** The catalogue on a fresh install. Ring categories get their ring colour, the rest go round the palette. */
    val defaults: List<Category> = run {
        val ringColour = mapOf("food" to 0, "taxi" to 1, "cafe" to 2, "home" to 3, "net" to 4, "other" to 5, "fun" to 6)
        (listOf(
            Triple("food", "Продукты", "M5 8h14l-1.5 11h-11zM9 8V6a3 3 0 0 1 6 0v2"),
            Triple("cafe", "Кафе", "M4 9h13v5a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5zM17 10h1.5a2.5 2.5 0 0 1 0 5H17M8 3v3M12 3v3"),
            Triple("taxi", "Транспорт", "M4 16V12l2-5h12l2 5v4M4 16h16M4 16v2M20 16v2M7.5 13.5h.01M16.5 13.5h.01"),
            Triple("net", "Связь", "M8 3h8a1 1 0 0 1 1 1v16a1 1 0 0 1-1 1H8a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1zM11 18h2"),
            Triple("fun", "Досуг", "M12 3l2.7 5.6 6.1.8-4.5 4.3 1.1 6.1L12 16.9 6.6 19.8l1.1-6.1L3.2 9.4l6.1-.8z"),
            Triple("home", "Дом", "M3 11l9-8 9 8v9a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1zM10 21v-6h4v6"),
            Triple("health", "Здоровье", "M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.5A4 4 0 0 1 19 10c0 5.6-7 10-7 10z"),
            Triple("clothes", "Одежда", "M8 3l4 2 4-2 5 4-3 3-2-1v11H8V9l-2 1-3-3z"),
            Triple("gifts", "Подарки", "M4 11h16v9H4zM3 7h18v4H3zM12 7v13M12 7c-2 0-4-1-4-2.5S10 2 12 7zM12 7c2 0 4-1 4-2.5S14 2 12 7z"),
            Triple("edu", "Учёба", "M4 5a2 2 0 0 1 2-2h13v16H6a2 2 0 0 0-2 2zM4 21V5M19 19v2H6"),
            Triple("sport", "Спорт", "M6 7v10M3 9v6M18 7v10M21 9v6M6 12h12"),
            Triple("work", "Работа", "M4 8h16a1 1 0 0 1 1 1v9a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V9a1 1 0 0 1 1-1zM9 8V6a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2M3 13h18"),
            Triple("trip", "Поездки", "M3 13l18-8-6 16-3-7z"),
            Triple("util", "Коммуналка", "M13 3L5 13h6l-1 8 8-10h-6z"),
            Triple("other", "Другое", OTHER_ICON),
        ).map { it to Direction.Out } + listOf(
            Triple("salary", "Зарплата", "M3 7h18v10H3zM12 10a2 2 0 1 0 0 4 2 2 0 0 0 0-4zM6 10v4M18 10v4"),
            Triple("freelance", "Подработка", "M5 6h14v9H5zM3 18h18"),
            Triple("gift_in", "Подарок", "M4 11h16v9H4zM3 7h18v4H3zM12 7v13M12 7c-2 0-4-1-4-2.5S10 2 12 7zM12 7c2 0 4-1 4-2.5S14 2 12 7z"),
            Triple("refund", "Возврат", "M9 14l-4-4 4-4M5 10h9a5 5 0 0 1 0 10h-3"),
            Triple("interest", "Проценты", "M19 5L5 19M7.5 5.5a2 2 0 1 0 0 4 2 2 0 0 0 0-4zM16.5 14.5a2 2 0 1 0 0 4 2 2 0 0 0 0-4z"),
            Triple("sale", "Продажа", "M3 12V4h8l10 10-8 8zM7.5 8.5h.01"),
            Triple("cashback", "Кэшбэк", "M4 12a8 8 0 0 1 14-5l2 2M20 12a8 8 0 0 1-14 5l-2-2M20 4v5h-5M4 20v-5h5"),
            Triple("debt_in", "Вернули долг", "M8 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM2 21a6 6 0 0 1 12 0M17 8v6M14 11h6"),
            Triple("other_in", "Другое", OTHER_ICON),
        ).map { it to Direction.In }).mapIndexed { i, (t, dir) -> Category(t.first, t.second, t.third, dir, palette[ringColour[t.first] ?: (i % 7)]) }
    }

    /** HANDOFF §12a: the editor's 24 icons (6 × 4). */
    val editorIcons: List<String> = defaults.filter { it.direction == Direction.Out }.map { it.icon } +
        listOf("salary", "freelance", "refund", "interest", "sale", "cashback", "debt_in").map { id -> defaults.first { it.id == id }.icon } +
        listOf("M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM12 7v5l3 2", "M4 20V10M10 20V4M16 20v-7M22 20H2")

    private class Catalog(val all: List<Category>) {
        val expense = all.filter { it.direction == Direction.Out }
        val income = all.filter { it.direction == Direction.In }
        val byId = all.associateBy { it.id }
    }

    private var catalog by mutableStateOf(Catalog(defaults))

    val all: List<Category> get() = catalog.all
    val expense: List<Category> get() = catalog.expense
    val income: List<Category> get() = catalog.income

    /**
     * HANDOFF §12b: where a deleted category's operations go, one per direction so filters keep the
     * direction. Never in the lists; [get] finds them.
     */
    const val NONE_OUT = "none_out"
    const val NONE_IN = "none_in"
    private const val NONE_ICON = "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM9.5 9.5a2.5 2.5 0 1 1 3.5 2.3c-.6.3-1 .9-1 1.5v.7M12 17h.01"
    private const val NONE_COLOR = 0xFF8E8F99.toInt()
    private val noneOut = Category(NONE_OUT, "Без категории", NONE_ICON, Direction.Out, NONE_COLOR)
    private val noneIn = Category(NONE_IN, "Без категории", NONE_ICON, Direction.In, NONE_COLOR)

    fun none(dir: Direction): Category = if (dir == Direction.Out) noneOut else noneIn

    fun isNone(id: String): Boolean = id == NONE_OUT || id == NONE_IN

    operator fun get(id: String): Category = catalog.byId[id] ?: when (id) {
        NONE_OUT -> noneOut
        NONE_IN -> noneIn
        else -> catalog.byId["other"] ?: defaults.last { it.id == "other" }
    }

    fun exists(id: String): Boolean = id in catalog.byId

    /** A category the form can show: [id] itself, or (deleted, Без категории) «Другое» or the first income one (§12b). */
    fun pickable(id: String, dir: Direction): String = when {
        exists(id) -> id
        dir == Direction.Out -> "other"
        else -> income.firstOrNull()?.id ?: "other_in"
    }

    fun of(dir: Direction): List<Category> = if (dir == Direction.Out) expense else income

    /** Called by the store whenever the database's list changes. */
    internal fun replace(list: List<Category>) {
        if (list.isNotEmpty()) catalog = Catalog(list)
    }

    /**
     * HANDOFF §8.3: the seven expense categories with a monthly limit, in limit order. Every other
     * expense category is summed into "other" (index [OTHER_SLOT]) on the ring.
     */
    val ringSlots: List<String> = listOf("food", "taxi", "cafe", "home", "net", "other", "fun")
    const val OTHER_SLOT = 5

    /** HANDOFF §13: monthly limit per ring segment on a fresh install, total 6 000 000. */
    val defaultLimits: List<Long> = listOf(2_000_000, 700_000, 800_000, 600_000, 350_000, 1_150_000, 400_000)

    fun ringSlotOf(categoryId: String): Int = ringSlots.indexOf(categoryId).let { if (it < 0) OTHER_SLOT else it }

    /** Limit slots whose category still exists; a deleted ring category's limit stops counting (§12b). */
    val liveLimitSlots: List<Int> get() = ringSlots.indices.filter { exists(ringSlots[it]) }

    /**
     * HANDOFF §8.3, the ring's eight places per direction, numbered 0…15: expenses 0…7 (the seven ring
     * categories, then Без категории), income 8…15 (the first six income categories in list order,
     * "Другие доходы" for the rest, then Без категории). Both directions share one numbering so the
     * ring can flow from one to the other with every colour staying on its category.
     */
    const val RING_PLACES = 8

    private val firstIncome: List<Category> get() = income.take(6)

    /** Maps an operation to its ring place; made once per computation so the catalogue is read once. */
    fun ringPlacer(): (Transaction) -> Int {
        val incomeIndex = firstIncome.withIndex().associate { (i, c) -> c.id to i }
        val slotIndex = ringSlots.withIndex().associate { (i, id) -> id to i }
        return { t ->
            if (t.direction == Direction.Out) {
                if (t.categoryId == NONE_OUT) RING_PLACES - 1 else slotIndex[t.categoryId] ?: OTHER_SLOT
            } else {
                RING_PLACES + (incomeIndex[t.categoryId] ?: if (t.categoryId == NONE_IN) 7 else 6)
            }
        }
    }

    /** What a ring place shows: its name, icon and colour. */
    fun ringCategory(place: Int): Category = when {
        place < RING_PLACES -> if (place == RING_PLACES - 1) noneOut else this[ringSlots[place]]
        place == 2 * RING_PLACES - 1 -> noneIn
        place == 2 * RING_PLACES - 2 -> {
            val used = firstIncome.map { it.color }.toSet()
            Category("other_income", "Другие доходы", OTHER_ICON, Direction.In, palette.firstOrNull { it !in used } ?: palette.first())
        }
        else -> firstIncome.getOrNull(place - RING_PLACES) ?: noneIn
    }

    /** The category ids a ring place stands for, among [used] (for История's filter). */
    fun ringIds(place: Int, used: Collection<String>): Set<String> = when {
        place == RING_PLACES - 1 -> setOf(NONE_OUT)
        place == Categories.OTHER_SLOT -> used.filter { id -> expense.any { it.id == id } && ringSlotOf(id) == OTHER_SLOT }.toSet()
        place < RING_PLACES -> setOf(ringSlots[place])
        place == 2 * RING_PLACES - 1 -> setOf(NONE_IN)
        place == 2 * RING_PLACES - 2 -> used.filter { id -> income.any { it.id == id } && firstIncome.none { it.id == id } }.toSet()
        else -> setOfNotNull(firstIncome.getOrNull(place - RING_PLACES)?.id)
    }

    const val NAME_MAX = 14
}

private const val OTHER_ICON = "M6 12h.01M12 12h.01M18 12h.01"
