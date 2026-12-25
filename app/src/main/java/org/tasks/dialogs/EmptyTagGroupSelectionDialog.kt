package org.tasks.dialogs

import android.content.Context
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.tasks.R
import org.tasks.data.entity.TagData
import org.tasks.preferences.EmptyTagGroupSelection

/** Reused by the app and widget settings. Cancel leaves the stored selection alone. */
fun showEmptyTagGroupSelectionDialog(
    context: Context,
    tags: List<TagData>,
    selection: Set<String>?,
    onManage: (() -> Unit)? = null,
    onSave: (Set<String>?) -> Unit,
) {
    val choices = tags.mapNotNull { tag ->
        val uid = tag.remoteId ?: return@mapNotNull null
        val name = tag.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        uid to name
    }.distinctBy { it.first } + (EmptyTagGroupSelection.UNTAGGED to context.getString(R.string.filter_no_tags))
    val labels = arrayOf(context.getString(R.string.select_all), *choices.map { it.second }.toTypedArray())
    val checked = BooleanArray(labels.size) { index ->
        index == 0 && selection == null ||
            index > 0 && (selection == null || choices[index - 1].first in selection)
    }
    fun selectedTags(): Set<String>? =
        if (checked[0]) null else choices.filterIndexed { index, _ ->
            checked[index + 1]
        }.map { it.first }.toSet()

    MaterialAlertDialogBuilder(context)
        .setTitle(R.string.show_empty_tag_groups)
        .setMultiChoiceItems(labels, checked) { dialog, index, enabled ->
            val list = (dialog as AlertDialog).listView
            checked[index] = enabled
            if (index == 0) {
                for (i in 1 until checked.size) {
                    checked[i] = enabled
                    list?.setItemChecked(i, enabled)
                }
            } else {
                // All follows the actual checkboxes, including the untagged group.
                checked[0] = (1 until checked.size).all { checked[it] }
                list?.setItemChecked(0, checked[0])
            }
        }
        .setNegativeButton(R.string.cancel, null)
        .setPositiveButton(R.string.ok) { _, _ -> onSave(selectedTags()) }
        .apply {
            if (onManage != null) {
                setNeutralButton(R.string.tag_settings) { _, _ ->
                    // Keep the user's current selection before editing or adding tags.
                    onSave(selectedTags())
                    onManage()
                }
            }
        }
        .show()
}

/** Shared tag manager used by general settings and list/widget grouping settings. */
fun showTagManagementDialog(
    context: Context,
    tags: List<TagData>,
    onEdit: (android.content.Intent) -> Unit,
    onClose: () -> Unit = {},
) {
    val labels = tags.map { it.name.orEmpty() } + context.getString(R.string.new_tag)
    MaterialAlertDialogBuilder(context)
        .setTitle(R.string.tag_settings)
        .setItems(labels.toTypedArray()) { _, index ->
            val intent = android.content.Intent(context, org.tasks.activities.TagSettingsActivity::class.java)
            tags.getOrNull(index)?.let { intent.putExtra(org.tasks.activities.TagSettingsActivity.EXTRA_TAG_DATA, it) }
            onEdit(intent)
        }
        .setPositiveButton(R.string.ok) { _, _ -> onClose() }
        .setOnCancelListener { onClose() }
        .show()
}
