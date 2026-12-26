package com.todoroo.astrid.activity

import android.content.Intent
import com.todoroo.astrid.service.TaskCreator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoMoreInteractions
import org.mockito.kotlin.whenever
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.tasks.data.entity.Task
import org.tasks.filters.CaldavFilter
import org.tasks.filters.Filter
import org.tasks.preferences.DefaultFilterProvider

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainIntentsTest {
    private val defaultFilterProvider = mock<DefaultFilterProvider>()
    private val taskCreator = mock<TaskCreator>()
    private val intents = MainIntents(defaultFilterProvider, taskCreator, mock())

    @Test
    fun openingATaskConsumesIt() = runTest {
        val task = Task(id = 42L)
        val intent = Intent().putExtra(MainActivity.OPEN_TASK, task)

        assertEquals(42L, intents.task(intent, null)?.id)
        assertNull(intents.task(intent, null))
    }

    @Test
    fun aRelaunchFromRecentsOpensNoTask() = runTest {
        val intent = Intent()
            .putExtra(MainActivity.OPEN_TASK, Task(id = 42L))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)

        assertNull(intents.task(intent, null))
    }

    @Test
    fun creatingFromATagGroupKeepsTheFilterAndConsumesTheExtras() = runTest {
        val filter = mock<Filter>()
        val task = Task(id = 43L)
        whenever(taskCreator.createInTagGroup(filter, 12L)).thenReturn(task)
        val intent = Intent()
            .putExtra(MainActivity.CREATE_TASK, true)
            .putExtra(MainActivity.CREATE_SOURCE, "widget")
            .putExtra(MainActivity.CREATE_TAG_GROUP, 12L)

        assertEquals(43L, intents.task(intent, filter)?.id)
        assertFalse(intent.hasExtra(MainActivity.CREATE_TASK))
        assertFalse(intent.hasExtra(MainActivity.CREATE_SOURCE))
        assertFalse(intent.hasExtra(MainActivity.CREATE_TAG_GROUP))
        assertNull(intents.task(intent, filter))
        verify(taskCreator).createInTagGroup(filter, 12L)
    }

    @Test
    fun creatingInTheUntaggedGroupUsesTheDefaultListWhenNoFilterWasProvided() = runTest {
        val filter = mock<CaldavFilter>()
        whenever(defaultFilterProvider.getDefaultList()).thenReturn(filter)
        whenever(taskCreator.createInTagGroup(filter, 0L)).thenReturn(Task(id = 44L))
        val intent = Intent()
            .putExtra(MainActivity.CREATE_TASK, true)
            .putExtra(MainActivity.CREATE_TAG_GROUP, 0L)

        assertEquals(44L, intents.task(intent, null)?.id)
        assertFalse(intent.hasExtra(MainActivity.CREATE_TAG_GROUP))
        verify(taskCreator).createInTagGroup(filter, 0L)
    }

    @Test
    fun ordinaryCreationStillUsesTheCurrentFilter() = runTest {
        val filter = mock<Filter>()
        whenever(taskCreator.createWithValues(filter, "")).thenReturn(Task(id = 45L))
        val intent = Intent().putExtra(MainActivity.CREATE_TASK, true)

        assertEquals(45L, intents.task(intent, filter)?.id)
        verify(taskCreator).createWithValues(filter, "")
        assertNull(intents.task(intent, filter))
    }

    @Test
    fun anUnavailableTagGroupDoesNotCreateAnOrdinaryTask() = runTest {
        val filter = mock<Filter>()
        whenever(taskCreator.createInTagGroup(filter, 99L)).thenReturn(null)
        val intent = Intent()
            .putExtra(MainActivity.CREATE_TASK, true)
            .putExtra(MainActivity.CREATE_TAG_GROUP, 99L)

        assertNull(intents.task(intent, filter))
        assertFalse(intent.hasExtra(MainActivity.CREATE_TAG_GROUP))
        verify(taskCreator).createInTagGroup(filter, 99L)
        verifyNoMoreInteractions(taskCreator)
    }

    @Test
    fun addAccountIsConsumed() {
        val intent = Intent().putExtra(MainActivity.OPEN_ADD_ACCOUNT, true)

        assertTrue(intents.addAccount(intent))
        assertFalse(intents.addAccount(intent))
    }
}
