package org.tasks.tasklist

import com.todoroo.astrid.core.SortHelper
import org.tasks.data.TaskContainer
import org.tasks.data.entity.TagData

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
            val completed = if (mode == SortHelper.GROUP_TAG_INDEPENDENT) {
                task.isCompleted
            } else {
                task.parentComplete
            }
            val completedGroup = completedAtBottom && completed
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
                    if (!hiddenByCollapse) {
                        val groups = if (completedGroup) {
                            setOf(SectionedDataSource.HEADER_COMPLETED)
                        } else rootTags
                        groups.forEach { id ->
                            add(id, task.copy(indent = (task.indent - top.indent).coerceAtLeast(0)))
                        }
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
        val ordered = sections.keys.filter { it > 0 }.sortedWith(
            compareBy<Long> { byId[it]?.name.orEmpty().lowercase() }.thenBy { it },
        ).let { if (ascending) it else it.reversed() } +
            listOf(UNTAGGED, SectionedDataSource.HEADER_COMPLETED).filter { it in sections }
        return ordered.map { id -> Group(id, byId[id]?.name, sections.getValue(id).values.toList()) }
    }
}
