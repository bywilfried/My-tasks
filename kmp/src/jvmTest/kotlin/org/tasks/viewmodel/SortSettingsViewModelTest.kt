package org.tasks.viewmodel

import com.todoroo.astrid.core.SortHelper
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.mock
import org.tasks.analytics.AnalyticsEvents
import org.tasks.analytics.Reporting
import org.tasks.preferences.DefaultQueryPreferences
import org.tasks.preferences.TasksPreferences

class SortSettingsViewModelTest {
    private val events = mutableListOf<Pair<String, Map<String, Any>>>()
    private val reporting = object : Reporting {
        override val tasksPreferences: TasksPreferences get() = throw UnsupportedOperationException()
        override val analyticsEnabled = true
        override fun logEvent(event: String, vararg params: Pair<String, Any>) {
            events.add(event to params.toMap())
        }
        override fun addTask(source: String) = Unit
        override fun completeTask(source: String) = Unit
        override fun setSku(sku: String?) = Unit
        override fun reportException(t: Throwable, fatal: Boolean) = Unit
    }

    private fun viewModel(source: String? = null) = SortSettingsViewModel(
        preferences = DefaultQueryPreferences(),
        reporting = reporting,
        refreshBroadcaster = mock(),
        source = source,
    )

    @Test
    fun completedSubtaskModeActivatesRequiredSectionAndRespectsHidden() {
        val preferences = DefaultQueryPreferences().apply { showCompletedSubtasks = false }
        val vm = SortSettingsViewModel(preferences, reporting, mock())
        assertEquals(false, vm.state.value.showCompletedSubtasks)
        vm.setCompletedAtBottom(false)
        vm.setCompletedSubtasks(SortSettingsViewModel.CompletedSubtasks.IN_COMPLETED)
        assertEquals(true, vm.state.value.completedSubtasksInSection)
        assertEquals(true, vm.state.value.showCompletedSection)
        assertEquals(true, vm.state.value.completedAtBottom)
        vm.setShowCompletedSection(false)
        assertEquals(false, vm.state.value.completedSubtasksInSection)
        assertEquals(true, vm.state.value.showCompletedSubtasks)
        vm.setCompletedSubtasks(SortSettingsViewModel.CompletedSubtasks.HIDDEN)
        assertEquals(false, preferences.showCompletedSubtasks)
        assertEquals(false, preferences.completedSubtasksInSection)
    }

    @Test
    fun sortChangesFromTheBoardIncludeTheSource() {
        viewModel(source = AnalyticsEvents.SOURCE_BOARD).setSortMode(SortHelper.SORT_DUE)

        assertEquals(
            listOf(
                AnalyticsEvents.SORT_CHANGE to mapOf<String, Any>(
                    AnalyticsEvents.PARAM_TYPE to "sort",
                    "value" to "due",
                    AnalyticsEvents.PARAM_SOURCE to AnalyticsEvents.SOURCE_BOARD,
                ),
            ),
            events,
        )
    }

    @Test
    fun sortChangesWithoutASourceOmitIt() {
        viewModel().setSortMode(SortHelper.SORT_DUE)

        assertEquals(
            listOf(
                AnalyticsEvents.SORT_CHANGE to mapOf<String, Any>(
                    AnalyticsEvents.PARAM_TYPE to "sort",
                    "value" to "due",
                ),
            ),
            events,
        )
    }
    @Test
    fun completedSectionAndMoveToBottomAreIndependentButConsistent() {
        val preferences = DefaultQueryPreferences()
        val vm = SortSettingsViewModel(preferences, reporting, mock())

        vm.setShowCompletedSection(false)
        assertEquals(false, preferences.showCompletedSection)
        assertEquals(true, preferences.completedTasksAtBottom)

        vm.setCompletedAtBottom(false)
        assertEquals(false, vm.state.value.showCompletedSection)
        vm.setShowCompletedSection(true)
        assertEquals(true, vm.state.value.completedAtBottom)
        assertEquals(true, preferences.completedTasksAtBottom)
        assertEquals(true, preferences.showCompletedSection)

        vm.setGroupMode(SortHelper.GROUP_NONE)
        vm.setSortMode(SortHelper.SORT_ALPHA)
        assertEquals(true, vm.state.value.showCompletedSection)
        vm.setCompletedAtBottom(false)
        assertEquals(false, preferences.showCompletedSection)
        assertEquals(false, vm.state.value.showCompletedSection)
    }

}
