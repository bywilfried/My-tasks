package org.tasks.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.tasks.extensions.launchAsync
import org.tasks.injection.ApplicationScope
import org.tasks.preferences.Preferences
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class TasksWidget : AppWidgetProvider() {
    @Inject lateinit var preferences: Preferences
    @Inject lateinit var widgetUpdater: WidgetUpdater
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        Timber.d("onUpdate appWidgetIds=${appWidgetIds.joinToString { it.toString() }}")
        launchAsync(scope, Dispatchers.IO) {
            widgetUpdater.update(appWidgetManager, appWidgetIds.toList())
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        Timber.d("onDeleted appWidgetIds=${appWidgetIds.joinToString { it.toString() }}")
        appWidgetIds.forEach { id ->
            WidgetPreferences(context, preferences, id).delete()
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        Timber.d("onAppWidgetOptionsChanged appWidgetId=$appWidgetId")
        launchAsync(scope, Dispatchers.IO) {
            widgetUpdater.update(appWidgetManager, listOf(appWidgetId)) { newOptions }
        }
    }
}
