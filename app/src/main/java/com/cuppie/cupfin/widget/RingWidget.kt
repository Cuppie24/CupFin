package com.cuppie.cupfin.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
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
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.cuppie.cupfin.CupFinApp
import com.cuppie.cupfin.domain.currencySign
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.domain.headline
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.Palette

private val PAD = 12.dp
private val HEADER = 36.dp
private val ROW = 26.dp

/** Narrower than this, the legend (icon, name, amount) is dropped and the widget is only the ring. */
private val LEGEND_MIN = 140.dp

/**
 * HANDOFF §8.7: the expenses of the period last picked in the app, 4×2. The ring of Главная on the left (a tap opens the app), the
 * largest categories on the right (a tap opens История filtered to one), and "+" for a new expense.
 * With the app lock on, no amounts are shown.
 */
class RingWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as CupFinApp
        val first = WidgetData.ring(app)
        provideContent {
            val data by Widgets.live(first) { WidgetData.ring(app) }
            RingContent(data)
        }
    }
}

class RingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RingWidget()
}

@Composable
private fun RingContent(d: RingData) {
    val context = LocalContext.current
    val size = LocalSize.current
    val p = d.palette
    Row(
        GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(28.dp)
            .background(p.surface)
            .padding(PAD)
            .clickable(actionStartActivity(WidgetLinks.intent(context, WidgetLinks.HOME))),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (d.slices.isEmpty()) {
            Column(GlanceModifier.defaultWeight().fillMaxHeight()) {
                Header(d, p)
                Spacer(GlanceModifier.defaultWeight())
                Text("За этот период расходов нет", style = text(p, 13, secondary = true), maxLines = 2)
                Spacer(GlanceModifier.defaultWeight())
            }
            return@Row
        }
        // Too narrow for the legend: only the ring, centred.
        val ringOnly = size.width - PAD * 2 - min(size.height - PAD * 2, size.width * 0.46f) - 14.dp < LEGEND_MIN
        val ring = if (ringOnly) min(size.height, size.width) - PAD * 2 else min(size.height - PAD * 2, size.width * 0.46f)
        val px = (ring.value * context.resources.displayMetrics.density).toInt()
        val total = d.total
        val bitmap = remember(px, d) {
            WidgetArt.ring(context, px, d.slices, p, if (d.hidden) null else headline(total.toDouble(), total))
        }
        val label = if (d.hidden) "Доли категорий в расходах" else "Расходы, ${d.title}: ${groupDigits(total)} $currencySign"
        if (ringOnly) {
            Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Image(ImageProvider(bitmap), contentDescription = label, modifier = GlanceModifier.size(ring))
            }
            return@Row
        }
        Image(ImageProvider(bitmap), contentDescription = label, modifier = GlanceModifier.size(ring))
        Spacer(GlanceModifier.width(14.dp))
        Column(GlanceModifier.defaultWeight().fillMaxHeight()) {
            Header(d, p)
            Spacer(GlanceModifier.height(4.dp))
            val rows = ((size.height - PAD * 2 - HEADER - 4.dp) / ROW).toInt().coerceAtLeast(1)
            d.legend.take(rows).forEach { LegendRow(it, p, d.hidden) }
        }
    }
}

/** The period on the left, "+" on the right. */
@Composable
private fun Header(d: RingData, p: Palette) {
    Row(GlanceModifier.fillMaxWidth().height(HEADER), verticalAlignment = Alignment.CenterVertically) {
        Text(d.title, style = text(p, 15, weight = FontWeight.Bold), maxLines = 1, modifier = GlanceModifier.defaultWeight())
        AddButton(p, HEADER)
    }
}

@Composable
internal fun AddButton(p: Palette, size: Dp) {
    val context = LocalContext.current
    val px = (size.value * 0.5f * context.resources.displayMetrics.density).toInt()
    val plus = remember(px, p) { WidgetArt.icon(context, Glyphs.Plus, p.onInk, px, 2.6f) }
    Box(
        GlanceModifier
            .size(size)
            .cornerRadius(size * 0.36f)
            .background(p.ink)
            .clickable(actionStartActivity(WidgetLinks.intent(context, WidgetLinks.ADD)))
            .semantics { contentDescription = "Добавить расход" },
        contentAlignment = Alignment.Center,
    ) { Image(ImageProvider(plus), contentDescription = null, modifier = GlanceModifier.size(size * 0.5f)) }
}

@Composable
private fun LegendRow(l: LegendLine, p: Palette, hidden: Boolean) {
    val context = LocalContext.current
    val iconDp = 16.dp
    val px = (iconDp.value * context.resources.displayMetrics.density).toInt()
    val icon = remember(l.id, l.tint, px) { WidgetArt.icon(context, l.icon, l.tint, px, 2.4f) }
    Row(
        GlanceModifier
            .fillMaxWidth()
            .height(ROW)
            .clickable(actionStartActivity(WidgetLinks.intent(context, WidgetLinks.CATEGORY + l.id))),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(ImageProvider(icon), contentDescription = null, modifier = GlanceModifier.size(iconDp))
        Spacer(GlanceModifier.width(8.dp))
        Text(l.name, style = text(p, 13, weight = FontWeight.Bold), maxLines = 1, modifier = GlanceModifier.defaultWeight())
        if (!hidden) Text(groupDigits(l.amount), style = text(p, 13, secondary = true), maxLines = 1)
    }
}

internal fun text(p: Palette, size: Int, weight: FontWeight = FontWeight.Medium, secondary: Boolean = false) =
    TextStyle(color = ColorProvider(if (secondary) p.ink2 else p.ink), fontSize = size.sp, fontWeight = weight)
