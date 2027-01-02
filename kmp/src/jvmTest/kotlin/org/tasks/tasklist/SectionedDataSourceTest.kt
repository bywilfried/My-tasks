package org.tasks.tasklist

import com.todoroo.astrid.core.SortHelper
import org.junit.Assert.assertEquals
import org.junit.Test
import org.tasks.data.TaskContainer
import org.tasks.data.entity.Task
import org.tasks.tasklist.SectionedDataSource.Companion.HEADER_COMPLETED
import org.tasks.time.DateTimeUtils2.currentTimeMillis
import org.tasks.time.startOfDay

class SectionedDataSourceTest {
    private val today = currentTimeMillis().startOfDay()
    private val tomorrow = today + 86_400_000L
    private val dayAfter = today + 2 * 86_400_000L

    private fun task(title: String, completed: Boolean = false, group: Long = today) =
        TaskContainer(
            task = Task(id = title.hashCode().toLong(), title = title),
            parentComplete = completed,
            sortGroup = group,
        )

    private fun dataSource(
        vararg tasks: TaskContainer,
        collapsed: Set<Long> = emptySet(),
    ) = SectionedDataSource(
        tasks = tasks.toList(),
        disableHeaders = false,
        groupMode = SortHelper.SORT_DUE,
        collapsed = collapsed,
        completedAtBottom = true,
    )

    private fun SectionedDataSource.render(): List<String> = (0 until size).map {
        if (isHeader(it)) {
            if (getHeaderValue(it) == HEADER_COMPLETED) "completed" else "group"
        } else {
            getItem(it).title!!
        }
    }

    @Test
    fun completedSubtaskMovesWithItsDescendantsAndKeepsParentReference() {
        val root = TaskContainer(Task(id = 1, title = "Parent", isCollapsed = true), sortGroup = today)
        val child = TaskContainer(Task(id = 2, parent = 1, title = "Child", completionDate = 100L), indent = 1, sortGroup = today, completionRank = 2)
        val grandchild = TaskContainer(Task(id = 3, parent = 2, title = "Grandchild", completionDate = 100L), indent = 2, sortGroup = today)
        val other = TaskContainer(Task(id = 4, title = "Other", completionDate = 200L), parentComplete = true, completionRank = 1)
        val hidden = TaskContainer(Task(id = 5, parent = 1, title = "Hidden"), indent = 1, sortGroup = today)
        for (group in listOf(SortHelper.GROUP_NONE, SortHelper.SORT_DUE)) {
            val source = SectionedDataSource(
                tasks = listOf(root, child, grandchild, hidden, other),
                groupMode = group,
                showCompletedSection = true,
                completedSubtasksInSection = true,
            )
            val fields = (0 until source.size).filterNot { source.isHeader(it) }
            assertEquals(listOf(1L, 4L, 2L, 3L), fields.map { source.getItem(it).id })
            assertEquals(listOf(0, 0, 0, 1), fields.map { source.getItem(it).indent })
            assertEquals("Child · ↳ Parent", source.displayTitle(fields[2]))
            assertEquals(1L, source.getItem(fields[2]).parent)
            assertEquals(true, source.hasDetachedSubtasks)
        }
    }

    @Test
    fun selectedParentModePreservesCompletedSubtaskIndent() {
        val root = TaskContainer(Task(id = 1, title = "Parent"))
        val child = TaskContainer(Task(id = 2, parent = 1, title = "Child", completionDate = 100L), indent = 1)
        val source = SectionedDataSource(listOf(root, child), showCompletedSection = true, completedSubtasksInSection = false)
        assertEquals(2, source.size)
        assertEquals(1, source.getItem(1).indent)
        assertEquals("Child", source.displayTitle(1))
    }

    @Test
    fun collapsingCompletedTakesAwayTheWholeBlock() {
        val source = dataSource(
            task(ACTIVE),
            task(DONE, completed = true),
            task(DONE_SUB, completed = true, group = tomorrow),
            collapsed = setOf(HEADER_COMPLETED),
        )

        assertEquals(
            listOf("group", ACTIVE, "completed"),
            source.render(),
        )
    }

    @Test
    fun theCompletedSectionCoversItsHeaderAndItsRows() {
        val source = dataSource(task(ACTIVE), task(DONE, completed = true))

        assertEquals(listOf("group", ACTIVE, "completed", DONE), source.render())
    }

    @Test
    fun thereIsNoCompletedSectionWhenCompletedSortInPlace() {
        val source = SectionedDataSource(
            tasks = listOf(task(ACTIVE), task(DONE, completed = true)),
            disableHeaders = false,
            groupMode = SortHelper.SORT_DUE,
            completedAtBottom = false,
        )

        assertEquals(listOf("group", ACTIVE, DONE), source.render())
    }

