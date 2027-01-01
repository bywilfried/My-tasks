package org.tasks.ui

import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.view.View
import android.view.ViewTreeObserver
import androidx.recyclerview.widget.RecyclerView

/**
 * Use Android's native fading edges, but align them with the visible list rather
 * than the large bottom padding used to keep rows clear of the floating button.
 */
class FadingTaskRecyclerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.recyclerview.R.attr.recyclerViewStyle,
) : RecyclerView(context, attrs, defStyleAttr) {

    var bottomOverlays: List<View> = emptyList()
    private val visibleBounds = Rect()
    private val rowBounds = Rect()
    private val listLocation = IntArray(2)
    private val overlayLocation = IntArray(2)
    private var fadeTop = 0
    private var fadeBottom = 0

    // The toolbar can animate independently of the list. Update its visible
    // edges on frames already being drawn, only invalidating when they move.
    private val preDraw = ViewTreeObserver.OnPreDrawListener {
        if (isVerticalFadingEdgeEnabled && isShown && childCount > 0 && updateFadeBounds()) {
            invalidate()
        }
        true
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnPreDrawListener(preDraw)
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnPreDrawListener(preDraw)
        super.onDetachedFromWindow()
    }

    override fun isPaddingOffsetRequired(): Boolean {
        updateFadeBounds()
        return true
    }

    private fun updateFadeBounds(): Boolean {
        val oldTop = fadeTop
        val oldBottom = fadeBottom
        if (!getLocalVisibleRect(visibleBounds)) {
            visibleBounds.set(0, 0, width, height)
        }
        fadeTop = visibleBounds.top
        fadeBottom = visibleBounds.bottom
        if (isAttachedToWindow) {
            getLocationInWindow(listLocation)
            for (overlay in bottomOverlays) {
                if (overlay.isShown && overlay.height > 0) {
                    overlay.getLocationInWindow(overlayLocation)
                    fadeBottom = minOf(fadeBottom, overlayLocation[1] - listLocation[1])
                }
            }
        }
        fadeBottom = fadeBottom.coerceAtLeast(fadeTop)
        return oldTop != fadeTop || oldBottom != fadeBottom
    }

    override fun getTopPaddingOffset() = fadeTop - paddingTop

    override fun getBottomPaddingOffset() = fadeBottom - height + paddingBottom

    override fun getTopFadingEdgeStrength(): Float {
        val manager = layoutManager ?: return 0f
        if (manager.childCount == 0 || manager.itemCount == 0) return 0f
        val first = manager.findViewByPosition(0) ?: return 1f
        manager.getDecoratedBoundsWithMargins(first, rowBounds)
        return strength(fadeTop - rowBounds.top)
    }

    override fun getBottomFadingEdgeStrength(): Float {
        val manager = layoutManager ?: return 0f
        if (manager.childCount == 0 || manager.itemCount == 0) return 0f
        val last = manager.findViewByPosition(manager.itemCount - 1) ?: return 1f
        manager.getDecoratedBoundsWithMargins(last, rowBounds)
        return strength(rowBounds.bottom - fadeBottom)
    }

    private fun strength(hiddenPixels: Int): Float =
        (hiddenPixels.toFloat() / verticalFadingEdgeLength.coerceAtLeast(1)).coerceIn(0f, 1f)
}
