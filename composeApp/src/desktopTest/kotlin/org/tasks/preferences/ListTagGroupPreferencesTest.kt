package org.tasks.preferences

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.tasks.InMemoryDataStore

class ListTagGroupPreferencesTest {
    private val store = TasksPreferences(InMemoryDataStore())
    private val global = mock<QueryPreferences>()

    @Test
    fun emptyGroupsAreIndependentEvenWithGlobalSorting() {
        val global = DefaultQueryPreferences()
        val groceries = global.forFilter(store, "groceries", perListSort = false)
        val work = global.forFilter(store, "work", perListSort = false)

        groceries.showEmptyTagGroups = true
        groceries.emptyTagGroupSelection = setOf("fresh")

        assertFalse(work.showEmptyTagGroups)
        assertNull(work.emptyTagGroupSelection)
        assertTrue(groceries.showEmptyTagGroups)
        assertEquals(setOf("fresh"), groceries.emptyTagGroupSelection)

        work.showEmptyTagGroups = true
        work.emptyTagGroupSelection = emptySet()
        assertEquals(emptySet<String>(), work.emptyTagGroupSelection)
        assertEquals(setOf("fresh"), groceries.emptyTagGroupSelection)

        // Switching to per-list sorting must not reset the independent visibility choice.
        val reopened = global.forFilter(store, "groceries", perListSort = true)
        assertTrue(reopened.showEmptyTagGroups)
        assertEquals(setOf("fresh"), reopened.emptyTagGroupSelection)
    }

    @Test
    fun existingGlobalChoicesAreDefaultsAndCanBeOverridden() {
        whenever(global.showEmptyTagGroups).thenReturn(true)
        whenever(global.emptyTagGroupSelection).thenReturn(setOf("old"))

        val groceries = global.forFilter(store, "groceries", perListSort = false)
        val work = global.forFilter(store, "work", perListSort = false)
        assertTrue(groceries.showEmptyTagGroups)
        assertEquals(setOf("old"), groceries.emptyTagGroupSelection)

        groceries.showEmptyTagGroups = false
        groceries.emptyTagGroupSelection = null

        assertFalse(groceries.showEmptyTagGroups)
        assertNull(groceries.emptyTagGroupSelection)
        assertTrue(work.showEmptyTagGroups)
        assertEquals(setOf("old"), work.emptyTagGroupSelection)
    }
}
