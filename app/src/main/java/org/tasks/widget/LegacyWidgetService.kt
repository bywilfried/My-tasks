package org.tasks.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.core.widget.RemoteViewsCompat.RemoteCollectionItems
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import timber.log.Timber
import javax.inject.Inject

/** API < 31: supply live rows without marshaling RemoteViews across APK updates. */
@AndroidEntryPoint
class LegacyWidgetService : RemoteViewsService() {
    @Inject lateinit var widgetRows: WidgetRows

    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        return object : RemoteViewsFactory {
            @Volatile private var items: RemoteCollectionItems? = null

            override fun onCreate() {
                reload()
            }

            override fun onDataSetChanged() {
                reload()
            }

            private fun reload() {
                if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
                try {
                    items = runBlocking(Dispatchers.IO) { widgetRows.build(widgetId) }
                    Timber.d("LegacyWidgetService loaded ${items?.itemCount} rows for widget $widgetId")
                } catch (e: Exception) {
                    Timber.e(e, "LegacyWidgetService failed to load widget $widgetId")
                }
            }

            override fun onDestroy() { items = null }
            override fun getCount() = items?.itemCount ?: 0
            override fun getViewAt(position: Int): RemoteViews? =
                items?.takeIf { position in 0 until it.itemCount }?.getItemView(position)
            override fun getLoadingView(): RemoteViews? = null
            override fun getViewTypeCount() = TasksWidgetBuilder.VIEW_TYPE_COUNT
            override fun getItemId(position: Int): Long =
                items?.takeIf { position in 0 until it.itemCount }?.getItemId(position) ?: position.toLong()
            override fun hasStableIds() = false
        }
    }

    companion object {
        fun adapterIntent(context: Context, widgetId: Int): Intent =
            Intent(context, LegacyWidgetService::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                .apply { data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME)) }
    }
}
