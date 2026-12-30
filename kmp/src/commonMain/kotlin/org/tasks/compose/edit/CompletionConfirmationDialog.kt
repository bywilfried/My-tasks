package org.tasks.compose.edit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tasks.service.CompletionPrompt
import org.tasks.service.ReopenMode
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.cancel
import tasks.kmp.generated.resources.completion_confirm_action
import tasks.kmp.generated.resources.completion_confirm_message
import tasks.kmp.generated.resources.completion_confirm_title
import tasks.kmp.generated.resources.completion_reopen_all
import tasks.kmp.generated.resources.completion_reopen_only
import tasks.kmp.generated.resources.completion_reopen_restore
import tasks.kmp.generated.resources.completion_reopen_title

@Composable
fun rememberCompletionConfirmation(): (CompletionPrompt?, (ReopenMode) -> Unit) -> Unit {
    var pending by remember { mutableStateOf<Pair<CompletionPrompt, (ReopenMode) -> Unit>?>(null) }
    pending?.let { (prompt, action) ->
        CompletionConfirmationDialog(
            prompt = prompt,
            onDismiss = { pending = null },
            onConfirm = { mode ->
                pending = null
                action(mode)
            },
        )
    }
    return { prompt, action ->
        if (pending == null) {
            if (prompt == null) action(ReopenMode.ONLY_TASK) else pending = prompt to action
        }
    }
}

@Composable
private fun CompletionConfirmationDialog(
    prompt: CompletionPrompt,
    onDismiss: () -> Unit,
    onConfirm: (ReopenMode) -> Unit,
) {
    val completing = prompt == CompletionPrompt.COMPLETE_DESCENDANTS
    var choice by remember(prompt) { mutableStateOf(ReopenMode.RESTORE_PREVIOUS) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (completing) Res.string.completion_confirm_title else Res.string.completion_reopen_title)) },
        text = {
            if (completing) {
                Text(stringResource(Res.string.completion_confirm_message))
            } else {
                Column(Modifier.selectableGroup()) {
                    listOf(
                        ReopenMode.ONLY_TASK to Res.string.completion_reopen_only,
                        ReopenMode.RESTORE_PREVIOUS to Res.string.completion_reopen_restore,
                        ReopenMode.ALL_SUBTASKS to Res.string.completion_reopen_all,
                    ).forEach { (mode, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .selectable(selected = choice == mode, role = Role.RadioButton, onClick = { choice = mode })
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = choice == mode, onClick = null, modifier = Modifier.padding(end = 12.dp))
                            Text(stringResource(label))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(if (completing) ReopenMode.ALL_SUBTASKS else choice) }) {
                Text(stringResource(Res.string.completion_confirm_action))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
