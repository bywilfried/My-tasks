package org.tasks.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonArray

/** Deliberately separate from the historical automatic backup format. */
@Serializable
internal data class PortableBackup(
    val format: String = FORMAT,
    val schema: Int = 1,
    val timestamp: Long,
    val data: JsonObject? = null,
    val settings: PortableSettings? = null,
) {
    companion object {
        const val FORMAT = "my-tasks-portable"
    }

    val taskCount: Int
        get() = ((data?.get("data") as? JsonObject)?.get("tasks") as? JsonArray)?.size ?: 0

    fun validate() {
        require(format == FORMAT && schema == 1) { "Unsupported backup format" }
        require(data != null || settings != null) { "Empty backup" }
        settings?.let {
            it.shared.values()
            it.dataStore.values()
            it.widgets.values.forEach { widget -> widget.preferences.values() }
        }
    }
}

@Serializable
internal data class PortableSettings(
    val shared: PortableValues = PortableValues(),
    val dataStore: PortableValues = PortableValues(),
    val widgets: Map<Int, PortableWidget> = emptyMap(),
    val customFilters: Map<Long, String> = emptyMap(),
    val tagNames: Map<String, String> = emptyMap(),
    val listKeys: Map<String, String> = emptyMap(),
)

@Serializable
internal data class PortableWidget(
    val label: String,
    val preferences: PortableValues,
)

/** Preserve numeric types and sets rather than guessing types from JSON numbers. */
@Serializable
internal data class PortableValues(
    val ints: Map<String, Int> = emptyMap(),
    val longs: Map<String, Long> = emptyMap(),
    val floats: Map<String, Float> = emptyMap(),
    val doubles: Map<String, Double> = emptyMap(),
    val booleans: Map<String, Boolean> = emptyMap(),
    val strings: Map<String, String> = emptyMap(),
    val sets: Map<String, Set<String>> = emptyMap(),
) {
    fun values(): Map<String, Any> {
        val maps: List<Map<String, Any>> = listOf(ints, longs, floats, doubles, booleans, strings, sets)
        return buildMap {
            maps.forEach { map ->
                map.forEach { (key, value) ->
                    require(!containsKey(key)) { "Duplicate preference key" }
                    put(key, value)
                }
            }
        }
    }

    companion object {
        fun from(values: Map<String, Any?>): PortableValues = PortableValues(
            ints = values.mapNotNull { (k, v) -> (v as? Int)?.let { k to it } }.toMap(),
            longs = values.mapNotNull { (k, v) -> (v as? Long)?.let { k to it } }.toMap(),
            floats = values.mapNotNull { (k, v) -> (v as? Float)?.let { k to it } }.toMap(),
            doubles = values.mapNotNull { (k, v) -> (v as? Double)?.let { k to it } }.toMap(),
            booleans = values.mapNotNull { (k, v) -> (v as? Boolean)?.let { k to it } }.toMap(),
            strings = values.mapNotNull { (k, v) -> (v as? String)?.let { k to it } }.toMap(),
            sets = values.mapNotNull { (k, v) ->
                (v as? Set<*>)?.takeIf { it.all { item -> item is String } }
                    ?.let { k to it.filterIsInstance<String>().toSet() }
            }.toMap(),
        )
    }
}
