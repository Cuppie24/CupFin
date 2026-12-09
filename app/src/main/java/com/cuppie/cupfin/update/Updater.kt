package com.cuppie.cupfin.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.core.content.edit
import com.cuppie.cupfin.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** A newer version published on GitHub Releases. */
data class Release(val version: String, val apkUrl: String, val size: Long)

/** GitHub refused the API call: too many requests from this IP. [resetAt] is when it allows them again (epoch ms; 0 = unknown). */
class RateLimited(val resetAt: Long) : java.io.IOException("rate limited")

/**
 * Updates from GitHub Releases (Настройки → Версия): no store, no account. On start, at most
 * once a day, the app asks GitHub for the latest release; a newer one shows in Настройки and as a dot on
 * the gear. A tap downloads the APK into the app's cache and hands it to Android's installer, which asks
 * the user to confirm (always: an app from outside a store cannot update itself silently). The data
 * stays, because the update is signed with the same key and installs over the app.
 */
@Stable
class Updater(private val context: Context) {
    private val prefs = context.getSharedPreferences("updates", Context.MODE_PRIVATE)

    enum class State { Idle, Checking, Downloading, Failed }

    var state by mutableStateOf(State.Idle)
        private set

    /** The newer release found by the last check; null when the app is up to date. */
    var available by mutableStateOf<Release?>(null)
        private set

    /** Download progress, 0…1, while [state] is Downloading. */
    var progress by mutableFloatStateOf(0f)
        private set

    /** When GitHub was last asked (epoch ms; 0 = never). */
    var lastCheck by mutableLongStateOf(prefs.getLong(KEY_CHECKED, 0L))
        private set

    var error by mutableStateOf<String?>(null)
        private set

    /** The installer needs "Install unknown apps" for CupFin first; the row says so until it is given. */
    var needsPermission by mutableStateOf(false)
        private set

    /** On start: asks GitHub only if a day has passed since the last check. */
    suspend fun checkDaily() {
        if (System.currentTimeMillis() - lastCheck < DAY_MS) {
            available = prefs.getString(KEY_VERSION, null)?.takeIf { newer(it, BuildConfig.VERSION_NAME) }?.let {
                Release(it, prefs.getString(KEY_URL, "").orEmpty(), prefs.getLong(KEY_SIZE, 0L))
            }?.takeIf { it.apkUrl.isNotEmpty() }
            return
        }
        check(quiet = true)
    }

    /** A tap on the row when no update is known: asks now. [quiet] keeps a failed daily check off the row. */
    suspend fun check(quiet: Boolean = false) {
        if (state == State.Checking || state == State.Downloading) return
        state = State.Checking
        error = null
        try {
            val r = withContext(Dispatchers.IO) { latest() }
            val now = System.currentTimeMillis()
            lastCheck = now
            prefs.edit {
                putLong(KEY_CHECKED, now)
                putString(KEY_VERSION, r?.version)
                putString(KEY_URL, r?.apkUrl)
                putLong(KEY_SIZE, r?.size ?: 0L)
            }
            available = r?.takeIf { newer(it.version, BuildConfig.VERSION_NAME) }
            state = State.Idle
        } catch (e: Exception) {
            if (e is RateLimited) prefs.edit { putLong(KEY_LIMITED, e.resetAt) }
            state = if (quiet) State.Idle else State.Failed
            if (!quiet) error = checkError(e)
        }
    }

