package com.cuppie.cupfin.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Transaction
import com.cuppie.cupfin.ui.components.TransactionContent
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Springs

/**
 * One row with the newest transaction of the period (HANDOFF §8.5). When [t] is the one just
 * saved ([justSaved]), it pops from 90 % on the fast spatial spring, once.
 */
@Composable
fun LastTransactionCard(t: Transaction, justSaved: Long?, onPopped: () -> Unit) {
    val pop = remember { Animatable(1f) }
    val fast = Springs.spatialFast<Float>()
    LaunchedEffect(t.id, justSaved) {
        if (justSaved != null && t.id == justSaved) {
            onPopped()
            pop.snapTo(0.9f)
            pop.animateTo(1f, fast)
        }
    }
    TransactionContent(
        t,
        tileSize = 42.dp,
        iconSize = 22.dp,
        modifier = Modifier
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(CupFinColors.Card)
            .padding(horizontal = 18.dp),
    )
}
