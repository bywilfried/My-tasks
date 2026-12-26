package org.tasks.preferences.fragments

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.fragment.app.Fragment
import androidx.fragment.compose.content
import androidx.lifecycle.lifecycleScope
import com.todoroo.andlib.utility.AndroidUtilities.preS
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import org.tasks.LocalBroadcastManager
import org.tasks.R
import org.tasks.billing.Inventory
import org.tasks.billing.PurchaseActivity
import org.tasks.compose.FilterSelectionActivity.Companion.launch
import org.tasks.compose.FilterSelectionActivity.Companion.registerForFilterPickerResult
import org.tasks.compose.settings.ColorPicker
import org.tasks.compose.settings.PickerColor
import org.tasks.compose.settings.WidgetConfigurationScreen
import org.tasks.compose.settings.WidgetOptionPicker
import org.tasks.dialogs.ColorWheelPicker
import org.tasks.dialogs.SortSettingsActivity
import org.tasks.filters.AstridOrderingFilter
import org.tasks.filters.Filter
import org.tasks.preferences.BasePreferences
import org.tasks.preferences.DefaultFilterProvider
import org.tasks.preferences.Preferences
import org.tasks.themes.ColorProvider
import org.tasks.themes.Theme
import org.tasks.widget.WidgetPreferences
import org.tasks.widget.WidgetSettingsState
import javax.inject.Inject

@AndroidEntryPoint
class WidgetSettings : Fragment() {

    private enum class Page(val title: Int) {
        MAIN(R.string.widget_settings),
        THEME(R.string.theme),
        COLOR(R.string.color),
        DUE_DATE(R.string.due_date),
    }

    companion object {
        const val EXTRA_WIDGET_ID = "extra_widget_id"
        private const val EXTRA_PAGE = "widget_settings_page"
        private const val FRAG_TAG_COLOR_PICKER = "frag_tag_color_picker"
        private const val REQUEST_KEY_COLOR = "widget_color_picker_result"

        fun newWidgetSettings(appWidgetId: Int): WidgetSettings = WidgetSettings().apply {
            arguments = Bundle().apply { putInt(EXTRA_WIDGET_ID, appWidgetId) }
        }
    }

    @Inject lateinit var defaultFilterProvider: DefaultFilterProvider
    @Inject lateinit var preferences: Preferences
    @Inject lateinit var localBroadcastManager: LocalBroadcastManager
    @Inject lateinit var theme: Theme
    @Inject lateinit var inventory: Inventory
    @Inject lateinit var colorProvider: ColorProvider

    private lateinit var widgetPreferences: WidgetPreferences
    private lateinit var state: WidgetSettingsState
    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var page by mutableStateOf(Page.MAIN)
    private var filterTitle by mutableStateOf("")

