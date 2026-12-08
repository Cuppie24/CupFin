package com.cuppie.cupfin.ui.lock

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit

/** Leaving the app for this long locks it again; a quick look at another app does not. */
private const val RELOCK_MS = 60_000L

private const val TITLE = "Вход в CupFin"

/**
 * Вход по биометрии: the setting, the locked state and the system prompt. Lives as long as the
 * process, so a recreated activity stays unlocked and a new process starts locked.
 *
 * The prompt is the platform's own (no extra library): fingerprint or face, with the phone's PIN,
 * pattern or password as a fallback, so a failed sensor can never lock the user out.
 */
@Stable
class AppLock(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var enabled by mutableStateOf(prefs.getBoolean(KEY, false))
        private set

    private val appContext = context.applicationContext

    // On by setting but no screen lock on this phone (say, settings restored from a copy): the prompt
    // could not succeed, so the lock stays off rather than shutting the user out.
    var locked by mutableStateOf(enabled && available(appContext))
        private set

    /** The lock asks by itself once each time it engages; after that, the button asks. */
    var askOnShow = locked

    private var authenticating = false
    private var leftAt = 0L

    fun turn(on: Boolean) {
        enabled = on
        prefs.edit { putBoolean(KEY, on) }
    }

    fun unlock() {
        locked = false
    }

    /** Whether the phone can check the user at all: some screen lock must be set. */
    fun available(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 30) {
            context.getSystemService(BiometricManager::class.java)?.canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS
        } else {
            context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
        }

    fun onStop(activity: Activity) {
        // The PIN screen of the prompt is another app's activity: going there is not leaving.
        if (!activity.isChangingConfigurations && !authenticating) leftAt = SystemClock.elapsedRealtime()
    }

    fun onStart() {
        if (enabled && available(appContext) && leftAt != 0L && SystemClock.elapsedRealtime() - leftAt >= RELOCK_MS) {
            locked = true
            askOnShow = true
        }
        leftAt = 0L
    }

    /** Shows the system prompt; [onResult] gets true once the user is confirmed. */
    fun authenticate(activity: ComponentActivity, onResult: (Boolean) -> Unit) {
        if (authenticating) return
        authenticating = true
        val done = { ok: Boolean ->
            authenticating = false
            onResult(ok)
        }
        if (Build.VERSION.SDK_INT >= 28) {
            val builder = BiometricPrompt.Builder(activity).setTitle(TITLE)
            if (Build.VERSION.SDK_INT >= 30) {
                builder.setAllowedAuthenticators(AUTHENTICATORS)
            } else {
                @Suppress("DEPRECATION")
                builder.setDeviceCredentialAllowed(true)
            }
            builder.build().authenticate(
                CancellationSignal(),
                activity.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = done(true)
                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = done(false)
                },
            )
        } else {
            // Android 8: no biometric prompt, the screen-lock check instead.
            @Suppress("DEPRECATION")
            val intent: Intent? = activity.getSystemService(KeyguardManager::class.java)
                ?.createConfirmDeviceCredentialIntent(TITLE, null)
            if (intent == null) {
                done(true)
                return
            }
            lateinit var launcher: ActivityResultLauncher<Intent>
            launcher = activity.activityResultRegistry.register("cupfin-unlock", ActivityResultContracts.StartActivityForResult()) {
                launcher.unregister()
                done(it.resultCode == Activity.RESULT_OK)
            }
            launcher.launch(intent)
        }
    }

    private companion object {
        const val KEY = "biometric_lock"
        val AUTHENTICATORS = if (Build.VERSION.SDK_INT >= 30) {
            BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            0
        }
    }
}
