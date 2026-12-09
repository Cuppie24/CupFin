package com.cuppie.cupfin.ui.home

import com.cuppie.cupfin.data.Categories
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuppie.cupfin.ui.AppViewModel
import com.cuppie.cupfin.domain.periodCaption
import com.cuppie.cupfin.domain.visibleBalance
import com.cuppie.cupfin.ui.Tab
import com.cuppie.cupfin.ui.shell.pagePadding

/** Главная, in the user's order: balance and this month's money → category ring → today's transactions. */
@Composable
fun HomeScreen(vm: AppViewModel, list: LazyListState) {
    val stats by vm.home.collectAsStateWithLifecycle()
    val balances by vm.balances.collectAsStateWithLifecycle()
    val accounts by vm.store.accounts.collectAsStateWithLifecycle()
    val period by vm.period.collectAsStateWithLifecycle()
    val s = stats ?: return
    // Leaving Главная clears the ring's tapped segment: it does not survive a tab switch.
    var visit by remember { mutableIntStateOf(0) }
    LaunchedEffect(vm) { vm.tab.collect { if (it != Tab.Home) visit++ } }

    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = pagePadding()) {
        item(key = "header") { Spacer(Modifier.height(48.dp)) }
        item(key = "total") {
            BalanceBlock(
                visibleBalance(accounts, balances), accountsCaption(accounts), s.total, s.income, periodCaption(period, vm.today),
                onOpenAccounts = { vm.selectTab(Tab.Accounts) },
                onOpenDirection = vm::openDirectionInHistory,
            )
        }
        item(key = "ring") {
            Spacer(Modifier.height(20.dp))
            CategoryCard(s.spentBy, s.incomeBy, vm.ringDir, { vm.ringDir = it }, replayKey = period.toString(), selectionKey = visit, onOpen = vm::openCategoryInHistory)
        }
        if (s.today.isNotEmpty()) {
            item(key = "today") {
                Spacer(Modifier.height(10.dp))
                TodayCard(s.today, s.todayNet, vm.justSaved, onPopped = vm::popPlayed, onOpen = vm::openInHistory)
            }
        }
    }
}
