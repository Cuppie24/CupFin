package com.cuppie.cupfin.ui.home

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.AppViewModel
import com.cuppie.cupfin.ui.shell.pagePadding
import com.cuppie.cupfin.ui.theme.cupText

@Composable
fun HomeScreen(vm: AppViewModel, list: LazyListState) {
    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = pagePadding()) {
        item(key = "header") { Spacer(Modifier.height(48.dp)) }
        item { Text("Главная", style = cupText(28, 800)) }
    }
}
