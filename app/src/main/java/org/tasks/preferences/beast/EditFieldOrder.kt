package org.tasks.preferences.beast

/** Keeps the legacy separator-based preference compatible with existing installations. */
internal data class EditFieldOrder(
    val visible: List<String>,
    val hidden: List<String>,
) {
    fun toLegacy(marker: String): List<String> = visible + marker + hidden

    fun toggle(key: String): EditFieldOrder = when (key) {
        in visible -> copy(visible = visible - key, hidden = listOf(key) + hidden)
        in hidden -> copy(visible = visible + key, hidden = hidden - key)
        else -> this
    }

    fun move(from: String, to: String): EditFieldOrder = when {
        from == to -> this
        from in visible && to in visible -> copy(visible = visible.moveItem(from, to))
        from in hidden && to in hidden -> copy(hidden = hidden.moveItem(from, to))
        from in visible && to in hidden -> copy(
            visible = visible - from,
            hidden = hidden.toMutableList().apply { add(indexOf(to) + 1, from) },
        )
        from in hidden && to in visible -> copy(
            visible = visible.toMutableList().apply { add(indexOf(to), from) },
            hidden = hidden - from,
        )
        else -> this
    }

    private fun List<String>.moveItem(from: String, to: String): List<String> =
        toMutableList().apply {
            val destination = indexOf(to)
            removeAt(indexOf(from))
            add(destination, from)
        }

    companion object {
        fun fromLegacy(items: List<String>, marker: String): EditFieldOrder {
            val index = items.indexOf(marker)
            return if (index < 0) {
                EditFieldOrder(items.distinct(), emptyList())
            } else {
                val visible = items.take(index).distinct()
                EditFieldOrder(
                    visible,
                    items.drop(index + 1).filterNot { it == marker || it in visible }.distinct(),
                )
            }
        }
    }
}
