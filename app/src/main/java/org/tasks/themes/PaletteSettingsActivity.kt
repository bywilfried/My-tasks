package org.tasks.themes

import android.app.Activity
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.android.material.color.DynamicColors
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.tasks.billing.Inventory
import org.tasks.compose.FullScreenPage
import org.tasks.compose.settings.SectionHeader
import org.tasks.compose.settings.SettingsItemCard
import org.tasks.compose.settings.SwitchPreferenceRow
import org.tasks.kmp.org.tasks.themes.ColorProvider as KmpColorProvider
import org.tasks.preferences.Preferences
import javax.inject.Inject

@AndroidEntryPoint
class PaletteSettingsActivity : AppCompatActivity() {
    @Inject lateinit var themeSettings: Theme
    @Inject lateinit var preferences: Preferences
    @Inject lateinit var inventory: Inventory

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        themeSettings.applyPageTheme(this)
        val initial = preferences.appPaletteSettings
        val systemAvailable = DynamicColors.isDynamicColorAvailable()
        val systemDay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && systemAvailable) {
            dynamicLightColorScheme(this).primary.toArgb()
        } else null
        val systemNight = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && systemAvailable) {
            dynamicDarkColorScheme(this).primary.toArgb()
        } else null

        setContent {
            TasksTheme(
                theme = themeSettings.themeBase.index,
                primary = themeSettings.themeColor.primaryColor,
            ) {
                PalettePage(
                    initial = initial,
                    blackMode = themeSettings.themeBase.index == BaseTheme.BLACK,
                    systemDay = systemDay,
                    systemNight = systemNight,
                    systemAllowed = inventory.hasPro,
                    customAllowed = inventory.purchasedThemes(),
                    onSave = {
                        preferences.saveAppPaletteSettings(it)
                        setResult(Activity.RESULT_OK)
                        finish()
                    },
                    onClose = { finish() },
                )
            }
        }
    }
}

private data class PalettePreset(@StringRes val name: Int, val seed: Int)

private val presets = listOf(
    PalettePreset(R.string.app_palette_blue, KmpColorProvider.BLUE_500),
    PalettePreset(R.string.app_palette_blue_gray, 0xFF607D8B.toInt()),
    PalettePreset(R.string.app_palette_gray, 0xFF212121.toInt()),
    PalettePreset(R.string.app_palette_indigo, 0xFF3F51B5.toInt()),
    PalettePreset(R.string.app_palette_purple, 0xFF673AB7.toInt()),
    PalettePreset(R.string.app_palette_pink, 0xFFE91E63.toInt()),
    PalettePreset(R.string.app_palette_red, 0xFFF44336.toInt()),
    PalettePreset(R.string.app_palette_orange, 0xFFFF9800.toInt()),
    PalettePreset(R.string.app_palette_yellow, 0xFFFFC107.toInt()),
    PalettePreset(R.string.app_palette_green, 0xFF4CAF50.toInt()),
    PalettePreset(R.string.app_palette_teal, 0xFF009688.toInt()),
    PalettePreset(R.string.app_palette_brown, 0xFF795548.toInt()),
)

