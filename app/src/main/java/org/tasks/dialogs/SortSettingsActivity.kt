package org.tasks.dialogs

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.jetbrains.compose.resources.stringResource as sharedStringResource
import org.tasks.R
import org.tasks.activities.NavigationDrawerCustomization
import org.tasks.compose.FullScreenPage
import org.tasks.compose.settings.SettingsItemCard
import org.tasks.compose.sort.BottomSheetContent
import org.tasks.compose.sort.SortPicker
import org.tasks.compose.sort.SortSheetContent
import org.tasks.compose.sort.completedOptions
import org.tasks.compose.sort.groupOptions
import org.tasks.compose.sort.subtaskOptions
import org.tasks.data.dao.TagDataDao
import org.tasks.data.entity.TagData
import org.tasks.themes.TasksSettingsTheme
import org.tasks.themes.Theme
import javax.inject.Inject
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.completed
import tasks.kmp.generated.resources.sort_grouping
import tasks.kmp.generated.resources.sort_sorting
import tasks.kmp.generated.resources.subtasks

private enum class SortPage {
    MAIN, GROUP, SORT, COMPLETED, SUBTASK, EMPTY_TAGS,
}

@AndroidEntryPoint
class SortSettingsActivity : ComponentActivity() {

    @Inject lateinit var theme: Theme
    @Inject lateinit var tagDataDao: TagDataDao

    private val viewModel: SortSettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TasksSettingsTheme(
                theme = theme.themeBase.index,
                primary = theme.themeColor.primaryColor,
            ) {
                val state = viewModel.state.collectAsStateWithLifecycle().value
                var page by rememberSaveable { mutableStateOf(SortPage.MAIN) }
                var tagSelection by rememberSaveable { mutableStateOf<ArrayList<String>?>(null) }
                var tagReload by rememberSaveable { mutableStateOf(0) }
                val mainScroll = rememberScrollState()
                val pickerScroll = key(page) { rememberScrollState() }
                val tagEditor = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                    tagReload++
                }
                val goBack: () -> Unit = {
                    if (page == SortPage.MAIN) finishWithResult() else page = SortPage.MAIN
                }
                BackHandler(onBack = goBack)

