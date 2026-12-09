package com.cuppie.cupfin.domain

import com.cuppie.cupfin.data.Account
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.Transaction
import com.cuppie.cupfin.data.Transfer

/**
 * An account's balance is its starting balance plus its income minus its expenses, plus
 * transfers in and minus transfers out. Operations of an account that no longer exists count nowhere.
 */
fun accountBalances(accounts: List<Account>, transactions: List<Transaction>, transfers: List<Transfer>): Map<Long, Long> {
    val b = HashMap<Long, Long>(accounts.size * 2)
    for (a in accounts) b[a.id] = a.start
    for (t in transactions) {
        val cur = b[t.accountId] ?: continue
        b[t.accountId] = if (t.direction == Direction.In) cur + t.amount else cur - t.amount
    }
    for (t in transfers) {
        b[t.from]?.let { b[t.from] = it - t.amount }
        b[t.to]?.let { b[t.to] = it + t.amount }
    }
    return b
}

/** Income and expense operations of [accountId] (transfers are not counted). */
fun operationCount(accountId: Long, transactions: List<Transaction>): Int = transactions.count { it.accountId == accountId }

/**
 * The result of moving everything from [source] into [target] ("Перенести и удалить"):
 * operations change account, transfers between the two disappear, the others point at [target], and
 * [target] takes over [source]'s starting balance (and the main role, if [source] had it).
 */
data class Merge(val accounts: List<Account>, val transactionIds: List<Long>, val transfers: List<Transfer>, val droppedTransfers: List<Long>)

fun merge(source: Account, target: Account, accounts: List<Account>, transactions: List<Transaction>, transfers: List<Transfer>): Merge {
    val moved = transactions.filter { it.accountId == source.id }.map { it.id }
    val dropped = ArrayList<Long>()
    val changed = ArrayList<Transfer>()
    for (t in transfers) {
        val from = if (t.from == source.id) target.id else t.from
        val to = if (t.to == source.id) target.id else t.to
        when {
            from == to -> dropped += t.id
            from != t.from || to != t.to -> changed += t.copy(from = from, to = to)
        }
    }
    val list = accounts.filter { it.id != source.id }.map {
        if (it.id == target.id) it.copy(start = it.start + source.start, main = it.main || source.main) else it
    }
    return Merge(list, moved, changed, dropped)
}

/**
 * Permanent delete ("Удалить навсегда"): the account and its operations go; transfers
 * with an account that still exists stay (shown as "Удалённый счёт"), so the other balance doesn't
 * jump. The main role passes to the first remaining account.
 */
fun withoutAccount(source: Account, accounts: List<Account>): List<Account> {
    val rest = accounts.filter { it.id != source.id }
    return if (source.main && rest.isNotEmpty()) rest.mapIndexed { i, a -> if (i == 0) a.copy(main = true) else a } else rest
}

/** The balance shown on Главная and Счета: every account but the hidden ones. */
fun visibleBalance(accounts: List<Account>, balances: Map<Long, Long>): Long =
    accounts.sumOf { if (it.hidden) 0L else balances[it.id] ?: it.start }

/**
 * The operations the statistics, История and the limits count: none of a hidden account. An operation
 * whose account is gone counts as the main account's. With nothing hidden the list is returned as it is.
 */
fun visibleTransactions(accounts: List<Account>, transactions: List<Transaction>): List<Transaction> {
    if (accounts.none { it.hidden }) return transactions
    val hidden = accounts.filter { it.hidden }.mapTo(HashSet()) { it.id }
    val mainHidden = (accounts.firstOrNull { it.main } ?: accounts.firstOrNull())?.hidden == true
    val ids = accounts.mapTo(HashSet()) { it.id }
    return transactions.filter { if (it.accountId in ids) it.accountId !in hidden else !mainHidden }
}

/** Transfers shown in История: none to or from a hidden account. */
fun visibleTransfers(accounts: List<Account>, transfers: List<Transfer>): List<Transfer> {
    if (accounts.none { it.hidden }) return transfers
    val hidden = accounts.filter { it.hidden }.mapTo(HashSet()) { it.id }
    return transfers.filter { it.from !in hidden && it.to !in hidden }
}
