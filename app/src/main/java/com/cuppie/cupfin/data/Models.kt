package com.cuppie.cupfin.data

import java.time.LocalDate
import java.time.LocalTime

/** An entry of История: an expense or income ([Transaction]), or a [Transfer]. */
sealed interface Operation {
    val id: Long
    val date: LocalDate
    val time: LocalTime
}

/**
 * One expense or income. Every screen is derived from the list of these. [amount] is
 * always positive. [accountId] 0 or an account that no longer exists counts as the main account.
 * A deleted category leaves the operation on "Без категории" with [lostId] and [lostName] kept, so a
 * new category of that name can take it back.
 */
data class Transaction(
    override val id: Long,
    override val date: LocalDate,
    override val time: LocalTime,
    val categoryId: String,
    val amount: Long,
    val direction: Direction,
    /** Optional, at most [COMMENT_MAX] characters; empty when there is none. */
    val comment: String = "",
    val accountId: Long = 0,
    val lostId: String? = null,
    val lostName: String? = null,
) : Operation

const val COMMENT_MAX = 80

/**
 * A subscription. [dayOfMonth] is the charge day; a paused subscription ([active] = false) is left out of
 * the monthly total and records nothing. [nextDate] is the next day it records an expense (null until
 * the store works it out).
 */
data class Subscription(
    val id: Long,
    val name: String,
    val amount: Long,
    val dayOfMonth: Int,
    val categoryId: String,
    val active: Boolean,
    val accountId: Long = 0,
    val nextDate: LocalDate? = null,
    val lostId: String? = null,
    val lostName: String? = null,
)

/**
 * Счета. [start] is the balance before any operation; [icon] is an [AccountIcons] key. A [hidden] account
 * (the eye in Счета) is left out of the balance, and its operations out of the statistics and История.
 */
data class Account(val id: Long, val name: String, val icon: String, val start: Long, val main: Boolean, val hidden: Boolean = false)

/** Money moved between two accounts; not an expense or an income anywhere in the statistics. */
data class Transfer(
    override val id: Long,
    override val date: LocalDate,
    override val time: LocalTime,
    val from: Long,
    val to: Long,
    val amount: Long,
    val comment: String = "",
) : Operation

/**
 * Шаблоны: a ready-made operation. [amount] 0 = no amount; [used] grows each time the
 * template is picked, so the most used come first.
 */
data class Template(
    val id: Long,
    val name: String,
    val direction: Direction,
    val categoryId: String,
    val amount: Long,
    val accountId: Long,
    val comment: String,
    val used: Long,
)

/**
 * The quick category tiles of one direction. Slot 1 shows [lastId], the last category used
 * that is not pinned, while [lastOn]; the other slots are the user's [pins], in order.
 */
data class QuickTiles(val pins: List<String>, val lastId: String?, val lastOn: Boolean) {
    /** The tiles shown in the form's two rows, at most seven (the eighth is "Ещё"). */
    val visible: List<String>
        get() = (if (lastOn && lastId != null && lastId !in pins) listOf(lastId) else emptyList()).plus(pins).take(QUICK_SLOTS)

    /** How many categories can be pinned: seven, one fewer while the last-used slot is on. */
    val pinSlots: Int get() = QUICK_SLOTS - if (lastOn) 1 else 0

    companion object {
        const val QUICK_SLOTS = 7
        val defaultOut = QuickTiles(listOf("cafe", "taxi", "net", "fun", "home", "health"), "food", true)
        val defaultIn = QuickTiles(listOf("freelance", "gift_in", "refund", "interest", "sale", "cashback"), "salary", true)
        fun default(dir: Direction) = if (dir == Direction.Out) defaultOut else defaultIn
    }
}

/** Месячные лимиты: a monthly limit on one expense category, counting exactly its expenses. */
data class Limit(val categoryId: String, val amount: Long)
