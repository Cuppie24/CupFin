package com.cuppie.cupfin.backup

import com.cuppie.cupfin.data.Account
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.Transaction
import com.cuppie.cupfin.data.Transfer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class CsvExportTest {
    private val cash = Account(1, "Наличные", "cash", 0, main = true)
    private val card = Account(2, "Карта", "card", 0, main = false)

    @Test fun numbers() {
        assertEquals("-1250,50", CsvExport.number(-125050))
        assertEquals("1", CsvExport.number(100))
        assertEquals("0,05", CsvExport.number(5))
    }

    @Test fun rowsNewestFirstWithQuotes() {
        val day = LocalDate.of(2026, 12, 9)
        val csv = CsvExport.build(
            transactions = listOf(
                Transaction(1, day, LocalTime.of(9, 5), "food", 1_250_050, Direction.Out, "хлеб; \"молоко\"", accountId = 0),
            ),
            transfers = listOf(Transfer(2, day, LocalTime.of(10, 0), from = 2, to = 1, amount = 10_000)),
            accounts = listOf(cash, card),
            currencySign = "сум",
        )
        val lines = csv.removePrefix("﻿").split("\r\n")
        assertEquals("Дата;Время;Тип;Категория;Счёт;Сумма, сум;Комментарий", lines[0])
        assertEquals("09.12.2026;10:00;Перевод;;Карта → Наличные;100;", lines[1])
        assertTrue(lines[2].startsWith("09.12.2026;09:05;Расход;"))
        assertTrue(lines[2].endsWith(";Наличные;-12500,50;\"хлеб; \"\"молоко\"\"\""))
    }
}
