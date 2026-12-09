package com.cuppie.cupfin

import android.app.Application
import com.cuppie.cupfin.data.AppSettings
import com.cuppie.cupfin.data.FinanceStore
import com.cuppie.cupfin.data.db.CupFinDatabase
import com.cuppie.cupfin.ui.lock.AppLock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.cuppie.cupfin.notify.SubscriptionCharges
import com.cuppie.cupfin.backup.DriveBackup
import com.cuppie.cupfin.notify.EveningReminder
import java.time.LocalDate
import com.cuppie.cupfin.update.Updater
import kotlinx.coroutines.delay
import androidx.work.Configuration
import com.cuppie.cupfin.widget.Widgets

/** Owns the database and the store for the whole process, so writes finish even if a screen goes away. */
class CupFinApp : Application(), Configuration.Provider {
    /** Outlives every screen: database writes and the subscription check run here. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: CupFinDatabase by lazy { CupFinDatabase.create(this) }

    val store: FinanceStore by lazy { FinanceStore(database.dao(), scope, LocalDate.now()) }

    /** Google Drive backup (HANDOFF §14.12); touches nothing until the user connects. */
    val drive: DriveBackup by lazy { DriveBackup(this) }
    val files: com.cuppie.cupfin.backup.FileBackup by lazy { com.cuppie.cupfin.backup.FileBackup(this) }

    /** Вход по биометрии; reads one small preferences file. */
    val lock: AppLock by lazy { AppLock(this) }

    /** Theme, currency, week start, notification switches (the same preferences file). */
    val settings: AppSettings by lazy { AppSettings(this) }

    /** Updates from GitHub Releases (HANDOFF §12). */
    val updater: Updater by lazy { Updater(this) }

    /** WorkManager (used by the widgets) starts on first use, not with every app start (manifest). */
    override val workManagerConfiguration: Configuration get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        // Start loading the database now, while the activity is still being created.
        store
        Widgets.watch(this)
        // HANDOFF §11.2: record subscription charges that came due, and keep the daily check set.
        scope.launch {
            SubscriptionCharges.schedule(this@CupFinApp)
            EveningReminder.schedule(this@CupFinApp)
            SubscriptionCharges.run(this@CupFinApp)
            // Once a day at most, and well after the first frame: one small request to GitHub.
            delay(5_000)
            updater.checkDaily()
        }
    }
}
