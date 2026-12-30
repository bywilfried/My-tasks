package org.tasks.service

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.mock
import org.tasks.DatabaseTest
import org.tasks.data.TaskSaver
import org.tasks.data.entity.Task

class TaskCompleterTest : DatabaseTest() {
    private val taskDao = db.taskDao()

    private val taskSaver = TaskSaver(
        taskDao = taskDao,
        refreshBroadcaster = mock(),
        notifier = mock(),
        locationService = mock(),
        timerPlugin = mock(),
        backgroundWork = mock(),
        caldavDao = db.caldavDao(),
    )

    private val completer = TaskCompleter(
        taskDao = taskDao,
        taskSaver = taskSaver,
        notifier = mock(),
        refreshBroadcaster = mock(),
        repeatTaskHelper = mock(),
        caldavDao = db.caldavDao(),
        calendarHelper = mock(),
        completionDao = db.completionDao(),
        soundPlayer = mock(),
    )

    private suspend fun newTask(title: String, parent: Long = 0, completedAt: Long = 0): Task {
        val task = Task(title = title, parent = parent, completionDate = completedAt)
        taskDao.createNew(task)
        return task
    }

    private suspend fun completionOf(task: Task): Long = taskDao.fetch(task.id)!!.completionDate

    @Test
    fun completingATaskCarriesDownIntoEverythingInsideIt() = runBlocking {
        val a = newTask("a")
        val b = newTask("b", parent = a.id)
        val c = newTask("c", parent = b.id)

        completer.setComplete(a, true)

        val stamp = completionOf(a)
        assertTrue(stamp > 0)
        assertEquals(stamp, completionOf(b))
        assertEquals(stamp, completionOf(c))
    }

    @Test
    fun completingLeavesWhatWasAlreadyFinishedWithItsOwnDate() = runBlocking {
        val a = newTask("a")
        val done = newTask("done", parent = a.id, completedAt = EARLIER)

        completer.setComplete(a, true)

        assertEquals(EARLIER, completionOf(done))
    }

    @Test
    fun unCompletingUndoesTheWholeSubtreeItsOwnCompletionFinished() = runBlocking {
        val a = newTask("a")
        val b = newTask("b", parent = a.id)
        val c = newTask("c", parent = b.id)
        completer.setComplete(a, true)

        completer.setComplete(taskDao.fetch(a.id)!!, false)

        assertFalse(taskDao.fetch(a.id)!!.isCompleted)
        assertFalse(taskDao.fetch(b.id)!!.isCompleted)
        assertFalse(taskDao.fetch(c.id)!!.isCompleted)
    }

    @Test
    fun unCompletingAParentResetsTheWholeChecklist() = runBlocking {
        val a = newTask("a")
        val cascaded = newTask("cascaded", parent = a.id)
        val ownAccount = newTask("ownAccount", parent = a.id, completedAt = EARLIER)
        completer.setComplete(a, true)

        completer.setComplete(taskDao.fetch(a.id)!!, false)

        assertFalse(taskDao.fetch(a.id)!!.isCompleted)
        assertFalse(taskDao.fetch(cascaded.id)!!.isCompleted)
        assertFalse(taskDao.fetch(ownAccount.id)!!.isCompleted)
    }

    @Test
    fun unCompletingReachesPastADescendantFinishedOnItsOwnAccount() = runBlocking {
        val a = newTask("a")
        val skipped = newTask("skipped", parent = a.id, completedAt = EARLIER)
        val underneath = newTask("underneath", parent = skipped.id)
        completer.setComplete(a, true)

        completer.setComplete(taskDao.fetch(a.id)!!, false)

        assertFalse(taskDao.fetch(skipped.id)!!.isCompleted)
        assertFalse(taskDao.fetch(underneath.id)!!.isCompleted)
    }

    @Test
    fun unCompletingSomethingInsideReopensEverythingAboveIt() = runBlocking {
        val a = newTask("a")
        val b = newTask("b", parent = a.id)
        val c = newTask("c", parent = b.id)
        completer.setComplete(a, true)

        completer.setComplete(taskDao.fetch(c.id)!!, false)

        assertFalse(taskDao.fetch(c.id)!!.isCompleted)
        assertFalse(taskDao.fetch(b.id)!!.isCompleted)
        assertFalse(taskDao.fetch(a.id)!!.isCompleted)
    }

