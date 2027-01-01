package org.tasks.compose.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource as kmpStringResource
import org.tasks.R
import org.tasks.compose.components.SymbolIcon
import org.tasks.themes.TasksIcons
import org.tasks.widget.WidgetSettingsState
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.lists

@Composable
fun WidgetConfigurationScreen(
    state: WidgetSettingsState,
    filterTitle: String,
    themeName: String,
    dueDateName: String,
    onFilter: () -> Unit,
    onTheme: () -> Unit,
    onSort: () -> Unit,
    onColor: () -> Unit,
    onDueDate: () -> Unit,
    reconfigure: () -> Unit,
) {
    var advancedOpacity by rememberSaveable { mutableStateOf(state.hasIndependentOpacity) }
    val showHeader = state.flag(R.string.p_widget_show_header)
    val showDescription = state.flag(R.string.p_widget_show_description)
    val colorVisible = state.themeIndex != 4

    Column(
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SettingsContentPadding, vertical = 8.dp),
    ) {
        WidgetCards(4) { index ->
            when (index) {
                0 -> PreferenceRow(
                    title = stringResource(R.string.filter),
                    icon = TasksIcons.FILTER_LIST,
                    summary = filterTitle,
                    showChevron = true,
                    onClick = onFilter,
                )
                1 -> PreferenceRow(
                    title = stringResource(R.string.theme),
                    icon = TasksIcons.PALETTE,
                    summary = themeName,
                    showChevron = true,
                    onClick = onTheme,
                )
                2 -> PreferenceRow(
                    title = stringResource(R.string.sort_options),
                    iconRes = R.drawable.outline_swap_vert_24,
                    showChevron = true,
                    onClick = onSort,
                )
                else -> WidgetSwitch(state, R.string.p_widget_fading_edges, R.string.list_fading_edges, onChanged = reconfigure)
            }
        }

        SectionHeader(R.string.opacity, Modifier.padding(horizontal = 4.dp))
        WidgetCards(if (advancedOpacity) 5 else 2) { index ->
            when (index) {
                0 -> WidgetSlider(
                    title = stringResource(R.string.opacity),
                    value = state.opacity,
                    range = 0..100,
                    step = 5,
                    unit = "%",
                    onValueChange = state::setOpacity,
                )
                1 -> PreferenceRow(
                    title = stringResource(R.string.preferences_advanced),
                    onClick = { advancedOpacity = !advancedOpacity },
                    trailing = {
                        SymbolIcon(
                            name = if (advancedOpacity) TasksIcons.KEYBOARD_ARROW_UP else TasksIcons.KEYBOARD_ARROW_DOWN,
                            contentDescription = null,
                            modifier = Modifier.padding(end = SettingsContentPadding),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )
                else -> {
                    val (key, title) = when (index) {
                        2 -> R.string.p_widget_header_opacity to R.string.opacity_header
                        3 -> R.string.p_widget_opacity to R.string.opacity_row
                        else -> R.string.p_widget_footer_opacity to R.string.opacity_footer
                    }
                    WidgetSlider(
                        title = stringResource(title),
                        value = state.int(key),
                        range = 0..100,
                        step = 5,
                        unit = "%",
                        enabled = key != R.string.p_widget_header_opacity || showHeader,
                        onValueChange = { state.setInt(key, it) },
                    )
                }
            }
        }

        SectionHeader(R.string.widget_header_settings, Modifier.padding(horizontal = 4.dp))
        val headerRows = listOfNotNull(
            R.string.p_widget_show_header,
            R.string.p_widget_color_v2.takeIf { colorVisible },
            R.string.p_widget_header_font_size,
            R.string.p_widget_header_spacing_dp,
            R.string.p_widget_show_title,
            R.string.p_widget_show_menu,
            R.string.p_widget_show_settings,
        )
        WidgetCards(headerRows.size) { index ->
            when (val key = headerRows[index]) {
                R.string.p_widget_show_header -> WidgetSwitch(state, key, R.string.widget_show_header)
                R.string.p_widget_color_v2 -> PreferenceRow(
                    title = stringResource(R.string.color),
                    enabled = showHeader,
                    showChevron = true,
                    leading = {
                        Box(
                            Modifier.padding(start = SettingsContentPadding)
                                .size(SettingsIconSize)
                                .clip(CircleShape)
                                .background(Color(state.headerColor))
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                    },
                    onClick = onColor,
                )
                R.string.p_widget_header_font_size -> WidgetValue(
                    state, key, R.string.font_size, 10..32, "sp",
                    enabled = showHeader && state.flag(R.string.p_widget_show_title),
                )
                R.string.p_widget_header_spacing_dp -> WidgetValue(
                    state, key, R.string.header_spacing, 0..24, "dp", enabled = showHeader,
                )
                R.string.p_widget_show_title -> WidgetSwitch(state, key, R.string.widget_show_title, showHeader)
                R.string.p_widget_show_menu -> WidgetSwitch(state, key, R.string.widget_show_menu, showHeader)
                R.string.p_widget_show_settings -> WidgetSwitch(state, key, R.string.widget_show_settings, showHeader)
                else -> Unit
            }
        }

        SectionHeader(R.string.widget_row_settings, Modifier.padding(horizontal = 4.dp))
        WidgetCards(8) { index ->
            when (index) {
                0 -> WidgetValue(state, R.string.p_widget_font_size, R.string.font_size, 10..22, "sp")
                1 -> WidgetValue(state, R.string.p_widget_spacing_dp, R.string.row_spacing, 0..24, "dp")
                2 -> PreferenceRow(
                    title = stringResource(R.string.due_date),
                    summary = dueDateName,
                    showChevron = true,
                    onClick = onDueDate,
                )
                3 -> WidgetSwitch(state, R.string.p_widget_show_description, R.string.show_description)
                4 -> WidgetSwitch(
                    state, R.string.p_widget_show_full_description, R.string.show_full_description, showDescription,
                )
                5 -> WidgetSwitch(state, R.string.p_widget_show_checkboxes, R.string.widget_show_checkboxes)
                6 -> WidgetSwitch(state, R.string.p_widget_show_full_task_title, R.string.EPr_fullTask_title)
                7 -> WidgetSwitch(state, R.string.p_widget_show_dividers, R.string.widget_show_dividers)
                else -> Unit
            }
        }

        SectionHeader(R.string.tag_group_headers, Modifier.padding(horizontal = 4.dp))
        WidgetCards(3) { index ->
            when (index) {
                0 -> WidgetValue(
                    state, R.string.p_widget_tag_group_font_size, R.string.font_size, 10..32, "sp",
                    onChanged = reconfigure,
                )
                1 -> WidgetValue(
                    state, R.string.p_widget_tag_group_padding, R.string.header_spacing, 0..16, "dp",
                    onChanged = reconfigure,
                )
                2 -> WidgetSwitch(state, R.string.p_widget_tag_group_color, R.string.tag_group_use_color, onChanged = reconfigure)
                else -> Unit
            }
        }

        SectionHeader(R.string.chips, Modifier.padding(horizontal = 4.dp))
        WidgetCards(5) { index ->
            when (index) {
                0 -> WidgetSwitch(state, R.string.p_widget_show_subtasks, R.string.subtasks)
                1 -> WidgetSwitch(state, R.string.p_widget_show_start_dates, R.string.start_date)
                2 -> WidgetSwitch(state, R.string.p_widget_show_places, R.string.places)
                3 -> SwitchPreferenceRow(
                    title = kmpStringResource(Res.string.lists),
                    checked = state.flag(R.string.p_widget_show_lists),
                    onCheckedChange = { state.setFlag(R.string.p_widget_show_lists, it) },
                )
                4 -> WidgetSwitch(state, R.string.p_widget_show_tags, R.string.tags)
                else -> Unit
            }
        }

        Spacer(Modifier.height(SettingsContentPadding))
    }
}

@Composable
private fun WidgetCards(count: Int, row: @Composable (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(SettingsCardGap)) {
        repeat(count) { index ->
            SettingsItemCard(position = CardPosition.forIndex(index, count)) {
                row(index)
            }
        }
    }
}

@Composable
private fun WidgetSwitch(
    state: WidgetSettingsState,
    @StringRes key: Int,
    @StringRes title: Int,
    enabled: Boolean = true,
    onChanged: () -> Unit = {},
) {
    SwitchPreferenceRow(
        title = stringResource(title),
        checked = state.flag(key),
        enabled = enabled,
        onCheckedChange = {
            state.setFlag(key, it)
            onChanged()
        },
    )
}

@Composable
private fun WidgetValue(
    state: WidgetSettingsState,
    @StringRes key: Int,
    @StringRes title: Int,
    range: IntRange,
    unit: String,
    enabled: Boolean = true,
    onChanged: () -> Unit = {},
) {
    WidgetSlider(
        title = stringResource(title),
        value = state.int(key),
        range = range,
        unit = unit,
        enabled = enabled,
        onValueChange = {
            state.setInt(key, it)
            onChanged()
        },
    )
}

/** Use the same Material 3 control as task-list settings, while keeping widget updates
 * deferred until the gesture finishes.
 */
@Composable
private fun WidgetSlider(
    title: String,
    value: Int,
    range: IntRange,
    unit: String,
    step: Int = 1,
    enabled: Boolean = true,
    onValueChange: (Int) -> Unit,
) {
    SliderPreferenceRow(
        title = title,
        value = value,
        min = range.first,
        max = range.last,
        step = step,
        unit = unit,
        enabled = enabled,
        commitOnRelease = true,
        onValueChange = onValueChange,
    )
}

@Composable
fun WidgetOptionPicker(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(SettingsContentPadding),
    ) {
        WidgetCards(options.size) { index ->
            Row(
                modifier = Modifier.fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .selectable(
                        selected = selectedIndex == index,
                        role = Role.RadioButton,
                        onClick = { onSelect(index) },
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selectedIndex == index, onClick = null)
                Text(
                    text = options[index],
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }
    }
}
