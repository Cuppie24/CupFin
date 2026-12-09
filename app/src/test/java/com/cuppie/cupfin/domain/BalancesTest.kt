package com.cuppie.cupfin.domain

import com.cuppie.cupfin.data.Account
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.Transaction
import com.cuppie.cupfin.data.Transfer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class BalancesTest {
    private val day = LocalDate.of(2026, 12, 5)
    private val cash = Account(1, "Наличные", "cash", 100_000, true)
    private val card = Account(2, "Карта", "card", 1_000_000, false)
    private val payme = Account(3, "Payme", "phone", 0, false)
    private val accounts = listOf(cash, card, payme)

    private fun tx(id: Long, acc: Long, amount: Long, dir: Direction = Direction.Out) =
        Transaction(id, day, LocalTime.NOON, "food", amount, dir, accountId = acc)

    private val txs = listOf(tx(1, 1, 30_000), tx(2, 2, 500_000, Direction.In), tx(3, 2, 200_000), tx(4, 9, 77))
    private val transfers = listOf(
        Transfer(1, day, LocalTime.NOON, 2, 1, 50_000),
        Transfer(2, day, LocalTime.NOON, 2, 3, 20_000),
    )

    @Test fun balanceIsStartPlusIncomeMinusExpensesAndTransfers() {
        val b = accountBalances(accounts, txs, transfers)
        assertEquals(100_000 - 30_000 + 50_000L, b[1])
        assertEquals(1_000_000 + 500_000 - 200_000 - 50_000 - 20_000L, b[2])
        assertEquals(20_000L, b[3])
    }

    @Test fun mergeKeepsTheTotal() {
        val before = accountBalances(accounts, txs, transfers).values.sum()
        val m = merge(card, cash, accounts, txs, transfers)
        val movedTx = txs.map { if (it.id in m.transactionIds) it.copy(accountId = cash.id) else it }
        val changed = m.transfers.associateBy { it.id }
        val tr = transfers.filterNot { it.id in m.droppedTransfers }.map { changed[it.id] ?: it }
        assertEquals(listOf(1L), m.droppedTransfers) // card → cash would become cash → cash
        assertEquals(1L, tr.single().from)
        assertEquals(1_100_000L, m.accounts.first { it.id == 1L }.start)
        assertEquals(before, accountBalances(m.accounts, movedTx, tr).values.sum())
    }

    @Test fun mergingTheMainAccountHandsOverTheRole() {
        val m = merge(cash, payme, accounts, txs, transfers)
        assertEquals(true, m.accounts.first { it.id == 3L }.main)
    }

    @Test fun deletingTheMainAccountPicksTheFirstRemaining() {
        val rest = withoutAccount(cash, accounts)
        assertEquals(listOf(2L, 3L), rest.map { it.id })
        assertEquals(true, rest[0].main)
        assertEquals(false, withoutAccount(card, accounts).first { it.id == 3L }.main)
    }

    @Test fun hiddenAccountsLeaveTheBalanceAndTheirOperationsGo() {
        val hidden = listOf(cash, card.copy(hidden = true), payme)
        val b = accountBalances(hidden, txs, transfers)
        assertEquals(b.getValue(1) + b.getValue(3), visibleBalance(hidden, b))
        assertEquals(listOf(1L, 4L), visibleTransactions(hidden, txs).map { it.id }) // 4: gone account → main
        assertEquals(emptyList<Transfer>(), visibleTransfers(hidden, transfers))
    }

    @Test fun aHiddenMainAccountTakesTheOperationsOfGoneAccounts() {
        val hidden = listOf(cash.copy(hidden = true), card, payme)
        assertEquals(listOf(2L, 3L), visibleTransactions(hidden, txs).map { it.id })
        assertEquals(listOf(2L), visibleTransfers(hidden, transfers).map { it.id })
    }

    @Test fun nothingHiddenKeepsTheSameList() {
        assertSame(txs, visibleTransactions(accounts, txs))
    }
}
