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
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.cuppie.cupfin.notify.SubscriptionCharges
import com.cuppie.cupfin.notify.Notices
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
import com.cuppie.cupfin.ui.Tab
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.cuppie.cupfin.widget.WidgetData
import com.cuppie.cupfin.widget.WidgetLinks
import com.cuppie.cupfin.widget.Widgets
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
        Widgets.onAppShown()
    }

    override fun onStop() {
        super.onStop()
        vm.lock.onStop(this)
        // Theme, categories, the lock or new operations: the widgets catch up once the app is out of sight.
        Widgets.onAppHidden(application as CupFinApp)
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

    /** A tap on a subscription notification (HANDOFF §11.2). */
    private fun openFrom(intent: Intent?) {
        intent?.getStringExtra(WidgetLinks.EXTRA)?.let { target ->
            intent.removeExtra(WidgetLinks.EXTRA)
            when {
                // The app shows the period the ring widget showed.
                target == WidgetLinks.HOME -> {
                    vm.selectPeriod(WidgetData.period(application as CupFinApp))
                    vm.selectTab(Tab.Home)
                }
                // HANDOFF §8.7: the form is already open on the first frame, with no transform from "+".
                target == WidgetLinks.ADD -> {
                    vm.form.showTransaction()
                    vm.form.motion.openNow()
                }
                // From a cold start the templates are not loaded yet: wait for the store.
                target.startsWith(WidgetLinks.TEMPLATE) -> lifecycleScope.launch {
                    vm.store.transactions.first()
                    val id = target.removePrefix(WidgetLinks.TEMPLATE).toLongOrNull()
                    vm.store.templates.value.firstOrNull { it.id == id }?.let { vm.useTemplate(it, null) }
                    vm.form.motion.openNow()
                }
                target.startsWith(WidgetLinks.CATEGORY) -> {
                    vm.selectPeriod(WidgetData.period(application as CupFinApp))
                    vm.openCategoryInHistory(target.removePrefix(WidgetLinks.CATEGORY))
                }
            }
            return
        }
        if (intent?.getBooleanExtra(Notices.EXTRA_ADD, false) == true) {
            intent.removeExtra(Notices.EXTRA_ADD)
            vm.form.showTransaction()
            return
        }
        val id = intent?.getLongExtra(SubscriptionCharges.EXTRA_TRANSACTION, 0L) ?: 0L
        if (id == 0L) return
        intent?.removeExtra(SubscriptionCharges.EXTRA_TRANSACTION)
        vm.openCharge(id)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openFrom(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // The palette is known before the first frame, so a dark start never flashes light.
        val startDark = paletteDark(vm.settings.theme, isSystemDark())
        CupFinColors.palette = if (startDark) DarkPalette else LightPalette
        applySystemColors(startDark)
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openFrom(intent)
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
                            if (Build.VERSION.SDK_INT >= 33) AskNotifications(vm)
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

/**
 * Android 13+: the notification permission is asked for once, when one of the notification switches is on and the app is not locked (so it never lands on top of the biometric prompt).
 */
@RequiresApi(33)
@Composable
private fun AskNotifications(vm: AppViewModel) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val subs by vm.store.subscriptions.collectAsStateWithLifecycle()
    val s = vm.settings
    val want = !vm.lock.locked && (s.remindEvening || s.warnLimit || s.subscriptionCharges && subs.any { it.active })
    LaunchedEffect(want) {
        if (!want || vm.settings.notificationsAsked) return@LaunchedEffect
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return@LaunchedEffect
        vm.settings.notificationsAsked = true
        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
