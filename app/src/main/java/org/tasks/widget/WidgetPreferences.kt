package org.tasks.widget

import android.content.Context
import androidx.core.content.ContextCompat
import com.google.common.base.Joiner
import com.google.common.base.Splitter
import com.todoroo.astrid.core.SortHelper
import com.todoroo.astrid.service.Upgrader.Companion.getLegacyColor
import org.tasks.R
import org.tasks.extensions.Context.isNightMode
import org.tasks.preferences.Preferences
import org.tasks.preferences.EmptyTagGroupSelection
import org.tasks.preferences.QueryPreferences
import org.tasks.tasklist.SectionedDataSource.Companion.HEADER_COMPLETED
import timber.log.Timber

class WidgetPreferences(
    private val context: Context,
    private val preferences: Preferences,
    private val widgetId: Int
) : QueryPreferences {

    data class WidgetHeaderSettings(
        val showHeader: Boolean,
        val showTitle: Boolean,
        val showSettings: Boolean,
        val showMenu: Boolean,
        val color: Int,
        val backgroundColor: Int,
        val headerOpacity: Int,
        val headerSpacing: Int,
        val headerFontSize: Float = 18f,
        val isDark: Boolean,
    )

    data class WidgetRowSettings(
        val showFullTaskTitle: Boolean,
        val showCheckboxes: Boolean,
        val showDescription: Boolean,
        val showFullDescription: Boolean,
        val showDividers: Boolean,
        val showSubtaskChips: Boolean,
        val showStartChips: Boolean,
        val showPlaceChips: Boolean,
        val showListChips: Boolean,
        val showTagChips: Boolean,
        val vPad: Int,
        val textSize: Float,
        val showFullDate: Boolean,
        val compact: Boolean,
        val groupMode: Int,
        val dueDatePosition: Int,
        val isDark: Boolean,
        val tagGroupFontSize: Float = 14f,
        val tagGroupPadding: Int = 3,
        val tagGroupColor: Boolean = false,
    ) {
        val showDueDates get() = dueDatePosition != 2
        val endDueDate get() = dueDatePosition != 1
    }

    fun getWidgetHeaderSettings() = WidgetHeaderSettings(
        showHeader = getBoolean(R.string.p_widget_show_header, true),
        showTitle = getBoolean(R.string.p_widget_show_title, true),
        showSettings = getBoolean(R.string.p_widget_show_settings, true),
        showMenu = getBoolean(R.string.p_widget_show_menu, true),
        color = color,
        backgroundColor = backgroundColor,
        headerOpacity = getAlphaValue(R.string.p_widget_header_opacity),
        headerSpacing = spacingPixels(headerSpacingDp),
        headerFontSize = getInt(R.string.p_widget_header_font_size, 18).coerceIn(10, 32).toFloat(),
        isDark = isDark,
    )

    fun getWidgetListSettings() = WidgetRowSettings(
        showFullTaskTitle = getBoolean(R.string.p_widget_show_full_task_title, false),
        showCheckboxes = getBoolean(R.string.p_widget_show_checkboxes, true),
        showDescription = getBoolean(R.string.p_widget_show_description, true),
        showFullDescription = getBoolean(R.string.p_widget_show_full_description, false),
        showDividers = getBoolean(R.string.p_widget_show_dividers, true),
        showSubtaskChips = getBoolean(R.string.p_widget_show_subtasks, true),
        showStartChips = getBoolean(R.string.p_widget_show_start_dates, true),
        showPlaceChips = getBoolean(R.string.p_widget_show_places, true),
        showListChips = getBoolean(R.string.p_widget_show_lists, true),
        showTagChips = getBoolean(R.string.p_widget_show_tags, true),
        vPad = spacingPixels(rowSpacingDp),
        textSize = getInt(R.string.p_widget_font_size, 16).toFloat(),
        tagGroupFontSize = getInt(R.string.p_widget_tag_group_font_size, 14).coerceIn(10, 32).toFloat(),
        tagGroupPadding = getInt(R.string.p_widget_tag_group_padding, 3).coerceIn(0, 16),
        tagGroupColor = getBoolean(R.string.p_widget_tag_group_color, false),
        showFullDate = preferences.alwaysDisplayFullDate,
        compact = getBoolean(R.string.p_widget_compact, false),
        groupMode = groupMode,
        dueDatePosition = dueDatePosition,
        isDark = isDark,
    )

    val fadingEdges: Boolean get() = getBoolean(R.string.p_widget_fading_edges, true)

    val dueDatePosition: Int get() = getIntegerFromString(R.string.p_widget_due_date_position)

    private val isDark: Boolean
        get() = when (themeIndex) {
            0 -> false
            3, 4 -> context.isNightMode
            else -> true
        }

    private val backgroundColor: Int
        get() = context.getColor(
            when (themeIndex) {
                1 -> android.R.color.black
                2 -> R.color.md_background_dark
                3, 4 -> R.color.widget_background_follow_system
                else -> android.R.color.white
            }
        )

    var collapsed: Set<Long>
        get() {
            val value = getString(R.string.p_widget_collapsed)
            val collapsed = HashSet<Long>()
            if (value?.isNotBlank() == true) {
                for (entry in Splitter.on(",").split(value)) {
                    try {
                        collapsed.add(entry.toLong())
                    } catch (e: NumberFormatException) {
                        Timber.e(e)
                    }
                }
            }
            return collapsed
        }
        set(collapsed) {
            setString(R.string.p_widget_collapsed, Joiner.on(",").join(collapsed))
        }
    val rowSpacingDp: Int
        get() = getInt(R.string.p_widget_spacing_dp, legacySpacingDp(R.string.p_widget_spacing)).coerceIn(0, 24)
    val headerSpacingDp: Int
        get() = getInt(R.string.p_widget_header_spacing_dp, legacySpacingDp(R.string.p_widget_header_spacing)).coerceIn(0, 24)

    private fun legacySpacingDp(pref: Int): Int = when (getIntegerFromString(pref)) {
        1 -> 6
        2 -> 0
        else -> 12
    }

    private fun spacingPixels(dp: Int): Int =
        (dp * context.resources.displayMetrics.density).toInt()

    val filterId: String?
        get() = getString(R.string.p_widget_filter)
    val themeIndex: Int
        get() = getInt(R.string.p_widget_theme, 3)
    val color: Int
        get() {
            if (themeIndex == 4) {
                return ContextCompat.getColor(
                    context,
                    if (isDark) {
                        com.google.android.material.R.color.m3_sys_color_dynamic_dark_primary
                    } else {
                        com.google.android.material.R.color.m3_sys_color_dynamic_light_primary
                    }
                )
            }
            var color = getInt(R.string.p_widget_color_v2, 0)
            if (color != 0) {
                return color
            }
            val index = getInt(R.string.p_widget_color, -1)
            color = context.getColor(getLegacyColor(index, org.tasks.kmp.R.color.blue_500))
            setInt(R.string.p_widget_color_v2, color)
            return color
        }
    fun setColor(color: Int) {
        setInt(R.string.p_widget_color_v2, color)
    }
    val footerOpacity: Int
        get() = getAlphaValue(R.string.p_widget_footer_opacity)
    val rowOpacity: Int
        get() = getAlphaValue(R.string.p_widget_opacity)

    private fun getAlphaValue(resId: Int): Int {
        return (getInt(resId, 100) / 100.0 * 255.0).toInt()
    }

    fun setTheme(index: Int) {
        setInt(R.string.p_widget_theme, index)
    }

    fun getKey(resId: Int): String {
        return context.getString(resId) + widgetId
    }

    fun setFilter(filterPreferenceValue: String?) {
        collapsed = setOf(HEADER_COMPLETED)
        preferences.setString(getKey(R.string.p_widget_filter), filterPreferenceValue)
    }

    fun delete() {
        preferences.remove(KEYS.map { getKey(it) })
    }

    fun setCompact(compact: Boolean) {
        setBoolean(R.string.p_widget_compact, compact)
    }

    private fun getInt(resId: Int, defValue: Int): Int {
        return preferences.getInt(getKey(resId), defValue)
    }

    private fun getIntegerFromString(resId: Int): Int {
        return preferences.getIntegerFromString(getKey(resId), 0)
    }

    private fun getBoolean(resId: Int, defValue: Boolean): Boolean {
        return preferences.getBoolean(getKey(resId), defValue)
    }

    private fun getString(resId: Int): String? {
        return preferences.getStringValue(getKey(resId))
    }

    private fun setInt(resId: Int, value: Int) {
        preferences.setInt(getKey(resId), value)
    }

    private fun setBoolean(resId: Int, value: Boolean) {
        preferences.setBoolean(getKey(resId), value)
    }

    private fun setString(resId: Int, value: String) {
        preferences.setString(getKey(resId), value)
    }

    fun maintainExistingConfiguration() {
        val rowOpacity = getInt(R.string.p_widget_opacity, 100)
        setInt(R.string.p_widget_header_opacity, rowOpacity)
        setInt(R.string.p_widget_footer_opacity, rowOpacity)
        val showDueDate = getBoolean(R.string.p_widget_show_due_date, true)
        setString(
            R.string.p_widget_due_date_position,
            if (showDueDate) "1" else "2"
        ) // below or hidden
        setBoolean(R.string.p_widget_show_dividers, false) // no dividers
        setBoolean(R.string.p_widget_show_menu, false) // no menu
        setString(R.string.p_widget_spacing, "1") // compact
        setBoolean(R.string.p_widget_show_description, false) // no description
    }

    override var sortMode: Int
        get() = getInt(R.string.p_widget_sort, SortHelper.SORT_DUE)
        set(sortMode) {
            setInt(R.string.p_widget_sort, sortMode)
        }
    override var showEmptyTagGroups: Boolean
        get() = getBoolean(R.string.p_widget_show_empty_tag_groups, false)
        set(value) { setBoolean(R.string.p_widget_show_empty_tag_groups, value) }

    override var emptyTagGroupSelection: Set<String>?
        get() = EmptyTagGroupSelection.decode(getString(R.string.p_widget_empty_tag_group_selection))
        set(value) { preferences.setString(getKey(R.string.p_widget_empty_tag_group_selection), EmptyTagGroupSelection.encode(value)) }

    override var groupMode: Int
        get() = getInt(R.string.p_widget_group, SortHelper.GROUP_NONE)
        set(groupMode) {
            setInt(R.string.p_widget_group, groupMode)
        }
    override var isManualSort: Boolean
        get() = getBoolean(R.string.p_widget_sort_manual, false)
        set(isManualSort) {
            setBoolean(R.string.p_widget_sort_manual, isManualSort)
        }
    override var isAstridSort: Boolean
        get() = getBoolean(R.string.p_widget_sort_astrid, false)
        set(isAstridSort) {
            setBoolean(R.string.p_widget_sort_astrid, isAstridSort)
        }
    override var sortAscending: Boolean
        get() = getBoolean(R.string.p_widget_sort_ascending, true)
        set(ascending) {
            setBoolean(R.string.p_widget_sort_ascending, ascending)
        }
    override var groupAscending: Boolean
        get() = getBoolean(R.string.p_widget_group_ascending, true)
        set(ascending) {
            setBoolean(R.string.p_widget_group_ascending, ascending)
        }
    override var showHidden: Boolean
        get() = getBoolean(R.string.p_widget_show_hidden, true)
        set(value) { setBoolean(R.string.p_widget_show_hidden, value) }
    override var showCompleted: Boolean
        get() = getBoolean(R.string.p_widget_show_completed, false)
        set(value) { setBoolean(R.string.p_widget_show_completed, value) }
    override var showCompletedSubtasks: Boolean
        get() = getBoolean(R.string.p_widget_show_completed_subtasks, true)
        set(value) { setBoolean(R.string.p_widget_show_completed_subtasks, value) }
    override var completedSubtasksInSection: Boolean
        get() = getBoolean(R.string.p_widget_completed_subtasks_in_section, false)
        set(value) { setBoolean(R.string.p_widget_completed_subtasks_in_section, value) }
    override val alwaysDisplayFullDate: Boolean
        get() = preferences.alwaysDisplayFullDate
    // Formerly global options are now widget-specific. Read the legacy value only
    // as a fallback for existing widgets that have not set their own value.
    override var completedTasksAtBottom: Boolean
        get() = getBoolean(R.string.p_widget_completed_at_bottom, preferences.completedTasksAtBottom)
        set(value) { setBoolean(R.string.p_widget_completed_at_bottom, value) }
    override var showCompletedSection: Boolean
        get() = getBoolean(R.string.p_widget_show_completed_section, true)
        set(value) { setBoolean(R.string.p_widget_show_completed_section, value) }
    override var completedMode: Int
        get() = getInt(R.string.p_widget_completed_mode, preferences.completedMode)
        set(mode) { setInt(R.string.p_widget_completed_mode, mode) }
    override var completedAscending: Boolean
        get() = getBoolean(R.string.p_widget_completed_ascending, preferences.completedAscending)
        set(ascending) { setBoolean(R.string.p_widget_completed_ascending, ascending) }
    override var subtaskMode: Int
        get() = getInt(R.string.p_widget_subtask_mode, preferences.subtaskMode)
        set(mode) { setInt(R.string.p_widget_subtask_mode, mode) }
    override var subtaskAscending: Boolean
        get() = getBoolean(R.string.p_widget_subtask_ascending, preferences.subtaskAscending)
        set(ascending) { setBoolean(R.string.p_widget_subtask_ascending, ascending) }

    companion object {
        private val KEYS = listOf(
            R.string.p_widget_filter,
            R.string.p_widget_theme,
            R.string.p_widget_sort,
            R.string.p_widget_group,
            R.string.p_widget_sort_ascending,
            R.string.p_widget_group_ascending,
            R.string.p_widget_completed_at_bottom,
            R.string.p_widget_show_completed_section,
            R.string.p_widget_completed_mode,
            R.string.p_widget_completed_ascending,
            R.string.p_widget_subtask_mode,
            R.string.p_widget_subtask_ascending,
            R.string.p_widget_sort_manual,
            R.string.p_widget_sort_astrid,
            R.string.p_widget_show_hidden,
            R.string.p_widget_show_completed,
            R.string.p_widget_show_completed_subtasks,
            R.string.p_widget_completed_subtasks_in_section,
            R.string.p_widget_compact,
            R.string.p_widget_color,
            R.string.p_widget_color_v2,
            R.string.p_widget_opacity,
            R.string.p_widget_font_size,
            R.string.p_widget_tag_group_font_size,
            R.string.p_widget_tag_group_padding,
            R.string.p_widget_tag_group_color,
            R.string.p_widget_show_empty_tag_groups,
            R.string.p_widget_empty_tag_group_selection,
            R.string.p_widget_show_due_date,
            R.string.p_widget_show_full_task_title,
            R.string.p_widget_show_dividers,
            R.string.p_widget_fading_edges,
            R.string.p_widget_show_subtasks,
            R.string.p_widget_show_start_dates,
            R.string.p_widget_show_places,
            R.string.p_widget_show_lists,
            R.string.p_widget_show_tags,
            R.string.p_widget_show_description,
            R.string.p_widget_show_full_description,
            R.string.p_widget_show_checkboxes,
            R.string.p_widget_show_header,
            R.string.p_widget_show_settings,
            R.string.p_widget_show_title,
            R.string.p_widget_show_menu,
            R.string.p_widget_header_opacity,
            R.string.p_widget_footer_opacity,
            R.string.p_widget_due_date_position,
            R.string.p_widget_header_spacing,
            R.string.p_widget_header_spacing_dp,
            R.string.p_widget_spacing_dp,
            R.string.p_widget_header_font_size,
            R.string.p_widget_spacing,
            R.string.p_widget_collapsed,
        )
    }
}
