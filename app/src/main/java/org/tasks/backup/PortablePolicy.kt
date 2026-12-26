package org.tasks.backup

/** Positive allowlists: never copy tokens, credentials, install state, or URI grants. */
internal object PortablePolicy {
    val sharedKeys = setOf(
        "date_shortcut_morning", "date_shortcut_afternoon", "date_shortcut_evening", "date_shortcut_night",
        "enable_qhours", "notif_qstart_new", "notif_qend_new", "reminder_time_new_enabled",
        "reminder_time_new", "notif_annoy", "notif_swipe_to_snooze_enabled", "notif_swipe_to_snooze_time_minutes",
        "drawer_filters_enabled", "p_show_today_f", "p_show_recently_modified_f", "drawer_tags_enabled",
        "drawer_tags_hide_unused", "drawer_places_enabled", "drawer_places_hide_unused", "p_show_task_edit_comments",
        "font_size_v2", "row_padding", "voiceRemindersEnabled", "fullTaskTitle",
        "p_def_urg", "p_def_imp", "p_def_hide", "p_def_reminders_v2",
        "p_default_alarms", "p_def_location_reminders", "p_location_update_interval", "rmd_default_reminder_mode",
        "p_end_at_deadline", "show_hidden_tasks", "show_completed_tasks", "show_completed_subtasks",
        "sort_ascending", "group_ascending", "completed_ascending", "subtask_ascending",
        "manual_sort", "astrid_sort", "astrid_sort_enabled", "sort_mode",
        "group_mode", "completed_mode", "subtask_mode", "back_button_saves_task",
        "open_last_viewed_list", "default_list", "badges_enabled", "badge_list",
        "theme_style", "theme_color", "theme_color_night", "theme_same_day_night", "theme_launcher",
        "default_remote_list", "default_tags", "default_recurrence", "default_recurrence_from",
        "bundle_notifications", "show_description", "show_full_description", "always_display_full_date",
        "linkify_task_list", "linkify_task_edit", "google_tasks_add_to_top", "wearable_notifications",
        "chip_appearance", "chips_subtask", "chips_start_date", "chips_place",
        "chips_list", "chips_tag", "auto_dismiss_datetime_edit_screen", "auto_dismiss_datetime_list_screen",
        "auto_dismiss_datetime_widget", "backups_enabled", "backups_ignore_warnings", "backups_android_backup_enabled",
        "default_location", "picker_mode_date", "picker_mode_time", "markdown",
        "completed_tasks_at_bottom", "beast_mode_order_v6", "multiline_title", "dynamic_color",
        "tag_group_font_size", "tag_group_padding", "tag_group_color", "show_empty_tag_groups",
        "empty_tag_group_selection", "per_list_sort",
    )
    val widgetKeys = setOf(
        "widget-id-", "widget-theme-v2-", "widget-sort-v2-", "widget-group-",
        "widget-sort-ascending-", "widget-group-ascending-", "widget-sort-manual-", "widget-sort-astrid-",
        "widget-hidden-", "widget-completed-", "widget-completed-subtasks-", "widget-compact-",
        "widget-color-", "widget-color-v2", "widget-opacity-v3-", "widget-font-size-",
        "widget-show-due-date-", "widget-show-full-task-title-", "widget-show-dividers-", "widget-show-subtasks-",
        "widget-show-start-dates-", "widget-show-places-", "widget-show-lists-", "widget-show-tags-",
        "widget-show-description-", "widget-show-full-description-", "widget-show-checkboxes-", "widget-show-header-",
        "widget-show-settings-", "widget-show-title-", "widget-show-menu-", "widget-header-opacity-",
        "widget-empty-space-opacity-", "widget-due-date-position-", "widget-header-spacing-", "widget-spacing-",
        "widget-spacing-dp-", "widget-header-spacing-dp-", "widget-header-font-size-", "widget_tag_group_font_size",
        "widget_tag_group_padding", "widget_tag_group_color", "widget_show_empty_tag_groups", "widget_empty_tag_group_selection",
    )
    private val intKeys = setOf(
        "completed_mode", "date_shortcut_afternoon", "date_shortcut_evening", "date_shortcut_morning",
        "date_shortcut_night", "font_size_v2", "group_mode", "notif_qend_new",
        "notif_qstart_new", "reminder_time_new", "row_padding", "sort_mode",
        "subtask_mode", "tag_group_font_size", "tag_group_padding", "theme_color",
        "theme_color_night", "theme_launcher", "theme_style", "widget-color-",
        "widget-color-v2", "widget-empty-space-opacity-", "widget-font-size-", "widget-group-",
        "widget-header-font-size-", "widget-header-opacity-", "widget-header-spacing-dp-", "widget-opacity-v3-",
        "widget-sort-v2-", "widget-spacing-dp-", "widget-theme-v2-", "widget_tag_group_font_size",
        "widget_tag_group_padding",
    )
    private val stringKeys = setOf(
        "badge_list", "beast_mode_order_v6", "chip_appearance", "default_list",
        "default_location", "default_recurrence", "default_recurrence_from", "default_remote_list",
        "default_tags", "empty_tag_group_selection", "notif_swipe_to_snooze_time_minutes", "p_def_hide",
        "p_def_imp", "p_def_location_reminders", "p_def_urg", "p_location_update_interval",
        "picker_mode_date", "picker_mode_time", "rmd_default_reminder_mode", "widget-due-date-position-",
        "widget-header-spacing-", "widget-id-", "widget-spacing-", "widget_empty_tag_group_selection",
    )
    private val setKeys = setOf(
        "p_def_reminders_v2", "p_default_alarms",
    )

