package com.cuppie.cupfin

import android.app.Application
import com.cuppie.cupfin.data.FinanceStore
import com.cuppie.cupfin.data.db.CupFinDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.time.LocalDate

/** Owns the database and the store for the whole process, so writes finish even if a screen goes away. */
class CupFinApp : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val store: FinanceStore by lazy { FinanceStore(CupFinDatabase.create(this).dao(), scope, LocalDate.now()) }

    override fun onCreate() {
        super.onCreate()
        // Start loading the database now, while the activity is still being created.
        store
    }
}
