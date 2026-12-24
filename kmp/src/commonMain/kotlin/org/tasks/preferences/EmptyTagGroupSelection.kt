package org.tasks.preferences

/**
 * Null means all present and future tags; an empty set means no empty group.
 * Persist tag UIDs rather than display names so renaming keeps the selection.
 */
object EmptyTagGroupSelection {
    const val UNTAGGED = "__untagged__"

    fun decode(value: String?): Set<String>? =
        value?.split(',')?.filter { it.isNotBlank() }?.toSet()

    fun encode(selection: Set<String>?): String? =
        selection?.sorted()?.joinToString(",")
}