    fun sharedValue(key: String, value: Any): Boolean =
        key in sharedKeys && expectedValue(key, value)

    fun widgetValue(key: String, value: Any): Boolean =
        key in widgetKeys && expectedValue(key, value)

    private fun expectedValue(key: String, value: Any): Boolean = when (key) {
        in intKeys -> value is Int && when (key) {
            "font_size_v2", "widget-font-size-" -> value in 8..64
            "tag_group_font_size", "widget_tag_group_font_size", "widget-header-font-size-" -> value in 10..32
            "tag_group_padding", "widget_tag_group_padding" -> value in 0..16
            "widget-opacity-v3-", "widget-header-opacity-", "widget-empty-space-opacity-" -> value in 0..100
            "widget-spacing-dp-", "widget-header-spacing-dp-" -> value in 0..24
            else -> true
        }
        in stringKeys -> value is String
        in setKeys -> value is Set<*> && value.all { it is String }
        else -> value is Boolean
    }

    private val sorting = setOf(
        "sort_mode", "group_mode", "completed_mode", "subtask_mode", "manual_sort",
        "astrid_sort", "sort_ascending", "group_ascending", "completed_ascending",
        "subtask_ascending", "completed_at_bottom", "completed_tasks_at_bottom",
        "show_completed_subtasks", "show_hidden", "show_completed",
        "show_empty_tag_groups", "empty_tag_group_selection",
    )
    private val drawer = setOf("drawer_collapse_filters", "drawer_collapse_tags", "drawer_collapse_places")
    fun dataStoreKey(key: String): Boolean =
        key in sorting || key in drawer || (
            sorting.any { key.endsWith("_$it") } &&
                listOf("builtin_", "tag_", "list_", "place_", "custom_").any {
                    key.startsWith("filter_sort_$it")
                }
        )

    fun dataStoreValue(key: String, value: Any): Boolean {
        if (!dataStoreKey(key)) return false
        return when {
            key.endsWith("empty_tag_group_selection") -> value is String
            listOf("sort_mode", "group_mode", "completed_mode", "subtask_mode").any { key.endsWith(it) } -> value is Int
            else -> value is Boolean
        }
    }

    /** Only an explicit target widget ID may receive a template. */
    fun widgetValues(values: Map<String, Any?>, id: Int): Map<String, Any?> =
        widgetKeys.mapNotNull { key -> values[key + id]?.let { key to it } }.toMap()

    fun targetWidgetValues(values: Map<String, Any>, id: Int): Map<String, Any> =
        values.filterKeys { it in widgetKeys }.mapKeys { it.key + id }
}
