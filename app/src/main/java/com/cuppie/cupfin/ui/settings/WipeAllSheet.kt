package com.cuppie.cupfin.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.backup.DriveBackup
import com.cuppie.cupfin.domain.plural
import com.cuppie.cupfin.ui.components.DangerNote
import com.cuppie.cupfin.ui.components.HoldDeleteButton
import com.cuppie.cupfin.ui.components.SheetTextButton
import com.cuppie.cupfin.ui.components.SheetTitle
import com.cuppie.cupfin.ui.layer.BottomSheet
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.cupText
import java.time.LocalDate

/** Almost twice the account's 1.6 s: the delete that takes everything waits longest. */
private const val WIPE_HOLD_MS = 3000

/** What Удалить все данные takes, counted when the sheet opens. */
class WipeCounts(val operations: Int, val accounts: Int, val subscriptions: Int, val templates: Int)

/**
 * Настройки → Удалить все данные: the account's "Удалить навсегда" pattern made stronger. A sheet
 * with what will go, the red alert (irreversible, and what the Google Drive copy can and can't save),
 * and a hold-to-delete button held twice as long. Swipe, Back and "Отмена" close it.
 */
@Composable
fun WipeAllSheet(
    open: Boolean,
    counts: WipeCounts,
    drive: DriveBackup,
    today: LocalDate,
    onDismiss: () -> Unit,
    onWipe: () -> Unit,
) {
    var holding by remember { mutableStateOf(false) }
    // A new button for each opening, so one reopened mid-close never starts full; closing keeps it as it was.
    val opened = remember { IntArray(1) }
    val generation = remember(open) { if (open) opened[0]++; opened[0] }
    LaunchedEffect(open) { if (!open) holding = false }
    BottomSheet(open = open, onDismiss = onDismiss, dragEnabled = !holding) {
        Column(
            Modifier
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            SheetTitle("Удалить все данные?", Modifier.padding(top = 4.dp))
            Text(
                wipeSummary(counts),
                style = cupText(14, 600, lineHeight = 20, tabular = true),
                color = CupFinColors.TextSecondary,
                modifier = Modifier.padding(top = 2.dp).padding(horizontal = 4.dp),
            )
            DangerNote(
                "Все операции, переводы, счета, подписки, шаблоны и лимиты удалятся навсегда, " +
                    "категории вернутся к исходным. Отменить нельзя.",
                driveNote(drive, today),
                modifier = Modifier.padding(top = 12.dp),
            )
            key(generation) {
                HoldDeleteButton(
                    forever = true,
                    mode = { 1f },
                    mergeLabel = "",
                    onMerge = {},
                    holdMs = WIPE_HOLD_MS,
                    description = "Удерживайте, чтобы удалить все данные",
                    onHold = { holding = it },
                    onDone = onWipe,
                    modifier = Modifier.padding(top = 20.dp),
                )
            }
            SheetTextButton("Отмена", CupFinColors.TextSecondary, onDismiss, Modifier.padding(top = 8.dp))
        }
    }
}

/** "128 операций · 3 счёта · 2 подписки · 1 шаблон": only what there is. */
private fun wipeSummary(c: WipeCounts): String = listOfNotNull(
    c.operations.takeIf { it > 0 }?.let { "$it ${plural(it, "операция", "операции", "операций")}" },
    c.accounts.takeIf { it > 0 }?.let { "$it ${plural(it, "счёт", "счёта", "счетов")}" },
    c.subscriptions.takeIf { it > 0 }?.let { "$it ${plural(it, "подписка", "подписки", "подписок")}" },
    c.templates.takeIf { it > 0 }?.let { "$it ${plural(it, "шаблон", "шаблона", "шаблонов")}" },
).joinToString(" · ").ifEmpty { "Операций нет" }

/** The daily run uploads the emptied database once it differs, so a kept copy is only kept until then. */
private fun driveNote(drive: DriveBackup, today: LocalDate): String = when {
    !drive.connected -> "Резервной копии на Google Диске нет: вернуть данные будет неоткуда."
    drive.lastBackup == 0L -> "Копии на Google Диске ещё нет: вернуть данные будет неоткуда."
    else -> "Копия на Google Диске (${driveTime(drive.lastBackup, today)}) останется, " +
        "но следующая автокопия заменит её пустой."
}
