package com.cuppie.cupfin.backup

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SimpleSQLiteQuery
import com.cuppie.cupfin.CupFinApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.system.exitProcess

/**
 * Everything the user has, as one file, shared by Google Drive and by export / import (HANDOFF §12):
 * the Room database (operations, transfers, accounts, categories, limits, templates, subscriptions,
 * quick tiles) with the settings written into it as one extra table, so the file needs no format of
 * its own. What belongs to the phone stays out: the Google account link, the last export's time and
 * whether the notification permission was asked.
 */
object DatabaseFile {
    const val NAME = "cupfin.db"

    /** The table the settings travel in; Room ignores tables it does not know. */
    private const val SETTINGS_TABLE = "backup_settings"

    /** The settings file's keys that travel with the data (see AppSettings and AppLock). */
    private val TEXT_KEYS = listOf("theme", "currency", "week_start")
    private val FLAG_KEYS = listOf("remind_evening", "warn_limit", "subscription_charges", "biometric_lock") // AppLock's switch

    /** Everything as one consistent file: the log folded in, no write in flight, the settings added. */
    suspend fun snapshot(app: CupFinApp): ByteArray {
        val db = app.store.exclusive {
            withContext(Dispatchers.IO) {
                // The pragma runs only when its row is read; it reports busy while a reader holds an
                // older snapshot, and then the file would miss the latest writes, so it is retried.
                val sqlite = app.database.openHelper.writableDatabase
                var done = false
                for (attempt in 1..20) {
                    done = sqlite.query(SimpleSQLiteQuery("PRAGMA wal_checkpoint(TRUNCATE)")).use { c ->
                        c.moveToFirst() && c.getInt(0) == 0
                    }
                    if (done) break
                    delay(50)
                }
                check(done) { "Не удалось прочитать данные. Попробуйте ещё раз." }
                app.getDatabasePath(NAME).readBytes()
            }
        }
        return withContext(Dispatchers.IO) { onCopy(app, db) { writeSettings(app, it) }.first }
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
        val tables = runCatching { onCopy(app, bytes) { tables(it) }.second }.getOrDefault(emptySet())
        check("transactions" in tables && "budget_limits" in tables) { "Это не файл данных CupFin" }
    }

    /**
     * Swaps [bytes] in with no write in flight, takes over the settings it carries and restarts the app
     * on it. Checked with [verify] first.
     */
    suspend fun replace(app: CupFinApp, activity: Activity, bytes: ByteArray): Nothing {
        val settings = withContext(Dispatchers.IO) { runCatching { onCopy(app, bytes) { readSettings(it) }.second }.getOrDefault(emptyMap()) }
        app.store.exclusive {
            withContext(Dispatchers.IO) {
                app.database.close()
                val path = app.getDatabasePath(NAME)
                File(path.path + "-wal").delete()
                File(path.path + "-shm").delete()
                path.writeBytes(bytes)
                // A file from before settings travelled has none: the phone keeps its own then.
                if (settings.isNotEmpty()) {
                    val e = app.getSharedPreferences("settings", Context.MODE_PRIVATE).edit()
                    for ((k, v) in settings) {
                        when (k) {
                            in TEXT_KEYS -> e.putString(k, v)
                            in FLAG_KEYS -> e.putBoolean(k, v == "1")
                        }
                    }
                    e.commit()
                }
            }
        }
        activity.startActivity(Intent.makeRestartActivityTask(activity.componentName))
        exitProcess(0)
    }

    /** Runs [block] on a scratch copy of [bytes] opened as a database; returns the copy's bytes after it, and its result. */
    private fun <T> onCopy(app: CupFinApp, bytes: ByteArray, block: (SQLiteDatabase) -> T): Pair<ByteArray, T> {
        val tmp = File.createTempFile("backup", ".db", app.cacheDir)
        try {
            tmp.writeBytes(bytes)
            val db = SQLiteDatabase.openDatabase(tmp.path, null, SQLiteDatabase.OPEN_READWRITE)
            val result = try {
                block(db).also { db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() } }
            } finally {
                db.close()
            }
            return tmp.readBytes() to result
        } finally {
            for (suffix in listOf("", "-wal", "-shm", "-journal")) File(tmp.path + suffix).delete()
        }
    }

    private fun tables(db: SQLiteDatabase): Set<String> =
        db.rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'", null).use { c ->
            buildSet { while (c.moveToNext()) add(c.getString(0)) }
        }

    private fun writeSettings(app: CupFinApp, db: SQLiteDatabase) {
        val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)
        db.execSQL("CREATE TABLE IF NOT EXISTS $SETTINGS_TABLE (`key` TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL)")
        db.execSQL("DELETE FROM $SETTINGS_TABLE")
        fun row(k: String, v: String) = db.insert(SETTINGS_TABLE, null, ContentValues().apply { put("key", k); put("value", v) })
        for (k in TEXT_KEYS) prefs.getString(k, null)?.let { row(k, it) }
        for (k in FLAG_KEYS) if (prefs.contains(k)) row(k, if (prefs.getBoolean(k, false)) "1" else "0")
    }

    private fun readSettings(db: SQLiteDatabase): Map<String, String> {
        if (SETTINGS_TABLE !in tables(db)) return emptyMap()
        return db.rawQuery("SELECT `key`, value FROM $SETTINGS_TABLE", null).use { c ->
            buildMap { while (c.moveToNext()) put(c.getString(0), c.getString(1)) }
        }
    }
}
