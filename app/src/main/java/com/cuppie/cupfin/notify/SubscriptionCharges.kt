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
import com.cuppie.cupfin.data.Account
import com.cuppie.cupfin.data.Transaction
import com.cuppie.cupfin.domain.chargeName
import com.cuppie.cupfin.domain.currencySign
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.domain.shortDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime

/**
 * HANDOFF §11.2: subscriptions become expenses on their date. The check runs on app start and once a
 * day around 09:00 from an inexact repeating alarm (no library, nothing added to app start), and
 * again after a reboot, since alarms do not survive one.
 */
object SubscriptionCharges {
    private const val CHANNEL = "subscriptions"

    /** MainActivity's extra: the recorded expense to open, or -1 for История (several at once). */
    const val EXTRA_TRANSACTION = "com.cuppie.cupfin.transaction"

    /** Daily, from the next 09:00; setting it again replaces the old alarm. */
    fun schedule(context: Context) {
        val now = ZonedDateTime.now()
        var at = now.toLocalDate().atTime(9, 0).atZone(now.zone)
        if (!at.isAfter(now)) at = at.plusDays(1)
        val alarm = PendingIntent.getBroadcast(
            context, 0, Intent(context, ChargeReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        context.getSystemService(AlarmManager::class.java)
            .setInexactRepeating(AlarmManager.RTC_WAKEUP, at.toInstant().toEpochMilli(), AlarmManager.INTERVAL_DAY, alarm)
    }

    /** Records what is due and posts one notification about it (if the switch and permission allow). */
    suspend fun run(app: CupFinApp) {
        val today = LocalDate.now()
        val before = app.store.transactions.first()
        val charged = app.store.chargeSubscriptions(today)
        if (charged.isNotEmpty()) LimitWarnings.check(app, before, before + charged)
        if (charged.isNotEmpty() && app.settings.subscriptionCharges) notify(app, charged, app.store.accounts.value, today)
    }

    /**
     * "Записали в расходы: «Музыка»" / "Сегодня день оплаты · 29 000 сум · Наличные". The app only
     * records an expense, it never takes money, so the wording has no "Списано" and no minus.
     */
    private fun notify(context: Context, charged: List<Transaction>, accounts: List<Account>, today: LocalDate) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Подписки", NotificationManager.IMPORTANCE_DEFAULT))

        val one = charged.singleOrNull()
        val title: String
        val text: String
        if (one != null) {
            title = "Записали в расходы: «${chargeName(one.comment)}»"
            val day = if (one.date == today) "Сегодня день оплаты" else "День оплаты ${shortDate(one.date)}"
            val account = if (accounts.size > 1) accounts.firstOrNull { it.id == one.accountId }?.name else null
            text = listOfNotNull(day, "${groupDigits(one.amount)} $currencySign", account).joinToString(" · ")
        } else {
            title = "Записали в расходы подписки: ${charged.size}"
            text = charged.map { chargeName(it.comment) }.distinct().joinToString(", ")
        }
        val open = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_TRANSACTION, one?.id ?: -1L)
        val tap = PendingIntent.getActivity(context, 1, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_cupfin)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        nm.notify(charged.first().id.toInt(), n)
    }
}

/** The daily alarm, and the reboot or app update that clears it. */
class ChargeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as CupFinApp
        if (intent.action != null) {
            SubscriptionCharges.schedule(context)
            EveningReminder.schedule(context)
        }
        val pending = goAsync()
        app.scope.launch {
            try {
                SubscriptionCharges.run(app)
                // A new month (or an app update) changes the widgets with no new operation.
                com.cuppie.cupfin.widget.Widgets.update(app)
                // HANDOFF §14.12: the daily Drive backup rides on the same alarm.
                app.drive.daily()
            } finally {
                pending.finish()
            }
        }
    }
}
