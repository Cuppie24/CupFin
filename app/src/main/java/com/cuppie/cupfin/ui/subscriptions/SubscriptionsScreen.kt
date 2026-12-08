package com.cuppie.cupfin.ui.subscriptions

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.cuppie.cupfin.ui.layer.PageTitle
import com.cuppie.cupfin.ui.components.RoundIconButton
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.domain.currencySign
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Subscription
import com.cuppie.cupfin.domain.SubscriptionsSummary
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.domain.nextCharge
import com.cuppie.cupfin.domain.shortDate
import com.cuppie.cupfin.domain.subscriptionsSummary
import com.cuppie.cupfin.ui.AppViewModel
import com.cuppie.cupfin.ui.components.CategoryTile
import com.cuppie.cupfin.ui.components.tint
import com.cuppie.cupfin.ui.components.Toggle
import com.cuppie.cupfin.ui.shell.pagePadding
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import java.time.LocalDate

/**
 * Подписки (HANDOFF §11): black summary card, then the subscriptions with a pause switch each.
 * Tapping a row opens it in the form, which grows out of that row.
 */
@Composable
fun SubscriptionsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val subs by vm.store.subscriptions.collectAsStateWithLifecycle()
    val accounts by vm.store.accounts.collectAsStateWithLifecycle()
    val summary = remember(subs) { subscriptionsSummary(subs, vm.today) }
    // Row bounds for the container transform; plain map, never read during composition.
    val rects = remember { HashMap<Long, Rect>() }
    var plus by remember { mutableStateOf<Rect?>(null) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = pagePadding()) {
        item(key = "header") {
            PageTitle("Подписки", "Назад к настройкам", onBack) {
                // HANDOFF §11.1: adding is occasional, so a small "+" in the title row; the form grows from it.
                RoundIconButton(
                    Glyphs.Plus, "Новая подписка", { vm.form.showSubscription(null, plus) },
                    Modifier.onGloballyPositioned { plus = it.boundsInRoot() },
                )
            }
        }
        item(key = "summary") { SummaryCard(summary, vm.today) }
        if (subs.isEmpty()) {
            item(key = "empty") {
                Text(
                    "Подписок пока нет. Нажмите «+», чтобы добавить первую.",
                    style = cupText(15, 600),
                    color = CupFinColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 28.dp),
                )
            }
        }
        itemsIndexed(subs, key = { _, s -> s.id }) { i, s ->
            SubscriptionRow(
                s, vm.today,
                account = if (accounts.size > 1) vm.store.accountOf(s.accountId)?.name else null,
                first = i == 0,
                last = i == subs.lastIndex,
                onEdit = { vm.form.showSubscription(s, rects[s.id]) },
                onToggle = { vm.toggleSubscription(s) },
                modifier = Modifier.onGloballyPositioned { rects[s.id] = it.boundsInRoot() },
            )
        }
        if (subs.isNotEmpty()) {
            item(key = "hint") {
                Text(
                    "Нажмите на подписку, чтобы изменить её. «+» добавляет новую. Выключенная подписка на паузе и не входит в сумму за месяц.",
                    style = cupText(13, 600, lineHeight = 18),
                    color = CupFinColors.TextSecondary,
                    modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 14.dp),
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(s: SubscriptionsSummary, today: LocalDate) {
    Column(
        Modifier
            .padding(top = 16.dp, bottom = 12.dp)
            .fillMaxWidth()
            .background(CupFinColors.Accent, RoundedCornerShape(28.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val soft = CupFinColors.OnAccent.copy(alpha = 0.9f)
        Text("Списывается в месяц", style = cupText(14, 600), color = soft)
        Row {
            Text(
                groupDigits(s.monthlyTotal),
                style = cupText(36, 800, lineHeight = 40, letterSpacingPx = -1f, tabular = true),
                color = CupFinColors.OnAccent,
                modifier = Modifier.alignByBaseline(),
            )
            Text(" $currencySign", style = cupText(16, 700), color = soft, modifier = Modifier.alignByBaseline())
        }
        Text(
            s.soonest?.let { "Ближайшее: ${it.name}, ${shortDate(nextCharge(it.dayOfMonth, today))}" } ?: "Активных подписок нет",
            style = cupText(13, 600),
            color = soft,
        )
    }
}

/** 72 dp row: tappable body (dimmed while paused) and the pause switch. Rows form one white card. */
@Composable
private fun SubscriptionRow(
    s: Subscription,
    today: LocalDate,
    account: String?,
    first: Boolean,
    last: Boolean,
    onEdit: () -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val top = if (first) 28.dp else 0.dp
    val bottom = if (last) 28.dp else 0.dp
    val dim by animateFloatAsState(if (s.active) 1f else 0.45f, Springs.effects(), label = "subDim")
    val cat = Categories[s.categoryId]
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .background(CupFinColors.Card, RoundedCornerShape(top, top, bottom, bottom))
            .padding(start = 6.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = 72.dp)
                .clip(RoundedCornerShape(22.dp))
                .clickable(role = Role.Button, onClick = onEdit)
                .semantics { contentDescription = "Изменить: ${s.name}" }
                .graphicsLayer { alpha = dim }
                .padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CategoryTile(cat.icon, 40.dp, 20.dp, cat.tint)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(s.name, style = cupText(16, 700), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    groupDigits(s.amount) + " · " + (if (s.active) "след. ${shortDate(nextCharge(s.dayOfMonth, today))}" else "на паузе") +
                        (account?.let { " · $it" } ?: ""),
                    style = cupText(13, 600, tabular = true),
                    color = CupFinColors.TextSecondary,
                    maxLines = 1,
                )
            }
        }
        Toggle(s.active, onToggle, label = s.name + if (s.active) ": активна" else ": на паузе")
    }
}
