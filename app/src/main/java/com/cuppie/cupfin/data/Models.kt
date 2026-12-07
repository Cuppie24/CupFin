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
)

/** HANDOFF §11. [dayOfMonth] is the charge day; a paused subscription ([active] = false) is left out of the monthly total. */
data class Subscription(
    val id: Long,
    val name: String,
    val amount: Long,
    val dayOfMonth: Int,
    val categoryId: String,
    val active: Boolean,
)
