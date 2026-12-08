package com.cuppie.cupfin.domain

import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.Transaction
import java.time.LocalDate
import kotlin.math.abs

/** История's Все / Расходы / Доходы switch (HANDOFF §10). */
enum class DirFilter(val label: String) { All("Все"), Out("Расходы"), In("Доходы") }

data class HistoryFilter(
    val period: Period,
    val dir: DirFilter,
    val categories: Set<String>,
    val query: String,
)

/** The filtered history, newest first, and each day's net (income − spending). */
class HistoryResult(val filter: HistoryFilter, val list: List<Transaction>, val dayNet: Map<LocalDate, Long>)

fun filterHistory(all: List<Transaction>, f: HistoryFilter, today: LocalDate): HistoryResult {
    val range = f.period.range(today)
    val q = f.query.trim().lowercase()
    val cats = effectiveCategories(f.dir, f.categories)
    val list = all.filter { t ->
        (f.dir == DirFilter.All || (f.dir == DirFilter.Out) == (t.direction == Direction.Out)) &&
            t.date in range &&
            (cats.isEmpty() || t.categoryId in cats) &&
            (q.isEmpty() || t.title.lowercase().contains(q) || t.comment.lowercase().contains(q) || Categories[t.categoryId].name.lowercase().contains(q))
    }
    val net = HashMap<LocalDate, Long>()
    for (t in list) net[t.date] = (net[t.date] ?: 0L) + if (t.direction == Direction.In) t.amount else -t.amount
    return HistoryResult(f, list, net)
}

/** "Сегодня", "Вчера", then "3 декабря" (year added when not the current one). */
fun dayHeader(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "Сегодня"
    today.minusDays(1) -> "Вчера"
    else -> dayLabel(date, today)
}

/** A day's net always carries its sign: `−184 000`, `+9 000 000`. */
fun netLabel(net: Long): String = (if (net < 0) MINUS else '+') + groupDigits(abs(net))

/** HANDOFF §10: of the selected categories, only those of the current direction apply. */
fun effectiveCategories(dir: DirFilter, categories: Set<String>): Set<String> = when (dir) {
    DirFilter.All -> categories
    DirFilter.Out -> categories.filterTo(LinkedHashSet()) { Categories[it].direction == Direction.Out }
    DirFilter.In -> categories.filterTo(LinkedHashSet()) { Categories[it].direction == Direction.In }
}
