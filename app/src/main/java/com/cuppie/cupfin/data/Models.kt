package com.cuppie.cupfin.data

import java.time.LocalDate
import java.time.LocalTime

/** One money movement. Every screen is derived from the list of these (HANDOFF §13). [amount] is in сум, always positive. */
data class Transaction(
    val id: Long,
    val date: LocalDate,
    val time: LocalTime,
    val title: String,
    val categoryId: String,
    val amount: Long,
    val direction: Direction,
    /** HANDOFF §9: optional, at most [COMMENT_MAX] characters; empty when there is none. */
    val comment: String = "",
)

const val COMMENT_MAX = 80

/** HANDOFF §11. [dayOfMonth] is the charge day; a paused subscription ([active] = false) is left out of the monthly total. */
data class Subscription(
    val id: Long,
    val name: String,
    val amount: Long,
    val dayOfMonth: Int,
    val categoryId: String,
    val active: Boolean,
)

/**
 * HANDOFF §9: the quick category tiles of one direction. Slot 1 shows [lastId], the last category used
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
