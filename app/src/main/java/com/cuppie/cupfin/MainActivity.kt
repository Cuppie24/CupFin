package com.cuppie.cupfin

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

    override fun onCreate(savedInstanceState: Bundle?) {
        // Light theme only (HANDOFF §4.2), so the system bar icons stay dark whatever the system theme.
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        super.onCreate(savedInstanceState)
        setContent {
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
