package com.cuppie.cupfin.ui.add

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.cuppie.cupfin.ui.layer.ConfirmDialog

/** Delete confirmation for the subscription or template open in the form (HANDOFF §11.3, §11a.3). */
@Composable
fun DeleteConfirm(form: AddFormState, onConfirm: () -> Unit, modifier: Modifier = Modifier) {
    // The dialog keeps its own text while it fades out after the item is gone.
    val tpl = form.mode == FormMode.Template
    ConfirmDialog(
        form.confirmDelete,
        if (tpl) "Удалить шаблон «${form.editingTemplate?.name.orEmpty()}»?" else "Удалить «${form.editing?.name.orEmpty()}»?",
        if (tpl) "Удаление шаблона" else "Удаление подписки",
        form::cancelDelete, onConfirm, modifier,
        message = if (tpl) "Операции, добавленные по нему, останутся." else "Это действие нельзя отменить.",
    )
}