                if (page == SortPage.EMPTY_TAGS) {
                    val tags by produceState<List<TagData>?>(initialValue = null, key1 = tagReload) {
                        value = null
                        value = tagDataDao.tagDataOrderedByName()
                    }
                    EmptyTagGroupSelectionPage(
                        tags = tags,
                        selection = tagSelection?.toSet(),
                        onSelectionChange = { tagSelection = it?.let { ids -> ArrayList(ids) } },
                        onBack = goBack,
                        onSave = {
                            viewModel.setEmptyTagGroupSelection(it)
                            page = SortPage.MAIN
                        },
                        onManage = {
                            // Persist the draft before entering management, then reload the labels on return.
                            tagSelection = it?.let { ids -> ArrayList(ids) }
                            viewModel.setEmptyTagGroupSelection(it)
                            tagEditor.launch(Intent(this@SortSettingsActivity, NavigationDrawerCustomization::class.java))
                        },
                    )
                } else {
                    val title = when (page) {
                        SortPage.MAIN -> stringResource(R.string.sort_options)
                        SortPage.GROUP -> sharedStringResource(Res.string.sort_grouping)
                        SortPage.SORT -> sharedStringResource(Res.string.sort_sorting)
                        SortPage.COMPLETED -> sharedStringResource(Res.string.completed)
                        SortPage.SUBTASK -> sharedStringResource(Res.string.subtasks)
                        SortPage.EMPTY_TAGS -> stringResource(R.string.show_empty_tag_groups)
                    }
                    FullScreenPage(title = title, onBack = goBack) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(if (page == SortPage.MAIN) mainScroll else pickerScroll)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            SettingsItemCard {
                                when (page) {
                                    SortPage.MAIN -> BottomSheetContent(
                                        groupMode = state.groupMode,
                                        sortMode = state.sortMode,
                                        completedMode = state.completedMode,
                                        subtaskMode = state.subtaskMode,
                                        sortAscending = state.sortAscending,
                                        groupAscending = state.groupAscending,
                                        completedAscending = state.completedAscending,
                                        subtaskAscending = state.subtaskAscending,
                                        manualSort = state.manualSort && manualEnabled,
                                        astridSort = state.astridSort && astridEnabled,
                                        completedAtBottom = state.completedAtBottom,
                                        showCompletedSection = state.showCompletedSection,
                                        setShowCompletedSection = viewModel::setShowCompletedSection,
                                        showCompleted = state.showCompleted,
                                        showCompletedSubtasks = state.showCompletedSubtasks,
                                        completedSubtasksInSection = state.completedSubtasksInSection,
                                        showHidden = state.showHidden,
                                        showCompletedAndHiddenOptions = showCompletedAndHiddenOptions,
                                        completedAndHiddenEnabled = completedAndHiddenEnabled,
                                        setSortAscending = { viewModel.setSortAscending(it) },
                                        setGroupAscending = { viewModel.setGroupAscending(it) },
                                        setCompletedAscending = { viewModel.setCompletedAscending(it) },
                                        setSubtaskAscending = { viewModel.setSubtaskAscending(it) },
                                        setCompletedAtBottom = { viewModel.setCompletedAtBottom(it) },
                                        setShowCompleted = { viewModel.setShowCompleted(it) },
                                        setCompletedSubtasks = viewModel::setCompletedSubtasks,
                                        setShowHidden = { viewModel.setShowHidden(it) },
                                        clickGroupMode = { page = SortPage.GROUP },
                                        clickSortMode = { page = SortPage.SORT },
                                        clickCompletedMode = { page = SortPage.COMPLETED },
                                        clickSubtaskMode = { page = SortPage.SUBTASK },
                                        tagGroupOptions = {
                                            Row(
                                                modifier = Modifier.fillMaxWidth()
                                                    .clickable { viewModel.setShowEmptyTagGroups(!state.showEmptyTagGroups) }
                                                    .padding(horizontal = 16.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.show_empty_tag_groups),
                                                    modifier = Modifier.weight(1f),
                                                    style = MaterialTheme.typography.bodyLarge,
                                                )
                                                Switch(
                                                    checked = state.showEmptyTagGroups,
                                                    onCheckedChange = viewModel::setShowEmptyTagGroups,
                                                )
                                            }
                                            if (state.showEmptyTagGroups) {
                                                TextButton(
                                                    onClick = {
                                                        tagSelection = state.emptyTagGroupSelection?.let { ArrayList(it) }
                                                        page = SortPage.EMPTY_TAGS
                                                    },
                                                    modifier = Modifier.padding(horizontal = 16.dp),
                                                ) {
                                                    val count = state.emptyTagGroupSelection?.size
                                                    Text(stringResource(R.string.tags) + (count?.let { " ($it)" } ?: ""))
                                                }
                                            }
                                        },
                                    )

                                    SortPage.GROUP -> SortPicker(
                                        selected = state.groupMode,
                                        options = groupOptions,
                                        onClick = {
                                            viewModel.setGroupMode(it)
                                            page = SortPage.MAIN
                                        },
                                    )

                                    SortPage.SORT -> SortSheetContent(
                                        manualSortEnabled = manualEnabled,
                                        astridSortEnabled = astridEnabled,
                                        setManualSort = {
                                            viewModel.setManual(true)
                                            page = SortPage.MAIN
                                        },
                                        setAstridSort = {
                                            viewModel.setAstrid(true)
                                            page = SortPage.MAIN
                                        },
                                        manualSortSelected = (manualEnabled && state.manualSort) || (astridEnabled && state.astridSort),
                                        selected = state.sortMode,
                                        onSelected = {
                                            viewModel.setSortMode(it)
                                            page = SortPage.MAIN
                                        },
                                    )

                                    SortPage.COMPLETED -> SortPicker(
                                        selected = state.completedMode,
                                        options = completedOptions,
                                        onClick = {
                                            viewModel.setCompletedMode(it)
                                            page = SortPage.MAIN
                                        },
                                    )

                                    SortPage.SUBTASK -> SortPicker(
                                        selected = state.subtaskMode,
                                        options = subtaskOptions,
                                        onClick = {
                                            viewModel.setSubtaskMode(it)
                                            page = SortPage.MAIN
                                        },
                                    )

                                    SortPage.EMPTY_TAGS -> Unit
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun finishWithResult() {
        setResult(
            RESULT_OK,
            Intent()
                .putExtra(EXTRA_FORCE_RELOAD, viewModel.forceReload)
                .putExtra(EXTRA_CHANGED_GROUP, viewModel.changedGroup),
        )
        finish()
    }

    private val manualEnabled: Boolean by lazy {
        intent.getBooleanExtra(EXTRA_MANUAL_ORDER, false)
    }

    private val astridEnabled: Boolean by lazy {
        intent.getBooleanExtra(EXTRA_ASTRID_ORDER, false)
    }

    private val showCompletedAndHiddenOptions: Boolean by lazy {
        intent.getBooleanExtra(EXTRA_SHOW_COMPLETED_AND_HIDDEN_OPTIONS, true)
    }

    private val completedAndHiddenEnabled: Boolean by lazy {
        intent.getBooleanExtra(EXTRA_COMPLETED_AND_HIDDEN_ENABLED, true)
    }

    companion object {
        const val EXTRA_MANUAL_ORDER = "extra_manual_order"
        const val EXTRA_ASTRID_ORDER = "extra_astrid_order"
        const val EXTRA_SHOW_COMPLETED_AND_HIDDEN_OPTIONS = "extra_show_completed_and_hidden_options"
        const val EXTRA_COMPLETED_AND_HIDDEN_ENABLED = "extra_completed_and_hidden_enabled"
        const val EXTRA_WIDGET_ID = "extra_widget_id"
        const val EXTRA_FILTER_KEY = "extra_filter_key"
        const val EXTRA_SOURCE = "extra_source"
        const val EXTRA_FORCE_RELOAD = "extra_force_reload"
        const val EXTRA_CHANGED_GROUP = "extra_changed_group"
        const val WIDGET_NONE = -1

        fun getIntent(
            context: Context,
            manualOrderEnabled: Boolean,
            astridOrderEnabled: Boolean,
            widgetId: Int? = null,
            filterKey: String? = null,
            showCompletedAndHiddenOptions: Boolean = true,
            completedAndHiddenEnabled: Boolean = true,
        ) = Intent(context, SortSettingsActivity::class.java)
            .putExtra(EXTRA_MANUAL_ORDER, manualOrderEnabled)
            .putExtra(EXTRA_ASTRID_ORDER, astridOrderEnabled)
            .putExtra(EXTRA_SHOW_COMPLETED_AND_HIDDEN_OPTIONS, showCompletedAndHiddenOptions)
            .putExtra(EXTRA_COMPLETED_AND_HIDDEN_ENABLED, completedAndHiddenEnabled)
            .putExtra(EXTRA_FILTER_KEY, filterKey)
            .apply {
                widgetId?.let {
                    putExtra(EXTRA_WIDGET_ID, it)
                }
            }
    }
}
