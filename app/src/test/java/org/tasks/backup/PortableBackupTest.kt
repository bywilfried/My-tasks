package org.tasks.backup

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import org.junit.Assert.*
import org.junit.Test

class PortableBackupTest {
    @Test
    fun preservesPreferenceTypesIncludingEmptySets() {
        val values = mapOf("int" to 3, "long" to 3L, "float" to 1.5f, "double" to 1.5,
            "bool" to false, "text" to "3", "set" to emptySet<String>())
        val config = PortableValues.from(values)
        assertEquals(values, Json.decodeFromString<PortableValues>(Json.encodeToString(config)).values())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsAmbiguousTypes() {
        PortableValues(ints = mapOf("same" to 1), strings = mapOf("same" to "1")).values()
    }

    @Test
    fun supportsThreeExportModes() {
        val data = buildJsonObject {}
        val config = PortableSettings()
        listOf(
            PortableBackup(timestamp = 1, data = data),
            PortableBackup(timestamp = 1, settings = config),
            PortableBackup(timestamp = 1, data = data, settings = config)
        ).forEach { backup ->
            val copy = Json.decodeFromString<PortableBackup>(Json.encodeToString(backup))
            assertEquals(backup, copy)
            copy.validate()
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsFutureSchema() {
        PortableBackup(schema = 2, timestamp = 1, settings = PortableSettings()).validate()
    }

    @Test
    fun excludesSecretsAndDeviceSpecificKeys() {
        for (key in listOf("mcp_server_token", "cached_account_data", "apns_token",
            "install_version", "p_backup_dir", "p_google_drive_backup_account", "last_sync_time")) {
            assertFalse(PortablePolicy.dataStoreKey(key))
            assertFalse(key in PortablePolicy.sharedKeys)
            assertFalse(key in PortablePolicy.widgetKeys)
        }
    }

    @Test
    fun includesForkPreferencesAndChecksDataStoreTypes() {
        assertTrue("tag_group_color" in PortablePolicy.sharedKeys)
        assertTrue("theme_color_night" in PortablePolicy.sharedKeys)
        assertTrue("theme_launcher" in PortablePolicy.sharedKeys)
        assertTrue(PortablePolicy.sharedValue("tag_group_font_size", 19))
        assertFalse(PortablePolicy.sharedValue("tag_group_font_size", "19"))
        assertFalse(PortablePolicy.sharedValue("tag_group_font_size", -50))
        assertFalse(PortablePolicy.widgetValue("widget-show-header-", "false"))
        assertTrue(PortablePolicy.widgetValue("widget-show-header-", false))
        assertTrue(PortablePolicy.dataStoreValue("filter_sort_tag_uuid_empty_tag_group_selection", ""))
        assertTrue(PortablePolicy.dataStoreValue("filter_sort_builtin_my_tasks_group_mode", 3))
        assertFalse(PortablePolicy.dataStoreValue("filter_sort_builtin_my_tasks_group_mode", "3"))
        assertFalse(PortablePolicy.dataStoreKey("filter_sort_tag_uuid_password"))
    }

    @Test
    fun widgetTemplatesAreExplicitlyMappedNotCopiedByAndroidId() {
        val exported = PortablePolicy.widgetValues(mapOf(
            "widget_tag_group_font_size12" to 18,
            "widget_tag_group_font_size15" to 14,
            "widget-id-12" to "0:0",
            "widget-collapsed-12" to "900",
        ), 12)
        assertEquals(mapOf("widget_tag_group_font_size" to 18, "widget-id-" to "0:0"), exported)
        assertEquals(mapOf("widget_tag_group_font_size99" to 18, "widget-id-99" to "0:0"),
            PortablePolicy.targetWidgetValues(PortableValues.from(exported).values(), 99))
    }
}
