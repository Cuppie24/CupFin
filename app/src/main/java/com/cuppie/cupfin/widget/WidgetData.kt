package com.cuppie.cupfin.widget

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import com.cuppie.cupfin.CupFinApp
import com.cuppie.cupfin.MainActivity
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.domain.REST_KEY
import com.cuppie.cupfin.domain.categoryShares
import com.cuppie.cupfin.domain.decodePeriod
import com.cuppie.cupfin.domain.defaultPeriod
import com.cuppie.cupfin.domain.homeStats
import com.cuppie.cupfin.domain.periodLabel
import com.cuppie.cupfin.domain.ringParts
import com.cuppie.cupfin.domain.visibleTransactions
import com.cuppie.cupfin.ui.components.tint
import com.cuppie.cupfin.ui.home.REST_COLOR
import com.cuppie.cupfin.ui.home.REST_ICON
import com.cuppie.cupfin.ui.theme.DarkPalette
import com.cuppie.cupfin.ui.theme.LightPalette
import com.cuppie.cupfin.ui.theme.Palette
import com.cuppie.cupfin.ui.theme.paletteDark
import kotlinx.coroutines.flow.first
import com.cuppie.cupfin.ui.templates.byUse
import java.time.LocalDate

/** What a tap on a widget opens; read by [MainActivity]. */
object WidgetLinks {
    const val EXTRA = "com.cuppie.cupfin.widget"
    const val HOME = "home"
    const val ADD = "add"
    const val TEMPLATE = "tpl:" // + template id: the form filled from it, as the "+" fan does
    const val CATEGORY = "cat:" // + category id: История filtered to it

    /** A distinct data URI per target, so the system keeps one PendingIntent per tap target. */
    fun intent(context: Context, target: String): Intent = Intent(context, MainActivity::class.java)
        .setData(Uri.parse("cupfin://widget/" + Uri.encode(target)))
        .putExtra(EXTRA, target)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
}

/** One legend row: a category of the period's expenses. */
class LegendLine(val id: String, val name: String, val icon: String, val tint: androidx.compose.ui.graphics.Color, val amount: Long)

class RingData(val palette: Palette, val title: String, val total: Long, val slices: List<Slice>, val legend: List<LegendLine>, val hidden: Boolean)

class QuickData(val palette: Palette, val templates: List<com.cuppie.cupfin.data.Template>)

/** Reads what the widgets show, once the store has loaded. */
object WidgetData {
    fun palette(app: CupFinApp): Palette {
        val systemDark = (app.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        return if (paletteDark(app.settings.theme, systemDark)) DarkPalette else LightPalette
    }

    /** The period last picked in the app. */
    fun period(app: CupFinApp, today: LocalDate = LocalDate.now()) = decodePeriod(app.settings.lastPeriod, today) ?: defaultPeriod(today)

    /** The expenses of the period last picked in the app: the ring's parts and the legend, largest first. */
    suspend fun ring(app: CupFinApp): RingData {
        app.settings // sets the chosen currency
        val today = LocalDate.now()
        val period = period(app, today)
        val list = app.store.transactions.first() // the accounts are loaded before the transactions
        val spent = homeStats(visibleTransactions(app.store.accounts.value, list), period, today).spentBy
        val shares = categoryShares(spent, Categories::rank)
        val parts = ringParts(shares)
        val grouped = parts.lastOrNull()?.takeIf { it.key == REST_KEY }?.ids.orEmpty().toSet()
        val slices = parts.map { p ->
            if (p.key == REST_KEY) Slice(p.amount, REST_COLOR, REST_ICON)
            else Categories[p.key].let { Slice(p.amount, it.tint, it.icon) }
        }
        val legend = shares.map { (id, amount) ->
            val c = Categories[id]
            LegendLine(id, c.name, c.icon, if (id in grouped) REST_COLOR else c.tint, amount)
        }
        return RingData(palette(app), periodLabel(period, today), shares.sumOf { it.second }, slices, legend, hidden = app.lock.enabled)
    }

    /** The templates, most recently used first (as the "+" fan orders them). */
    suspend fun templates(app: CupFinApp): QuickData {
        app.settings // sets the chosen currency
        app.store.transactions.first() // templates are loaded just before the transactions
        return QuickData(palette(app), app.store.templates.value.byUse())
    }
}
