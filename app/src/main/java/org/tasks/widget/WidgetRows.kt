package org.tasks.widget

import android.content.Context
import androidx.core.widget.RemoteViewsCompat.RemoteCollectionItems
import com.todoroo.astrid.subtasks.SubtasksHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import org.tasks.data.dao.TaskDao
import org.tasks.filters.Filter
import org.tasks.markdown.MarkdownProvider
import org.tasks.preferences.DefaultFilterProvider
import org.tasks.preferences.Preferences
import org.tasks.tasklist.HeaderFormatter
import javax.inject.Inject
import javax.inject.Provider

/** Shared row builder for native collections and the Android 11-and-earlier adapter. */
class WidgetRows @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: Preferences,
    private val defaultFilterProvider: DefaultFilterProvider,
    private val subtasksHelper: SubtasksHelper,
    private val taskDao: TaskDao,
    private val chipProvider: Provider<WidgetChipProvider>,
    private val markdownProvider: MarkdownProvider,
    private val headerFormatter: HeaderFormatter,
) {
    suspend fun build(
        id: Int,
        widgetPreferences: WidgetPreferences = WidgetPreferences(context, preferences, id),
        filter: Filter? = null,
    ): RemoteCollectionItems = TasksWidgetBuilder(
        subtasksHelper = subtasksHelper,
        widgetPreferences = widgetPreferences,
        filter = filter ?: defaultFilterProvider.getFilterFromPreference(widgetPreferences.filterId),
        context = context,
        widgetId = id,
        taskDao = taskDao,
        chipProvider = chipProvider.get(),
        markdown = markdownProvider.markdown(false),
        headerFormatter = headerFormatter,
    ).buildItems()
}
