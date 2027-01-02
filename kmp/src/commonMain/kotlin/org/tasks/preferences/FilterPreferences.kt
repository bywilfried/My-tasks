package org.tasks.preferences

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import com.todoroo.astrid.core.SortHelper
import kotlinx.coroutines.runBlocking

/**
 * A view has a stable preference namespace and neutral sorting defaults.
 * Legacy global sorting is deliberately not inherited. Only non-query
 * presentation settings (such as full dates) are delegated.
 */
class FilterPreferences(
    private val globalPreferences: QueryPreferences,
    private val tasksPreferences: TasksPreferences,
    private val filterKey: String,
) : QueryPreferences by globalPreferences {

    private fun getInt(suffix: String, default: Int): Int {
        return runBlocking { tasksPreferences.get(intPreferencesKey(getKey(suffix)), default) }
    }

    private fun setInt(suffix: String, value: Int) {
        runBlocking { tasksPreferences.set(intPreferencesKey(getKey(suffix)), value) }
    }

    private fun getBoolean(suffix: String, default: Boolean): Boolean {
        return runBlocking { tasksPreferences.get(booleanPreferencesKey(getKey(suffix)), default) }
    }

    private fun setBoolean(suffix: String, value: Boolean) {
        runBlocking { tasksPreferences.set(booleanPreferencesKey(getKey(suffix)), value) }
    }

    private fun getKey(suffix: String) = "${KEY_PREFIX}_${filterKey}_$suffix"

    override var sortMode: Int
        get() = getInt(KEY_SORT_MODE, SortHelper.SORT_DUE)
        set(value) = setInt(KEY_SORT_MODE, value)

    override var groupMode: Int
        get() = getInt(KEY_GROUP_MODE, SortHelper.GROUP_NONE)
        set(value) = setInt(KEY_GROUP_MODE, value)

    override var completedMode: Int
        get() = getInt(KEY_COMPLETED_MODE, SortHelper.SORT_COMPLETED)
        set(value) = setInt(KEY_COMPLETED_MODE, value)

    override var subtaskMode: Int
        get() = getInt(KEY_SUBTASK_MODE, SortHelper.SORT_MANUAL)
        set(value) = setInt(KEY_SUBTASK_MODE, value)

    override var isManualSort: Boolean
        get() = getBoolean(KEY_MANUAL_SORT, false)
        set(value) = setBoolean(KEY_MANUAL_SORT, value)

    override var isAstridSort: Boolean
        get() = getBoolean(KEY_ASTRID_SORT, false)
        set(value) = setBoolean(KEY_ASTRID_SORT, value)

    override var sortAscending: Boolean
        get() = getBoolean(KEY_SORT_ASCENDING, true)
        set(value) = setBoolean(KEY_SORT_ASCENDING, value)

    override var groupAscending: Boolean
        get() = getBoolean(KEY_GROUP_ASCENDING, true)
        set(value) = setBoolean(KEY_GROUP_ASCENDING, value)

    override var completedAscending: Boolean
        get() = getBoolean(KEY_COMPLETED_ASCENDING, false)
        set(value) = setBoolean(KEY_COMPLETED_ASCENDING, value)

    override var subtaskAscending: Boolean
        get() = getBoolean(KEY_SUBTASK_ASCENDING, false)
        set(value) = setBoolean(KEY_SUBTASK_ASCENDING, value)

    override var completedTasksAtBottom: Boolean
        get() = getBoolean(KEY_COMPLETED_AT_BOTTOM, true)
        set(value) = setBoolean(KEY_COMPLETED_AT_BOTTOM, value)

    override var showCompletedSection: Boolean
        get() = getBoolean(KEY_SHOW_COMPLETED_SECTION, true)
        set(value) = setBoolean(KEY_SHOW_COMPLETED_SECTION, value)

    override var showHidden: Boolean
        get() = getBoolean(KEY_SHOW_HIDDEN, true)
        set(value) = setBoolean(KEY_SHOW_HIDDEN, value)

    override var showCompleted: Boolean
        get() = getBoolean(KEY_SHOW_COMPLETED, true)
        set(value) = setBoolean(KEY_SHOW_COMPLETED, value)

    override var showCompletedSubtasks: Boolean
        get() = getBoolean(KEY_SHOW_COMPLETED_SUBTASKS, true)
        set(value) = setBoolean(KEY_SHOW_COMPLETED_SUBTASKS, value)

    override var completedSubtasksInSection: Boolean
        get() = getBoolean("completed_subtasks_in_section", false)
        set(value) = setBoolean("completed_subtasks_in_section", value)

    companion object {
        private const val KEY_SORT_MODE = "sort_mode"
        private const val KEY_GROUP_MODE = "group_mode"
        private const val KEY_COMPLETED_MODE = "completed_mode"
        private const val KEY_SUBTASK_MODE = "subtask_mode"
        private const val KEY_MANUAL_SORT = "manual_sort"
        private const val KEY_ASTRID_SORT = "astrid_sort"
        private const val KEY_SORT_ASCENDING = "sort_ascending"
        private const val KEY_GROUP_ASCENDING = "group_ascending"
        private const val KEY_COMPLETED_ASCENDING = "completed_ascending"
        private const val KEY_SUBTASK_ASCENDING = "subtask_ascending"
        private const val KEY_COMPLETED_AT_BOTTOM = "completed_at_bottom"
        private const val KEY_SHOW_COMPLETED_SECTION = "show_completed_section"
        private const val KEY_SHOW_HIDDEN = "show_hidden"
        private const val KEY_SHOW_COMPLETED = "show_completed"
        private const val KEY_SHOW_COMPLETED_SUBTASKS = "show_completed_subtasks"
        private const val KEY_PREFIX = "filter_sort"

        suspend fun TasksPreferences.delete(filterKey: String) {
            removeByPrefix("${KEY_PREFIX}_${filterKey}_")
        }

        suspend fun TasksPreferences.delete(filterKeys: Collection<String>) {
            removeByPrefixes(filterKeys.map { "${KEY_PREFIX}_${it}_" })
        }
    }
}
