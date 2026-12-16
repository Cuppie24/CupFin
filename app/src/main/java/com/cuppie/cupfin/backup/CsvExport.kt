package com.cuppie.cupfin.backup

import com.cuppie.cupfin.data.Account
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.Operation
import com.cuppie.cupfin.data.Transaction
import com.cuppie.cupfin.data.Transfer
import com.cuppie.cupfin.domain.CENTS
import java.time.format.DateTimeFormatter

/**
 * Настройки → Данные → Экспорт в CSV: every operation as a table to read or open in Excel. Only for
 * reading: the `.cupfin` file stays the backup that import and Google Drive use.
 *
 * Laid out for a Russian-locale spreadsheet: ";" between columns, "," before the decimals, a UTF-8
 * BOM so Excel reads Cyrillic. Amounts are plain numbers (ASCII minus, no thousands spaces) so a
 * spreadsheet can sum them; an expense is negative, an income positive, a transfer positive.
 */
object CsvExport {
    private val dateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy")
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

    fun build(
        transactions: List<Transaction>,
        transfers: List<Transfer>,
        accounts: List<Account>,
        currencySign: String,
    ): String {
        val byId = accounts.associateBy { it.id }
        val main = accounts.firstOrNull { it.main } ?: accounts.firstOrNull()
        fun account(id: Long) = (byId[id] ?: main)?.name.orEmpty()

        val ops: List<Operation> = (transactions + transfers)
            .sortedWith(compareByDescending<Operation> { it.date }.thenByDescending { it.time }.thenByDescending { it.id })

        val sb = StringBuilder("﻿")
        sb.row("Дата", "Время", "Тип", "Категория", "Счёт", "Сумма, $currencySign", "Комментарий")
        for (op in ops) {
            val date = op.date.format(dateFormat)
            val time = op.time.format(timeFormat)
            when (op) {
                is Transaction -> {
                    val category = Categories[op.categoryId].name
                    val out = op.direction == Direction.Out
                    sb.row(
                        date, time, if (out) "Расход" else "Доход", category, account(op.accountId),
                        number(if (out) -op.amount else op.amount), op.comment,
                    )
                }
                is Transfer -> sb.row(
                    date, time, "Перевод", "", "${account(op.from)} → ${account(op.to)}", number(op.amount), op.comment,
                )
            }
        }
        return sb.toString()
    }

    /** `-125050` → `-1250,50`, `100` → `1`; whole sums without decimals. */
    internal fun number(minor: Long): String {
        val sign = if (minor < 0) "-" else ""
        val a = kotlin.math.abs(minor)
        val frac = (a % CENTS).toInt()
        return sign + (a / CENTS) + if (frac == 0) "" else "," + frac.toString().padStart(2, '0')
    }

    /** One line; a field with ";", a quote or a line break is quoted. */
    private fun StringBuilder.row(vararg fields: String) {
        fields.forEachIndexed { i, f ->
            if (i > 0) append(';')
            if (f.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) {
                append('"').append(f.replace("\"", "\"\"")).append('"')
            } else {
                append(f)
            }
        }
        append("\r\n")
    }
}
