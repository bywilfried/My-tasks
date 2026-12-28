package org.tasks.ui.editviewmodel

import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.tasks.data.entity.Task
import org.tasks.makers.TaskMaker.newTask

@HiltAndroidTest
class TaskEditViewModelTest : BaseTaskEditViewModelTest() {
    @Test
    fun noChangesForNewTask() {
        setup(newTask())

        assertFalse(viewModel.hasChanges())
    }

    @Test
    fun dontSaveTaskWithoutChanges() = runBlocking {
        setup(newTask())

        assertFalse(save())

        assertTrue(taskDao.getAll().isEmpty())
    }

    @Test
    fun openingNewSubtaskSavesParentAndKeepsChildLinked() = runBlocking {
        val parent = newTask()
        setup(parent)
        viewModel.setTitle("Parent draft")
        val child = Task(title = "Child draft")
        viewModel.setSubtasks(listOf(child))

        val opened = withContext(Dispatchers.Main) { viewModel.saveNewSubtaskForEditing(child) }!!

        assertTrue(opened.id > 0)
        assertEquals(parent.id, opened.parent)
        assertEquals("Parent draft", taskDao.fetch(parent.id)?.title)
        assertEquals("Child draft", opened.title)
        assertEquals(2, taskDao.getAll().size)
        assertNull(withContext(Dispatchers.Main) { viewModel.saveNewSubtaskForEditing(child) })
        assertEquals(2, taskDao.getAll().size)
    }

    @Test
    fun blankSubtaskDoesNotSaveParent() = runBlocking {
        setup(newTask())
        val child = Task(title = " ")
        viewModel.setSubtasks(listOf(child))
        assertNull(withContext(Dispatchers.Main) { viewModel.saveNewSubtaskForEditing(child) })
        assertTrue(taskDao.getAll().isEmpty())
    }

    @Test
    fun dontSaveTaskTwice() = runBlocking {
        setup(newTask())

        viewModel.setPriority(Task.Priority.HIGH)

        assertTrue(save())

        assertFalse(viewModel.save())
    }
}