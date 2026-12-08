package com.cuppie.cupfin.ui.add

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.cuppie.cupfin.ui.layer.ConfirmDialog

/** Delete confirmation for the subscription open in the form (HANDOFF §11.3). */
@Composable
fun DeleteConfirm(form: AddFormState, onConfirm: () -> Unit, modifier: Modifier = Modifier) {
    // Keep the name while the dialog fades out after the subscription is gone.
    val name = remember { arrayOf("") }
    form.editing?.name?.let { name[0] = it }
    ConfirmDialog(form.confirmDelete, "Удалить «${name[0]}»?", "Удаление подписки", form::cancelDelete, onConfirm, modifier)
}
