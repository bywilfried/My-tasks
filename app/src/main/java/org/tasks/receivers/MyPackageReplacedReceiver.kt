package org.tasks.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.tasks.location.RegisterGeofencesWork
import org.tasks.widget.AppWidgetManager
import org.tasks.widget.WidgetPostUpdateWork
import timber.log.Timber

class MyPackageReplacedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        Timber.d("Package replaced, re-registering geofences")
        RegisterGeofencesWork.enqueue(context)
        // Keep the immediate refresh. On the legacy collection adapter, the
        // host may still be rebinding the provider during package replacement.
        AppWidgetManager(context).updateWidgetsViaBroadcast()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            WidgetPostUpdateWork.enqueue(context)
        }
    }
}