    @Test
    fun sectionValuesStayInPositionOrderAfterMovingASection() {
        val source = dataSource(
            task(ACTIVE, group = today),
            task(DONE, group = tomorrow),
            task(DONE_SUB, group = dayAfter),
        )
        assertEquals(listOf(today, tomorrow, dayAfter), source.getSectionValues())

        source.moveSection(2, -1)

        assertEquals(listOf(today, tomorrow, dayAfter), source.getSectionValues())
    }

    @Test
    fun rowsStayAddressableAfterMovingASection() {
        val source = dataSource(
            task(ACTIVE, group = today),
            task(DONE, group = tomorrow),
            task(DONE_SUB, group = dayAfter),
        )

        source.moveSection(2, -1)

        assertEquals(
            listOf(ACTIVE, DONE, DONE_SUB),
            (0 until source.size).filterNot { source.isHeader(it) }.map { source.getItem(it).title },
        )
    }

    @Test
    fun completedSectionWorksWithoutGroupingAndInManualSort() {
        for (manual in listOf(false, true)) {
            val tasks = listOf(task(ACTIVE), task(DONE, completed = true), task(DONE_SUB, completed = true))
            fun section(collapsed: Set<Long>) = SectionedDataSource(
                tasks = tasks,
                disableHeaders = manual,
                groupMode = SortHelper.GROUP_NONE,
                collapsed = collapsed,
                showCompletedSection = true,
            )
            assertEquals(listOf(ACTIVE, "completed", DONE, DONE_SUB), section(emptySet()).render())
            assertEquals(listOf(ACTIVE, "completed"), section(setOf(HEADER_COMPLETED)).render())
            assertEquals(listOf(HEADER_COMPLETED), section(emptySet()).getSectionValues())
        }
    }

    @Test
    fun completedSectionCanBeHiddenInAllOrdinaryGroupModes() {
        for (mode in listOf(
            SortHelper.SORT_DUE, SortHelper.SORT_START, SortHelper.SORT_IMPORTANCE,
            SortHelper.SORT_LIST, SortHelper.SORT_CREATED, SortHelper.SORT_MODIFIED,
        )) {
            val input = listOf(task(ACTIVE), task(DONE, completed = true))
            val visible = SectionedDataSource(
                tasks = input, groupMode = mode, showCompletedSection = true,
            )
            assertEquals(listOf("group", ACTIVE, "completed", DONE), visible.render())
            val flat = SectionedDataSource(
                tasks = input, groupMode = mode,
                collapsed = setOf(HEADER_COMPLETED), showCompletedSection = false,
            )
            assertEquals(listOf("group", ACTIVE, DONE), flat.render())
            assertEquals(HEADER_COMPLETED, flat.getNearestHeader(flat.size - 1))
        }
    }

    @Test
    fun collapsedLastRegularGroupCannotSwallowFlatCompletedRows() {
        val input = listOf(task(ACTIVE), task(DONE, completed = true))
        val source = SectionedDataSource(
            tasks = input, groupMode = SortHelper.SORT_DUE,
            collapsed = setOf(today, HEADER_COMPLETED), showCompletedSection = false,
        )
        assertEquals(listOf("group", DONE), source.render())
    }

    @Test
    fun emptyCompletedSectionDoesNotAppearAndAllCompletedTasksRemainAccessible() {
        val active = SectionedDataSource(
            tasks = listOf(task(ACTIVE)), showCompletedSection = true,
        )
        assertEquals(listOf(ACTIVE), active.render())
        val finished = SectionedDataSource(
            tasks = listOf(task(DONE, completed = true), task(DONE_SUB, completed = true)),
            showCompletedSection = true, collapsed = setOf(HEADER_COMPLETED),
        )
        assertEquals(listOf("completed"), finished.render())
        val flat = SectionedDataSource(
            tasks = listOf(task(DONE, completed = true)),
            showCompletedSection = false, collapsed = setOf(HEADER_COMPLETED),
        )
        assertEquals(listOf(DONE), flat.render())
    }

    @Test
    fun noGroupingWithMoveToBottomDisabledLeavesTheOrderAlone() {
        val source = SectionedDataSource(
            tasks = listOf(task(DONE, completed = true), task(ACTIVE)),
            completedAtBottom = false, showCompletedSection = true,
        )
        assertEquals(listOf(DONE, ACTIVE), source.render())
    }

    companion object {
        private const val ACTIVE = "active"
        private const val DONE = "done"
        private const val DONE_SUB = "done-sub"
    }
}
