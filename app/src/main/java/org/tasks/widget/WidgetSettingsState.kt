package org.tasks.widget

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.tasks.R
import org.tasks.preferences.Preferences

/** UI state for one widget. All values use the existing widget-specific preference keys. */
class WidgetSettingsState(
    private val preferences: Preferences,
    private val widgetPreferences: WidgetPreferences,
) {
    private val ints = mutableStateMapOf<Int, Int>()
    private val flags = mutableStateMapOf<Int, Boolean>()

    var themeIndex by mutableIntStateOf(widgetPreferences.themeIndex)
        private set
    var headerColor by mutableIntStateOf(if (themeIndex == 4) 0 else widgetPreferences.color)
        private set
    var dueDatePosition by mutableStateOf(widgetPreferences.dueDatePosition.toString())
        private set

    init {
        val opacity = readInt(R.string.p_widget_opacity, 100)
        ints.putAll(
            mapOf(
                R.string.p_widget_opacity to opacity,
                R.string.p_widget_header_opacity to inheritedOpacity(R.string.p_widget_header_opacity, opacity),
                R.string.p_widget_footer_opacity to inheritedOpacity(R.string.p_widget_footer_opacity, opacity),
                R.string.p_widget_font_size to readInt(R.string.p_widget_font_size, 16),
                R.string.p_widget_header_font_size to readInt(R.string.p_widget_header_font_size, 18),
                R.string.p_widget_spacing_dp to widgetPreferences.rowSpacingDp,
                R.string.p_widget_header_spacing_dp to widgetPreferences.headerSpacingDp,
                R.string.p_widget_tag_group_font_size to readInt(R.string.p_widget_tag_group_font_size, 14),
                R.string.p_widget_tag_group_padding to readInt(R.string.p_widget_tag_group_padding, 3),
            )
        )
        listOf(
            R.string.p_widget_show_header,
            R.string.p_widget_show_title,
            R.string.p_widget_show_menu,
            R.string.p_widget_show_settings,
            R.string.p_widget_show_checkboxes,
            R.string.p_widget_show_description,
            R.string.p_widget_show_dividers,
            R.string.p_widget_fading_edges,
            R.string.p_widget_show_subtasks,
            R.string.p_widget_show_start_dates,
            R.string.p_widget_show_places,
            R.string.p_widget_show_lists,
            R.string.p_widget_show_tags,
        ).forEach { flags[it] = preferences.getBoolean(widgetPreferences.getKey(it), true) }
        listOf(
            R.string.p_widget_show_full_task_title,
            R.string.p_widget_show_full_description,
            R.string.p_widget_tag_group_color,
        ).forEach { flags[it] = preferences.getBoolean(widgetPreferences.getKey(it), false) }
    }

    val opacity: Int
        get() = maxOf(
            int(R.string.p_widget_header_opacity),
            int(R.string.p_widget_opacity),
            int(R.string.p_widget_footer_opacity),
        )

    val hasIndependentOpacity: Boolean
        get() = int(R.string.p_widget_header_opacity) != int(R.string.p_widget_opacity) ||
            int(R.string.p_widget_footer_opacity) != int(R.string.p_widget_opacity)

    fun int(id: Int): Int = ints.getValue(id)
    fun flag(id: Int): Boolean = flags.getValue(id)

    private fun readInt(id: Int, default: Int): Int =
        preferences.getInt(widgetPreferences.getKey(id), default)

    // Match the old preference screen: older widgets with a single opacity inherit it for
    // the header and footer the first time their configuration is opened.
    private fun inheritedOpacity(id: Int, rowOpacity: Int): Int {
        val stored = readInt(id, -1)
        if (stored >= 0) return stored
        preferences.setInt(widgetPreferences.getKey(id), rowOpacity)
        return rowOpacity
    }

    fun setInt(id: Int, value: Int) {
        preferences.setInt(widgetPreferences.getKey(id), value)
        ints[id] = value
    }

    fun setFlag(id: Int, value: Boolean) {
        preferences.setBoolean(widgetPreferences.getKey(id), value)
        flags[id] = value
    }

    fun setOpacity(value: Int) {
        setInt(R.string.p_widget_header_opacity, value)
        setInt(R.string.p_widget_opacity, value)
        setInt(R.string.p_widget_footer_opacity, value)
    }

    fun setTheme(index: Int) {
        widgetPreferences.setTheme(index)
        themeIndex = index
        if (index != 4) headerColor = widgetPreferences.color
    }

    fun setColor(color: Int) {
        widgetPreferences.setColor(color)
        headerColor = color
    }

    fun selectDueDatePosition(value: String) {
        preferences.setString(widgetPreferences.getKey(R.string.p_widget_due_date_position), value)
        dueDatePosition = value
    }
}
