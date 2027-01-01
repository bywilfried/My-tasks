package org.tasks.ui

import android.content.Context
import android.graphics.Canvas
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
    private var topInsetAnchor: View? = null
    private var topInsetPx = 0

    /** The fragment stretches edge-to-edge as its toolbar collapses. */
    fun setTopViewportInset(anchor: View, insetPx: Int) {
        if (topInsetAnchor === anchor && topInsetPx == insetPx) return
        topInsetAnchor = anchor
        topInsetPx = insetPx.coerceAtLeast(0)
        invalidate()
    }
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
            topInsetAnchor?.let { anchor ->
                anchor.getLocationInWindow(overlayLocation)
                fadeTop = calculateFadeTop(
                    visibleTop = fadeTop,
                    listTopInWindow = listLocation[1],
                    anchorTopInWindow = overlayLocation[1],
                    insetPx = topInsetPx,
                )
            }
            for (overlay in bottomOverlays) {
                if (overlay.isShown && overlay.height > 0) {
                    overlay.getLocationInWindow(overlayLocation)
                    fadeBottom = minOf(fadeBottom, overlayLocation[1] - listLocation[1])
                }
            }
        }
        fadeTop = fadeTop.coerceIn(0, height)
        fadeBottom = fadeBottom.coerceIn(fadeTop, height)
        return oldTop != fadeTop || oldBottom != fadeBottom
    }

    // When the list extends below the translucent status bar, don't leave
    // unfaded row fragments above the new fade boundary. The toolbar and
    // system-bar background remain outside the list's content drawing.
    override fun dispatchDraw(canvas: Canvas) {
        if (!isVerticalFadingEdgeEnabled || fadeTop <= 0) {
            super.dispatchDraw(canvas)
            return
        }
        val save = canvas.save()
        try {
            canvas.clipRect(0, fadeTop, width, height)
            super.dispatchDraw(canvas)
        } finally {
            canvas.restoreToCount(save)
        }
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

    companion object {
        internal fun calculateFadeTop(
            visibleTop: Int,
            listTopInWindow: Int,
            anchorTopInWindow: Int,
            insetPx: Int,
        ): Int = maxOf(visibleTop, anchorTopInWindow + insetPx - listTopInWindow)
    }
}
