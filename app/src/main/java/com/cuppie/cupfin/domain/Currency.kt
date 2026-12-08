package com.cuppie.cupfin.domain

import java.time.LocalDate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.DayOfWeek

/**
 * HANDOFF §12, Валюта: only the sign changes, amounts are never converted. [sign] follows numbers
 * ("1 240 000 $", "1,24 млн $"); [short] names it in the settings row ("Сум (UZS)").
 */
data class Currency(val name: String, val code: String, val sign: String, val short: String) {
    val rowLabel: String get() = "$short ($code)"

    fun matches(query: String): Boolean = "$name $code $sign $short".lowercase().contains(query)
}

object Currencies {
    /** In the prototype's order: the region first, then the neighbours, then the main world currencies. */
    val all = listOf(
        Currency("Узбекский сум", "UZS", "сум", "Сум"),
        Currency("Доллар США", "USD", "$", "Доллар"),
        Currency("Евро", "EUR", "€", "Евро"),
        Currency("Российский рубль", "RUB", "₽", "Рубль"),
        Currency("Казахстанский тенге", "KZT", "₸", "Тенге"),
        Currency("Киргизский сом", "KGS", "сом", "Сом"),
        Currency("Таджикский сомони", "TJS", "смн", "Сомони"),
        Currency("Туркменский манат", "TMT", "TMT", "Манат"),
        Currency("Азербайджанский манат", "AZN", "₼", "Манат"),
        Currency("Армянский драм", "AMD", "֏", "Драм"),
        Currency("Грузинский лари", "GEL", "₾", "Лари"),
        Currency("Белорусский рубль", "BYN", "Br", "Бел. рубль"),
        Currency("Украинская гривна", "UAH", "₴", "Гривна"),
        Currency("Турецкая лира", "TRY", "₺", "Лира"),
        Currency("Фунт стерлингов", "GBP", "£", "Фунт"),
        Currency("Швейцарский франк", "CHF", "CHF", "Франк"),
        Currency("Китайский юань", "CNY", "¥", "Юань"),
        Currency("Японская иена", "JPY", "¥", "Иена"),
        Currency("Южнокорейская вона", "KRW", "₩", "Вона"),
        Currency("Индийская рупия", "INR", "₹", "Рупия"),
        Currency("Дирхам ОАЭ", "AED", "AED", "Дирхам"),
        Currency("Саудовский риял", "SAR", "SAR", "Риял"),
        Currency("Израильский шекель", "ILS", "₪", "Шекель"),
        Currency("Польский злотый", "PLN", "zł", "Злотый"),
        Currency("Чешская крона", "CZK", "Kč", "Крона"),
        Currency("Канадский доллар", "CAD", "C$", "Кан. доллар"),
        Currency("Австралийский доллар", "AUD", "A$", "Австр. доллар"),
        Currency("Бразильский реал", "BRL", "R$", "Реал"),
        Currency("Мексиканское песо", "MXN", "Mex$", "Песо"),
        Currency("Тайский бат", "THB", "฿", "Бат"),
        Currency("Вьетнамский донг", "VND", "₫", "Донг"),
        Currency("Индонезийская рупия", "IDR", "Rp", "Рупия"),
        Currency("Египетский фунт", "EGP", "E£", "Ег. фунт"),
        Currency("Сингапурский доллар", "SGD", "S$", "Синг. доллар"),
        Currency("Гонконгский доллар", "HKD", "HK$", "Гонк. доллар"),
        Currency("Монгольский тугрик", "MNT", "₮", "Тугрик"),
        Currency("Афгани", "AFN", "؋", "Афгани"),
        Currency("Пакистанская рупия", "PKR", "₨", "Пак. рупия"),
    )

    fun byCode(code: String?): Currency = all.firstOrNull { it.code == code } ?: all.first()

    /** The chosen currency; snapshot state, so every amount on screen picks up a change. */
    var current by mutableStateOf(all.first())
}

/** The sign of the chosen currency, for "<amount> <sign>". */
val currencySign: String get() = Currencies.current.sign

/** Saturday and Sunday are red in calendars whichever day the week starts on. */
fun LocalDate.isWeekend(): Boolean = dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY

/**
 * HANDOFF §12, Начало недели. Read by the period and calendar code; the screens that depend on it
 * recompute when the setting changes.
 */
object WeekStart {
    var day: DayOfWeek by mutableStateOf(DayOfWeek.MONDAY)

    /** Column of [d] in a week that starts on [day]: 0…6. */
    fun column(d: DayOfWeek): Int = (d.value - day.value + 7) % 7

    /** The first day of the week that holds [date]. */
    fun of(date: LocalDate): LocalDate = date.minusDays(column(date.dayOfWeek).toLong())

    /** Пн … Вс from the week start on (Вс first when the week starts on Sunday). */
    val names: List<String> get() = List(7) { Ru.weekdayShort[(day.value - 1 + it) % 7] }
}
