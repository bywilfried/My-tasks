package org.tasks.widget

import android.appwidget.AppWidgetManager as SystemAppWidgetManager
import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkerParameters
import androidx.work.WorkManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import org.tasks.analytics.Firebase
import org.tasks.injection.BaseWorker
import timber.log.Timber
import java.util.concurrent.TimeUnit

/** Rebuild persistent widgets after the app and launcher have processed the APK replacement. */
@HiltWorker
class WidgetRecoveryWork @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    firebase: Firebase,
    private val widgetUpdater: WidgetUpdater,
    private val widgetManager: AppWidgetManager,
) : BaseWorker(context, workerParams, firebase) {

    override suspend fun run(): Result {
        val ids = widgetManager.widgetIds
        if (ids.isEmpty()) return Result.success()
        Timber.d("WidgetRecoveryWork rebuilding ${ids.joinToString()}")
        val success = widgetUpdater.update(SystemAppWidgetManager.getInstance(context), ids.toList())
        return if (success) Result.success() else resultOnException
    }

    override val resultOnException: Result
        get() = if (runAttemptCount < 2) Result.retry() else Result.failure()

    companion object {
        fun enqueue(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                "widget_recovery_after_update",
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<WidgetRecoveryWork>()
                    .setInitialDelay(3, TimeUnit.SECONDS)
                    .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.SECONDS)
                    .build(),
            )
        }
    }
}
