package org.tasks.preferences

import androidx.datastore.preferences.core.intPreferencesKey
import com.todoroo.astrid.core.SortHelper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.tasks.InMemoryDataStore
import org.tasks.data.entity.CaldavAccount
import org.tasks.data.entity.CaldavCalendar
import org.tasks.data.entity.Place
import org.tasks.data.entity.TagData
import org.tasks.filters.CaldavFilter
import org.tasks.filters.CustomFilter
import org.tasks.filters.MyTasksFilter
import org.tasks.filters.PlaceFilter
import org.tasks.filters.TagFilter
import org.tasks.filters.TodayFilter
import org.tasks.filters.key

class IndependentViewSortPreferencesTest {
    private val store = TasksPreferences(InMemoryDataStore())
    private val global = object : QueryPreferences by DefaultQueryPreferences() {
        override val isPerListSortEnabled = true
        override var showEmptyTagGroups = true
        override var emptyTagGroupSelection: Set<String>? = setOf("old")
    }.apply {
        groupMode = SortHelper.GROUP_TAG_HYBRID
        sortMode = SortHelper.SORT_ALPHA
        sortAscending = false
        groupAscending = false
        completedMode = SortHelper.SORT_ALPHA
        completedAscending = true
        subtaskMode = SortHelper.SORT_ALPHA
        subtaskAscending = true
        isManualSort = true
        isAstridSort = true
        showHidden = false
        showCompleted = false
        showCompletedSubtasks = false
        completedTasksAtBottom = false
    }

    private fun view(key: String) = global.forFilter(store, key)

    @Test
    fun newViewsIgnoreLegacyGlobalSortingAndVisibility() {
        assertDefaults(view("new"))
    }

    @Test
    fun allSortOptionsAreStoredOnlyForTheSelectedView() {
        val groceries = view("groceries")
        val work = view("work")
        groceries.groupMode = SortHelper.GROUP_TAG_HYBRID
        groceries.sortMode = SortHelper.SORT_ALPHA
        groceries.sortAscending = false
        groceries.groupAscending = false
        groceries.completedMode = SortHelper.SORT_ALPHA
        groceries.completedAscending = true
        groceries.subtaskMode = SortHelper.SORT_ALPHA
        groceries.subtaskAscending = true
        groceries.isManualSort = true
        groceries.isAstridSort = true
        groceries.showHidden = false
        groceries.showCompleted = false
        groceries.showCompletedSubtasks = false
        groceries.completedSubtasksInSection = false
        groceries.completedTasksAtBottom = false
        groceries.showEmptyTagGroups = true
        groceries.emptyTagGroupSelection = setOf("fresh")

        assertDefaults(work)
        assertDefaults(view("new"))
        val reopened = view("groceries")
        assertEquals(SortHelper.GROUP_TAG_HYBRID, reopened.groupMode)
        assertEquals(SortHelper.SORT_ALPHA, reopened.sortMode)
        assertFalse(reopened.sortAscending)
        assertFalse(reopened.groupAscending)
        assertEquals(SortHelper.SORT_ALPHA, reopened.completedMode)
        assertTrue(reopened.completedAscending)
        assertEquals(SortHelper.SORT_ALPHA, reopened.subtaskMode)
        assertTrue(reopened.subtaskAscending)
        assertTrue(reopened.isManualSort)
        assertTrue(reopened.isAstridSort)
        assertFalse(reopened.showHidden)
        assertFalse(reopened.showCompleted)
        assertFalse(reopened.showCompletedSubtasks)
        assertFalse(reopened.completedSubtasksInSection)
        assertFalse(reopened.completedTasksAtBottom)
        assertTrue(reopened.showEmptyTagGroups)
        assertEquals(setOf("fresh"), reopened.emptyTagGroupSelection)

        work.showCompleted = false
        groceries.showCompleted = true
        groceries.groupMode = SortHelper.GROUP_NONE
        groceries.showEmptyTagGroups = false
        assertTrue(view("groceries").showCompleted)
        assertFalse(view("work").showCompleted)
        assertFalse(global.showCompleted)
        assertEquals(SortHelper.GROUP_TAG_HYBRID, global.groupMode)
        assertTrue(global.showEmptyTagGroups)
    }

    @Test
    fun existingPerViewKeysSurviveAndDeletingOneViewDoesNotAffectOthers() = runBlocking {
        store.set(intPreferencesKey("filter_sort_custom_7_group_mode"), SortHelper.SORT_IMPORTANCE)
        val work = view("custom_7")
        val groceries = view("custom_8")
        groceries.groupMode = SortHelper.GROUP_TAG_HYBRID
        assertEquals(SortHelper.SORT_IMPORTANCE, work.groupMode)
        assertEquals(SortHelper.SORT_DUE, work.sortMode)
        with(FilterPreferences) { store.delete("custom_7") }
        assertDefaults(view("custom_7"))
        assertEquals(SortHelper.GROUP_TAG_HYBRID, view("custom_8").groupMode)
    }

    @Test
    fun distinctViewTypesAndAccountsKeepSeparateKeysEvenWithTheSameTitle() {
        val accountA = CaldavAccount(uuid = "a")
        val accountB = CaldavAccount(uuid = "b")
        val calendar = CaldavCalendar(account = "a", uuid = "same", name = "Courses")
        val groceries = CaldavFilter(calendar, accountA)
        val renamed = CaldavFilter(calendar.copy(name = "Renamed"), accountA)
        val views = listOf(
            CaldavFilter(calendar.copy(account = "b"), accountB),
            CaldavFilter(calendar.copy(uuid = "other"), accountA),
            TagFilter(TagData(remoteId = "same", name = "Courses")),
            PlaceFilter(Place(uid = "same", name = "Courses")),
            CustomFilter(org.tasks.data.entity.Filter(id = 1, title = "Courses")),
            MyTasksFilter("Mes tâches"),
            TodayFilter("Aujourd’hui"),
        )
        view(groceries.key()).groupMode = SortHelper.GROUP_TAG_HYBRID
        assertEquals(SortHelper.GROUP_TAG_HYBRID, view(renamed.key()).groupMode)
        views.forEach { assertDefaults(view(it.key())) }
    }

    @Test
    fun collapsibleCompletedSectionIsRememberedPerView() {
        view("groceries").showCompletedSection = false
        assertFalse(view("groceries").showCompletedSection)
        assertTrue(view("work").showCompletedSection)
    }

    private fun assertDefaults(prefs: QueryPreferences) {
        assertEquals(SortHelper.GROUP_NONE, prefs.groupMode)
        assertEquals(SortHelper.SORT_DUE, prefs.sortMode)
        assertTrue(prefs.sortAscending)
        assertTrue(prefs.groupAscending)
        assertEquals(SortHelper.SORT_COMPLETED, prefs.completedMode)
        assertFalse(prefs.completedAscending)
        assertEquals(SortHelper.SORT_MANUAL, prefs.subtaskMode)
        assertFalse(prefs.subtaskAscending)
        assertFalse(prefs.isManualSort)
        assertFalse(prefs.isAstridSort)
        assertTrue(prefs.showHidden)
        assertTrue(prefs.showCompleted)
        assertTrue(prefs.showCompletedSubtasks)
        assertTrue(prefs.completedSubtasksInSection)
        assertTrue(prefs.completedTasksAtBottom)
        assertFalse(prefs.showEmptyTagGroups)
        assertNull(prefs.emptyTagGroupSelection)
    }
}
