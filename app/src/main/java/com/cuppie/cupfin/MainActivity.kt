package com.cuppie.cupfin

import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.toArgb
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.DarkPalette
import com.cuppie.cupfin.ui.theme.LightPalette
import com.cuppie.cupfin.ui.theme.LocalThemeReveal
import com.cuppie.cupfin.ui.theme.ThemeReveal
import com.cuppie.cupfin.ui.theme.ThemeRevealHost
import com.cuppie.cupfin.ui.theme.paletteDark
import androidx.compose.runtime.getValue
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuppie.cupfin.ui.AppViewModel
import com.cuppie.cupfin.ui.lock.LockScreen
import com.cuppie.cupfin.ui.shell.AppShell
import com.cuppie.cupfin.ui.theme.CupFinTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    /** Set once the first composition with real data has been applied. */
    private var contentReady = false

    override fun onStart() {
        super.onStart()
        vm.lock.onStart()
    }

    override fun onStop() {
        super.onStop()
        vm.lock.onStop(this)
    }

    private val reveal = ThemeReveal()

    private fun isSystemDark(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    /** System bar icons and the window colour (seen before the first frame and behind the keyboard). */
    private fun applySystemColors(dark: Boolean) {
        val bars = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        window.setBackgroundDrawable(ColorDrawable((if (dark) DarkPalette else LightPalette).bg.toArgb()))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // The palette is known before the first frame, so a dark start never flashes light.
        val startDark = paletteDark(vm.settings.theme, isSystemDark())
        CupFinColors.palette = if (startDark) DarkPalette else LightPalette
        applySystemColors(startDark)
        super.onCreate(savedInstanceState)
        setContent {
            val dark = paletteDark(vm.settings.theme, isSystemInDarkTheme())
            LaunchedEffect(dark) { applySystemColors(dark) }
            ThemeRevealHost(dark, reveal) {
                CompositionLocalProvider(LocalThemeReveal provides reveal) {
                    CupFinTheme {
                        // Compose the app only once the database has loaded, so every count-up and ring
                        // animation starts from real numbers rather than from an empty placeholder.
                        val home by vm.home.collectAsStateWithLifecycle()
                        if (home != null) {
                            AppShell(vm)
                            LockScreen(vm.lock)
                            SideEffect { contentReady = true }
                        }
                        // With the lock on, the recent-apps preview shows no numbers (screenshots still work).
                        val locking = vm.lock.enabled
                        LaunchedEffect(locking) { if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(!locking) }
                    }
                }
            }
        }
        // Hold the first frame (the system splash on Android 12+, the page colour before that) until
        // then: a short wait instead of a flash of an empty screen.
        val content = findViewById<View>(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (!contentReady) return false
                content.viewTreeObserver.removeOnPreDrawListener(this)
                return true
            }
        })
    }
}
