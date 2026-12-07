package com.cuppie.cupfin.ui.subscriptions

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.AppViewModel
import com.cuppie.cupfin.ui.shell.pagePadding
import com.cuppie.cupfin.ui.theme.cupText

@Composable
fun SubscriptionsScreen(vm: AppViewModel, list: LazyListState) {
    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = pagePadding()) {
        // This page has no period, so its title sits where the shared header shows the period pill.
        item(key = "header") {
            Box(Modifier.height(48.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.CenterStart) {
                Text("Подписки", style = cupText(28, 800, letterSpacingPx = -0.6f))
            }
        }
    }
}
