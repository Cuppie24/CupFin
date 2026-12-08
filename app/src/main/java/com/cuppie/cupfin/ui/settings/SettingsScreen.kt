package com.cuppie.cupfin.ui.settings

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.cuppie.cupfin.ui.layer.PageTitle
import com.cuppie.cupfin.ui.lock.AppLock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.ui.AppViewModel
import com.cuppie.cupfin.ui.components.Toggle
import com.cuppie.cupfin.ui.shell.pagePadding
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.cupText

/**
 * Настройки (HANDOFF §12): profile, Бюджет → Месячные лимиты and Категории, two notification switches (they
 * hold their state; notifications themselves are not built), Вход по биометрии, read-only general settings, version.
 */
@Composable
fun SettingsScreen(vm: AppViewModel, list: LazyListState, onLimits: () -> Unit, onCategories: () -> Unit) {
    val limits by vm.store.limits.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "—"
    }

    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = pagePadding()) {
        // The header's gear turns into this page's back button, so the title only leaves room for it.
        item { PageTitle("Настройки", "Назад", null) }
        item {
            Row(
                Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .background(CupFinColors.Card, RoundedCornerShape(28.dp))
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(Modifier.size(56.dp).background(CupFinColors.Accent, RoundedCornerShape(28.dp)), contentAlignment = Alignment.Center) {
                    Text("С", style = cupText(22, 700), color = Color.White)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Саидназар", style = cupText(20, 800, letterSpacingPx = -0.3f))
                    Text("Личный профиль", style = cupText(14, 600), color = CupFinColors.TextSecondary)
                }
            }
        }
        item { Section("Бюджет") }
        item { NavRow("Месячные лимиты", "${Categories.ringSlots.size} категорий · всего ${groupDigits(limits.sum())}", onLimits) }
        item {
            NavRow(
                "Категории",
                "Расходов: ${Categories.expense.size} · доходов: ${Categories.income.size}",
                onCategories,
                Modifier.padding(top = 8.dp),
            )
        }
        item { Section("Уведомления") }
        item {
            Card {
                SwitchRow("Напоминание вечером", "Если за день нет ни одной записи", vm.remindEvening) { vm.remindEvening = !vm.remindEvening }
                SwitchRow("Превышение лимита", "Когда категория выходит за лимит", vm.warnLimit) { vm.warnLimit = !vm.warnLimit }
            }
        }
        item { Section("Безопасность") }
        item { Card { BiometricRow(vm.lock) } }
        item { Section("Общие") }
        item {
            Card {
                ValueRow("Валюта", "Сум (UZS)")
                ValueRow("Начало недели", "Понедельник")
                ValueRow("Тема", "Светлая")
            }
        }
        item { Section("О приложении") }
        item { Card { ValueRow("Версия", version) } }
    }
}

/** Uppercase section label: БЮДЖЕТ, УВЕДОМЛЕНИЯ… */
@Composable
fun Section(title: String) {
    Text(
        title.uppercase(),
        style = cupText(13, 800, letterSpacingPx = 0.4f),
        color = CupFinColors.TextSecondary,
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 22.dp, bottom = 8.dp),
    )
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().background(CupFinColors.Card, RoundedCornerShape(28.dp))) { content() }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = cupText(16, 700))
            Text(subtitle, style = cupText(13, 600), color = CupFinColors.TextSecondary)
        }
        Toggle(checked, onToggle, label = title)
    }
}

/**
 * Turning the lock on asks for the fingerprint, face or PIN first, so it is only on once it is known
 * to work. Without a screen lock on the phone there is nothing to check against, and the row says so.
 */
@Composable
private fun BiometricRow(lock: AppLock) {
    val activity = LocalActivity.current as ComponentActivity
    var available by remember { mutableStateOf(lock.available(activity)) }
    // The user may set a screen lock in the phone settings and come back.
    LifecycleResumeEffect(Unit) {
        available = lock.available(activity)
        onPauseOrDispose { }
    }
    SwitchRow(
        "Вход по биометрии",
        if (available || lock.enabled) "Отпечаток, лицо или код телефона" else "Сначала включите блокировку экрана",
        lock.enabled,
    ) {
        when {
            lock.enabled -> lock.turn(false)
            available -> lock.authenticate(activity) { ok -> if (ok) lock.turn(true) }
        }
    }
}

@Composable
private fun ValueRow(title: String, value: String) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = cupText(16, 700), modifier = Modifier.weight(1f))
        Text(value, style = cupText(15, 700), color = CupFinColors.TextSecondary, maxLines = 1)
    }
}

/** A 68 dp white row that opens a sub-screen. */
@Composable
private fun NavRow(title: String, subtitle: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(CupFinColors.Card)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = cupText(16, 700))
            Text(subtitle, style = cupText(13, 600, tabular = true), color = CupFinColors.TextSecondary)
        }
        PathIcon(Glyphs.ChevronRight, size = 18.dp, strokeWidth = 2.6f, tint = CupFinColors.TextSecondary)
    }
}
