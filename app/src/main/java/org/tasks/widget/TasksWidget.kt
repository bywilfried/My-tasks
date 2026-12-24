package org.tasks.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import android.util.Log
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
    @Inject lateinit var renderer: WidgetRenderer
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        Log.i("TasksWidgetRefresh", "onUpdate ids=${appWidgetIds.joinToString()}")
        launchAsync(scope, Dispatchers.IO) {
            renderer.update(appWidgetManager, appWidgetIds.toList()) { appWidgetManager.getAppWidgetOptions(it) }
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
            renderer.update(appWidgetManager, listOf(appWidgetId)) { newOptions }
        }
    }
}
