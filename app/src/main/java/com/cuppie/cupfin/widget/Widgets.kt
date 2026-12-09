package com.cuppie.cupfin.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import com.cuppie.cupfin.CupFinApp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * Keeps the home-screen widgets current without ever working while CupFin is on screen (animation comes
 * first, and the widgets are hidden behind the app anyway): leaving the app redraws them once; a change
 * made with the app closed (a subscription charge, the daily check) redraws them half a second later.
 */
object Widgets {
    @Volatile private var visible = false
    private var pending: Job? = null

    /**
     * Bumped on every [update]. Glance keeps a widget's session (its composition) alive for a while, and
     * `updateAll` on a live session only recomposes it: data loaded once in `provideGlance` would stay
     * stale. So each widget reloads its data inside the composition, keyed by this number ([live]).
     */
    private val generation = MutableStateFlow(0)

    /** Called once from [CupFinApp.onCreate]. */
    fun watch(app: CupFinApp) {
        app.scope.launch {
            combine(app.store.transactions, app.store.templates) { _, _ -> }.drop(1).collect {
                if (visible) return@collect
                pending?.cancel()
                pending = app.scope.launch {
                    delay(500)
                    update(app)
                }
            }
        }
    }

    fun onAppShown() {
        visible = true
        pending?.cancel()
    }

    fun onAppHidden(app: CupFinApp) {
        visible = false
        app.scope.launch { update(app) }
    }

    /** Redraws the widgets that are on a home screen; with none, only asks the system for their ids. */
    suspend fun update(context: Context) {
        generation.value++
        val manager = GlanceAppWidgetManager(context)
        if (manager.getGlanceIds(RingWidget::class.java).isNotEmpty()) RingWidget().updateAll(context)
        if (manager.getGlanceIds(QuickAddWidget::class.java).isNotEmpty()) QuickAddWidget().updateAll(context)
    }

    /**
     * The widget's data, reloaded after each [update]. [first] is what `provideGlance` loaded before the
     * session started, so a fresh session draws at once and does not load twice.
     */
    @Composable
    fun <T> live(first: T, load: suspend () -> T): State<T> {
        val start = remember { generation.value }
        val gen by generation.collectAsState()
        return produceState(first, gen) { if (gen != start) value = load() }
    }
}
