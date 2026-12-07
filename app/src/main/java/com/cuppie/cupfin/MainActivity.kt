package com.cuppie.cupfin

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.cuppie.cupfin.ui.AppViewModel
import com.cuppie.cupfin.ui.shell.AppShell
import com.cuppie.cupfin.ui.theme.CupFinTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Light theme only (HANDOFF §4.2), so the system bar icons stay dark whatever the system theme.
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        super.onCreate(savedInstanceState)
        setContent {
            CupFinTheme {
                AppShell(vm)
            }
        }
    }
}
