package com.cuppie.cupfin.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import com.cuppie.cupfin.CupFinApp
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.Template
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.ui.components.tint
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.Palette

private val PAD = 10.dp
private val GAP = 6.dp
private val CELL = 36.dp

/** Below this a cell has one line: the name, then the amount. */
private val TWO_LINES = 46.dp

/**
 * HANDOFF §8.7: a fast entry, 4×2. The templates, most recently used first, two to a row, and "+" after
 * them. A template opens the add form filled from it, as the "+" fan does; "+" opens the form as "+" does.
 * Nothing is saved from the widget itself.
 */
class QuickAddWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as CupFinApp
        val first = WidgetData.templates(app)
        provideContent {
            val data by Widgets.live(first) { WidgetData.templates(app) }
            QuickContent(data)
        }
    }
}

class QuickAddWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickAddWidget()
}

@Composable
private fun QuickContent(d: QuickData) {
    val p = d.palette
    val size = LocalSize.current
    // As many rows of two as fit; the last place taken is "+".
    val fit = ((size.height - PAD * 2 + GAP) / (CELL + GAP)).toInt().coerceAtLeast(1)
    val shown = d.templates.take(fit * 2 - 1)
    // Only the rows that have cells; they share the height, so a few templates fill the widget.
    val rows = (shown.size + 2) / 2
    val rowHeight = (size.height - PAD * 2 - GAP * (rows - 1)) / rows
    val compact = rowHeight < TWO_LINES
    Column(
        GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(28.dp)
            .background(p.surface)
            .padding(PAD),
    ) {
        if (shown.isEmpty()) {
            Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Text("Шаблонов пока нет", style = text(p, 13, secondary = true), maxLines = 2, modifier = GlanceModifier.defaultWeight())
                AddButton(p, CELL)
            }
            return@Column
        }
        for (r in 0 until rows) {
            if (r > 0) Spacer(GlanceModifier.height(GAP))
            Row(GlanceModifier.fillMaxWidth().defaultWeight()) {
                for (c in 0 until 2) {
                    if (c > 0) Spacer(GlanceModifier.width(GAP))
                    val i = r * 2 + c
                    when {
                        i < shown.size -> TemplateCell(shown[i], p, compact)
                        i == shown.size -> PlusCell(p)
                        else -> Spacer(GlanceModifier.defaultWeight())
                    }
                }
            }
        }
    }
}

/** As a pill of the "+" fan: the category icon in its colour, the name, the amount in grey. */
@Composable
private fun RowScope.TemplateCell(t: Template, p: Palette, compact: Boolean) {
    val context = LocalContext.current
    val c = Categories[t.categoryId]
    val iconDp = 20.dp
    val px = (iconDp.value * context.resources.displayMetrics.density).toInt()
    val icon = remember(c.icon, c.color, px) { WidgetArt.icon(context, c.icon, c.tint, px, 2.2f) }
    val amount = t.amount.takeIf { it > 0 }?.let { (if (t.direction == Direction.In) "+" else "") + groupDigits(it) }
    Row(
        GlanceModifier
            .defaultWeight()
            .fillMaxHeight()
            .cornerRadius(18.dp)
            .background(p.s2)
            .padding(horizontal = 12.dp)
            .clickable(actionStartActivity(WidgetLinks.intent(context, WidgetLinks.TEMPLATE + t.id)))
            .semantics { contentDescription = "Шаблон ${t.name}" + (amount?.let { ", $it" } ?: "") },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(ImageProvider(icon), contentDescription = null, modifier = GlanceModifier.size(iconDp))
        Spacer(GlanceModifier.width(10.dp))
        if (compact) {
            Text(t.name, style = text(p, 13, weight = FontWeight.Bold), maxLines = 1, modifier = GlanceModifier.defaultWeight())
            if (amount != null) {
                Spacer(GlanceModifier.width(6.dp))
                Text(amount, style = text(p, 12, secondary = true), maxLines = 1)
            }
        } else {
            Column(GlanceModifier.defaultWeight()) {
                Text(t.name, style = text(p, 13, weight = FontWeight.Bold), maxLines = 1)
                if (amount != null) Text(amount, style = text(p, 12, secondary = true), maxLines = 1)
            }
        }
    }
}

@Composable
private fun RowScope.PlusCell(p: Palette) {
    val context = LocalContext.current
    val iconDp = 24.dp
    val px = (iconDp.value * context.resources.displayMetrics.density).toInt()
    val plus = remember(px, p) { WidgetArt.icon(context, Glyphs.Plus, p.onInk, px, 2.6f) }
    Box(
        GlanceModifier
            .defaultWeight()
            .fillMaxHeight()
            .cornerRadius(18.dp)
            .background(p.ink)
            .clickable(actionStartActivity(WidgetLinks.intent(context, WidgetLinks.ADD)))
            .semantics { contentDescription = "Добавить операцию" },
        contentAlignment = Alignment.Center,
    ) { Image(ImageProvider(plus), contentDescription = null, modifier = GlanceModifier.size(iconDp)) }
}
