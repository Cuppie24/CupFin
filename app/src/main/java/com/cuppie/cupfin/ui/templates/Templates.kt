package com.cuppie.cupfin.ui.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuppie.cupfin.data.Account
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.Template
import com.cuppie.cupfin.domain.currencySign
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.ui.AppViewModel
import com.cuppie.cupfin.ui.components.RoundIconButton
import com.cuppie.cupfin.ui.components.ShortcutLink
import com.cuppie.cupfin.ui.components.tint
import com.cuppie.cupfin.ui.layer.BottomSheet
import com.cuppie.cupfin.ui.layer.PageTitle
import com.cuppie.cupfin.ui.shell.pagePadding
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.cupText

/** "45 000 сум" or "без суммы". */
fun templateAmount(t: Template): String = if (t.amount > 0) "${groupDigits(t.amount)} $currencySign" else "без суммы"

/**
 * HANDOFF §11a.2: "45 000 сум · кафе · Карта Humo"; income says so before the category, and the
 * account only shows with two or more accounts.
 */
fun templateMeta(t: Template, accounts: List<Account>): String {
    val cat = Categories[Categories.pickable(t.categoryId, t.direction)].name.lowercase()
    val account = if (accounts.size > 1) {
        (accounts.firstOrNull { it.id == t.accountId } ?: accounts.firstOrNull { it.main } ?: accounts.first()).name
    } else {
        null
    }
    return templateAmount(t) + " · " + (if (t.direction == Direction.In) "доход, " else "") + cat + (account?.let { " · $it" } ?: "")
}

/** Last used first (HANDOFF §11a.1). */
fun List<Template>.byUse(): List<Template> = sortedByDescending { it.used }

/** Icon tile, name and the grey meta line: the row of the Шаблоны page and of the "Все шаблоны" sheet. */
@Composable
private fun TemplateContent(t: Template, meta: String, tile: Dp, radius: Dp, modifier: Modifier = Modifier) {
    val cat = Categories[Categories.pickable(t.categoryId, t.direction)]
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.size(tile).clip(RoundedCornerShape(radius)).background(CupFinColors.Tonal),
            contentAlignment = Alignment.Center,
        ) { PathIcon(cat.icon, size = 20.dp, tint = cat.tint) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(t.name, style = cupText(16, 700), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(meta, style = cupText(13, 600, tabular = true), color = CupFinColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Настройки → Шаблоны (HANDOFF §11a.3): a page like Подписки. Title with "+", a hint, then the
 * templates in one white card; a row opens the template form, which grows out of it.
 */
@Composable
fun TemplatesScreen(vm: AppViewModel, onBack: () -> Unit) {
    val templates by vm.store.templates.collectAsStateWithLifecycle()
    val accounts by vm.store.accounts.collectAsStateWithLifecycle()
    val rects = remember { HashMap<Long, Rect>() }
    var plus by remember { mutableStateOf<Rect?>(null) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = pagePadding()) {
        item(key = "header") {
            PageTitle("Шаблоны", "Назад к настройкам", onBack) {
                RoundIconButton(
                    Glyphs.Plus, "Новый шаблон", { vm.form.showTemplate(null, plus) },
                    Modifier.onGloballyPositioned { plus = it.boundsInRoot() },
                )
            }
        }
        item(key = "hint") {
            Text(
                "Зажмите «+» на главной — появятся последние шаблоны. Выбранный откроет новую операцию с готовыми суммой, категорией и счётом.",
                style = cupText(14, 600, lineHeight = 20),
                color = CupFinColors.TextSecondary,
                modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 16.dp, bottom = 12.dp),
            )
        }
        if (templates.isEmpty()) {
            item(key = "empty") {
                Text(
                    "Шаблонов пока нет. Нажмите «+», чтобы добавить первый.",
                    style = cupText(15, 600),
                    color = CupFinColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 28.dp),
                )
            }
        }
        itemsIndexed(templates, key = { _, t -> t.id }) { i, t ->
            val top = if (i == 0) 28.dp else 0.dp
            val bottom = if (i == templates.lastIndex) 28.dp else 0.dp
            Row(
                Modifier
                    .onGloballyPositioned { rects[t.id] = it.boundsInRoot() }
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .background(CupFinColors.Card, RoundedCornerShape(top, top, bottom, bottom))
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 60.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(role = Role.Button) { vm.form.showTemplate(t, rects[t.id]) }
                        .semantics { contentDescription = "Изменить шаблон: ${t.name}" }
                        .padding(start = 12.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TemplateContent(t, templateMeta(t, accounts), 40.dp, 14.dp, Modifier.weight(1f))
                    PathIcon(Glyphs.ChevronRight, size = 18.dp, strokeWidth = 2.6f, tint = CupFinColors.TextSecondary)
                }
            }
        }
    }
}

/**
 * "Все шаблоны" (HANDOFF §11a.2): last used first; a row opens the prefilled form out of itself.
 * "Изменить шаблоны ›" under the list jumps to Настройки → Шаблоны.
 */
@Composable
fun TemplatesSheet(
    open: Boolean,
    templates: List<Template>,
    accounts: List<Account>,
    onDismiss: () -> Unit,
    onPick: (Template, Rect?) -> Unit,
    onManage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rects = remember { HashMap<Long, Rect>() }
    BottomSheet(open = open, onDismiss = onDismiss, modifier = modifier) {
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 8.dp)) {
            Text("Шаблоны", style = cupText(20, 800, lineHeight = 28, letterSpacingPx = -0.3f), modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
            if (templates.isEmpty()) {
                Text(
                    "Шаблонов пока нет.",
                    style = cupText(15, 600),
                    color = CupFinColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 16.dp),
                )
            }
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                templates.byUse().forEach { t ->
                    TemplateContent(
                        t, templateMeta(t, accounts), 44.dp, 16.dp,
                        Modifier
                            .onGloballyPositioned { rects[t.id] = it.boundsInRoot() }
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(role = Role.Button, onClickLabel = t.name) { onPick(t, rects[t.id]) }
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                    )
                }
            }
            ShortcutLink("Изменить шаблоны", onManage, Modifier.padding(top = 6.dp))
        }
    }
}
