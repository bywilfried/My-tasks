package org.tasks.filters

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.tasks.filters.NavigationDrawerSubheader.SubheaderType

class DrawerSectionOrderTest {
    private fun header(key: String) = NavigationDrawerSubheader(
        title = key,
        error = false,
        isCollapsed = false,
        subheaderType = SubheaderType.PREFERENCE,
        id = key,
        drawerOrderKey = key,
    )

    private val filters = header("filters")
    private val tags = header("tags")
    private val places = header("places")
    private val account = header("account:uuid")
    private val tag1 = FilterImpl(title = "tag1")
    private val tag2 = FilterImpl(title = "tag2")
    private val place = FilterImpl(title = "place")
    private val list = FilterImpl(title = "list")
    private val items = listOf(filters, tags, tag1, tag2, places, place, account, list)

    @Test
    fun draggingAnExpandedSectionMovesAllChildrenInBothDirections() {
        val moved = items.toMutableList()
        DrawerSectionOrder.moves(moved, 1, 5).forEach { (from, to) ->
            moved.add(to, moved.removeAt(from))
        }
        assertEquals(listOf(filters, places, place, tags, tag1, tag2, account, list), moved)
        DrawerSectionOrder.moves(moved, 3, 0).forEach { (from, to) ->
            moved.add(to, moved.removeAt(from))
        }
        assertEquals(listOf(tags, tag1, tag2, filters, places, place, account, list), moved)
        assertTrue(DrawerSectionOrder.moves(moved, 0, 1).isEmpty())
    }

    @Test
    fun draggingSectionsKeepsVisibilityOptionsWithTheirHeader() {
        val option = object : FilterListItem {
            override val itemType = FilterListItem.Type.ITEM
            override fun areItemsTheSame(other: FilterListItem) = other === this
        }
        val source = listOf(filters, tags, option, tag1, places, place)
        val expected = listOf(filters, places, place, tags, option, tag1)
        val moved = source.toMutableList()
        DrawerSectionOrder.moves(moved, 1, 5).forEach { (from, to) ->
            moved.add(to, moved.removeAt(from))
        }
        assertEquals(expected, moved)
        assertEquals(expected, DrawerSectionOrder.apply(source, listOf("filters", "places", "tags")))
        DrawerSectionOrder.moves(moved, 3, 0).forEach { (from, to) ->
            moved.add(to, moved.removeAt(from))
        }
        assertEquals(listOf(tags, option, tag1, filters, places, place), moved)
    }

    @Test
    fun savedOrderMovesWholeSectionsAndKeepsFixedRows() {
        val myTasks = FilterImpl(title = "My tasks")
        val source = listOf(myTasks) + items + SignInPrompt
        assertEquals(
            listOf(myTasks, places, place, filters, tags, tag1, tag2, account, list, SignInPrompt),
            DrawerSectionOrder.apply(source, listOf("places", "filters", "tags")),
        )
        assertEquals(source, DrawerSectionOrder.apply(source, emptyList()))
    }

    @Test
    fun hiddenSectionsRetainTheirPositionAndNewOnesFollowSavedOrder() {
        assertEquals(
            listOf("places", "tags", "filters", "account:uuid"),
            DrawerSectionOrder.mergeVisible(listOf("filters", "tags", "places", "account:uuid"), listOf("places", "filters", "account:uuid")),
        )
        val keys = listOf("places", "filters", "tags")
        assertEquals(keys, DrawerSectionOrder.decode(DrawerSectionOrder.encode(keys)))
        assertEquals("account-id:42", DrawerSectionOrder.account("0", 42))
    }
}
