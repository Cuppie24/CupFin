package com.cuppie.cupfin.ui.home

import com.cuppie.cupfin.data.Categories
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuppie.cupfin.ui.AppViewModel
import com.cuppie.cupfin.domain.periodCaption
import com.cuppie.cupfin.ui.Tab
import com.cuppie.cupfin.ui.shell.pagePadding

/** Главная, in the user's order (HANDOFF §8): balance and this month's money → category ring → bars → last transaction. */
@Composable
fun HomeScreen(vm: AppViewModel, list: LazyListState) {
    val stats by vm.home.collectAsStateWithLifecycle()
    val balances by vm.balances.collectAsStateWithLifecycle()
    val period by vm.period.collectAsStateWithLifecycle()
    val s = stats ?: return

    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = pagePadding()) {
        item(key = "header") { Spacer(Modifier.height(48.dp)) }
        item(key = "total") {
            BalanceBlock(balances.values.sum(), s.total, s.income, periodCaption(period, vm.today)) { vm.selectTab(Tab.Accounts) }
        }
        item(key = "ring") {
            Spacer(Modifier.height(20.dp))
            CategoryCard(s.spentBy, s.incomeBy, vm.ringDir, { vm.ringDir = it }, replayKey = period.toString(), onOpen = vm::openCategoryInHistory)
        }
        if (s.buckets.isNotEmpty()) {
            item(key = "bars") {
                Spacer(Modifier.height(10.dp))
                BarChart(s.barsTitle, s.buckets, s.bucketTotals, s.defaultBar, replayKey = period.toString())
            }
        }
        s.last?.let { last ->
            item(key = "last") {
                Spacer(Modifier.height(10.dp))
                LastTransactionCard(last, vm.justSaved, onPopped = vm::popPlayed)
            }
        }
    }
}
