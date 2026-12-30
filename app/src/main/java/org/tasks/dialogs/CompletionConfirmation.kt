package org.tasks.dialogs

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import org.tasks.resources.getString
import org.tasks.service.CompletionPrompt
import org.tasks.service.ReopenMode
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.completion_confirm_action
import tasks.kmp.generated.resources.completion_confirm_message
import tasks.kmp.generated.resources.completion_confirm_title
import tasks.kmp.generated.resources.completion_reopen_all
import tasks.kmp.generated.resources.completion_reopen_only
import tasks.kmp.generated.resources.completion_reopen_restore
import tasks.kmp.generated.resources.completion_reopen_title

/** Null means the user cancelled, including Back or tapping outside. */
suspend fun Context.confirmCompletion(prompt: CompletionPrompt?): ReopenMode? {
    if (prompt == null) return ReopenMode.ONLY_TASK
    val completing = prompt == CompletionPrompt.COMPLETE_DESCENDANTS
    val title = getString(if (completing) Res.string.completion_confirm_title else Res.string.completion_reopen_title)
    val confirm = getString(Res.string.completion_confirm_action)
    val message = if (completing) getString(Res.string.completion_confirm_message) else null
    val options = if (completing) emptyArray() else arrayOf(
        getString(Res.string.completion_reopen_only),
        getString(Res.string.completion_reopen_restore),
        getString(Res.string.completion_reopen_all),
    )
    return suspendCancellableCoroutine { continuation ->
        var selected = if (completing) ReopenMode.ALL_SUBTASKS else ReopenMode.RESTORE_PREVIOUS
        val builder = MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(confirm) { _, _ ->
                if (continuation.isActive) continuation.resume(selected)
            }
        if (completing) {
            builder.setMessage(message)
        } else {
            builder.setSingleChoiceItems(options, 1) { _, index ->
                selected = ReopenMode.entries[index]
            }
        }
        val dialog = builder.create()
        dialog.setOnDismissListener {
            if (continuation.isActive) continuation.resume(null)
        }
        continuation.invokeOnCancellation { dialog.dismiss() }
        if (continuation.isActive) dialog.show()
    }
}