    private val listPickerLauncher = registerForFilterPickerResult {
        widgetPreferences.setFilter(defaultFilterProvider.getFilterPreferenceValue(it))
        updateFilter()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appWidgetId = requireArguments().getInt(EXTRA_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        widgetPreferences = WidgetPreferences(requireContext(), preferences, appWidgetId)
        state = WidgetSettingsState(preferences, widgetPreferences)
        page = savedInstanceState?.getString(EXTRA_PAGE)?.let {
            Page.entries.firstOrNull { candidate -> candidate.name == it }
        } ?: Page.MAIN

        parentFragmentManager.setFragmentResultListener(REQUEST_KEY_COLOR, this) { _, bundle ->
            state.setColor(bundle.getInt(ColorWheelPicker.EXTRA_SELECTED, state.headerColor))
            page = Page.MAIN
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(EXTRA_PAGE, page.name)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ) = content {
        SettingsTheme(theme) {
            LaunchedEffect(page) { updateToolbar() }
            BackHandler(enabled = page != Page.MAIN) { page = Page.MAIN }

            val themeNames = remember { resources.getStringArray(R.array.widget_themes).toList() }
            val dueDateNames = remember { resources.getStringArray(R.array.widget_due_date_position).toList() }
            val dueDateValues = remember { resources.getStringArray(R.array.widget_due_date_position_values).toList() }
            val pageState = rememberSaveableStateHolder()
            Box(
                modifier = Modifier.fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
                    .windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                pageState.SaveableStateProvider(page.name) {
                    when (page) {
                        Page.MAIN -> WidgetConfigurationScreen(
                            state = state,
                            filterTitle = filterTitle,
                            themeName = themeNames.getOrNull(state.themeIndex).orEmpty(),
                            dueDateName = dueDateNames.getOrNull(dueDateValues.indexOf(state.dueDatePosition)).orEmpty(),
                            onFilter = {
                                lifecycleScope.launch {
                                    listPickerLauncher.launch(requireContext(), selectedFilter = getFilter())
                                }
                            },
                            onTheme = { page = Page.THEME },
                            onSort = ::openSort,
                            onColor = { page = Page.COLOR },
                            onDueDate = { page = Page.DUE_DATE },
                            reconfigure = ::reconfigure,
                        )
                        Page.THEME -> {
                            val options = if (preS() || !inventory.hasPro) themeNames.dropLast(1) else themeNames
                            WidgetOptionPicker(
                                options = options,
                                selectedIndex = state.themeIndex,
                                onSelect = {
                                    state.setTheme(it)
                                    page = Page.MAIN
                                },
                            )
                        }
                        Page.DUE_DATE -> WidgetOptionPicker(
                            options = dueDateNames,
                            selectedIndex = dueDateValues.indexOf(state.dueDatePosition),
                            onSelect = {
                                dueDateValues.getOrNull(it)?.let(state::selectDueDatePosition)
                                page = Page.MAIN
                            },
                        )
                        Page.COLOR -> {
                            val colors = remember {
                                colorProvider.getWidgetColors().map {
                                    PickerColor(it.originalColor, it.primaryColor, it.colorOnPrimary, it.isFree)
                                }
                            }
                            ColorPicker(
                                hasPro = inventory.purchasedThemes(),
                                colors = colors,
                                onSelected = {
                                    state.setColor(it.originalColor)
                                    page = Page.MAIN
                                },
                                onSubscribe = {
                                    startActivity(
                                        Intent(requireContext(), PurchaseActivity::class.java)
                                            .putExtra(PurchaseActivity.EXTRA_SOURCE, "colors")
                                    )
                                },
                                onColorWheelSelected = {
                                    ColorWheelPicker.newColorWheel(REQUEST_KEY_COLOR, state.headerColor)
                                        .show(parentFragmentManager, FRAG_TAG_COLOR_PICKER)
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateToolbar()
        updateFilter()
    }

    override fun onPause() {
        super.onPause()
        reconfigure()
    }

    private fun updateToolbar() {
        val activity = activity as? BasePreferences ?: return
        val scheme = theme.colorScheme(activity)
        val surfaceColor = scheme.surface.toArgb()
        activity.toolbar.setTitleTextColor(scheme.onSurface.toArgb())
        activity.toolbar.navigationIcon?.mutate()?.setTint(scheme.onSurface.toArgb())
        activity.toolbar.title = getString(page.title)
        activity.toolbar.setBackgroundColor(surfaceColor)
        (activity.toolbar.parent as? View)?.setBackgroundColor(surfaceColor)
    }

    private fun reconfigure() {
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            localBroadcastManager.reconfigureWidget(appWidgetId)
        }
    }

    private fun openSort() {
        lifecycleScope.launch {
            val filter = getFilter()
            requireActivity().startActivity(
                SortSettingsActivity.getIntent(
                    requireActivity(),
                    filter.supportsManualSort(),
                    filter is AstridOrderingFilter,
                    appWidgetId,
                    completedAndHiddenEnabled = filter.supportsHiddenTasks(),
                )
            )
        }
    }

    private fun updateFilter() = lifecycleScope.launch {
        filterTitle = getFilter().title
    }

    private suspend fun getFilter(): Filter =
        defaultFilterProvider.getFilterFromPreference(widgetPreferences.filterId)
}
