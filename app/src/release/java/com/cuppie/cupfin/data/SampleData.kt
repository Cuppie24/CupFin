package com.cuppie.cupfin.data

import java.time.LocalDate

/** Release builds start empty; the demo data lives in src/debug. */
object SampleData {
    fun transactions(today: LocalDate): List<Transaction> = emptyList()

    fun subscriptions(): List<Subscription> = emptyList()
}
