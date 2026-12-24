package org.tasks.preferences

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.runBlocking

/** Empty group visibility is scoped to the current filter, even with global sorting. */
class ListTagGroupPreferences(
    base: QueryPreferences,
    private val legacyDefaults: QueryPreferences,
    private val tasksPreferences: TasksPreferences,
    filterKey: String,
) : QueryPreferences by base {
    // Use the existing per-filter namespace so deleting a list also clears these keys.
    private val showKey = booleanPreferencesKey("filter_sort_${filterKey}_show_empty_tag_groups")
    private val selectionKey = stringPreferencesKey("filter_sort_${filterKey}_empty_tag_group_selection")

    override var showEmptyTagGroups: Boolean
        get() = runBlocking { tasksPreferences.get(showKey, legacyDefaults.showEmptyTagGroups) }
        set(value) { runBlocking { tasksPreferences.set(showKey, value) } }

    override var emptyTagGroupSelection: Set<String>?
        get() = runBlocking {
            val default = EmptyTagGroupSelection.encode(legacyDefaults.emptyTagGroupSelection) ?: ALL
            tasksPreferences.get(selectionKey, default).let {
                if (it == ALL) null else EmptyTagGroupSelection.decode(it)
            }
        }
        set(value) {
            runBlocking { tasksPreferences.set(selectionKey, EmptyTagGroupSelection.encode(value) ?: ALL) }
        }

    private companion object {
        const val ALL = "*"
    }
}
