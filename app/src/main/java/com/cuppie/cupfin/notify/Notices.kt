package com.cuppie.cupfin.notify

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.cuppie.cupfin.CupFinApp
import com.cuppie.cupfin.MainActivity
import com.cuppie.cupfin.R
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.Limit
import com.cuppie.cupfin.data.Transaction
import com.cuppie.cupfin.domain.currencySign
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.domain.inMonthCaption
import com.cuppie.cupfin.domain.visibleTransactions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime

/** Shared plumbing for the app's notifications: permission check, channels, the tap back into the app. */
object Notices {
    /** MainActivity's extra: open the add form (the evening reminder). */
    const val EXTRA_ADD = "com.cuppie.cupfin.add"

    fun allowed(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun post(context: Context, channel: String, channelName: String, id: Int, title: String, text: String, open: Intent) {
        if (!allowed(context)) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(channel, channelName, NotificationManager.IMPORTANCE_DEFAULT))
        open.setClass(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val tap = PendingIntent.getActivity(context, id, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = Notification.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_cupfin)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        nm.notify(id, n)
    }

    /** An inexact daily alarm from the next [hour]:00; setting it again replaces the old one. */
    fun daily(context: Context, hour: Int, receiver: Class<out BroadcastReceiver>) {
        val now = ZonedDateTime.now()
        var at = now.toLocalDate().atTime(hour, 0).atZone(now.zone)
        if (!at.isAfter(now)) at = at.plusDays(1)
        val alarm = PendingIntent.getBroadcast(
            context, hour, Intent(context, receiver),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        context.getSystemService(AlarmManager::class.java)
            .setInexactRepeating(AlarmManager.RTC_WAKEUP, at.toInstant().toEpochMilli(), AlarmManager.INTERVAL_DAY, alarm)
    }
}

/**
 * "Напоминание вечером": around 21:00, if nothing was recorded today, a nudge that opens the add form.
 * Subscription charges count as records too: the day is not empty.
 */
object EveningReminder {
    private const val ID = 21

    fun schedule(context: Context) = Notices.daily(context, 21, ReminderReceiver::class.java)

    suspend fun run(app: CupFinApp) {
        if (!app.settings.remindEvening) return
        val today = LocalDate.now()
        if (app.store.transactions.first().any { it.date == today }) return
        Notices.post(
            app, "reminders", "Напоминания", ID,
            "Сегодня ещё нет записей",
            "Добавьте расходы за день, пока всё помните.",
            Intent().putExtra(Notices.EXTRA_ADD, true),
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as CupFinApp
        val pending = goAsync()
        app.scope.launch {
            try {
                EveningReminder.run(app)
            } finally {
                pending.finish()
            }
        }
    }
}

/**
 * "Превышение лимита": when a change pushes a category of this month over its limit (it was within it
 * before), one notification per category. Changes to other months never warn.
 */
object LimitWarnings {
    fun check(app: CupFinApp, before: List<Transaction>, after: List<Transaction>) {
        if (!app.settings.warnLimit) return
        val today = LocalDate.now()
        // A hidden account's expenses don't count towards the limits.
        val acc = app.store.accounts.value
        for ((limit, spent) in limitsCrossed(visibleTransactions(acc, before), visibleTransactions(acc, after), app.store.limits.value, today)) {
            val cat = Categories[limit.categoryId]
            Notices.post(
                app, "limits", "Лимиты", 1000 + Math.floorMod(cat.id.hashCode(), 1000),
                "Лимит «${cat.name}» превышен",
                "${inMonthCaption(today)} потрачено ${groupDigits(spent)} из ${groupDigits(limit.amount)} $currencySign",
                Intent(),
            )
        }
    }
}

/** This month's expenses in [categoryId]. */
private fun spentThisMonth(list: List<Transaction>, categoryId: String, month: YearMonth): Long =
    list.sumOf { if (it.direction == Direction.Out && it.categoryId == categoryId && YearMonth.from(it.date) == month) it.amount else 0L }

/** Limits that were kept before the change and are over after it, with the new spending. */
fun limitsCrossed(before: List<Transaction>, after: List<Transaction>, limits: List<Limit>, today: LocalDate): List<Pair<Limit, Long>> {
    val month = YearMonth.from(today)
    return limits.mapNotNull { l ->
        val now = spentThisMonth(after, l.categoryId, month)
        if (now > l.amount && spentThisMonth(before, l.categoryId, month) <= l.amount) l to now else null
    }
}
