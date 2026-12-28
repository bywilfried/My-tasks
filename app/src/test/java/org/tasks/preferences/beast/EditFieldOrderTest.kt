package org.tasks.preferences.beast

import org.junit.Assert.assertEquals
import org.junit.Test

class EditFieldOrderTest {
    private val marker = "hide"
    private val original = listOf("start", "due", "priority", marker, "notes", "created")

    @Test
    fun legacyOrderAndVisibilityRoundTrip() {
        val order = EditFieldOrder.fromLegacy(original, marker)
        assertEquals(listOf("start", "due", "priority"), order.visible)
        assertEquals(listOf("notes", "created"), order.hidden)
        assertEquals(original, order.toLegacy(marker))
    }

    @Test
    fun hideAndShowPreserveOtherFields() {
        val order = EditFieldOrder.fromLegacy(original, marker)
        val hidden = order.toggle("due")
        assertEquals(listOf("start", "priority", marker, "due", "notes", "created"), hidden.toLegacy(marker))
        assertEquals(listOf("start", "priority", "due", marker, "notes", "created"), hidden.toggle("due").toLegacy(marker))
    }

    @Test
    fun reorderWithinSectionAndDragAcrossSection() {
        val order = EditFieldOrder.fromLegacy(original, marker)
        val moved = order.move("start", "priority").move("created", "notes")
        assertEquals(listOf("due", "priority", "start", marker, "created", "notes"), moved.toLegacy(marker))
        val across = moved.move("start", "created")
        assertEquals(listOf("due", "priority", marker, "created", "start", "notes"), across.toLegacy(marker))
        assertEquals(listOf("due", "created", "priority", marker, "start", "notes"), across.move("created", "priority").toLegacy(marker))
    }

    @Test
    fun allFieldsMayBeHiddenOrShown() {
        val order = EditFieldOrder.fromLegacy(listOf("start", marker), marker).toggle("start")
        assertEquals(listOf(marker, "start"), order.toLegacy(marker))
        assertEquals(listOf("start", marker), order.toggle("start").toLegacy(marker))
    }
}
