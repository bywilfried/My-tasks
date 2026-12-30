package org.tasks.widget

import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.todoroo.astrid.activity.MainActivity.Companion.FINISH_AFFINITY
import com.todoroo.astrid.activity.MainActivity.Companion.CREATE_TAG_GROUP
import com.todoroo.astrid.service.TaskCreator
import org.tasks.data.dao.TaskDao
import org.tasks.data.TaskSaver
import org.tasks.injection.ApplicationScope
import org.tasks.service.TaskCompleter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.tasks.R
import org.tasks.analytics.Firebase
import org.tasks.dialogs.BaseDateTimePicker.OnDismissHandler
import org.tasks.dialogs.confirmCompletion
import org.tasks.dialogs.DateTimePicker.Companion.newDateTimePicker
import org.tasks.filters.Filter
import org.tasks.intents.TaskIntents
import org.tasks.preferences.DefaultFilterProvider
import org.tasks.preferences.Preferences
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class WidgetClickActivity : AppCompatActivity(), OnDismissHandler {
    @Inject lateinit var taskCompleter: TaskCompleter
    @Inject lateinit var taskDao: TaskDao
    @Inject lateinit var taskSaver: TaskSaver
    @Inject lateinit var widgetManager: AppWidgetManager
    @Inject lateinit var preferences: Preferences
    @Inject lateinit var firebase: Firebase
    @Inject lateinit var defaultFilterProvider: DefaultFilterProvider
    @Inject @ApplicationScope lateinit var appScope: CoroutineScope

    private val widgetId: Int
        get() = intent.getIntExtra(EXTRA_WIDGET, -1)

    private suspend fun widgetFilter(): Filter =
        defaultFilterProvider.getFilterFromPreference(
            WidgetPreferences(applicationContext, preferences, widgetId).filterId
        )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val intent = intent
        val action = intent.action
        if (action.isNullOrEmpty()) {
            finish()
            return
        }
        Log.i("TasksWidgetRefresh", "click widget=$widgetId action=$action task=${intent.getLongExtra(EXTRA_TASK_ID, 0L)}")
        when (action) {
            COMPLETE_TASK -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, 0L)
                val completed = intent.getBooleanExtra(EXTRA_COMPLETED, false)
                Timber.tag("$action taskId=$taskId completed=$completed")
                logWidgetClick("complete_task")
                lifecycleScope.launch {
                    if (taskId > 0) {
                        val choice = confirmCompletion(taskCompleter.completionPrompt(taskId, completed))
                        if (choice != null) {
                            appScope.launch {
                                if (taskCompleter.setInteractiveComplete(taskId, completed, choice)) {
                                    refreshClickedWidget("complete_task", taskId)
                                    firebase.completeTask("widget")
                                }
                            }
                        }
                    }
                    finish()
                }
            }
            EDIT_TASK -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, 0L)
                Timber.tag("$action taskId=$taskId widgetId=$widgetId")
                logWidgetClick("edit_task")
                lifecycleScope.launch {
                    if (taskId > 0) {
                        val filter = widgetFilter()
                        val task = taskDao.fetch(taskId)
                        startActivity(
                            TaskIntents
                                .getEditTaskIntent(this@WidgetClickActivity, filter, task)
                                .putExtra(FINISH_AFFINITY, true)
                        )
                    }
                    finish()
                }
            }
            OPEN_TASK_LIST -> {
                Timber.tag("$action widgetId=$widgetId")
                logWidgetClick("open_list")
                lifecycleScope.launch {
                    val filter = widgetFilter()
                    startActivity(
                        TaskIntents
                            .getTaskListIntent(this@WidgetClickActivity, filter)
                            .putExtra(FINISH_AFFINITY, true)
                    )
                    finish()
                }
            }
            TOGGLE_SUBTASKS -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, 0L)
                val collapsed = intent.getBooleanExtra(EXTRA_COLLAPSED, false)
                Timber.d("$action collapsed=$collapsed taskId=$taskId")
                logWidgetClick("toggle_subtasks")
                if (taskId > 0) {
                    appScope.launch {
                        taskSaver.setCollapsed(taskId, collapsed)
                        refreshClickedWidget("toggle_subtasks", taskId)
                    }
                }
                finish()
            }
            RESCHEDULE_TASK -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, 0L)
                Timber.d("$action taskId=$taskId")
                logWidgetClick("reschedule")
                val fragmentManager = supportFragmentManager
                if (fragmentManager.findFragmentByTag(FRAG_TAG_DATE_TIME_PICKER) == null) {
                    lifecycleScope.launch {
                        val task = taskDao.fetch(taskId)
                        if (task != null) {
                            newDateTimePicker(
                                preferences.getBoolean(
                                    R.string.p_auto_dismiss_datetime_widget,
                                    false
                                ),
                                task
                            )
                                .show(fragmentManager, FRAG_TAG_DATE_TIME_PICKER)
                        } else {
                            finish()
                        }
                    }
                }
            }
            ADD_GROUP_TASK -> {
                val group = intent.getLongExtra(EXTRA_GROUP, -1)
                lifecycleScope.launch {
                    val filter = widgetFilter()
                    if (TaskCreator.canCreateInTagGroup(filter, group)) {
                        startActivity(
                            TaskIntents.getNewTaskIntent(this@WidgetClickActivity, filter, "widget_tag_group")
                                .putExtra(CREATE_TAG_GROUP, group)
                                .putExtra(FINISH_AFFINITY, true)
                        )
                    }
                    finish()
                }
            }
            TOGGLE_GROUP -> {
                val group = intent.getLongExtra(EXTRA_GROUP, -1)
                val setCollapsed = intent.getBooleanExtra(EXTRA_COLLAPSED, false)
                Timber.d("$action widgetId=$widgetId group=$group collapsed=$setCollapsed")
                logWidgetClick("toggle_group")
                val widgetPreferences =
                    WidgetPreferences(applicationContext, preferences, widgetId)
                val collapsed = widgetPreferences.collapsed.toMutableSet()
                if (setCollapsed) {
                    collapsed.add(group)
                } else {
                    collapsed.remove(group)
                }
                widgetPreferences.collapsed = collapsed
                // Group expansion is a preference of this widget, not a task change.
                refreshClickedWidget("toggle_group", group)
                finish()
            }
            else -> {
                Timber.e("Unknown action $action")
                finish()
            }
        }
    }

    private fun refreshClickedWidget(action: String, id: Long) {
        Log.i("TasksWidgetRefresh", "click applied widget=$widgetId action=$action id=$id")
        if (widgetId > 0) widgetManager.refreshContents(widgetId)
    }

    private fun logWidgetClick(type: String) {
        firebase.logEvent(
            R.string.event_widget_click,
            R.string.param_type to type,
            R.string.param_widget_id to widgetId,
        )
    }

    override fun onDismiss() {
        finish()
    }

    companion object {
        const val COMPLETE_TASK = "COMPLETE_TASK"
        const val EDIT_TASK = "EDIT_TASK"
        const val OPEN_TASK_LIST = "OPEN_TASK_LIST"
        const val TOGGLE_SUBTASKS = "TOGGLE_SUBTASKS"
        const val RESCHEDULE_TASK = "RESCHEDULE_TASK"
        const val TOGGLE_GROUP = "TOGGLE_GROUP"
        const val ADD_GROUP_TASK = "ADD_GROUP_TASK"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_COLLAPSED = "extra_collapsed"
        const val EXTRA_COMPLETED = "extra_completed"
        const val EXTRA_GROUP = "extra_group"
        const val EXTRA_WIDGET = "extra_widget"
        private const val FRAG_TAG_DATE_TIME_PICKER = "frag_tag_date_time_picker"
    }
}
