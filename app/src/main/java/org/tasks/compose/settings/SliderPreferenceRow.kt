package org.tasks.compose.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.roundToInt

/** Shared discrete Material 3 slider row used by task-list and widget settings. */
@Composable
fun SliderPreferenceRow(
    title: String,
    value: Int,
    min: Int,
    max: Int,
    onValueChange: (Int) -> Unit,
    step: Int = 1,
    unit: String? = null,
    enabled: Boolean = true,
    commitOnRelease: Boolean = false,
) {
    // Widget configuration uses a transient draft while dragging. Task-list options retain
    // their previous live update behavior.
    var draft by remember(value, min, max, step) {
        mutableFloatStateOf(value.coerceIn(min, max).toFloat())
    }
    fun snap(raw: Float): Int =
        (min + ((raw - min) / step).roundToInt() * step).coerceIn(min, max)

    val sliderValue = if (commitOnRelease) draft else value.coerceIn(min, max).toFloat()
    val shownValue = if (commitOnRelease) snap(draft) else value
    val valueText = when (unit) {
        null -> shownValue.toString()
        "%" -> "$shownValue%"
        else -> "$shownValue $unit"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.38f)
            .padding(
                start = SettingsContentPadding + SettingsIconSize + SettingsContentPadding,
                end = SettingsContentPadding,
                top = SettingsRowPadding,
                bottom = SettingsRowPadding,
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = sliderValue,
            onValueChange = {
                if (commitOnRelease) {
                    draft = snap(it).toFloat()
                } else {
                    onValueChange(snap(it))
                }
            },
            onValueChangeFinished = {
                if (commitOnRelease) onValueChange(snap(draft))
            },
            valueRange = min.toFloat()..max.toFloat(),
            steps = ((max - min) / step - 1).coerceAtLeast(0),
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
