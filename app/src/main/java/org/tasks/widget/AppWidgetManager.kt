package org.tasks.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import timber.log.Timber
import javax.inject.Inject

class AppWidgetManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val appWidgetManager: AppWidgetManager? by lazy {
        AppWidgetManager.getInstance(context)
    }

    val widgetIds: IntArray
        get() = appWidgetManager
                ?.getAppWidgetIds(ComponentName(context, TasksWidget::class.java))
                ?: intArrayOf()

    fun rebuildWidgets(vararg appWidgetIds: Int) = requestUpdate(appWidgetIds, full = true)

    fun refreshContents(vararg appWidgetIds: Int) = requestUpdate(appWidgetIds, full = false)

    private fun requestUpdate(appWidgetIds: IntArray, full: Boolean) {
        if (appWidgetIds.isEmpty()) {
            return
        }
        Log.i("TasksWidgetRefresh", "request ids=${appWidgetIds.joinToString()} full=$full")
        Timber.d("rebuildWidgets(${appWidgetIds.joinToString()})")
        if (appWidgetManager == null) return
        EntryPointAccessors.fromApplication(context.applicationContext, WidgetRendererEntryPoint::class.java)
            .widgetRenderer()
            .requestUpdate(appWidgetIds, full)
    }

    // Keep platform delivery for package replacement, when no activity is running.
    fun updateWidgetsViaBroadcast() {
        val ids = widgetIds
        if (ids.isEmpty()) return
        val intent = Intent(context, TasksWidget::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            .apply { action = AppWidgetManager.ACTION_APPWIDGET_UPDATE }
        context.sendBroadcast(intent)
    }

    fun updateWidgets() {
        rebuildWidgets(*widgetIds)
    }

    fun exists(id: Int) = appWidgetManager?.getAppWidgetInfo(id) != null
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetRendererEntryPoint {
    fun widgetRenderer(): WidgetRenderer
}
