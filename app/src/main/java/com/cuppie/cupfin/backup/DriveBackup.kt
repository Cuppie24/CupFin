package com.cuppie.cupfin.backup

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.cuppie.cupfin.CupFinApp
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.time.Instant
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * A copy of the database in Google Drive's hidden app folder (appDataFolder: invisible
 * in Drive, only this app can read it). One file, replaced on each backup; daily if the data changed,
 * or on demand. Restoring replaces the phone's data and restarts the app.
 *
 * Sign-in is Google's AuthorizationClient (play-services-auth) for the drive.appdata scope only; the
 * Drive REST calls are plain HTTPS with the access token, no Google API client library.
 */
@Stable
class DriveBackup(private val app: CupFinApp) {
    private val prefs = app.getSharedPreferences("drive", Context.MODE_PRIVATE)

    var connected by mutableStateOf(prefs.getBoolean(KEY_CONNECTED, false))
        private set

    /** When this phone last uploaded a copy (epoch ms; 0 = never). */
    var lastBackup by mutableLongStateOf(prefs.getLong(KEY_LAST, 0L))
        private set

    /** The copy in Drive, as last seen (epoch ms; 0 = none or not looked yet). */
    var remoteTime by mutableLongStateOf(0L)
        private set

    var busy by mutableStateOf<Busy?>(null)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    enum class Busy { Connecting, Saving, Restoring }

