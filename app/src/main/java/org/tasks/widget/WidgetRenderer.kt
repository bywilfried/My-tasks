package org.tasks.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Parcel
import android.text.format.Formatter
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import androidx.core.widget.RemoteViewsCompat
import androidx.core.widget.RemoteViewsCompat.RemoteCollectionItems
import com.todoroo.andlib.utility.AndroidUtilities.atLeastS
import com.todoroo.astrid.activity.MainActivity.Companion.FINISH_AFFINITY
import com.todoroo.astrid.subtasks.SubtasksHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.tasks.R
import org.tasks.compose.FilterSelectionActivity
import org.tasks.data.dao.TaskDao
import org.tasks.extensions.estimateParcelSize
import org.tasks.extensions.setBackgroundColor
import org.tasks.extensions.setColorFilter
import org.tasks.extensions.setRipple
import org.tasks.filters.Filter
import org.tasks.injection.ApplicationScope
import org.tasks.intents.TaskIntents
import org.tasks.markdown.MarkdownProvider
import org.tasks.preferences.DefaultFilterProvider
import org.tasks.preferences.Preferences
import org.tasks.tasklist.HeaderFormatter
import org.tasks.themes.ThemeColor
import timber.log.Timber
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WidgetRenderer @Inject constructor(
    private val preferences: Preferences,
    private val defaultFilterProvider: DefaultFilterProvider,
    @ApplicationContext private val context: Context,
    private val subtasksHelper: SubtasksHelper,
    private val taskDao: TaskDao,
    private val chipProvider: WidgetChipProvider,
    private val markdownProvider: MarkdownProvider,
    private val headerFormatter: HeaderFormatter,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val updateLock = Mutex()

    // Merge duplicate direct requests while a render is in progress. Never delay the first request.
    private val pendingUpdates = linkedMapOf<Int, Boolean>()
    // Only trust an adapter that has been fully published in this process.
    private val published = mutableMapOf<Int, PublishedWidget>()
    private val refreshSignal = Channel<Unit>(Channel.CONFLATED)

    init {
        scope.launch(Dispatchers.IO) {
            for (ignored in refreshSignal) {
                val updates = synchronized(pendingUpdates) {
                    pendingUpdates.toMap().also { pendingUpdates.clear() }
                }
                if (updates.isEmpty()) continue
                val manager = AppWidgetManager.getInstance(context) ?: continue
                Log.i("TasksWidgetRefresh", "direct start ids=${updates.keys.joinToString()}")
                render(manager, updates) { manager.getAppWidgetOptions(it) }
            }
        }
    }

    /** Internal refreshes do not need to wait for an Android broadcast to be delivered. */
    fun requestUpdate(ids: IntArray, full: Boolean = true) {
        synchronized(pendingUpdates) {
            ids.forEach { id ->
                // Configuration updates must not be downgraded by a subsequent task refresh.
                pendingUpdates[id] = full || pendingUpdates[id] == true
            }
        }
        refreshSignal.trySend(Unit)
    }

    suspend fun update(
        appWidgetManager: AppWidgetManager,
        appWidgetIds: List<Int>,
        options: (Int) -> Bundle,
    ) = render(appWidgetManager, appWidgetIds.associateWith { true }, options)

    private suspend fun render(
        appWidgetManager: AppWidgetManager,
        updates: Map<Int, Boolean>,
        options: (Int) -> Bundle,
    ) {
        updateLock.withLock {
            updates.forEach { (id, forceFull) ->
                try {
                    // A queued refresh may outlive a removed widget.
                    if (appWidgetManager.getAppWidgetInfo(id) == null) {
                        published.remove(id)
                        return@forEach
                    }
                    val widget = createWidget(context, id, options(id))
                    val previous = published[id]
                    val fingerprint = widget.items.fingerprint()
                    val needsFull = forceFull || previous?.header != widget.header
                    if (!needsFull && fingerprint != null &&
                        previous?.fingerprint?.contentEquals(fingerprint) == true
                    ) {
                        Log.i("TasksWidgetRefresh", "unchanged widget=$id")
                        return@forEach
                    }

                    // On Android 11 and older, AndroidX stores the collection for the
                    // existing adapter and notifies the host here. Replacing the whole
                    // layout on every task change causes unnecessary rebinds and flicker.
                    RemoteViewsCompat.setRemoteAdapter(
                        context = context,
                        remoteViews = widget.views,
                        appWidgetId = id,
                        viewId = R.id.list_view,
                        items = widget.items,
                    )
                    if (needsFull || atLeastS()) {
                        Timber.d("Widget $id main layout: ${Formatter.formatShortFileSize(context, widget.views.estimateParcelSize().toLong())}")
                        appWidgetManager.updateAppWidget(id, widget.views)
                        // Preserve the post-publish invalidation for initial binding,
                        // package updates and configuration changes.
                        if (!atLeastS()) {
                            appWidgetManager.notifyAppWidgetViewDataChanged(id, R.id.list_view)
                        }
                        Log.i("TasksWidgetRefresh", "published widget=$id legacy=${!atLeastS()} full=true")
                    } else {
                        Log.i("TasksWidgetRefresh", "published widget=$id legacy=true full=false")
                    }
                    published[id] = PublishedWidget(widget.header, fingerprint)
                } catch (e: CancellationException) {
                    published.remove(id)
                    throw e
                } catch (e: Exception) {
                    published.remove(id)
                    Log.e("TasksWidgetRefresh", "failed widget=$id", e)
                    Timber.e(e)
                }
            }
        }
    }

    // Hash the rendered rows, including their fill-in intents, so a delayed broadcast
    // of an already-rendered task mutation does not invalidate the same list again.
    // If a row cannot be marshalled, refresh normally rather than skipping it.
    private fun RemoteCollectionItems.fingerprint(): ByteArray? {
        val parcel = Parcel.obtain()
        return try {
            parcel.writeInt(itemCount)
            parcel.writeInt(viewTypeCount)
            parcel.writeInt(if (hasStableIds()) 1 else 0)
            repeat(itemCount) { position ->
                parcel.writeLong(getItemId(position))
                getItemView(position).writeToParcel(parcel, 0)
            }
            MessageDigest.getInstance("SHA-256").digest(parcel.marshall())
        } catch (e: Exception) {
            Timber.d(e, "Could not fingerprint widget rows")
            null
        } finally {
            parcel.recycle()
        }
    }

    private data class HeaderKey(
        val settings: WidgetPreferences.WidgetHeaderSettings,
        val filterId: String?,
        val filterTitle: String,
        val writable: Boolean,
        val rowOpacity: Int,
        val footerOpacity: Int,
        val fadingEdges: Boolean,
        val densityDpi: Int,
        val fontScale: Float,
        val layoutDirection: Int,
    )

    private data class WidgetContent(
        val views: RemoteViews,
        val items: RemoteCollectionItems,
        val header: HeaderKey,
    )

    private data class PublishedWidget(
        val header: HeaderKey,
        val fingerprint: ByteArray?,
    )

    private suspend fun createWidget(context: Context, id: Int, options: Bundle): WidgetContent {
        val widgetPreferences = WidgetPreferences(context, preferences, id)
        val settings = widgetPreferences.getWidgetHeaderSettings()
        widgetPreferences.setCompact(
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH) < COMPACT_MAX
        )
        val filterId = widgetPreferences.filterId
        val filter = defaultFilterProvider.getFilterFromPreference(filterId)
        Timber.d("createWidget id=$id filter=$filter")

        val fadingEdges = widgetPreferences.fadingEdges
        val layout = if (fadingEdges) R.layout.scrollable_widget_fading else R.layout.scrollable_widget
        val remoteViews = RemoteViews(context.packageName, layout).apply {
            if (settings.showHeader) {
                setViewVisibility(R.id.widget_header, View.VISIBLE)
                setupHeader(settings, filter, id)
            } else {
                setViewVisibility(R.id.widget_header, View.GONE)
            }
            setBackgroundColor(
                viewId = R.id.list_view,
                color = settings.backgroundColor,
                opacity = widgetPreferences.rowOpacity,
            )
            setBackgroundColor(
                viewId = R.id.empty_view,
                color = settings.backgroundColor,
                opacity = widgetPreferences.footerOpacity,
            )
            setOnClickPendingIntent(R.id.empty_view, getOpenListIntent(context, filter, id))
            setPendingIntentTemplate(R.id.list_view, getPendingIntentTemplate(context))
        }

        val builder = TasksWidgetBuilder(
            subtasksHelper = subtasksHelper,
            widgetPreferences = widgetPreferences,
            filter = filter,
            context = context,
            widgetId = id,
            taskDao = taskDao,
            chipProvider = chipProvider,
            markdown = markdownProvider.markdown(false),
            headerFormatter = headerFormatter,
        )
        val items = builder.buildItems()
        val configuration = context.resources.configuration
        return WidgetContent(
            views = remoteViews,
            items = items,
            header = HeaderKey(
                settings = settings,
                filterId = filterId,
                filterTitle = filter.title.toString(),
                writable = filter.isWritable,
                rowOpacity = widgetPreferences.rowOpacity,
                footerOpacity = widgetPreferences.footerOpacity,
                fadingEdges = fadingEdges,
                densityDpi = configuration.densityDpi,
                fontScale = configuration.fontScale,
                layoutDirection = configuration.layoutDirection,
            ),
        )
    }

    private fun RemoteViews.setupHeader(
        widgetPreferences: WidgetPreferences.WidgetHeaderSettings,
        filter: Filter,
        id: Int,
    ) {
        val color = ThemeColor(context, widgetPreferences.color)
        setBackgroundColor(
            viewId = R.id.widget_header,
            color = color.primaryColor,
            opacity = widgetPreferences.headerOpacity,
        )
        val hPad = context.resources.getDimension(R.dimen.widget_padding).toInt()
        val vPad = widgetPreferences.headerSpacing
        setupButton(
            viewId = R.id.widget_change_list,
            enabled = widgetPreferences.showMenu,
            color = color,
            vPad = vPad,
            hPad = hPad,
            onClick = getChooseListIntent(context, filter, id),
        )
        setupButton(
            viewId = R.id.widget_reconfigure,
            enabled = widgetPreferences.showSettings,
            color = color,
            vPad = vPad,
            hPad = hPad,
            onClick = getWidgetConfigIntent(context, id),
        )
        setupButton(
            viewId = R.id.widget_button,
            enabled = filter.isWritable,
            color = color,
            vPad = vPad,
            hPad = hPad,
            onClick = getNewTaskIntent(context, filter, id),
        )

        setViewPadding(
            R.id.widget_title,
            if (widgetPreferences.showMenu) 0 else hPad, vPad, 0, vPad
        )
        setTextViewTextSize(R.id.widget_title, android.util.TypedValue.COMPLEX_UNIT_SP, widgetPreferences.headerFontSize)
        setTextColor(R.id.widget_title, color.colorOnPrimary)
        setOnClickPendingIntent(R.id.widget_title, getOpenListIntent(context, filter, id))
        setTextViewText(
            R.id.widget_title,
            if (widgetPreferences.showTitle) filter.title else null
        )
    }

    private fun RemoteViews.setupButton(
        viewId: Int,
        enabled: Boolean,
        color: ThemeColor,
        vPad: Int,
        hPad: Int,
        onClick: PendingIntent,
    ) {
        if (enabled) {
            setViewVisibility(viewId, View.VISIBLE)
            setColorFilter(viewId, color.colorOnPrimary)
            setViewPadding(viewId, hPad, vPad, hPad, vPad)
            setRipple(viewId, color.isDark)
            setOnClickPendingIntent(viewId, onClick)
        } else {
            setViewVisibility(viewId, View.GONE)
        }
    }

    private fun getPendingIntentTemplate(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, WidgetClickActivity::class.java),
            if (atLeastS())
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            else
                PendingIntent.FLAG_UPDATE_CURRENT
        )

    private fun getOpenListIntent(context: Context, filter: Filter, widgetId: Int): PendingIntent {
        val intent = TaskIntents.getTaskListIntent(context, filter)
        intent.action = "open_list"
        return PendingIntent.getActivity(
            context,
            widgetId,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun getNewTaskIntent(context: Context, filter: Filter, widgetId: Int): PendingIntent {
        val intent = TaskIntents.getNewTaskIntent(context, filter, "widget")
            .putExtra(FINISH_AFFINITY, true)
        intent.action = "new_task"
        return PendingIntent.getActivity(
            context,
            widgetId,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun getWidgetConfigIntent(context: Context, widgetId: Int): PendingIntent {
        val intent = Intent(context, WidgetConfigActivity::class.java)
        intent.flags = FLAGS
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        intent.action = "widget_settings"
        return PendingIntent.getActivity(
            context,
            widgetId,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun getChooseListIntent(context: Context, filter: Filter, widgetId: Int): PendingIntent {
        val intent = Intent(context, FilterSelectionActivity::class.java)
        intent.flags = FLAGS
        intent.putExtra(FilterSelectionActivity.EXTRA_FILTER, filter)
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        intent.action = "choose_list"
        return PendingIntent.getActivity(
            context,
            widgetId,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    companion object {
        private const val COMPACT_MAX = 275
        private const val FLAGS = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
}
