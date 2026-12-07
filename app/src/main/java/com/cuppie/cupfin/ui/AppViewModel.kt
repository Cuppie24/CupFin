package com.cuppie.cupfin.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cuppie.cupfin.data.FinanceStore
import com.cuppie.cupfin.domain.HomeStats
import com.cuppie.cupfin.domain.Period
import com.cuppie.cupfin.domain.defaultPeriod
import com.cuppie.cupfin.domain.homeStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

enum class Tab { Home, History, Subscriptions }

class AppViewModel : ViewModel() {
    val today: LocalDate = LocalDate.now()
    val store = FinanceStore(today)

    private val _tab = MutableStateFlow(Tab.Home)
    val tab: StateFlow<Tab> = _tab.asStateFlow()

    /** Shared by Главная and История (HANDOFF §8.1). */
    private val _period = MutableStateFlow(defaultPeriod(today))
    val period: StateFlow<Period> = _period.asStateFlow()

    /** Recomputed off the main thread whenever the history or the period changes. */
    val home: StateFlow<HomeStats?> = combine(store.transactions, _period) { list, p -> homeStats(list, p, today) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun selectTab(t: Tab) { _tab.value = t }
    fun selectPeriod(p: Period) { _period.value = p }
}
