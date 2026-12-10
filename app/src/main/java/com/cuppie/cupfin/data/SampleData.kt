package com.cuppie.cupfin.data

import java.time.YearMonth
import com.cuppie.cupfin.domain.HISTORY_START
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * Deterministic demo history from [HISTORY_START] to today, ported from the prototype's generator,
 * written into an empty database on first launch when [com.cuppie.cupfin.BuildConfig.DEMO_DATA] is
 * set (debug and benchmark builds). Release builds never call it, so R8 removes it from them.
 */
object SampleData {
    private fun transactions(today: LocalDate): List<Transaction> {
        var seed = 20261205L
        fun rnd(): Double {
            seed = (seed * 1664525 + 1013904223) % 4294967296L
            return seed / 4294967296.0
        }
        fun <T> pick(xs: List<T>) = xs[(rnd() * xs.size).toInt()]
        fun thousands(a: Int, b: Int): Long = (Math.round((a + rnd() * (b - a)) / 5) * 5) * 1000L
        fun time(h0: Int, h1: Int): LocalTime = LocalTime.of(h0 + (rnd() * (h1 - h0)).toInt(), (rnd() * 12).toInt() * 5)

        val out = ArrayList<Transaction>(2600)
        var id = 1L
        var d = today
        while (d >= HISTORY_START) {
            val day = ArrayList<Transaction>(6)
            fun add(t: LocalTime, @Suppress("UNUSED_PARAMETER") store: String, cat: String, amount: Long, dir: Direction = Direction.Out) {
                day += Transaction(id++, d, t, cat, amount, dir)
            }
            val weekend = d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.SUNDAY
            if (rnd() < 0.75) add(time(17, 21), pick(listOf("Korzinka", "Makro", "Havas", "Базар")), "food", thousands(40, 140))
            if (rnd() < 0.6) add(time(8, 10), "Yandex Go", "taxi", thousands(18, 48))
            if (rnd() < 0.4) add(time(12, 15), pick(listOf("Evos", "Bon! кафе", "Кофейня")), "cafe", thousands(25, 80))
            if (weekend && rnd() < 0.45) add(time(18, 22), pick(listOf("Кинотеатр", "Боулинг", "Парк развлечений")), "fun", thousands(60, 150))
            if (rnd() < 0.06) add(time(10, 13), "Аптека", "health", thousands(60, 180))
            if (rnd() < 0.03) add(time(14, 18), "Магазин одежды", "clothes", thousands(200, 520))
            if (rnd() < 0.08) add(time(11, 17), "Хозтовары", "home", thousands(80, 320))
            when (d.dayOfMonth) {
                1 -> {
                    add(LocalTime.of(10, 0), "Зарплата", "salary", 9_000_000, Direction.In)
                    add(LocalTime.of(9, 30), "Коммунальные услуги", "util", thousands(210, 250))
                }
                4 -> add(LocalTime.of(19, 30), "Ucell", "net", 65_000)
                15 -> add(LocalTime.of(9, 0), "Онлайн-кинотеатр", "fun", 45_000)
                20 -> if (rnd() < 0.5) add(LocalTime.of(16, 0), "Подработка", "freelance", thousands(800, 1500), Direction.In)
            }
            day.sortByDescending { it.time }
            out += day
            d = d.minusDays(1)
        }
        return out
    }

    fun subscriptions(): List<Subscription> = listOf(
        Subscription(1, "Онлайн-кинотеатр", 45_000, 15, "fun", true, CARD),
        Subscription(2, "Мобильная связь", 65_000, 4, "net", true, PAYME),
        Subscription(3, "Музыка", 29_000, 9, "fun", true, CARD),
        Subscription(4, "Облачное хранилище", 25_000, 21, "work", false, CARD),
        Subscription(5, "Фитнес-клуб", 350_000, 1, "sport", true, CARD),
    )

    class Demo(
        val accounts: List<Account>,
        val transactions: List<Transaction>,
        val subscriptions: List<Subscription>,
        val transfers: List<Transfer>,
        val templates: List<Template>,
    )

    private const val CASH = 1L
    private const val CARD = 2L
    private const val PAYME = 3L
    private const val DEPOSIT = 4L

    /**
     * The whole demo set: four accounts whose balances today are round numbers, the
     * history spread over them, two monthly transfers and seven templates. Entries later today than
     * [now] would be in the future and are left out.
     */
    fun build(today: LocalDate, now: LocalTime): Demo {
        val ops = transactions(today).filterNot { it.date == today && it.time > now }.map { t ->
            val account = when {
                t.direction == Direction.In -> if (t.categoryId == "salary") CARD else CASH
                t.categoryId == "taxi" || t.categoryId == "net" -> PAYME
                t.categoryId == "util" -> CARD
                t.id % 3 == 0L -> CASH
                else -> CARD
            }
            t.copy(accountId = account)
        }
        val transfers = ArrayList<Transfer>()
        var month = YearMonth.from(ops.minOfOrNull { it.date } ?: today)
        while (!month.isAfter(YearMonth.from(today))) {
            for ((day, time, to, amount) in listOf(
                Quad(2, LocalTime.of(12, 30), CASH, 800_000L),
                Quad(15, LocalTime.of(19, 5), PAYME, 250_000L),
            )) {
                val date = month.atDay(day)
                if (date < today || (date == today && time <= now)) {
                    transfers += Transfer(transfers.size + 1L, date, time, CARD, to, amount)
                }
            }
            month = month.plusMonths(1)
        }
        fun net(id: Long): Long =
            ops.sumOf { if (it.accountId != id) 0L else if (it.direction == Direction.In) it.amount else -it.amount } +
                transfers.sumOf { (if (it.to == id) it.amount else 0L) - (if (it.from == id) it.amount else 0L) }
        val accounts = listOf(
            Account(CASH, CASH_NAME, "cash", 1_240_000 - net(CASH), main = true),
            Account(CARD, "Карта Humo", "card", 3_860_000 - net(CARD), main = false),
            Account(PAYME, "Payme", "phone", 185_000 - net(PAYME), main = false),
            Account(DEPOSIT, "Вклад", "pct", 15_000_000, main = false),
        )
        val templates = listOf(
            Template(1, "Обед", Direction.Out, "cafe", 45_000, CARD, "", 9),
            Template(2, "Такси на работу", Direction.Out, "taxi", 32_000, PAYME, "", 8),
            Template(3, "Продукты на неделю", Direction.Out, "food", 150_000, CASH, "", 7),
            Template(4, "Интернет", Direction.Out, "net", 70_000, CARD, "", 3),
            Template(5, "Аренда квартиры", Direction.Out, "home", 3_000_000, CARD, "", 2),
            Template(6, "Зарплата", Direction.In, "salary", 9_000_000, CARD, "", 1),
            Template(7, "Кофе", Direction.Out, "cafe", 0, CASH, "", 4),
        )
        // Written in whole sum above; stored in hundredths.
        val c = com.cuppie.cupfin.domain.CENTS
        return Demo(
            accounts.map { it.copy(start = it.start * c) },
            ops.map { it.copy(amount = it.amount * c) },
            subscriptions().map { it.copy(amount = it.amount * c) },
            transfers.map { it.copy(amount = it.amount * c) },
            templates.map { it.copy(amount = it.amount * c) },
        )
    }

    private data class Quad(val day: Int, val time: LocalTime, val to: Long, val amount: Long)
}
