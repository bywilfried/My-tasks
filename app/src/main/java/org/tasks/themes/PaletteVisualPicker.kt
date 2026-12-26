package org.tasks.themes

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import org.tasks.R
import org.tasks.compose.settings.SettingsItemCard

@Composable
internal fun PaletteVisualPicker(seed: Int, onColor: (Int) -> Unit) {
    val hsv = remember(seed) { FloatArray(3).also { AndroidColor.colorToHSV(seed, it) } }
    // A gray/white/black seed has no meaningful hue. Keep the last hue so the
    // user can move away from grayscale without the picker snapping to red.
    var lastHue by rememberSaveable { mutableFloatStateOf(hsv[0]) }
    var lastSeed by rememberSaveable { mutableIntStateOf(seed) }
    val chromatic = hsv[1] > 0f && hsv[2] > 0f
    val hue = if (seed != lastSeed && chromatic) hsv[0] else lastHue
    SideEffect {
        if (seed != lastSeed) {
            lastHue = hue
            lastSeed = seed
        }
    }

    fun selectColor(nextHue: Float, saturation: Float, brightness: Float) {
        val color = AndroidColor.HSVToColor(floatArrayOf(nextHue, saturation, brightness))
        lastHue = nextHue
        lastSeed = color
        onColor(color)
    }

    val areaLabel = stringResource(R.string.app_palette_visual_area)
    val hueLabel = stringResource(R.string.app_palette_hue)
    val selectedHex = paletteHex(seed)
    val shape = RoundedCornerShape(12.dp)
    val outline = MaterialTheme.colorScheme.outlineVariant
    val rainbow = remember {
        (0..6).map { Color(AndroidColor.HSVToColor(floatArrayOf((it * 60f) % 360f, 1f, 1f))) }
    }

    SettingsItemCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.app_palette_custom),
                style = MaterialTheme.typography.titleSmall,
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(shape)
                    .border(1.dp, outline, shape)
                    .palettePointer { x, y ->
                        selectColor(hue, x, 1f - y)
                    }
                    .semantics {
                        contentDescription = areaLabel
                        stateDescription = selectedHex
                    },
            ) {
                val pureHue = Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
                drawRect(Brush.horizontalGradient(listOf(Color.White, pureHue)))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                val radius = 10.dp.toPx().coerceAtMost(size.minDimension / 2f)
                val center = Offset(
                    (hsv[1] * size.width).coerceIn(radius, size.width - radius),
                    ((1f - hsv[2]) * size.height).coerceIn(radius, size.height - radius),
                )
                drawCircle(Color.Black, radius, center)
                drawCircle(Color.White, (radius - 2.dp.toPx()).coerceAtLeast(0f), center)
                drawCircle(Color(seed), (radius - 4.dp.toPx()).coerceAtLeast(0f), center)
            }

            Text(hueLabel, style = MaterialTheme.typography.labelLarge)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(shape)
                    .border(1.dp, outline, shape)
                    .palettePointer { x, _ ->
                        val newHue = (x * 360f).coerceAtMost(359.999f)
                        selectColor(newHue, hsv[1], hsv[2])
                    }
                    .semantics {
                        contentDescription = hueLabel
                        stateDescription = selectedHex
                    },
            ) {
                drawRect(Brush.horizontalGradient(rainbow))
                val radius = 10.dp.toPx().coerceAtMost(size.minDimension / 2f)
                val center = Offset(
                    (hue / 360f * size.width).coerceIn(radius, size.width - radius),
                    size.height / 2f,
                )
                drawCircle(Color.Black, radius, center)
                drawCircle(Color.White, (radius - 2.dp.toPx()).coerceAtLeast(0f), center)
                drawCircle(
                    Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f))),
                    (radius - 4.dp.toPx()).coerceAtLeast(0f),
                    center,
                )
            }
        }
    }
}

/** Capture touch gestures only inside the color surface; the enclosing page remains scrollable. */
@Composable
private fun Modifier.palettePointer(onPosition: (Float, Float) -> Unit): Modifier {
    val latest by rememberUpdatedState(onPosition)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            down.consume()
            fun emit(position: Offset) {
                val x = paletteUnitCoordinate(position.x, size.width.toFloat())
                val y = paletteUnitCoordinate(position.y, size.height.toFloat())
                latest(x, y)
            }
            emit(down.position)
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                change.consume()
                emit(change.position)
            }
        }
    }
}

internal fun paletteUnitCoordinate(position: Float, extent: Float): Float =
    if (extent > 0f) (position / extent).coerceIn(0f, 1f) else 0f