    /** Why the check failed, in words: the old row said only "Не удалось проверить обновления". */
    private fun checkError(e: Exception): String = when (e) {
        is RateLimited -> if (e.resetAt > System.currentTimeMillis()) {
            val t = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(e.resetAt))
            "Слишком много попыток, попробуйте после $t"
        } else {
            "Слишком много попыток, попробуйте позже"
        }
        is java.net.UnknownHostException, is java.net.ConnectException -> "Нет соединения с GitHub"
        is java.net.SocketTimeoutException -> "GitHub не ответил, попробуйте позже"
        is HttpError -> "Не удалось проверить обновления (код ${e.code})"
        else -> "Не удалось проверить обновления"
    }

    /** Downloads [available] and opens Android's installer for it. */
    suspend fun install() {
        val r = available ?: return
        if (state == State.Downloading) return
        if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            // Android asks once: allow CupFin to install apps. The row asks for another tap afterwards.
            needsPermission = true
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return
        }
        needsPermission = false
        state = State.Downloading
        progress = 0f
        error = null
        val file = try {
            withContext(Dispatchers.IO) { download(r) }
        } catch (e: Exception) {
            state = State.Failed
            error = downloadError(e)
            return
        }
        state = State.Idle
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
            context.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, APK_MIME)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (e: Exception) {
            // The APK is whole; Android would not open its installer for it.
            state = State.Failed
            error = "Не удалось открыть установщик (${e.javaClass.simpleName})"
        }
    }

    /** Why the download failed, in words: the old row said only "Не удалось скачать обновление". */
    private fun downloadError(e: Exception): String = when (e) {
        is HttpError -> "Не удалось скачать обновление (код ${e.code})"
        is Incomplete -> "Файл скачался не полностью, нажмите ещё раз"
        is java.net.UnknownHostException, is java.net.ConnectException -> "Нет соединения с GitHub"
        is java.net.SocketTimeoutException, is java.net.SocketException, is javax.net.ssl.SSLException ->
            "Связь прервалась, нажмите ещё раз"
        else -> "Не удалось скачать обновление (${e.javaClass.simpleName})"
    }

    /**
     * The latest release. The API (60 requests an hour per IP, shared by everyone behind a mobile carrier's
     * address) comes first; when it refuses or fails, github.com's own /releases/latest redirect, which has
     * no such limit, names the tag, and the APK's address follows from the name the release workflow gives it.
     */
    private fun latest(): Release? {
        val limitedUntil = prefs.getLong(KEY_LIMITED, 0L)
        val api = if (System.currentTimeMillis() < limitedUntil) {
            RateLimited(limitedUntil) // don't ask the API again before GitHub said it would answer
        } else {
            try {
                return fromApi()
            } catch (e: Exception) {
                e
            }
        }
        return try {
            fromWeb()
        } catch (_: Exception) {
            throw api
        }
    }

    private fun fromApi(): Release? {
        val c = URL(LATEST_URL).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000
            c.readTimeout = 10_000
            c.setRequestProperty("Accept", "application/vnd.github+json")
            c.setRequestProperty("User-Agent", "CupFin-Android")
            val code = c.responseCode
            if (code == 404) return null // no release yet
            if (code == 403 || code == 429) {
                val remaining = c.getHeaderField("X-RateLimit-Remaining")
                if (code == 429 || remaining == "0") {
                    val reset = c.getHeaderField("X-RateLimit-Reset")?.toLongOrNull()?.times(1000)
                        ?: c.getHeaderField("Retry-After")?.toLongOrNull()?.let { System.currentTimeMillis() + it * 1000 }
                        ?: 0L
                    throw RateLimited(reset)
                }
            }
            if (code != 200) throw HttpError(code)
            prefs.edit { remove(KEY_LIMITED) }
            val json = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            val version = json.getString("tag_name").removePrefix("v")
            val assets = json.getJSONArray("assets")
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.getString("name").endsWith(".apk")) {
                    return Release(version, a.getString("browser_download_url"), a.optLong("size"))
                }
            }
            return null
        } finally {
            c.disconnect()
        }
    }

    private fun fromWeb(): Release? {
        val c = URL(WEB_LATEST_URL).openConnection() as HttpURLConnection
        try {
            c.instanceFollowRedirects = false
            c.connectTimeout = 10_000
            c.readTimeout = 10_000
            c.setRequestProperty("User-Agent", "CupFin-Android")
            val code = c.responseCode
            if (code == 404) return null
            if (code !in 300..399) throw HttpError(code)
            // …/releases/tag/v0.9.1; with no release yet GitHub sends …/releases instead.
            val tag = c.getHeaderField("Location")?.substringAfter("/releases/tag/", "")?.takeIf { it.isNotEmpty() }
                ?: return null
            val version = tag.removePrefix("v")
            return Release(version, "$DOWNLOAD_URL/$tag/CupFin-$version.apk", 0L)
        } finally {
            c.disconnect()
        }
    }

    /**
     * Downloads the APK into the cache. A connection that breaks part way (mobile networks do, near the end
     * too) is picked up where it stopped with a Range request, up to [ATTEMPTS] times; the file counts only
     * when it has every byte the server announced.
     */
    private fun download(r: Release): File {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val file = File(dir, "CupFin-${r.version}.apk")
        dir.listFiles()?.forEach { if (it != file) it.delete() } // only the newest download is kept
        file.delete()
        var total = r.size
        var last: Exception? = null
        repeat(ATTEMPTS) {
            val done = file.length()
            val c = URL(r.apkUrl).openConnection() as HttpURLConnection
            try {
                c.connectTimeout = 15_000
                c.readTimeout = 30_000
                c.setRequestProperty("User-Agent", "CupFin-Android")
                if (done > 0) c.setRequestProperty("Range", "bytes=$done-")
                val code = c.responseCode
                val resumed = code == 206
                if (code != 200 && !resumed) throw HttpError(code)
                val length = c.contentLengthLong
                if (length > 0) total = if (resumed) done + length else length
                var got = if (resumed) done else 0L
                c.inputStream.use { input ->
                    java.io.FileOutputStream(file, resumed).use { out ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            got += n
                            if (total > 0) progress = (got.toFloat() / total).coerceIn(0f, 1f)
                        }
                    }
                }
                if (total > 0 && file.length() != total) throw Incomplete()
                return file
            } catch (e: HttpError) {
                throw e
            } catch (e: java.io.IOException) {
                last = e // try again from where it stopped
            } finally {
                c.disconnect()
            }
        }
        throw last ?: Incomplete()
    }

    companion object {
        private const val LATEST_URL = "https://api.github.com/repos/Cuppie24/CupFin/releases/latest"
        private const val WEB_LATEST_URL = "https://github.com/Cuppie24/CupFin/releases/latest"
        private const val DOWNLOAD_URL = "https://github.com/Cuppie24/CupFin/releases/download"
        private const val APK_MIME = "application/vnd.android.package-archive"
        private const val DAY_MS = 24L * 60 * 60 * 1000
        private const val KEY_CHECKED = "checked"
        private const val KEY_VERSION = "version"
        private const val KEY_URL = "url"
        private const val KEY_SIZE = "size"
        private const val KEY_LIMITED = "limitedUntil"
        private const val ATTEMPTS = 3

        /** Whether [a] ("0.4.1") is a later version than [b]: compared number by number. */
        fun newer(a: String, b: String): Boolean {
            val x = a.split('.').map { it.toIntOrNull() ?: 0 }
            val y = b.split('.').map { it.toIntOrNull() ?: 0 }
            for (i in 0 until maxOf(x.size, y.size)) {
                val d = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }
                if (d != 0) return d > 0
            }
            return false
        }
    }
}

/** GitHub answered with something other than a release. */
private class HttpError(val code: Int) : java.io.IOException("HTTP $code")

/** The download ended before every byte arrived. */
private class Incomplete : java.io.IOException("incomplete download")
