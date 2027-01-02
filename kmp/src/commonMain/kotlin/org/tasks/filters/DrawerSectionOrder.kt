package org.tasks.filters

/** Stable keys are independent of translations and account display names. */
object DrawerSectionOrder {
    const val FILTERS = "filters"
    const val TAGS = "tags"
    const val PLACES = "places"

    fun account(uuid: String?, id: Long): String =
        uuid?.takeIf { it.isNotBlank() && it != "0" }?.let { "account:$it" } ?: "account-id:$id"

    fun decode(value: String): List<String> =
        value.split('\n').filter { it.isNotBlank() }.distinct()

    fun encode(keys: List<String>): String = keys.distinct().joinToString("\n")

    private fun <T> sort(entries: List<T>, order: List<String>, key: (T) -> String): List<T> {
        val positions = order.withIndex().associate { it.value to it.index }
        return entries.sortedBy { positions[key(it)] ?: Int.MAX_VALUE }
    }

    fun keys(entries: List<String>, order: List<String>): List<String> =
        sort(entries.distinct(), order) { it }

    fun mergeVisible(all: List<String>, visible: List<String>): List<String> {
        val reordered = visible.distinct().filter { it in all }
        val visibleKeys = reordered.toSet()
        val replacement = reordered.iterator()
        return all.map { if (it in visibleKeys) replacement.next() else it }
    }

    /** Returns the row moves for dragging a header over any row of another section. */
    fun moves(items: List<FilterListItem>, from: Int, to: Int): List<Pair<Int, Int>> {
        val source = items.getOrNull(from) as? NavigationDrawerSubheader ?: return emptyList()
        if (source.drawerOrderKey == null || to !in items.indices) return emptyList()
        val targetStart = (to downTo 0).firstOrNull { items[it].itemType != FilterListItem.Type.ITEM } ?: return emptyList()
        val target = items[targetStart] as? NavigationDrawerSubheader ?: return emptyList()
        if (target.drawerOrderKey == null || targetStart == from) return emptyList()
        fun end(start: Int): Int = (start + 1 until items.size).firstOrNull { items[it].itemType != FilterListItem.Type.ITEM } ?: items.size
        val length = end(from) - from
        return if (from < targetStart) {
            List(length) { from to end(targetStart) - 1 }
        } else {
            List(length) { offset -> (from + offset) to (targetStart + offset) }
        }
    }

    /** Move each header together with its children. Fixed rows (My Tasks,
     * sign-in and debug) retain their slots. Unknown/new sections append in
     * the provider's original order, and missing sections never create rows. */
    fun apply(items: List<FilterListItem>, order: List<String>): List<FilterListItem> {
        if (order.isEmpty()) return items
        val blocks = mutableListOf<MutableList<FilterListItem>>()
        for (item in items) {
            val previous = blocks.lastOrNull()
            if (item.itemType == FilterListItem.Type.ITEM && previous != null && previous.firstOrNull() is NavigationDrawerSubheader) {
                previous.add(item)
            } else {
                blocks.add(mutableListOf(item))
            }
        }
        fun key(block: List<FilterListItem>): String? =
            (block.firstOrNull() as? NavigationDrawerSubheader)?.drawerOrderKey
        val movable = sort(blocks.filter { key(it) != null }, order) { key(it)!! }.iterator()
        return blocks.flatMap { if (key(it) != null) movable.next() else it }
    }
}
