package org.tasks.tasklist

import com.todoroo.astrid.core.SortHelper
import org.tasks.data.TaskContainer
import org.tasks.data.entity.TagData
import org.tasks.preferences.EmptyTagGroupSelection

/**
 * Presentation-only grouping. The same task ID can appear in several sections;
 * no tag, parent relationship, or task entity is modified.
 */
internal object TagGrouping {
    const val UNTAGGED = 0L

    data class Row(
        val task: TaskContainer,
        val parentTitle: String? = null,
    )

    data class Group(val id: Long, val title: String?, val rows: List<Row>)

    fun group(
        tasks: List<TaskContainer>,
        tags: List<TagData>,
        mode: Int,
        ascending: Boolean = true,
        completedAtBottom: Boolean = true,
        showEmptyGroups: Boolean = false,
        emptyTagGroupSelection: Set<String>? = null,
        completedSubtasksInSection: Boolean = true,
    ): List<Group> {
        require(SortHelper.isTagGroup(mode))
        val byUid = tags.mapNotNull { tag ->
            tag.remoteId?.let { uid -> tag.id?.takeIf { it > 0 }?.let { uid to it } }
        }.toMap()
        val byId = tags.mapNotNull { tag -> tag.id?.let { it to tag } }.toMap()
        val byTaskId = tasks.associateBy { it.id }
        val sections = linkedMapOf<Long, LinkedHashMap<Long, Row>>()
        fun tagIds(task: TaskContainer): Set<Long> =
            task.tagsString.orEmpty().split(',').mapNotNull { byUid[it] }.toSet()

        fun add(groupId: Long, task: TaskContainer, parentTitle: String? = null) {
            sections.getOrPut(groupId) { linkedMapOf() }
                .getOrPut(task.id) { Row(task, parentTitle) }
        }

        // The query returns the hierarchy in display order. A filtered-out parent
        // is not materialized just to provide a heading.
        var root: TaskContainer? = null
        val ancestors = mutableListOf<TaskContainer>()
        for (task in tasks) {
            while (ancestors.isNotEmpty() && ancestors.last().indent >= task.indent) {
                ancestors.removeAt(ancestors.lastIndex)
            }
            if (ancestors.isEmpty()) root = task
            val top = root ?: task
            val parentTitle = byTaskId[task.parent]?.title
            val ownTags = tagIds(task)
            val rootTags = tagIds(top).ifEmpty { setOf(UNTAGGED) }
            val hiddenByCollapse = ancestors.any { it.isCollapsed }
            // parentComplete describes the root of the SQL hierarchy, not the
            // completion status of an individual subtask.
            val completedGroup = completedAtBottom &&
                ((task.isCompleted && (completedSubtasksInSection || task.indent == 0)) ||
                    (task.parentComplete && (mode != SortHelper.GROUP_TAG_INDEPENDENT || !completedSubtasksInSection)))
            when (mode) {
                SortHelper.GROUP_TAG_INDEPENDENT -> {
                    val groups = if (completedGroup) {
                        setOf(SectionedDataSource.HEADER_COMPLETED)
                    } else {
                        ownTags.ifEmpty { setOf(UNTAGGED) }
                    }
                    groups.forEach { id ->
                        add(id, task.copy(indent = 0, children = 0, uncompletedChildren = 0), parentTitle)
                    }
                }
                else -> {
                    if (completedGroup) {
                        // Only ancestors that are themselves in Completed can
                        // collapse this completed branch. A collapsed active
                        // parent must not hide a completed child in another group.
                        val completedAncestors = ancestors.takeLastWhile { it.isCompleted || it.parentComplete }
                        if (completedAncestors.none { it.isCollapsed }) {
                            val completedRoot = completedAncestors.firstOrNull() ?: task
                            add(
                                SectionedDataSource.HEADER_COMPLETED,
                                task.copy(indent = (task.indent - completedRoot.indent).coerceAtLeast(0)),
                                if (completedRoot.id == task.id) parentTitle else null,
                            )
                        }
                    } else if (!hiddenByCollapse) {
                        // A completed ancestor can have moved to another group;
                        // never leave an active child with a phantom indentation.
                        val indent = if (completedAtBottom && completedSubtasksInSection) {
                            ancestors.count { !it.isCompleted && !it.parentComplete }
                        } else {
                            (task.indent - top.indent).coerceAtLeast(0)
                        }
                        rootTags.forEach { id -> add(id, task.copy(indent = indent)) }
                    }
                    if (mode == SortHelper.GROUP_TAG_HYBRID && !completedGroup && task.id != top.id) {
                        (ownTags - rootTags).forEach { id ->
                            add(id, task.copy(indent = 0, children = 0, uncompletedChildren = 0), parentTitle)
                        }
                    }
                }
            }
            ancestors.add(task)
        }
        if (showEmptyGroups) {
            // Tags are global; a selected list restricts task rows, not which
            // existing tag can be used to create a new task in that list.
            byUid.forEach { (uid, id) ->
                if (!byId[id]?.name.isNullOrBlank() &&
                    (emptyTagGroupSelection == null || uid in emptyTagGroupSelection)
                ) {
                    sections.getOrPut(id) { linkedMapOf() }
                }
            }
            if (emptyTagGroupSelection == null || EmptyTagGroupSelection.UNTAGGED in emptyTagGroupSelection) {
                sections.getOrPut(UNTAGGED) { linkedMapOf() }
            }
        }
        val ordered = sections.keys.filter { it > 0 }.sortedWith(
            compareBy<Long> { byId[it]?.name.orEmpty().lowercase() }.thenBy { it },
        ).let { if (ascending) it else it.reversed() } +
            listOf(UNTAGGED, SectionedDataSource.HEADER_COMPLETED).filter { it in sections }
        return ordered.map { id ->
            val rows = sections.getValue(id).values.toList()
            val sortedRows = if (id == SectionedDataSource.HEADER_COMPLETED && completedSubtasksInSection) {
                val branches = mutableListOf<MutableList<Row>>()
                rows.forEach { row ->
                    if (row.task.indent == 0 || branches.isEmpty()) branches.add(mutableListOf())
                    branches.last().add(row)
                }
                branches.sortedBy { it.first().task.completionRank }.flatten()
            } else rows
            Group(id, byId[id]?.name, sortedRows)
        }
    }
}
