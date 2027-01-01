package org.tasks.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FadingTaskRecyclerViewViewportTest {
    @Test
    fun edgeStaysAtListTopWhenToolbarIsVisible() {
        assertEquals(0, FadingTaskRecyclerView.calculateFadeTop(
            visibleTop = 0, listTopInWindow = 80, anchorTopInWindow = 0, insetPx = 24,
        ))
    }

    @Test
    fun edgeMovesBelowStatusBarWhenToolbarCollapses() {
        assertEquals(12, FadingTaskRecyclerView.calculateFadeTop(
            visibleTop = 0, listTopInWindow = 12, anchorTopInWindow = 0, insetPx = 24,
        ))
        assertEquals(24, FadingTaskRecyclerView.calculateFadeTop(
            visibleTop = 0, listTopInWindow = 0, anchorTopInWindow = 0, insetPx = 24,
        ))
    }

    @Test
    fun edgeRespectsPaneOffsetsAndExistingClipping() {
        assertEquals(24, FadingTaskRecyclerView.calculateFadeTop(
            visibleTop = 0, listTopInWindow = 100, anchorTopInWindow = 100, insetPx = 24,
        ))
        assertEquals(40, FadingTaskRecyclerView.calculateFadeTop(
            visibleTop = 40, listTopInWindow = 100, anchorTopInWindow = 100, insetPx = 24,
        ))
    }

    @Test
    fun noStatusInsetDoesNotAddAnArtificialGap() {
        assertEquals(0, FadingTaskRecyclerView.calculateFadeTop(
            visibleTop = 0, listTopInWindow = 0, anchorTopInWindow = 0, insetPx = 0,
        ))
    }
}
