package org.tasks.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.tasks.location.RegisterGeofencesWork
import org.tasks.widget.AppWidgetManager
import org.tasks.widget.WidgetRecoveryWork
import timber.log.Timber

class MyPackageReplacedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        Timber.d("Package replaced, re-registering geofences")
        RegisterGeofencesWork.enqueue(context)
        Timber.d("Package replaced, rebuilding existing task widgets")
        // Persist recovery before asking the launcher for the immediate refresh.
        WidgetRecoveryWork.enqueue(context)
        AppWidgetManager(context).updateWidgets()
    }
}
