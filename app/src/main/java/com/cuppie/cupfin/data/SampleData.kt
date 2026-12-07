package com.cuppie.cupfin.data

import com.cuppie.cupfin.domain.HISTORY_START
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * Deterministic demo history from [HISTORY_START] to today, ported from the prototype's generator so
 * every period has data while the screens are being built. Replaced by real storage later.
 */
object SampleData {
    fun transactions(today: LocalDate): List<Transaction> {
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
            fun add(t: LocalTime, title: String, cat: String, amount: Long, dir: Direction = Direction.Out) {
                day += Transaction(id++, d, t, title, cat, amount, dir)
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
        Subscription(1, "Онлайн-кинотеатр", 45_000, 15, "fun", true),
        Subscription(2, "Мобильная связь", 65_000, 4, "net", true),
        Subscription(3, "Музыка", 29_000, 9, "fun", true),
        Subscription(4, "Облачное хранилище", 25_000, 21, "work", false),
        Subscription(5, "Фитнес-клуб", 350_000, 1, "sport", true),
    )

    /** HANDOFF §13: default monthly limits per ring segment, total 6 000 000. */
    val defaultLimits: List<Long> = listOf(2_000_000, 700_000, 800_000, 600_000, 350_000, 1_150_000, 400_000)
}
