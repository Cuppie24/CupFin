package com.cuppie.cupfin.backup

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.cuppie.cupfin.CupFinApp
import com.cuppie.cupfin.domain.currencySign
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Настройки → Данные → Экспорт в файл / Импорт из файла. The whole database goes to a
 * file the user places with the system's file picker, and comes back from one (after a confirmation,
 * replacing the phone's data and restarting the app). No Google account needed.
 */
@Stable
class FileBackup(private val app: CupFinApp) {
    private val prefs = app.getSharedPreferences("file_backup", Context.MODE_PRIVATE)

    /** When the last export finished (epoch ms; 0 = never). */
    var lastExport by mutableLongStateOf(prefs.getLong(KEY_LAST, 0L))
        private set

    var busy by mutableStateOf(false)
        private set

    /** Why the last export failed, for the export row; null when it did not. */
    var exportError by mutableStateOf<String?>(null)
        private set

    /** Why the picked file cannot be imported, for the import row; null when nothing went wrong. */
    var importError by mutableStateOf<String?>(null)
        private set

    /** The name of the file last picked for import, kept for the confirmation while it closes. */
    var pendingName by mutableStateOf("")
        private set

    /** A checked file waiting for "Загрузить данные из файла?"; null when nothing is pending. */
    var pending by mutableStateOf<Pending?>(null)
        private set

    class Pending(val name: String, internal val bytes: ByteArray)

    /** Why the last CSV export failed, for its row; null when it did not. */
    var csvError by mutableStateOf<String?>(null)
        private set

    /** The name the file picker suggests: "CupFin 2026-12-09.cupfin". */
    fun suggestedName(today: LocalDate): String = "CupFin $today.$EXTENSION"

    /** Writes the database to [uri], a file the user just created in the picker. */
    suspend fun export(uri: Uri) {
        if (busy) return
        busy = true
        exportError = null
        try {
            val bytes = DatabaseFile.snapshot(app)
            withContext(Dispatchers.IO) {
                val out = app.contentResolver.openOutputStream(uri, "wt") ?: throw java.io.IOException("no stream")
                out.use { it.write(bytes) }
            }
            val now = System.currentTimeMillis()
            lastExport = now
            prefs.edit { putLong(KEY_LAST, now) }
        } catch (e: IllegalStateException) {
            exportError = e.message ?: "Не удалось сохранить файл"
        } catch (e: Exception) {
            exportError = "Не удалось сохранить файл"
        } finally {
            busy = false
        }
    }

    /** The name the CSV picker suggests: "CupFin 2026-12-09.csv". */
    fun suggestedCsvName(today: LocalDate): String = "CupFin $today.csv"

    /** Writes every operation to [uri] as a table ([CsvExport]); for reading, not for import. */
    suspend fun exportCsv(uri: Uri) {
        if (busy) return
        busy = true
        csvError = null
        try {
            val s = app.store
            val text = CsvExport.build(s.transactionsNow, s.transfers.value, s.accounts.value, currencySign)
            withContext(Dispatchers.IO) {
                val out = app.contentResolver.openOutputStream(uri, "wt") ?: throw java.io.IOException("no stream")
                out.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            }
        } catch (e: Exception) {
            csvError = "Не удалось сохранить файл"
        } finally {
            busy = false
        }
    }

    /** Reads and checks the file the user picked; a good one waits in [pending] for the confirmation. */
    suspend fun open(uri: Uri) {
        if (busy) return
        busy = true
        importError = null
        try {
            val (name, bytes) = withContext(Dispatchers.IO) {
                val r = app.contentResolver
                val size = r.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                    if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else -1L
                } ?: -1L
                check(size <= MAX_BYTES) { "Файл слишком большой для данных CupFin" }
                val name = r.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                } ?: "файл"
                val bytes = (r.openInputStream(uri) ?: throw java.io.IOException("no stream")).use { it.readBytes() }
                name to bytes
            }
            DatabaseFile.verify(app, bytes)
            pendingName = name
            pending = Pending(name, bytes)
        } catch (e: IllegalStateException) {
            importError = e.message ?: "Не удалось открыть файл"
        } catch (e: Exception) {
            importError = "Не удалось открыть файл"
        } finally {
            busy = false
        }
    }

    fun cancelImport() {
        pending = null
    }

    /** "Загрузить": replaces the phone's data with [pending] and restarts the app. */
    suspend fun confirmImport(activity: Activity) {
        val p = pending ?: return
        pending = null
        busy = true
        try {
            DatabaseFile.replace(app, activity, p.bytes)
        } catch (e: Exception) {
            importError = "Не удалось загрузить данные"
            busy = false
        }
    }

    companion object {
        const val EXTENSION = "cupfin"
        const val MIME = "application/octet-stream"
        const val CSV_MIME = "text/csv"
        private const val KEY_LAST = "last_export"
        private const val MAX_BYTES = 200L * 1024 * 1024
    }
}
