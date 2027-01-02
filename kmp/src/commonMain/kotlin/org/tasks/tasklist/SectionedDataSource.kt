package org.tasks.tasklist

import com.todoroo.astrid.core.SortHelper
import org.tasks.data.TaskContainer
import org.tasks.time.DateTimeUtils2.currentTimeMillis
import org.tasks.time.startOfDay

class SectionedDataSource(
    tasks: List<TaskContainer> = emptyList(),
    disableHeaders: Boolean = false,
    val groupMode: Int = SortHelper.GROUP_NONE,
    val subtaskMode: Int = SortHelper.SORT_MANUAL,
    private val collapsed: Set<Long> = emptySet(),
    private val completedAtBottom: Boolean = true,
    private val tags: List<org.tasks.data.entity.TagData> = emptyList(),
    private val groupAscending: Boolean = true,
    private val showEmptyTagGroups: Boolean = false,
    private val emptyTagGroupSelection: Set<String>? = null,
    private val showCompletedSection: Boolean = !disableHeaders && groupMode != SortHelper.GROUP_NONE,
    private val completedSubtasksInSection: Boolean = SortHelper.isTagGroup(groupMode),
): List<UiItem> {
    private val detachedParentTitles = mutableMapOf<Long, String>()
    var hasDetachedSubtasks: Boolean = false
        private set
    private val tasks = if (completedAtBottom && showCompletedSection && completedSubtasksInSection &&
        (disableHeaders || !SortHelper.isTagGroup(groupMode))
    ) {
        projectCompletedSubtasks(tasks).toMutableList()
    } else {
        tasks.toMutableList()
    }

    private val tagParentTitles = mutableMapOf<Pair<Long, Long>, String>()
    // A flat completed tail is deliberately not part of the preceding group.
    // Keep its virtual group identity for tag references and drag/drop.
    private var unsectionedCompletedStart: Int? = null
    private var completedSectionStart: Int? = null
    private val sections = if (disableHeaders || groupMode == SortHelper.GROUP_NONE) {
        getCompletedOnlySections()
    } else if (SortHelper.isTagGroup(groupMode)) {
        getTagSections()
    } else {
        getSections()
    }

    fun getItem(position: Int): TaskContainer = tasks[sectionedPositionToPosition(position)]

    fun rowKey(position: Int): String = if (isHeader(position)) {
        "header_${getHeaderValue(position)}"
    } else if (SortHelper.isTagGroup(groupMode)) {
        "task_${getNearestHeader(position)}_${getItem(position).id}"
    } else {
        getItem(position).id.toString()
    }

    fun groupTagUuid(position: Int): String? {
        if (!SortHelper.isTagGroup(groupMode) || !groupsEnabled) return null
        val header = getNearestHeader(position)
        return tags.firstOrNull { it.id == header }?.remoteId
    }

    fun displayTitle(position: Int): String? {
        val task = getItem(position)
        val parent = detachedParentTitles[task.id] ?: if (SortHelper.isTagGroup(groupMode)) {
            tagParentTitles[getNearestHeader(position) to task.id]
        } else null
        return if (parent == null) task.title else "${task.title.orEmpty()} · ↳ $parent"
    }

    fun getHeaderValue(position: Int): Long = getSection(position).value

    val groupsEnabled: Boolean
        get() = sections.isNotEmpty()

    fun isHeader(position: Int) = sections[position] != null

    fun isInCompletedSection(position: Int): Boolean =
        completedSectionStart?.let { position >= it } ?: false

    private fun sectionedPositionToPosition(sectionedPosition: Int): Int {
        if (isHeader(sectionedPosition)) {
            return getSection(sectionedPosition).firstPosition
        }

        return sectionedPosition - sections.count { (_, section) ->
            section.sectionedPosition <= sectionedPosition
        }
    }

    val taskCount: Int
        get() = tasks.size

    override val size: Int
        get() = tasks.size + sections.size

    override fun get(index: Int) =
        sections[index]
            ?.let { UiItem.Header(it.value, it.collapsed) }
            ?: UiItem.Task(getItem(index))

    override fun isEmpty() = size == 0

    override fun iterator(): Iterator<UiItem> {
        return object : Iterator<UiItem> {
            private var index = 0
            override fun hasNext() = index < size
            override fun next(): UiItem = get(index++)
        }
    }

    override fun listIterator(): ListIterator<UiItem> {
        TODO("Not yet implemented")
    }

    override fun listIterator(index: Int): ListIterator<UiItem> {
        TODO("Not yet implemented")
    }

    override fun subList(fromIndex: Int, toIndex: Int): List<UiItem> {
        return iterator().asSequence().drop(fromIndex).take(toIndex - fromIndex).toList()
    }

    override fun lastIndexOf(element: UiItem): Int {
        TODO("Not yet implemented")
    }

    override fun indexOf(element: UiItem): Int {
        TODO("Not yet implemented")
    }

    override fun containsAll(elements: Collection<UiItem>): Boolean {
        TODO("Not yet implemented")
    }

    override fun contains(element: UiItem): Boolean {
        TODO("Not yet implemented")
    }

    fun getSection(position: Int): AdapterSection = sections[position]!!

    fun add(position: Int, task: TaskContainer) = tasks.add(sectionedPositionToPosition(position), task)

    fun removeAt(position: Int): TaskContainer = tasks.removeAt(sectionedPositionToPosition(position))

    private fun getTagSections(): MutableMap<Int, AdapterSection> {
        val groups = TagGrouping.group(tasks, tags, groupMode, groupAscending, completedAtBottom, showEmptyTagGroups, emptyTagGroupSelection, completedSubtasksInSection)
        val tagColors = tags.associate { it.id to it.color }
        tasks.clear()
        val headers = mutableListOf<AdapterSection>()
        for (group in groups) {
            if (group.id == HEADER_COMPLETED) completedSectionStart = tasks.size + headers.size
            val flatCompleted = group.id == HEADER_COMPLETED && !showCompletedSection
            val isCollapsed = !flatCompleted && group.id in collapsed
            if (flatCompleted) {
                unsectionedCompletedStart = tasks.size + headers.size
            } else {
                headers += AdapterSection(tasks.size, group.id, 0, isCollapsed, group.title, tagColors[group.id]?.takeIf { it != 0 })
            }
            if (!isCollapsed) {
                group.rows.forEach { row ->
                    tasks.add(row.task)
                    row.parentTitle?.let { tagParentTitles[group.id to row.task.id] = it }
                }
            }
        }
        return setSections(headers)
    }

    /**
     * The extraction is presentation-only. Keep completed branches together,
     * retain real parent IDs and suppress rows under collapsed ancestors.
     * The caller requests the full hierarchy, including collapsed parents.
     */
    private fun projectCompletedSubtasks(input: List<TaskContainer>): List<TaskContainer> {
        val active = mutableListOf<TaskContainer>()
        val completed = mutableListOf<MutableList<TaskContainer>>()
        val ancestors = mutableListOf<TaskContainer>()
        val byId = input.associateBy { it.id }
        var completedBranch: MutableList<TaskContainer>? = null
        for (task in input) {
            while (ancestors.isNotEmpty() && ancestors.last().indent >= task.indent) {
                ancestors.removeAt(ancestors.lastIndex)
            }
            val inCompleted = task.isCompleted || task.parentComplete
            if (inCompleted) {
                val completedAncestors = ancestors.takeLastWhile { it.isCompleted || it.parentComplete }
                if (completedAncestors.isEmpty()) {
                    completedBranch = mutableListOf<TaskContainer>().also { completed.add(it) }
                    if (task.indent > 0) {
                        hasDetachedSubtasks = true
                        byId[task.parent]?.title?.let { detachedParentTitles[task.id] = it }
                    }
                }
                if (completedAncestors.none { it.isCollapsed }) {
                    val rootIndent = completedAncestors.firstOrNull()?.indent ?: task.indent
                    completedBranch?.add(task.copy(parentComplete = true, indent = task.indent - rootIndent))
                }
            } else if (ancestors.none { it.isCollapsed }) {
                active.add(task.copy(
                    indent = ancestors.count { !it.isCompleted && !it.parentComplete },
                    children = task.uncompletedChildren,
                ))
            }
            ancestors.add(task)
        }
        return active + completed.sortedBy { it.firstOrNull()?.completionRank ?: Long.MAX_VALUE }.flatten()
    }

    /** Regular sorting keeps completed root hierarchies together. The
     * independent completion section only changes presentation, not tasks. */
    private fun takeCompletedTasks(): List<TaskContainer> {
        if (!completedAtBottom) return emptyList()
        val completed = tasks.filter { it.parentComplete }
        if (completed.isNotEmpty()) tasks.removeAll { it.parentComplete }
        return completed
    }

    private fun appendCompleted(
        headers: MutableList<AdapterSection>,
        completed: List<TaskContainer>,
    ) {
        if (completed.isEmpty()) return
        completedSectionStart = tasks.size + headers.size
        if (showCompletedSection) {
            val isCollapsed = HEADER_COMPLETED in collapsed
            headers.add(AdapterSection(tasks.size, HEADER_COMPLETED, 0, isCollapsed))
            if (!isCollapsed) tasks.addAll(completed)
        } else {
            unsectionedCompletedStart = tasks.size + headers.size
            tasks.addAll(completed)
        }
    }

    private fun getCompletedOnlySections(): MutableMap<Int, AdapterSection> {
        if (!completedAtBottom || !showCompletedSection) return mutableMapOf()
        val headers = mutableListOf<AdapterSection>()
        appendCompleted(headers, takeCompletedTasks())
        return setSections(headers)
    }

    private fun getSections(): MutableMap<Int, AdapterSection> {
        // Remove the completed tail before collapsing ordinary groups, otherwise
        // a collapsed final group could swallow unsectioned completed tasks.
        val completed = takeCompletedTasks()
        val sections = ArrayList<AdapterSection>()
        val startOfToday = currentTimeMillis().startOfDay()
        for (i in tasks.indices) {
            val sortGroup = tasks[i].sortGroup ?: continue
            val header = sectionHeader(sortGroup, groupMode, startOfToday)
            val isCollapsed = collapsed.contains(header)
            if (i == 0) {
                sections.add(AdapterSection(i, header, 0, isCollapsed))
            } else {
                val previous = tasks[i - 1].sortGroup ?: 0L
                when {
                    groupMode == SortHelper.SORT_LIST ||
                    groupMode == SortHelper.SORT_IMPORTANCE ->
                        if (header != previous) {
                            sections.add(AdapterSection(i, header, 0, isCollapsed))
                        }
                    groupMode == SortHelper.SORT_DUE -> {
                        val previousOverdue = previous in 1..<startOfToday
                        val currentOverdue = header == HEADER_OVERDUE
                        if (
                            ((currentOverdue != previousOverdue) ||
                                    (!currentOverdue && header != previous.startOfDay()))
                        ) {
                            sections.add(AdapterSection(i, header, 0, isCollapsed))
                        }
                    }
                    groupMode == SortHelper.SORT_START -> {
                        if (
                            previous == 0L && header != 0L ||
                            header != previous.startOfDay()
                        ) {
                            sections.add(AdapterSection(i, header, 0, isCollapsed))
                        }
                    }
                    else -> if (previous > 0 && header != previous.startOfDay()) {
                        sections.add(AdapterSection(i, header, 0, isCollapsed))
                    }
                }
            }
        }

        var adjustment = 0
        for (i in sections.indices) {
            val section = sections[i]
            section.firstPosition -= adjustment
            if (section.collapsed) {
                val next = sections.getOrNull(i + 1)?.firstPosition?.minus(adjustment) ?: tasks.size
                tasks.subList(section.firstPosition, next).clear()
                adjustment += next - section.firstPosition
            }
        }

        appendCompleted(sections, completed)
        return setSections(sections)
    }

    private fun setSections(newSections: List<AdapterSection>): MutableMap<Int, AdapterSection> {
        val sections = mutableMapOf<Int, AdapterSection>()
        newSections.forEachIndexed { index, section ->
            section.sectionedPosition = section.firstPosition + index
            sections[section.sectionedPosition] = section
        }
        return sections
    }

    fun moveSection(toPosition: Int, offset: Int) {
        val old = sections.remove(toPosition)!!
        val newSectionedPosition = old.sectionedPosition + offset
        val previousSection = if (isHeader(newSectionedPosition - 1)) sections[newSectionedPosition - 1] else null
        val newFirstPosition = previousSection?.firstPosition ?: (old.firstPosition + offset)
        val new = AdapterSection(newFirstPosition, old.value, newSectionedPosition, old.collapsed, old.header, old.tagColor)
        sections[new.sectionedPosition] = new
    }

    tailrec fun getNearestHeader(sectionedPosition: Int): Long =
        if (sectionedPosition < 0) {
            -1
        } else if (unsectionedCompletedStart?.let { sectionedPosition >= it } == true) {
            HEADER_COMPLETED
        } else if (isHeader(sectionedPosition)) {
            getHeaderValue(sectionedPosition)
        } else {
            getNearestHeader(sectionedPosition - 1)
        }

    fun getSectionValues(): List<Long> = sections.entries.sortedBy { it.key }.map { it.value.value }

    suspend fun formatHeaders(format: suspend (Long) -> String?) {
        sections.values.forEach { if (!SortHelper.isTagGroup(groupMode) || it.header == null) it.header = format(it.value) }
    }

    companion object {
        const val HEADER_OVERDUE = -1L
        const val HEADER_COMPLETED = -2L

        fun sectionHeader(sortGroup: Long, groupMode: Int, startOfToday: Long): Long = when {
            groupMode == SortHelper.SORT_LIST || groupMode == SortHelper.SORT_IMPORTANCE || sortGroup == 0L ->
                sortGroup
            groupMode == SortHelper.SORT_DUE && sortGroup < startOfToday -> HEADER_OVERDUE
            else -> sortGroup.startOfDay()
        }
    }
}