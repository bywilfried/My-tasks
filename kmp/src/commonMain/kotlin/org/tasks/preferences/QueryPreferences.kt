package org.tasks.preferences

interface QueryPreferences {
    var sortMode: Int

    var groupMode: Int

    var completedMode: Int

    var subtaskMode: Int

    var isManualSort: Boolean

    var isAstridSort: Boolean

    var sortAscending: Boolean

    var groupAscending: Boolean

    var completedAscending: Boolean

    var subtaskAscending: Boolean

    var showHidden: Boolean

    var showCompleted: Boolean

    var showCompletedSubtasks: Boolean

    var completedSubtasksInSection: Boolean

    val alwaysDisplayFullDate: Boolean

    var completedTasksAtBottom: Boolean

    var showCompletedSection: Boolean

    var showEmptyTagGroups: Boolean
        get() = false
        set(_) {}

    var emptyTagGroupSelection: Set<String>?
        get() = null
        set(_) {}

    val isPerListSortEnabled: Boolean
        get() = false
}

val QueryPreferences.separateCompletedSubtasks: Boolean
    get() = showCompletedSubtasks && completedSubtasksInSection && completedTasksAtBottom && showCompletedSection

fun QueryPreferences.forFilter(
    tasksPreferences: TasksPreferences,
    filterKey: String?,
    perListSort: Boolean = isPerListSortEnabled,
): QueryPreferences {
    if (filterKey == null) return this
    val sortPreferences = if (perListSort) FilterPreferences(this, tasksPreferences, filterKey) else this
    // Individual sorting must not inherit the old global empty-group selection either.
    val tagDefaults = if (perListSort) DefaultQueryPreferences() else this
    return ListTagGroupPreferences(sortPreferences, tagDefaults, tasksPreferences, filterKey)
}