    @Test
    fun unCompletingLeavesTasksOutsideTheSubtreeAlone() = runBlocking {
        val a = newTask("a")
        val b = newTask("b", parent = a.id)
        val elsewhere = newTask("elsewhere")
        completer.setComplete(a, true)
        completer.setComplete(elsewhere, true)
        val untouched = completionOf(elsewhere)

        completer.setComplete(taskDao.fetch(a.id)!!, false)

        assertFalse(taskDao.fetch(b.id)!!.isCompleted)
        assertEquals(untouched, completionOf(elsewhere))
    }

    @Test
    fun completionPromptsOnlyForDescendantsThatWouldBeChanged() = runBlocking {
        val root = newTask("root")
        val child = newTask("child", parent = root.id, completedAt = EARLIER)
        val grandchild = newTask("grandchild", parent = child.id)
        assertEquals(CompletionPrompt.COMPLETE_DESCENDANTS, completer.completionPrompt(root.id, true))
        assertEquals(null, completer.completionPrompt(grandchild.id, true))
        completer.setComplete(root, true)
        assertEquals(CompletionPrompt.REOPEN_DESCENDANTS, completer.completionPrompt(root.id, false))
        assertEquals(null, completer.completionPrompt(grandchild.id, false))
    }

    @Test
    fun reopenOnlyTaskPreservesAllDescendants() = runBlocking {
        val root = newTask("root")
        val child = newTask("child", parent = root.id)
        val grandchild = newTask("grandchild", parent = child.id)
        completer.setComplete(root, true)
        val stamp = completionOf(root)

        completer.setInteractiveComplete(root.id, false, ReopenMode.ONLY_TASK)

        assertEquals(0L, completionOf(root))
        assertEquals(stamp, completionOf(child))
        assertEquals(stamp, completionOf(grandchild))
    }

    @Test
    fun restorePreviousReopensOnlyDescendantsCompletedWithParent() = runBlocking {
        val root = newTask("root")
        val earlier = newTask("earlier", parent = root.id, completedAt = EARLIER)
        val earlierNested = newTask("earlierNested", parent = earlier.id, completedAt = EARLIER)
        val child = newTask("child", parent = root.id)
        val grandchild = newTask("grandchild", parent = child.id)
        completer.setComplete(root, true, includeChildren = true, completedAt = EARLIER + 1000)

        completer.setInteractiveComplete(root.id, false, ReopenMode.RESTORE_PREVIOUS)

        assertEquals(0L, completionOf(root))
        assertEquals(0L, completionOf(child))
        assertEquals(0L, completionOf(grandchild))
        assertEquals(EARLIER, completionOf(earlier))
        assertEquals(EARLIER, completionOf(earlierNested))
    }

    @Test
    fun explicitReopenAllResetsPreviouslyCompletedDescendants() = runBlocking {
        val root = newTask("root")
        val earlier = newTask("earlier", parent = root.id, completedAt = EARLIER)
        completer.setComplete(root, true)

        completer.setInteractiveComplete(root.id, false, ReopenMode.ALL_SUBTASKS)

        assertEquals(0L, completionOf(root))
        assertEquals(0L, completionOf(earlier))
    }

    @Test
    fun reopeningChildDoesNotReopenItsSiblings() = runBlocking {
        val root = newTask("root")
        val child = newTask("child", parent = root.id)
        val sibling = newTask("sibling", parent = root.id)
        completer.setComplete(root, true)
        val stamp = completionOf(root)

        completer.setInteractiveComplete(child.id, false, ReopenMode.ONLY_TASK)

        assertEquals(0L, completionOf(root))
        assertEquals(0L, completionOf(child))
        assertEquals(stamp, completionOf(sibling))
    }

    companion object {
        private const val EARLIER = 1_700_000_000_000L
    }
}
