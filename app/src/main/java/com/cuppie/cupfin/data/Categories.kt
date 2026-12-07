package com.cuppie.cupfin.data

/** A spending or income category. [icon] is SVG path data on a 24×24 grid, drawn as a 2.2 px stroke. */
data class Category(val id: String, val name: String, val icon: String, val direction: Direction)

enum class Direction { Out, In }

/** HANDOFF §13. Order here is the order of the "Ещё" grid and the default quick tiles. */
object Categories {
    val expense: List<Category> = listOf(
        out("food", "Продукты", "M5 8h14l-1.5 11h-11zM9 8V6a3 3 0 0 1 6 0v2"),
        out("cafe", "Кафе", "M4 9h13v5a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5zM17 10h1.5a2.5 2.5 0 0 1 0 5H17M8 3v3M12 3v3"),
        out("taxi", "Транспорт", "M4 16V12l2-5h12l2 5v4M4 16h16M4 16v2M20 16v2M7.5 13.5h.01M16.5 13.5h.01"),
        out("net", "Связь", "M8 3h8a1 1 0 0 1 1 1v16a1 1 0 0 1-1 1H8a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1zM11 18h2"),
        out("fun", "Досуг", "M12 3l2.7 5.6 6.1.8-4.5 4.3 1.1 6.1L12 16.9 6.6 19.8l1.1-6.1L3.2 9.4l6.1-.8z"),
        out("home", "Дом", "M3 11l9-8 9 8v9a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1zM10 21v-6h4v6"),
        out("health", "Здоровье", "M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.5A4 4 0 0 1 19 10c0 5.6-7 10-7 10z"),
        out("clothes", "Одежда", "M8 3l4 2 4-2 5 4-3 3-2-1v11H8V9l-2 1-3-3z"),
        out("gifts", "Подарки", "M4 11h16v9H4zM3 7h18v4H3zM12 7v13M12 7c-2 0-4-1-4-2.5S10 2 12 7zM12 7c2 0 4-1 4-2.5S14 2 12 7z"),
        out("edu", "Учёба", "M4 5a2 2 0 0 1 2-2h13v16H6a2 2 0 0 0-2 2zM4 21V5M19 19v2H6"),
        out("sport", "Спорт", "M6 7v10M3 9v6M18 7v10M21 9v6M6 12h12"),
        out("work", "Работа", "M4 8h16a1 1 0 0 1 1 1v9a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V9a1 1 0 0 1 1-1zM9 8V6a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2M3 13h18"),
        out("trip", "Поездки", "M3 13l18-8-6 16-3-7z"),
        out("util", "Коммуналка", "M13 3L5 13h6l-1 8 8-10h-6z"),
        out("other", "Другое", "M6 12h.01M12 12h.01M18 12h.01"),
    )

    val income: List<Category> = listOf(
        inc("salary", "Зарплата", "M3 7h18v10H3zM12 10a2 2 0 1 0 0 4 2 2 0 0 0 0-4zM6 10v4M18 10v4"),
        inc("freelance", "Подработка", "M5 6h14v9H5zM3 18h18"),
        inc("gift_in", "Подарок", "M4 11h16v9H4zM3 7h18v4H3zM12 7v13M12 7c-2 0-4-1-4-2.5S10 2 12 7zM12 7c2 0 4-1 4-2.5S14 2 12 7z"),
        inc("refund", "Возврат", "M9 14l-4-4 4-4M5 10h9a5 5 0 0 1 0 10h-3"),
        inc("interest", "Проценты", "M19 5L5 19M7.5 5.5a2 2 0 1 0 0 4 2 2 0 0 0 0-4zM16.5 14.5a2 2 0 1 0 0 4 2 2 0 0 0 0-4z"),
        inc("sale", "Продажа", "M3 12V4h8l10 10-8 8zM7.5 8.5h.01"),
        inc("cashback", "Кэшбэк", "M4 12a8 8 0 0 1 14-5l2 2M20 12a8 8 0 0 1-14 5l-2-2M20 4v5h-5M4 20v-5h5"),
        inc("debt_in", "Вернули долг", "M8 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM2 21a6 6 0 0 1 12 0M17 8v6M14 11h6"),
        inc("other_in", "Другое", "M6 12h.01M12 12h.01M18 12h.01"),
    )

    private val byId: Map<String, Category> = (expense + income).associateBy { it.id }

    operator fun get(id: String): Category = byId[id] ?: byId.getValue("other")

    /**
     * HANDOFF §8.3: the ring's seven fixed segments, in drawing order. Every other expense category
     * is summed into "other" (index [OTHER_SLOT]).
     */
    val ringSlots: List<String> = listOf("food", "taxi", "cafe", "home", "net", "other", "fun")
    const val OTHER_SLOT = 5

    /** HANDOFF §13: monthly limit per ring segment on a fresh install, total 6 000 000. */
    val defaultLimits: List<Long> = listOf(2_000_000, 700_000, 800_000, 600_000, 350_000, 1_150_000, 400_000)

    fun ringSlotOf(categoryId: String): Int = ringSlots.indexOf(categoryId).let { if (it < 0) OTHER_SLOT else it }

    private fun out(id: String, name: String, icon: String) = Category(id, name, icon, Direction.Out)
    private fun inc(id: String, name: String, icon: String) = Category(id, name, icon, Direction.In)
}
