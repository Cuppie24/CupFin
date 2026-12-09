package com.cuppie.cupfin.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import com.cuppie.cupfin.CupFinApp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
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
        val manager = GlanceAppWidgetManager(context)
        if (manager.getGlanceIds(RingWidget::class.java).isNotEmpty()) RingWidget().updateAll(context)
        if (manager.getGlanceIds(QuickAddWidget::class.java).isNotEmpty()) QuickAddWidget().updateAll(context)
    }
}
