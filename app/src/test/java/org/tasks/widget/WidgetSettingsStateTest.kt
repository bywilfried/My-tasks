package org.tasks.widget

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.todoroo.astrid.core.SortHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.tasks.R
import org.tasks.preferences.Preferences

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WidgetSettingsStateTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val preferences = Preferences(context, "widget-settings-state-test")

    @Test
    fun legacyOpacityIsInheritedAndGlobalSettingUpdatesAllThreeValues() {
        val widget = WidgetPreferences(context, preferences, 41)
        preferences.setInt(widget.getKey(R.string.p_widget_opacity), 75)
        val state = WidgetSettingsState(preferences, widget)

        assertEquals(75, state.opacity)
        assertFalse(state.hasIndependentOpacity)
        assertEquals(75, preferences.getInt(widget.getKey(R.string.p_widget_header_opacity), -1))

        state.setInt(R.string.p_widget_header_opacity, 30)
        assertTrue(state.hasIndependentOpacity)
        state.setOpacity(55)
        assertFalse(state.hasIndependentOpacity)
        assertEquals(55, preferences.getInt(widget.getKey(R.string.p_widget_opacity), -1))
        assertEquals(55, preferences.getInt(widget.getKey(R.string.p_widget_header_opacity), -1))
        assertEquals(55, preferences.getInt(widget.getKey(R.string.p_widget_footer_opacity), -1))
    }

    @Test
    fun sizeAndVisibilityPreferencesRemainSpecificToEachWidget() {
        val firstWidget = WidgetPreferences(context, preferences, 51)
        val secondWidget = WidgetPreferences(context, preferences, 52)
        val first = WidgetSettingsState(preferences, firstWidget)
        val second = WidgetSettingsState(preferences, secondWidget)

        first.setInt(R.string.p_widget_header_font_size, 23)
        first.setFlag(R.string.p_widget_show_tags, false)
        first.selectDueDatePosition("2")

        assertEquals(23f, firstWidget.getWidgetHeaderSettings().headerFontSize, 0f)
        assertFalse(firstWidget.getWidgetListSettings().showTagChips)
        assertEquals(2, firstWidget.dueDatePosition)
        assertEquals(18, second.int(R.string.p_widget_header_font_size))
        assertTrue(second.flag(R.string.p_widget_show_tags))
        assertEquals("0", second.dueDatePosition)
    }

    @Test
    fun fadingEdgesDefaultToEnabledAndAreIndependentPerWidget() {
        val firstWidget = WidgetPreferences(context, preferences, 61)
        val secondWidget = WidgetPreferences(context, preferences, 62)
        val first = WidgetSettingsState(preferences, firstWidget)
        assertTrue(first.flag(R.string.p_widget_fading_edges))
        assertTrue(firstWidget.fadingEdges)
        first.setFlag(R.string.p_widget_fading_edges, false)
        assertFalse(firstWidget.fadingEdges)
        assertFalse(WidgetSettingsState(preferences, firstWidget).flag(R.string.p_widget_fading_edges))
        assertTrue(secondWidget.fadingEdges)
        firstWidget.delete()
        assertTrue(firstWidget.fadingEdges)
    }

    @Test
    fun widgetSortOptionsNeverWriteToTheGlobalOrAnotherWidget() {
        val first = WidgetPreferences(context, preferences, 71)
        val second = WidgetPreferences(context, preferences, 72)
        val global = listOf(
            preferences.completedMode,
            preferences.subtaskMode,
            preferences.completedAscending,
            preferences.subtaskAscending,
            preferences.completedTasksAtBottom,
        )
        assertEquals(SortHelper.GROUP_NONE, first.groupMode)
        first.completedMode = SortHelper.SORT_ALPHA
        first.subtaskMode = SortHelper.SORT_CREATED
        first.completedAscending = !preferences.completedAscending
        first.subtaskAscending = !preferences.subtaskAscending
        first.completedTasksAtBottom = !preferences.completedTasksAtBottom
        assertEquals(SortHelper.SORT_ALPHA, first.completedMode)
        assertEquals(SortHelper.SORT_CREATED, first.subtaskMode)
        assertEquals(global, listOf(
            second.completedMode,
            second.subtaskMode,
            second.completedAscending,
            second.subtaskAscending,
            second.completedTasksAtBottom,
        ))
        assertEquals(global, listOf(
            preferences.completedMode,
            preferences.subtaskMode,
            preferences.completedAscending,
            preferences.subtaskAscending,
            preferences.completedTasksAtBottom,
        ))
        val reopened = WidgetPreferences(context, preferences, 71)
        assertEquals(first.completedMode, reopened.completedMode)
        assertEquals(first.subtaskMode, reopened.subtaskMode)
        assertEquals(first.completedAscending, reopened.completedAscending)
        assertEquals(first.subtaskAscending, reopened.subtaskAscending)
        assertEquals(first.completedTasksAtBottom, reopened.completedTasksAtBottom)
        first.delete()
        assertEquals(second.completedMode, reopened.completedMode)
        assertEquals(second.subtaskMode, reopened.subtaskMode)
    }

    @Test
    fun completedSectionPreferenceIsSpecificToEachWidget() {
        val first = WidgetPreferences(context, preferences, 81)
        val second = WidgetPreferences(context, preferences, 82)
        assertTrue(first.showCompletedSection)
        first.showCompletedSection = false
        assertFalse(WidgetPreferences(context, preferences, 81).showCompletedSection)
        assertTrue(second.showCompletedSection)
        assertTrue(first.completedSubtasksInSection)
        first.completedSubtasksInSection = false
        assertFalse(WidgetPreferences(context, preferences, 81).completedSubtasksInSection)
        assertTrue(second.completedSubtasksInSection)
        first.delete()
        assertTrue(first.showCompletedSection)
        assertTrue(first.completedSubtasksInSection)
    }

}
