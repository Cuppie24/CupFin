package com.cuppie.cupfin.data

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.cuppie.cupfin.domain.Currencies
import com.cuppie.cupfin.domain.Currency
import com.cuppie.cupfin.domain.WeekStart
import java.time.DayOfWeek

/** HANDOFF §12, Общие → Тема. */
enum class ThemeMode(val label: String) {
    Light("Светлая"),
    Dark("Тёмная"),
    System("Как в системе"),
}

/**
 * The user's preferences, kept in one small preferences file (read once at start, before the first
 * frame, so the theme and currency are right from it). Each value is snapshot state: whatever shows it
 * updates on its own.
 */
@Stable
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var theme by mutableStateOf(runCatching { ThemeMode.valueOf(prefs.getString("theme", null) ?: "") }.getOrDefault(ThemeMode.Light))
        private set

    var currency by mutableStateOf(Currencies.byCode(prefs.getString("currency", null)))
        private set

    var weekStart by mutableStateOf(if (prefs.getString("week_start", null) == "SUNDAY") DayOfWeek.SUNDAY else DayOfWeek.MONDAY)
        private set

    /** Уведомления (HANDOFF §12, §11.2): all on by default. */
    var remindEvening by mutableStateOf(prefs.getBoolean("remind_evening", true))
        private set
    var warnLimit by mutableStateOf(prefs.getBoolean("warn_limit", true))
        private set
    var subscriptionCharges by mutableStateOf(prefs.getBoolean("subscription_charges", true))
        private set

    /** The period last picked in the header pill ([com.cuppie.cupfin.domain.encode]); the ring widget shows it. */
    val lastPeriod: String? get() = prefs.getString("period", null)

    fun savePeriod(code: String) {
        prefs.edit { putString("period", code) }
    }

    init {
        // Domain code (periods, calendars) reads the week start from here.
        WeekStart.day = weekStart
        Currencies.current = currency
    }

    fun changeTheme(mode: ThemeMode) {
        theme = mode
        prefs.edit { putString("theme", mode.name) }
    }

    fun changeCurrency(c: Currency) {
        currency = c
        Currencies.current = c
        prefs.edit { putString("currency", c.code) }
    }

    fun changeWeekStart(day: DayOfWeek) {
        weekStart = day
        WeekStart.day = day
        prefs.edit { putString("week_start", day.name) }
    }

    fun changeRemindEvening(on: Boolean) {
        remindEvening = on
        prefs.edit { putBoolean("remind_evening", on) }
    }

    fun changeWarnLimit(on: Boolean) {
        warnLimit = on
        prefs.edit { putBoolean("warn_limit", on) }
    }

    /** The Android 13+ notification permission is asked for once on its own (HANDOFF §11.2). */
    var notificationsAsked: Boolean
        get() = prefs.getBoolean("notifications_asked", false)
        set(v) = prefs.edit { putBoolean("notifications_asked", v) }

    fun changeSubscriptionCharges(on: Boolean) {
        subscriptionCharges = on
        prefs.edit { putBoolean("subscription_charges", on) }
    }
}
