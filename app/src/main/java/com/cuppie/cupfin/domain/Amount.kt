package com.cuppie.cupfin.domain

import kotlin.math.abs

/**
 * Every amount is stored in hundredths of a sum (tiyin): 12 500,50 sum is 1 250 050. Screens show
 * the fraction only when it isn't zero.
 */
const val CENTS = 100L

/** Whole sum and the separator the app shows and types: a comma. */
const val DECIMAL = ','

/** Most whole-sum digits the composer takes. */
const val MAX_WHOLE_DIGITS = 9

/** `125005050` → `1 250 050,50`, `100` → `1`: grouped whole sum, then two decimals only when they aren't zero. */
fun money(minor: Long): String {
    val a = abs(minor)
    val whole = groupDigits(a / CENTS)
    val frac = (a % CENTS).toInt()
    val s = if (frac == 0) whole else whole + DECIMAL + frac.toString().padStart(2, '0')
    return if (minor < 0) "$MINUS$s" else s
}

/** Typed text ("1234", "1234,5", "0,05"; "." also accepted) → hundredths. */
fun parseAmount(text: CharSequence): Long {
    val t = text.toString().replace('.', DECIMAL).filter { it.isDigit() || it == DECIMAL }
    val i = t.indexOf(DECIMAL)
    val whole = (if (i < 0) t else t.substring(0, i)).toLongOrNull() ?: 0L
    val frac = if (i < 0) 0L else t.substring(i + 1).take(2).padEnd(2, '0').toLong()
    return whole * CENTS + frac
}

/** Hundredths → the text the composer starts an edit with: "1234", "1234,50". */
fun amountInput(minor: Long): String {
    if (minor <= 0) return ""
    val frac = minor % CENTS
    return (minor / CENTS).toString() + if (frac == 0L) "" else "$DECIMAL" + frac.toString().padStart(2, '0')
}

fun isSeparator(key: String): Boolean = key == "," || key == "."

/**
 * The composer's typing rule. A separator starts the fraction once ("0," when nothing was typed),
 * at most two digits follow it, the whole part keeps no leading zero and at most [MAX_WHOLE_DIGITS].
 */
fun typeAmount(current: String, key: String): String {
    val sep = current.indexOf(DECIMAL)
    if (isSeparator(key)) return when {
        sep >= 0 -> current
        current.isEmpty() -> "0$DECIMAL"
        else -> current + DECIMAL
    }
    if (sep >= 0) return current + key.take(2 - (current.length - sep - 1))
    if (current.isEmpty() && key.all { it == '0' }) return current
    return (current + key).take(MAX_WHOLE_DIGITS)
}

/** One character off; "0," goes straight back to empty. */
fun backspaceAmount(current: String): String {
    val s = current.dropLast(1)
    return if (s == "0") "" else s
}

/** What the composer shows for typed text: "1 234", "1 234,5", "0,". */
fun typedAmountLabel(current: String): String {
    if (current.isEmpty()) return "0"
    val sep = current.indexOf(DECIMAL)
    val whole = groupDigits((if (sep < 0) current else current.substring(0, sep)).toLongOrNull() ?: 0L)
    return if (sep < 0) whole else whole + current.substring(sep)
}
