package com.cuppie.cupfin.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import com.cuppie.cupfin.domain.subscriptionsSummary
import com.cuppie.cupfin.domain.plural
import java.time.DayOfWeek
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import com.cuppie.cupfin.backup.FileBackup
import kotlinx.coroutines.launch
import com.cuppie.cupfin.update.Updater
import kotlin.math.roundToInt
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
import com.cuppie.cupfin.domain.money
import com.cuppie.cupfin.ui.AppViewModel
import com.cuppie.cupfin.ui.components.Toggle
import com.cuppie.cupfin.ui.shell.pagePadding
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.cupText

/**
 * Настройки: Бюджет, three notification switches (kept; the notifications come later),
 * Вход по биометрии, Общие (currency, week start, theme: each opens the choice sheet), Данные and the version.
 */
@Composable
fun SettingsScreen(vm: AppViewModel, list: LazyListState, onLimits: () -> Unit, onSubscriptions: () -> Unit, onCategories: () -> Unit, onTemplates: () -> Unit, onDrive: () -> Unit, onChoice: (ChoiceKind) -> Unit) {
    val limits by vm.store.limits.collectAsStateWithLifecycle()
    val subs by vm.store.subscriptions.collectAsStateWithLifecycle()
    val templates by vm.store.templates.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "—"
    }

    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = pagePadding()) {
        // The header's gear turns into this page's back button, so the title only leaves room for it.
        item { PageTitle("Настройки", "Назад", null) }
        // Roadmap 11: the two catalogues one tap away, side by side under the title.
        item {
            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShortcutTile(Glyphs.Categories, "Категории", "Расходов: ${Categories.expense.size} · доходов: ${Categories.income.size}", onCategories, Modifier.weight(1f))
                val n = templates.size
                ShortcutTile(Glyphs.Templates, "Шаблоны", if (n == 0) "Пока нет" else "$n ${plural(n, "шаблон", "шаблона", "шаблонов")}", onTemplates, Modifier.weight(1f))
            }
        }
        item { Section("Бюджет") }
        item {
            val n = limits.size
            NavRow("Месячные лимиты", if (n == 0) "Пока нет" else "$n ${plural(n, "лимит", "лимита", "лимитов")} · всего ${money(limits.sumOf { it.amount })}", onLimits)
        }
        item {
            // "<n> активных · <total> в месяц", or "Пока нет".
            val s = subscriptionsSummary(subs, vm.today)
            NavRow(
                "Подписки",
                if (s.activeCount == 0) "Пока нет" else "${s.activeCount} ${plural(s.activeCount, "активная", "активных", "активных")} · ${money(s.monthlyTotal)} в месяц",
                onSubscriptions,
                Modifier.padding(top = 8.dp),
            )
        }
        item { Section("Уведомления") }
        item {
            val s = vm.settings
            // Android 13+: turning a switch on is the moment to ask for the permission it needs.
            fun askIfOn(on: Boolean) {
                if (on && Build.VERSION.SDK_INT >= 33 &&
                    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            Card {
                SwitchRow("Напоминание вечером", "Если за день нет ни одной записи", s.remindEvening) {
                    s.changeRemindEvening(!s.remindEvening)
                    askIfOn(s.remindEvening)
                }
                SwitchRow("Превышение лимита", "Когда категория выходит за лимит", s.warnLimit) {
                    s.changeWarnLimit(!s.warnLimit)
                    askIfOn(s.warnLimit)
                }
                SwitchRow("Подписки в расходах", "Когда наступает день оплаты подписки", s.subscriptionCharges) {
                    s.changeSubscriptionCharges(!s.subscriptionCharges)
                    askIfOn(s.subscriptionCharges)
                }
            }
        }
        item { Section("Безопасность") }
        item { Card { BiometricRow(vm.lock) } }
        item { Section("Общие") }
        item {
            val s = vm.settings
            Card {
                ValueRow("Валюта", s.currency.rowLabel) { onChoice(ChoiceKind.Currency) }
                ValueRow("Начало недели", if (s.weekStart == DayOfWeek.SUNDAY) "Воскресенье" else "Понедельник") {
                    onChoice(ChoiceKind.WeekStart)
                }
                ValueRow("Тема", s.theme.label) { onChoice(ChoiceKind.Theme) }
            }
        }
        item { Section("Данные") }
        item { DataRow(Glyphs.Cloud, "Google Drive", driveStatus(vm.drive, vm.today), onDrive) }
        item {
            val files = vm.files
            val scope = rememberCoroutineScope()
            val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(FileBackup.MIME)) { uri ->
                if (uri != null) scope.launch {
                    files.export(uri)
                    if (files.exportError == null) vm.toasts.show("Файл сохранён")
                }
            }
            val saveCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(FileBackup.CSV_MIME)) { uri ->
                if (uri != null) scope.launch {
                    files.exportCsv(uri)
                    if (files.csvError == null) vm.toasts.show("Файл сохранён")
                }
            }
            val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) scope.launch { files.open(uri) }
            }
            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DataRow(
                    Glyphs.Export, "Экспорт в файл",
                    files.exportError ?: if (files.lastExport > 0) "Последний: ${driveTime(files.lastExport, vm.today)}" else "Все данные одним файлом",
                    { if (!files.busy) save.launch(files.suggestedName(vm.today)) },
                    statusColor = if (files.exportError != null) CupFinColors.Destructive else CupFinColors.TextSecondary,
                )
                DataRow(
                    Glyphs.Note, "Экспорт в CSV",
                    files.csvError ?: "Операции таблицей, для чтения и Excel",
                    { if (!files.busy) saveCsv.launch(files.suggestedCsvName(vm.today)) },
                    statusColor = if (files.csvError != null) CupFinColors.Destructive else CupFinColors.TextSecondary,
                )
                DataRow(
                    Glyphs.Import, "Импорт из файла",
                    files.importError ?: "Заменит данные на телефоне",
                    { if (!files.busy) pick.launch(arrayOf("*/*")) },
                    statusColor = if (files.importError != null) CupFinColors.Destructive else CupFinColors.TextSecondary,
                )
            }
        }
        item {
            Box(
                Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(CupFinColors.Card)
                    .clickable(role = Role.Button) { vm.askWipe() }
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text("Удалить все данные", style = cupText(16, 700), color = CupFinColors.Destructive)
            }
        }
        item { Section("О приложении") }
        item {
            // The version, and updates from GitHub Releases. A tap checks, or installs a newer one.
            val u = vm.updater
            val scope = rememberCoroutineScope()
            val next = u.available
            val status = when {
                u.state == Updater.State.Downloading -> "Загрузка… ${(u.progress * 100).roundToInt()} %"
                u.state == Updater.State.Checking -> "Проверяю обновления…"
                u.error != null -> u.error.orEmpty()
                next != null && u.needsPermission -> "Разрешите CupFin установку приложений и нажмите ещё раз"
                next != null -> "Доступна версия ${next.version} · нажмите, чтобы обновить"
                u.lastCheck > 0 -> "Последняя версия · проверено ${driveTime(u.lastCheck, vm.today)}"
                else -> "Нажмите, чтобы проверить обновления"
            }
            DataRow(
                Glyphs.Import, "Версия $version", status,
                { scope.launch { if (next != null) u.install() else u.check() } },
                statusColor = when {
                    u.error != null -> CupFinColors.Destructive
                    next != null -> CupFinColors.Income
                    else -> CupFinColors.TextSecondary
                },
            )
        }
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
private fun ValueRow(title: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(start = 18.dp, end = if (onClick != null) 14.dp else 18.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = cupText(16, 700), modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(value, style = cupText(15, 700), color = CupFinColors.TextSecondary, maxLines = 1)
            if (onClick != null) PathIcon(Glyphs.ChevronRight, size = 18.dp, strokeWidth = 2.4f, tint = CupFinColors.TextSecondary)
        }
    }
}

