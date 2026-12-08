package com.cuppie.cupfin.backup

import android.app.Activity
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SimpleSQLiteQuery
import com.cuppie.cupfin.CupFinApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.system.exitProcess

/**
 * The app's data as one file, shared by Google Drive and by export / import (HANDOFF §12): the Room
 * database itself, so a copy holds everything (operations, accounts, categories, limits, templates,
 * subscriptions, quick tiles) and needs no format of its own.
 */
object DatabaseFile {
    const val NAME = "cupfin.db"

    /** The database as one consistent file: the log folded in, with no write in flight. */
    suspend fun snapshot(app: CupFinApp): ByteArray = app.store.exclusive {
        withContext(Dispatchers.IO) {
            app.database.openHelper.writableDatabase.query(SimpleSQLiteQuery("PRAGMA wal_checkpoint(FULL)")).close()
            app.getDatabasePath(NAME).readBytes()
        }
    }

    /**
     * Throws, with a message for the screen, unless [bytes] is a CupFin database this version can open:
     * an SQLite file with CupFin's tables and a schema version no newer than the app's.
     */
    suspend fun verify(app: CupFinApp, bytes: ByteArray) = withContext(Dispatchers.IO) {
        check(bytes.size > 100 && String(bytes, 0, 15) == "SQLite format 3") { "Это не файл данных CupFin" }
        val version = ((bytes[60].toInt() and 0xff) shl 24) or ((bytes[61].toInt() and 0xff) shl 16) or
            ((bytes[62].toInt() and 0xff) shl 8) or (bytes[63].toInt() and 0xff)
        val current = app.database.openHelper.readableDatabase.version
        check(version <= current) { "Файл сделан более новой версией CupFin. Обновите приложение." }
        val tmp = File.createTempFile("import", ".db", app.cacheDir)
        try {
            tmp.writeBytes(bytes)
            val tables = SQLiteDatabase.openDatabase(tmp.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                db.rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'", null).use { c ->
                    buildSet { while (c.moveToNext()) add(c.getString(0)) }
                }
            }
            check("transactions" in tables && "budget_limits" in tables) { "Это не файл данных CupFin" }
        } finally {
            tmp.delete()
            File(tmp.path + "-journal").delete()
        }
    }

    /** Swaps [bytes] in with no write in flight and restarts the app on it. Checked with [verify] first. */
    suspend fun replace(app: CupFinApp, activity: Activity, bytes: ByteArray): Nothing {
        app.store.exclusive {
            withContext(Dispatchers.IO) {
                app.database.close()
                val path = app.getDatabasePath(NAME)
                File(path.path + "-wal").delete()
                File(path.path + "-shm").delete()
                path.writeBytes(bytes)
            }
        }
        activity.startActivity(Intent.makeRestartActivityTask(activity.componentName))
        exitProcess(0)
    }
}
