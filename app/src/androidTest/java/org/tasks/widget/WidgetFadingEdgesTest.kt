package org.tasks.widget

import android.content.Context
import android.graphics.Color
import android.widget.FrameLayout
import android.widget.ListView
import android.widget.RemoteViews
import androidx.test.annotation.UiThreadTest
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.tasks.R

@RunWith(AndroidJUnit4::class)
class WidgetFadingEdgesTest {
    @Test
    @UiThreadTest
    fun widgetLayoutsUseNativeFadingAndKeepTheSameRemoteViewsTargets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for ((layout, enabled) in listOf(
            R.layout.scrollable_widget to false,
            R.layout.scrollable_widget_fading to true,
        )) {
            val root = RemoteViews(context.packageName, layout).apply {
                setTextViewText(R.id.widget_title, "Tasks")
                setInt(R.id.list_view, "setBackgroundColor", 0x80303030.toInt())
            }.apply(context, FrameLayout(context))
            val list = root.findViewById<ListView>(R.id.list_view)
            assertEquals(enabled, list.isVerticalFadingEdgeEnabled)
            assertNotNull(root.findViewById<android.view.View>(R.id.widget_header))
            assertNotNull(root.findViewById<android.view.View>(R.id.empty_view))
            if (enabled) {
                assertTrue(list.verticalFadingEdgeLength > 0)
                assertEquals(Color.TRANSPARENT, list.cacheColorHint)
            }
        }
    }
}