/** A Данные row: icon in a grey square, title, a grey (or red) status line and a chevron. */
@Composable
private fun DataRow(icon: String, title: String, status: String, onClick: () -> Unit, statusColor: Color = CupFinColors.TextSecondary) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(CupFinColors.Card)
            .clickable(role = Role.Button, onClickLabel = title, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(40.dp).background(CupFinColors.Tonal, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            PathIcon(icon, size = 20.dp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = cupText(16, 700))
            Text(status, style = cupText(13, 600), color = statusColor)
        }
        PathIcon(Glyphs.ChevronRight, size = 18.dp, strokeWidth = 2.6f, tint = CupFinColors.TextSecondary)
    }
}

/** A 68 dp white row that opens a sub-screen. */
/** A large settings shortcut: icon in a grey square, name and a grey count. */
@Composable
private fun ShortcutTile(icon: String, title: String, subtitle: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .heightIn(min = 104.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(CupFinColors.Card)
            .clickable(role = Role.Button, onClickLabel = title, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Box(Modifier.size(40.dp).background(CupFinColors.Tonal, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            PathIcon(icon, size = 20.dp, strokeWidth = 2.2f)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = cupText(16, 700), maxLines = 1)
            Text(subtitle, style = cupText(13, 600, tabular = true), color = CupFinColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun NavRow(
title: String, subtitle: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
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