@Composable
private fun PalettePage(
    initial: AppPaletteSettings,
    blackMode: Boolean,
    systemDay: Int?,
    systemNight: Int?,
    systemAllowed: Boolean,
    customAllowed: Boolean,
    onSave: (AppPaletteSettings) -> Unit,
    onClose: () -> Unit,
) {
    var day by rememberSaveable { mutableStateOf(initial.daySeed) }
    var night by rememberSaveable { mutableStateOf(initial.nightSeed) }
    var dayHex by rememberSaveable { mutableStateOf(paletteHex(initial.daySeed)) }
    var nightHex by rememberSaveable { mutableStateOf(paletteHex(initial.nightSeed)) }
    var linked by rememberSaveable { mutableStateOf(initial.sameDayNight) }
    var system by rememberSaveable { mutableStateOf(initial.useSystem) }
    val appIsDark = isDarkTheme()
    var editNight by rememberSaveable { mutableStateOf(!initial.sameDayNight && appIsDark) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    var showAdjustments by rememberSaveable { mutableStateOf(false) }

    val systemAvailable = systemDay != null && systemNight != null
    val useSystem = system && systemAvailable
    val editingNight = !linked && editNight
    val candidate = AppPaletteSettings(day, night, linked, system)
    val dirty = candidate != initial || (!useSystem &&
        (parsePaletteHex(dayHex) == null || (!linked && parsePaletteHex(nightHex) == null)))
    val valid = useSystem || (parsePaletteHex(dayHex) != null &&
        (linked || parsePaletteHex(nightHex) != null))

    val displayedDay = if (useSystem) systemDay ?: day else day
    val displayedNight = if (useSystem) systemNight ?: candidate.manualSeed(true) else candidate.manualSeed(true)
    val lightScheme = remember(displayedDay, useSystem) {
        tasksColorScheme(
            BaseTheme.LIGHT,
            if (useSystem) displayedDay else KmpColorProvider.getColor(displayedDay, false, adjust = true),
            isDark = false,
        )
    }
    val darkScheme = remember(displayedNight, useSystem, blackMode) {
        tasksColorScheme(
            if (blackMode) BaseTheme.BLACK else BaseTheme.DARK,
            if (useSystem) displayedNight else KmpColorProvider.getColor(displayedNight, true, adjust = true),
            isDark = true,
        )
    }
    val selected = if (editingNight) night else day
    val selectedHex = if (editingNight) nightHex else dayHex

    fun choose(seed: Int) {
        if (editingNight) {
            night = seed
            nightHex = paletteHex(seed)
        } else {
            day = seed
            dayHex = paletteHex(seed)
        }
    }

    val back: () -> Unit = {
        if (dirty) confirmDiscard = true else onClose()
    }
    BackHandler(onBack = back)

    FullScreenPage(
        title = stringResource(R.string.app_palette),
        onBack = back,
        actions = {
            TextButton(
                enabled = dirty && valid,
                onClick = { onSave(candidate) },
            ) {
                Text(stringResource(R.string.save))
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionHeader(title = stringResource(R.string.app_palette_preview))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PalettePreview(
                    title = stringResource(R.string.app_palette_day),
                    scheme = lightScheme,
                    modifier = Modifier.weight(1f),
                )
                PalettePreview(
                    title = stringResource(R.string.app_palette_night),
                    scheme = darkScheme,
                    modifier = Modifier.weight(1f),
                )
            }

            if (systemAvailable) {
                SettingsItemCard {
                    SwitchPreferenceRow(
                        title = stringResource(R.string.app_palette_system),
                        summary = stringResource(R.string.app_palette_system_summary),
                        checked = useSystem,
                        enabled = systemAllowed || useSystem,
                        onCheckedChange = { system = it },
                    )
                }
            }

            if (!useSystem) {
                SettingsItemCard {
                    SwitchPreferenceRow(
                        title = stringResource(R.string.app_palette_linked),
                        checked = linked,
                        onCheckedChange = {
                            linked = it
                            if (it) editNight = false
                        },
                        summary = stringResource(R.string.app_palette_linked_summary),
                    )
                }
                if (!linked) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !editingNight,
                            onClick = { editNight = false },
                            label = { Text(stringResource(R.string.app_palette_day)) },
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = editingNight,
                            onClick = { editNight = true },
                            label = { Text(stringResource(R.string.app_palette_night)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                SectionHeader(title = stringResource(R.string.app_palette_presets))
                presets.chunked(4).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        row.forEach { preset ->
                            PresetSwatch(
                                preset = preset,
                                selected = selected == preset.seed,
                                enabled = customAllowed || KmpColorProvider.isFreeColor(preset.seed),
                                onClick = { choose(preset.seed) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                if (customAllowed) {
                    key(editingNight) {
                        PaletteVisualPicker(seed = selected, onColor = ::choose)
                    }
                    TextButton(onClick = { showAdjustments = !showAdjustments }) {
                        Text(stringResource(if (showAdjustments)
                            R.string.app_palette_hide_adjustments else R.string.app_palette_adjust))
                    }
                    if (showAdjustments) {
                        ColorAdjustments(seed = selected, onColor = ::choose)
                    }
                    OutlinedTextField(
                        value = selectedHex,
                        onValueChange = { text ->
                            if (text.length <= 7) {
                                if (editingNight) {
                                    nightHex = text
                                    parsePaletteHex(text)?.let { night = it }
                                } else {
                                    dayHex = text
                                    parsePaletteHex(text)?.let { day = it }
                                }
                            }
                        },
                        label = { Text(stringResource(R.string.app_palette_hex_code)) },
                        singleLine = true,
                        isError = parsePaletteHex(selectedHex) == null,
                        supportingText = {
                            Text(stringResource(if (parsePaletteHex(selectedHex) == null)
                                R.string.app_palette_hex_error else R.string.app_palette_hex_hint))
                        },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        text = stringResource(R.string.app_palette_custom_locked),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            TextButton(
                onClick = {
                    day = KmpColorProvider.BLUE_500
                    night = day
                    dayHex = paletteHex(day)
                    nightHex = dayHex
                    linked = true
                    editNight = false
                    system = false
                },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(stringResource(R.string.app_palette_reset))
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text(stringResource(R.string.discard_changes)) },
            confirmButton = {
                TextButton(onClick = onClose) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun ColorAdjustments(seed: Int, onColor: (Int) -> Unit) {
    val hsv = remember(seed) { FloatArray(3).also { AndroidColor.colorToHSV(seed, it) } }
    SettingsItemCard {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            Text(stringResource(R.string.app_palette_hue), style = MaterialTheme.typography.labelLarge)
            Slider(
                value = hsv[0].coerceIn(0f, 359.999f),
                valueRange = 0f..359.999f,
                onValueChange = { hue ->
                    onColor(AndroidColor.HSVToColor(floatArrayOf(hue, hsv[1].coerceAtLeast(.08f), hsv[2].coerceAtLeast(.08f))))
                },
            )
            Text(stringResource(R.string.app_palette_saturation), style = MaterialTheme.typography.labelLarge)
            Slider(
                value = hsv[1],
                onValueChange = { saturation ->
                    onColor(AndroidColor.HSVToColor(floatArrayOf(hsv[0], saturation, hsv[2].coerceAtLeast(.08f))))
                },
            )
            Text(stringResource(R.string.app_palette_brightness), style = MaterialTheme.typography.labelLarge)
            Slider(
                value = hsv[2],
                onValueChange = { brightness ->
                    onColor(AndroidColor.HSVToColor(floatArrayOf(hsv[0], hsv[1], brightness)))
                },
            )
            Box(
                Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(8.dp))
                    .background(Color(seed)),
            )
        }
    }
}

@Composable
private fun PresetSwatch(
    preset: PalettePreset,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .alpha(if (enabled || selected) 1f else 0.45f)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val shape = CircleShape
        Box(
            modifier = Modifier
                .size(48.dp)
                .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
                .padding(5.dp)
                .clip(shape)
                .background(Color(preset.seed))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
        )
        Text(
            text = stringResource(preset.name),
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
private fun PalettePreview(
    title: String,
    scheme: ColorScheme,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = scheme.surface,
            modifier = Modifier.fillMaxWidth().border(
                1.dp, scheme.outlineVariant, RoundedCornerShape(20.dp),
            ),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = scheme.primaryContainer,
                ) {
                    Text(
                        text = stringResource(R.string.app_palette_preview_title),
                        color = scheme.onPrimaryContainer,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                    )
                }
                Surface(shape = RoundedCornerShape(10.dp), color = scheme.surfaceContainer) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(14.dp).clip(CircleShape).border(2.dp, scheme.primary, CircleShape))
                        Text(
                            text = stringResource(R.string.app_palette_preview_item),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurface,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(scheme.primary, scheme.secondary, scheme.tertiary).forEach { color ->
                        Box(Modifier.weight(1f).height(18.dp).clip(CircleShape).background(color))
                    }
                }
            }
        }
    }
}
