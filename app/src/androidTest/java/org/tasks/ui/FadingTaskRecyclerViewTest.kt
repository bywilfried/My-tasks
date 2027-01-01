package org.tasks.ui

import android.content.Context
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.annotation.UiThreadTest
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FadingTaskRecyclerViewTest {
    @Test
    @UiThreadTest
    fun onlyEdgesWithHiddenRowsFade() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val list = FadingTaskRecyclerView(context).apply {
            layoutManager = LinearLayoutManager(context)
            adapter = Rows(10)
            itemAnimator = null
            setPadding(0, 0, 40, 40)
            clipToPadding = false
            isVerticalFadingEdgeEnabled = true
            setFadingEdgeLength(20)
        }
        layout(list, 0)
        assertEquals(0f, strength(list, "getTopFadingEdgeStrength"), 0f)
        assertTrue(strength(list, "getBottomFadingEdgeStrength") > 0f)

        layout(list, 4)
        assertTrue(strength(list, "getTopFadingEdgeStrength") > 0f)
        assertTrue(strength(list, "getBottomFadingEdgeStrength") > 0f)

        layout(list, 9)
        assertTrue(strength(list, "getTopFadingEdgeStrength") > 0f)
        assertEquals(0f, strength(list, "getBottomFadingEdgeStrength"), 0f)

        list.adapter = Rows(2)
        layout(list, 0)
        assertEquals(0f, strength(list, "getTopFadingEdgeStrength"), 0f)
        assertEquals(0f, strength(list, "getBottomFadingEdgeStrength"), 0f)
    }

    private fun layout(list: FadingTaskRecyclerView, position: Int) {
        (list.layoutManager as LinearLayoutManager).scrollToPositionWithOffset(position, 0)
        list.measure(
            View.MeasureSpec.makeMeasureSpec(240, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY),
        )
        list.layout(0, 0, 240, 200)
        // Refresh the native drawing bounds, just as View.draw does before
        // asking for the protected fading-edge strengths.
        list.javaClass.getDeclaredMethod("isPaddingOffsetRequired").apply {
            isAccessible = true
        }.invoke(list)
    }

    private fun strength(list: FadingTaskRecyclerView, method: String): Float =
        list.javaClass.getDeclaredMethod(method).apply { isAccessible = true }.invoke(list) as Float

    private class Rows(private val count: Int) : RecyclerView.Adapter<Rows.Row>() {
        class Row(view: View) : RecyclerView.ViewHolder(view)
        override fun getItemCount() = count
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Row(
            View(parent.context).apply {
                layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 60)
            }
        )
        override fun onBindViewHolder(holder: Row, position: Int) = Unit
    }
}
