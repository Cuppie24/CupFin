package com.cuppie.cupfin.ui.templates

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Template
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.ui.components.tint
import com.cuppie.cupfin.ui.layer.BackGesture
import com.cuppie.cupfin.ui.layer.Scrim
import com.cuppie.cupfin.ui.layer.castShadow
import com.cuppie.cupfin.ui.layer.rememberReveal
import com.cuppie.cupfin.ui.layer.shown
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.delay

/** What a pill of the fan does: open a template, the "Все шаблоны" sheet, or a new template form. */
sealed interface FanPick {
    data class Use(val template: Template) : FanPick
    data object All : FanPick
    data object New : FanPick
}

/**
 * HANDOFF §11a.1: holding "+" dims the page and fans pills out upward, right-aligned with the button: the
 * three most recently used templates (nearest = most recent), and "Все шаблоны" on top. With no templates
 * a single "Создать шаблон". Pills spring in one after another (35 ms apart, fast spring) from 26 dp lower,
 * scaling 0.86 → 1 from their right edge; closing, they all fade together.
 */
@Composable
fun TemplateFan(open: Boolean, templates: List<Template>, onDismiss: () -> Unit, onPick: (FanPick, Rect?) -> Unit) {
    val reveal = rememberReveal(open, Springs.spatialFast())
    BackGesture(open, reveal.back, onDismiss)
    if (!reveal.shown(open)) return
    // Fixed while the fan closes, so a template used from it does not reshuffle the leaving pills.
    val kept = remember { arrayOf<List<FanPick>>(emptyList()) }
    if (open) kept[0] = if (templates.isEmpty()) listOf(FanPick.New) else templates.byUse().take(3).map { FanPick.Use(it) } + FanPick.All
    val picks = kept[0]
    val rects = remember { arrayOfNulls<Rect>(4) }
    Box(Modifier.fillMaxSize()) {
        Scrim({ 0.45f * reveal.fade.value.coerceIn(0f, 1f) }, if (open) onDismiss else null)
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                // The "+" is 72 dp tall, 24 dp above the edge; the first pill sits 16 dp above it.
                .padding(end = 16.dp, bottom = 24.dp + 72.dp + 16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top to bottom: the last pick is the top-most, so lay out reversed.
            picks.asReversed().forEachIndexed { r, pick ->
                val i = picks.lastIndex - r
                key(i, pick) {
                    val p = remember { Animatable(0f) }
                    val fast = Springs.spatialFast<Float>()
                    val fade = Springs.effects<Float>()
                    LaunchedEffect(open) {
                        if (open) {
                            delay(35L * i)
                            p.animateTo(1f, fast)
                        } else {
                            p.animateTo(0f, fade)
                        }
                    }
                    FanPill(
                        pick,
                        enabled = open,
                        onClick = { onPick(pick, rects[i]) },
                        modifier = Modifier
                            .onGloballyPositioned { rects[i] = it.boundsInRoot() }
                            .graphicsLayer {
                                val v = p.value
                                alpha = v.coerceIn(0f, 1f)
                                translationY = (1f - v) * 26.dp.toPx()
                                val s = 0.86f + 0.14f * v
                                scaleX = s
                                scaleY = s
                                transformOrigin = TransformOrigin(1f, 0.5f)
                                castShadow(8.dp, RoundedCornerShape(28.dp))
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun FanPill(pick: FanPick, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val t = (pick as? FanPick.Use)?.template
    val cat = t?.let { Categories[Categories.pickable(it.categoryId, it.direction)] }
    val name = when (pick) {
        is FanPick.Use -> pick.template.name
        FanPick.All -> "Все шаблоны"
        FanPick.New -> "Создать шаблон"
    }
    Row(
        modifier
            .height(56.dp)
            .widthIn(max = 320.dp)
            .background(CupFinColors.Card)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = name, onClick = onClick)
            .padding(start = 8.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(40.dp).background(CupFinColors.Tonal, CircleShape), contentAlignment = Alignment.Center) {
            PathIcon(
                cat?.icon ?: if (pick == FanPick.All) Glyphs.More else Glyphs.Plus,
                size = 20.dp,
                strokeWidth = if (pick == FanPick.All) 3f else 2.2f,
                tint = cat?.tint ?: CupFinColors.Accent,
            )
        }
        Text(name, style = cupText(16, 700), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        if (t != null && t.amount > 0) {
            Text(groupDigits(t.amount), style = cupText(14, 700, tabular = true), color = CupFinColors.TextSecondary, maxLines = 1)
        }
    }
}
