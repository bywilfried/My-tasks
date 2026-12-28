/*
 * Copyright (c) 2012 Todoroo Inc
 *
 * See the file "LICENSE" for the full license governing this code.
 */
package com.todoroo.astrid.activity

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.tasks.compose.FullScreenPage
import org.tasks.compose.settings.EditFieldItem
import org.tasks.compose.settings.EditFieldsList
import org.tasks.injection.ThemedInjectingAppCompatActivity
import org.tasks.preferences.Preferences
import org.tasks.preferences.beast.EditFieldOrder
import org.tasks.preferences.beast.listsLabel
import org.tasks.themes.TasksTheme
import javax.inject.Inject

@AndroidEntryPoint
class BeastModePreferences : ThemedInjectingAppCompatActivity() {
    @Inject lateinit var preferences: Preferences

    private var order by mutableStateOf<EditFieldOrder?>(null)
    private lateinit var defaults: List<String>
    private lateinit var marker: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        defaults = resources.getStringArray(R.array.TEA_control_sets_prefs).toList()
        marker = getString(R.string.TEA_ctrl_hide_section_pref)
        val descriptions = resources.getStringArray(R.array.TEA_control_sets_beast).iterator()
        val listKey = getString(R.string.TEA_ctrl_google_task_list)
        val labels = defaults.associateWith { key ->
            if (key == listKey) listsLabel() else descriptions.next()
        }
        order = EditFieldOrder.fromLegacy(
            savedInstanceState?.getStringArrayList(STATE_ORDER)
                ?: constructOrderedControlList(preferences, this),
            marker,
        )

        setContent {
            TasksTheme(
                theme = tasksTheme.themeBase.index,
                primary = tasksTheme.themeColor.primaryColor,
            ) {
                FullScreenPage(
                    title = stringResource(R.string.customize_edit_screen),
                    onBack = { finish() },
                ) {
                    val current = order ?: return@FullScreenPage
                    Column(Modifier.fillMaxSize()) {
                        EditFieldsList(
                            visible = current.visible.mapNotNull { key ->
                                labels[key]?.let { EditFieldItem(key, it) }
                            },
                            hidden = current.hidden.mapNotNull { key ->
                                labels[key]?.let { EditFieldItem(key, it) }
                            },
                            visibleTitle = stringResource(R.string.edit_fields_visible),
                            hiddenTitle = stringResource(R.string.edit_fields_hidden),
                            showLabel = stringResource(R.string.edit_field_show),
                            hideLabel = stringResource(R.string.edit_field_hide),
                            reorderLabel = stringResource(R.string.edit_field_reorder),
                            onToggle = { key -> order = order?.toggle(key) },
                            onMove = { from, to -> order = order?.move(from, to) },
                            modifier = Modifier.weight(1f),
                        )
                        FilledTonalButton(
                            onClick = { order = EditFieldOrder.fromLegacy(defaults, marker) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text(stringResource(R.string.EPr_beastMode_reset))
                        }
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        order?.let { outState.putStringArrayList(STATE_ORDER, ArrayList(it.toLegacy(marker))) }
        super.onSaveInstanceState(outState)
    }

    override fun finish() {
        order?.let {
            val key = getBeastModeOrderPref(this)
            val value = serialize(it.toLegacy(marker))
            if (preferences.getStringValue(key) != value) {
                preferences.setString(key, value)
                setResult(RESULT_OK)
            }
        }
        super.finish()
    }

    companion object {
        private const val STATE_ORDER = "edit_field_order"
        private const val SEPARATOR = ";"

        private fun getBeastModeOrderPref(context: Context) =
            context.getString(R.string.p_beast_mode_order)

        private fun serialize(items: List<String>) = items.joinToString(SEPARATOR, postfix = SEPARATOR)

        @JvmStatic
        fun setDefaultOrder(preferences: Preferences, context: Context) {
            val key = getBeastModeOrderPref(context)
            if (preferences.getStringValue(key) == null) {
                preferences.setString(key, serialize(constructOrderedControlList(preferences, context)))
            }
        }

        @JvmStatic
        fun constructOrderedControlList(preferences: Preferences, context: Context): ArrayList<String> {
            val defaults = context.resources.getStringArray(R.array.TEA_control_sets_prefs).toList()
            val order = preferences.getStringValue(getBeastModeOrderPref(context))
                ?.split(SEPARATOR)
                ?.filter { it.isNotBlank() }
                ?.distinct()
                ?.toMutableList()
                ?: return ArrayList(defaults)

            // Keep the existing order and visibility; insert newly introduced fields as before.
            defaults.forEachIndexed { index, key ->
                if (key !in order) order.add(index.coerceAtMost(order.size), key)
            }
            return ArrayList(order)
        }
    }
}
