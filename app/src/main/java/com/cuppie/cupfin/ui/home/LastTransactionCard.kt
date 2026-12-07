package com.cuppie.cupfin.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Transaction
import com.cuppie.cupfin.ui.common.TransactionContent
import com.cuppie.cupfin.ui.theme.CupFinColors

/** One row with the newest transaction of the period (HANDOFF §8.5). */
@Composable
fun LastTransactionCard(t: Transaction) {
    TransactionContent(
        t,
        tileSize = 42.dp,
        iconSize = 22.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(CupFinColors.Card)
            .padding(horizontal = 18.dp),
    )
}
