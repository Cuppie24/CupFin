package com.cuppie.cupfin.ui.settings

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.backup.DriveBackup
import com.cuppie.cupfin.domain.shortDate
import com.cuppie.cupfin.ui.components.PillButton
import com.cuppie.cupfin.ui.layer.BottomSheet
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** "сегодня, 09:00", "вчера, 21:15", "8 дек, 09:00". */
fun driveTime(millis: Long, today: LocalDate): String {
    val t = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val d = t.toLocalDate()
    val day = when (d) {
        today -> "сегодня"
        today.minusDays(1) -> "вчера"
        else -> shortDate(d) + if (d.year != today.year) " ${d.year}" else ""
    }
    return "$day, ${t.format(DateTimeFormatter.ofPattern("HH:mm"))}"
}

/** The Google Drive row's grey line. */
fun driveStatus(drive: DriveBackup, today: LocalDate): String = when {
    !drive.connected -> "Резервная копия · не подключено"
    drive.lastBackup > 0 -> "Копия: ${driveTime(drive.lastBackup, today)}"
    else -> "Подключено · копии ещё нет"
}

/**
 * HANDOFF §14.12: Настройки → Данные → Google Drive. Connect; then the copy's time, "Создать копию
 * сейчас", "Восстановить из копии" (asks first, see AppShell) and "Отключить".
 */
@Composable
fun DriveSheet(open: Boolean, drive: DriveBackup, today: LocalDate, onDismiss: () -> Unit, onRestore: () -> Unit) {
    val activity = LocalActivity.current ?: return
    val scope = rememberCoroutineScope()
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        scope.launch { drive.onConsent(activity, if (r.resultCode == Activity.RESULT_OK) r.data else null) }
    }
    LaunchedEffect(open) { if (open) drive.refresh() }

    BottomSheet(open = open, onDismiss = onDismiss) {
        Column(
            Modifier.padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Google Drive", style = cupText(20, 800, lineHeight = 28, letterSpacingPx = -0.3f), modifier = Modifier.padding(start = 4.dp))
            Text(
                "Копия данных хранится в скрытой папке приложения на вашем Google Диске. " +
                    "Раз в день она обновляется, если что-то изменилось.",
                style = cupText(14, 600, lineHeight = 20),
                color = CupFinColors.TextSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            val busy = drive.busy
            if (!drive.connected) {
                PillButton(
                    if (busy == DriveBackup.Busy.Connecting) "Подключаем…" else "Подключить Google Drive",
                    onClick = {
                        scope.launch {
                            drive.startConnect(activity)?.let { consent.launch(IntentSenderRequest.Builder(it.intentSender).build()) }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    height = 56.dp,
                    style = cupText(16, 800),
                    enabled = busy == null,
                )
            } else {
                Column(
                    Modifier.fillMaxWidth().background(CupFinColors.Page, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    InfoLine("Последняя копия", if (drive.lastBackup > 0) driveTime(drive.lastBackup, today) else "ещё нет")
                    InfoLine("Копия на Диске", if (drive.remoteTime > 0) driveTime(drive.remoteTime, today) else "нет")
                }
                PillButton(
                    if (busy == DriveBackup.Busy.Saving) "Сохраняем…" else "Создать копию сейчас",
                    onClick = { scope.launch { drive.backupNow() } },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    height = 56.dp,
                    style = cupText(16, 800),
                    enabled = busy == null,
                )
                PillButton(
                    if (busy == DriveBackup.Busy.Restoring) "Восстанавливаем…" else "Восстановить из копии",
                    onClick = onRestore,
                    modifier = Modifier.fillMaxWidth(),
                    height = 56.dp,
                    container = CupFinColors.Tonal,
                    contentColor = CupFinColors.Accent,
                    style = cupText(16, 800),
                    enabled = busy == null && drive.remoteTime > 0,
                )
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        "Отключить",
                        style = cupText(14, 700),
                        color = CupFinColors.TextSecondary,
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(enabled = busy == null, role = Role.Button, onClick = drive::disconnect)
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                    )
                }
            }
            drive.error?.let {
                Text(it, style = cupText(14, 600, lineHeight = 20), color = CupFinColors.Destructive, modifier = Modifier.padding(horizontal = 4.dp))
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = cupText(14, 600), color = CupFinColors.TextSecondary, modifier = Modifier.weight(1f))
        Text(value, style = cupText(14, 700, tabular = true))
    }
}
