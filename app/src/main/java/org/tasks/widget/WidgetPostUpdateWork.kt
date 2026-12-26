package org.tasks.widget

import android.appwidget.AppWidgetManager as PlatformAppWidgetManager
import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import org.tasks.analytics.Firebase
import org.tasks.injection.BaseWorker
import java.util.concurrent.TimeUnit

/**
 * One recovery publish after an APK replacement on the legacy widget adapter.
 * WorkManager keeps this request alive even if the package-replaced receiver
 * has already returned. BaseWorker waits for database upgrades to finish.
 *
 * Not triggered by ordinary task edits or widget configuration changes.
 */
@HiltWorker
class WidgetPostUpdateWork @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    firebase: Firebase,
    private val widgetManager: AppWidgetManager,
    private val renderer: WidgetRenderer,
) : BaseWorker(context, workerParams, firebase) {

    override suspend fun run(): Result {
        val manager = PlatformAppWidgetManager.getInstance(context) ?: return Result.success()
        // Read the current ids at execution time, not the ids captured during installation.
        val ids = widgetManager.widgetIds
        if (ids.isEmpty()) return Result.success()
        Log.i("TasksWidgetRefresh", "post-replacement recovery ids=${ids.joinToString()}")
        // update() forces a full RemoteViews publish followed by legacy adapter invalidation.
        renderer.update(manager, ids.toList()) { manager.getAppWidgetOptions(it) }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "widget_post_package_update"
        private const val DELAY_SECONDS = 5L

        fun enqueue(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<WidgetPostUpdateWork>()
                    .setInitialDelay(DELAY_SECONDS, TimeUnit.SECONDS)
                    .build(),
            )
        }
    }
}