    private val request = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(SCOPE))).build()

    /** Step 1 of connecting, from the screen: a consent screen to show, or null when already granted. */
    suspend fun startConnect(activity: Activity): android.app.PendingIntent? {
        error = null
        busy = Busy.Connecting
        return try {
            val r = Identity.getAuthorizationClient(activity).authorize(request).await()
            if (r.hasResolution()) r.pendingIntent else {
                finishConnect(r)
                null
            }
        } catch (e: Exception) {
            fail(e)
            null
        }
    }

    /**
     * Step 2: the consent screen's answer. A failed sign-in also comes back as "cancelled", with the reason
     * inside [data], so the data is read whatever the result code; only no data at all means the user backed out.
     */
    suspend fun onConsent(activity: Activity, data: Intent?) {
        if (data == null) {
            busy = null
            return
        }
        try {
            finishConnect(Identity.getAuthorizationClient(activity).getAuthorizationResultFromIntent(data))
        } catch (e: com.google.android.gms.common.api.ApiException) {
            android.util.Log.w("CupFinDrive", "authorization failed: ${e.statusCode} ${e.message}")
            if (e.statusCode == CommonStatusCodes.CANCELED) busy = null else fail(e)
        } catch (e: Exception) {
            fail(e)
        }
    }

    /** Marks Drive connected only after a real Drive call worked, so "Подключено" is never shown for a token Drive refuses. */
    private suspend fun finishConnect(r: AuthorizationResult) {
        val token = r.accessToken ?: return fail(IllegalStateException("Google не выдал доступ к Диску"))
        r.toGoogleSignInAccount()?.account?.name?.let { prefs.edit { putString(KEY_ACCOUNT, it) } }
        try {
            remoteTime = withDrive(token) { find(it) }?.modified ?: 0L
        } catch (e: Exception) {
            // Drive refused even a fresh token: drop the whole grant, so the next "Подключить" goes through
            // Google's consent again and gets a token minted for the app's current OAuth client.
            if (e is DriveError && (e.code == 401 || e.code == 403)) revoke()
            return fail(e)
        }
        connected = true
        prefs.edit { putBoolean(KEY_CONNECTED, true) }
        busy = null
    }

    fun disconnect() {
        revoke()
        connected = false
        remoteTime = 0L
        error = null
        prefs.edit { clear() }
        lastBackup = 0L
    }

    /** Looks up the copy in Drive for the sheet; quietly does nothing without a token. */
    suspend fun refresh() {
        if (!connected || busy != null) return
        val token = token() ?: return
        runCatching { withDrive(token) { find(it) } }.onSuccess { remoteTime = it?.modified ?: 0L }
    }

    /** "Создать копию сейчас". */
    suspend fun backupNow() {
        if (busy != null) return
        error = null
        busy = Busy.Saving
        try {
            upload(force = true)
        } catch (e: Exception) {
            fail(e)
        } finally {
            busy = null
        }
    }

    /** The daily run (09:00 alarm): uploads only if a day has passed and the data changed. */
    suspend fun daily() {
        if (!connected || busy != null) return
        if (System.currentTimeMillis() - lastBackup < 20 * HOUR) return
        runCatching { upload(force = false) }
    }

    private suspend fun upload(force: Boolean) {
        val token = token() ?: throw IllegalStateException("Войдите в Google Drive ещё раз")
        val bytes = DatabaseFile.snapshot(app)
        val hash = sha256(bytes)
        if (!force && hash == prefs.getString(KEY_HASH, null)) return
        withDrive(token) { t ->
            val existing = find(t)
            if (existing != null) {
                // HttpURLConnection has no PATCH; Google APIs accept the override header.
                http("POST", "$UPLOAD/${existing.id}?uploadType=media", t, bytes, "application/octet-stream", patch = true)
            } else {
                val boundary = "cupfin${System.nanoTime()}"
                val meta = JSONObject().put("name", FILE).put("parents", org.json.JSONArray().put("appDataFolder")).toString()
                val body = ByteArrayOutputStream().apply {
                    write("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n".toByteArray())
                    write("--$boundary\r\nContent-Type: application/octet-stream\r\n\r\n".toByteArray())
                    write(bytes)
                    write("\r\n--$boundary--\r\n".toByteArray())
                }.toByteArray()
                http("POST", "$UPLOAD?uploadType=multipart", t, body, "multipart/related; boundary=$boundary")
            }
        }
        val now = System.currentTimeMillis()
        lastBackup = now
        remoteTime = now
        prefs.edit {
            putLong(KEY_LAST, now)
            putString(KEY_HASH, hash)
        }
    }

    /**
     * "Восстановить из копии": downloads the copy, checks it is a CupFin database this version can open,
     * swaps the file in with no write in flight, and restarts the app on it.
     */
    suspend fun restore(activity: Activity) {
        if (busy != null) return
        error = null
        busy = Busy.Restoring
        try {
            val token = token() ?: throw IllegalStateException("Войдите в Google Drive ещё раз")
            val (file, bytes) = withDrive(token) { t ->
                val file = find(t) ?: throw IllegalStateException("Копия на Диске не найдена")
                file to http("GET", "$FILES/${file.id}?alt=media", t)
            }
            DatabaseFile.verify(app, bytes)
            // The restored data counts as backed up: the next daily run uploads only after a change.
            prefs.edit {
                putString(KEY_HASH, sha256(bytes))
                putLong(KEY_LAST, file.modified)
            }
            DatabaseFile.replace(app, activity, bytes)
        } catch (e: Exception) {
            fail(e)
            busy = null
        }
    }

    /** A token without any screen; null when Google wants the user to confirm again. */
    private suspend fun token(): String? = runCatching {
        val r = Identity.getAuthorizationClient(app).authorize(request).await()
        if (r.hasResolution()) null else r.accessToken
    }.getOrNull()

    /**
     * Runs Drive calls off the main thread. Play services hands out a cached token until it expires, so a
     * token Drive refuses (revoked, or minted for an OAuth client that has since been deleted or replaced)
     * would keep failing for up to an hour: on 401/403 the token is dropped from the cache and the calls
     * run once more with a fresh one. A second refusal is real and goes to [fail].
     */
    private suspend fun <T> withDrive(token: String, block: (String) -> T): T = withContext(Dispatchers.IO) {
        try {
            block(token)
        } catch (e: DriveError) {
            if (e.code != 401 && e.code != 403) throw e
            android.util.Log.w("CupFinDrive", "Drive refused the token, retrying with a fresh one: ${e.message}")
            runCatching { Identity.getAuthorizationClient(app).clearToken(ClearTokenRequest.builder().setToken(token).build()).await() }
            runCatching { GoogleAuthUtil.clearToken(app, token) }
            val fresh = runCatching { Identity.getAuthorizationClient(app).authorize(request).await() }.getOrNull()
                ?.takeUnless { it.hasResolution() }?.accessToken
            if (fresh == null || fresh == token) throw e
            block(fresh)
        }
    }

    /**
     * Takes back the app's Drive grant and every cached token for the account (Google's revokeAccess), as
     * removing CupFin at myaccount.google.com/permissions would. Fire and forget: nothing waits on it.
     */
    private fun revoke() {
        val name = prefs.getString(KEY_ACCOUNT, null) ?: return
        val req = RevokeAccessRequest.builder()
            .setAccount(android.accounts.Account(name, "com.google"))
            .setScopes(listOf(Scope(SCOPE)))
            .build()
        Identity.getAuthorizationClient(app).revokeAccess(req)
            .addOnFailureListener { android.util.Log.w("CupFinDrive", "revoke failed", it) }
    }

    private class RemoteFile(val id: String, val modified: Long)

    private fun find(token: String): RemoteFile? {
        val q = URLEncoder.encode("name = '$FILE'", "UTF-8")
        val json = JSONObject(String(http("GET", "$FILES?spaces=appDataFolder&q=$q&fields=files(id,modifiedTime)&orderBy=modifiedTime desc", token)))
        val files = json.optJSONArray("files") ?: return null
        if (files.length() == 0) return null
        val f = files.getJSONObject(0)
        return RemoteFile(f.getString("id"), runCatching { Instant.parse(f.getString("modifiedTime")).toEpochMilli() }.getOrDefault(0L))
    }

    private fun http(
        method: String,
        url: String,
        token: String,
        body: ByteArray? = null,
        type: String? = null,
        patch: Boolean = false,
    ): ByteArray {
        val c = URL(url.replace(" ", "%20")).openConnection() as HttpURLConnection
        try {
            c.requestMethod = method
            c.connectTimeout = 15_000
            c.readTimeout = 30_000
            c.setRequestProperty("Authorization", "Bearer $token")
            if (patch) c.setRequestProperty("X-HTTP-Method-Override", "PATCH")
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", type)
                c.setFixedLengthStreamingMode(body.size)
                c.outputStream.use { it.write(body) }
            }
            val code = c.responseCode
            if (code !in 200..299) {
                val msg = c.errorStream?.use { String(it.readBytes()) }.orEmpty()
                throw DriveError(code, msg)
            }
            return c.inputStream.use { it.readBytes() }
        } finally {
            c.disconnect()
        }
    }

    /**
     * A Drive refusal with Google's own reason read from the JSON body, e.g. 403 SERVICE_DISABLED (Drive API
     * off in the Cloud project named by [project]), 403 insufficientPermissions, 401 authError.
     */
    private class DriveError(val code: Int, body: String) : Exception("Drive $code: ${body.take(300)}") {
        val reason: String?
        val project: String?

        init {
            val err = runCatching { JSONObject(body).getJSONObject("error") }.getOrNull()
            val detail = err?.optJSONArray("details")?.let { d ->
                (0 until d.length()).map { d.getJSONObject(it) }.firstOrNull { it.has("reason") }
            }
            reason = detail?.optString("reason")?.ifEmpty { null }
                ?: err?.optJSONArray("errors")?.optJSONObject(0)?.optString("reason")?.ifEmpty { null }
                ?: err?.optString("status")?.ifEmpty { null }
            project = detail?.optJSONObject("metadata")?.optString("consumer")?.removePrefix("projects/")?.ifEmpty { null }
        }

        /** "403 SERVICE_DISABLED", the code users can send back. */
        val label get() = listOfNotNull(code.toString(), reason).joinToString(" ")
    }

    private fun fail(e: Exception) {
        busy = null
        error = when {
            e is DriveError && (e.reason == "SERVICE_DISABLED" || e.reason == "accessNotConfigured") ->
                "В Google Cloud${e.project?.let { " (проект $it)" }.orEmpty()} выключен Google Drive API. " +
                    "Если его только что включили, подождите несколько минут. (${e.label})"
            e is DriveError && e.reason == "CONSUMER_INVALID" ->
                "Google выдал ключ от удалённого проекта Google Cloud (${e.label}). Доступ сброшен: подключите Google Drive ещё раз."
            e is DriveError && (e.code == 401 || e.code == 403) -> "Google Drive не дал доступ (${e.label}). Подключите его ещё раз."
            e is DriveError -> "Google Drive ответил ошибкой ${e.label}. Попробуйте позже."
            e is java.io.IOException -> "Нет связи с Google Drive. Проверьте интернет."
            e is com.google.android.gms.common.api.ApiException && e.statusCode == CommonStatusCodes.DEVELOPER_ERROR ->
                "Google не узнал приложение (код 10): в Google Cloud нет Android-клиента для этой подписи."
            e is com.google.android.gms.common.api.ApiException -> "Не удалось войти в Google (код ${e.statusCode})."
            else -> e.message ?: "Что-то пошло не так"
        }
        android.util.Log.w("CupFinDrive", "failed: $error", e)
    }

    private fun sha256(b: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    companion object {
        const val SCOPE = "https://www.googleapis.com/auth/drive.appdata"
        private const val FILE = "cupfin.db"
        private const val FILES = "https://www.googleapis.com/drive/v3/files"
        private const val UPLOAD = "https://www.googleapis.com/upload/drive/v3/files"
        private const val HOUR = 3_600_000L
        private const val KEY_CONNECTED = "connected"
        private const val KEY_LAST = "last_backup"
        private const val KEY_HASH = "last_hash"
        private const val KEY_ACCOUNT = "account"
    }
}

/** A Play services Task as a suspend call, without the extra coroutines-play-services library. */
private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
    addOnCanceledListener { cont.cancel() }
}
