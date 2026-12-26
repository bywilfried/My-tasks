package org.tasks.compose.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import org.jetbrains.compose.resources.stringResource as sharedStringResource
import org.tasks.R
import org.tasks.themes.ThemeColor
import tasks.kmp.generated.resources.Res
import tasks.kmp.generated.resources.launcher_icon
import tasks.kmp.generated.resources.upgrade
import tasks.kmp.generated.resources.subscription_required

// Keep the persisted alias indices stable; only their presentation order changes.
private val choices = listOf(
    ThemeColor.DEFAULT_LAUNCHER to R.string.settings_default,
    ThemeColor.BLUE_LAUNCHER to R.string.app_palette_blue,
    6 to R.string.app_palette_indigo,
    8 to R.string.launcher_light_blue,
    9 to R.string.launcher_cyan,
    10 to R.string.app_palette_teal,
    11 to R.string.app_palette_green,
    12 to R.string.launcher_light_green,
    13 to R.string.launcher_lime,
    4 to R.string.app_palette_purple,
    5 to R.string.launcher_deep_purple,
    3 to R.string.app_palette_pink,
    2 to R.string.app_palette_red,
    17 to R.string.launcher_deep_orange,
    16 to R.string.app_palette_orange,
    15 to R.string.launcher_amber,
    14 to R.string.app_palette_yellow,
    18 to R.string.app_palette_brown,
    0 to R.string.app_palette_blue_gray,
    19 to R.string.app_palette_gray,
    1 to R.string.launcher_dark_gray,
    ThemeColor.WHITE_LAUNCHER to R.string.launcher_white,
)

@Composable
fun LauncherIconPreview(index: Int, size: Dp = 56.dp) {
    val context = LocalContext.current
    val pixels = with(LocalDensity.current) { size.roundToPx() }.coerceAtLeast(1)
    val drawableId = ThemeColor.ICONS.getOrElse(index) { ThemeColor.ICONS[ThemeColor.DEFAULT_LAUNCHER] }
    val bitmap = remember(context, drawableId, pixels) {
        ContextCompat.getDrawable(context, drawableId)
            ?.toBitmap(width = pixels, height = pixels)
            ?.asImageBitmap()
    }
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.size(size))
    }
}

@Composable
fun LauncherIconPickerDialog(
    selectedIndex: Int,
    isAvailable: (Int) -> Boolean,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    onUpgrade: () -> Unit,
) {
    val maxGridHeight = (LocalConfiguration.current.screenHeightDp.dp * 0.62f).coerceAtMost(480.dp)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(sharedStringResource(Res.string.launcher_icon)) },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxGridHeight)
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(choices, key = { it.first }) { (index, label) ->
                    val available = isAvailable(index)
                    val selected = selectedIndex == index
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selected,
                                enabled = available,
                                role = Role.RadioButton,
                                onClick = { onSelect(index) },
                            )
                            .padding(vertical = 6.dp)
                            .alpha(if (available || selected) 1f else 0.55f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        LauncherIconPreview(index)
                        Text(
                            text = stringResource(label),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            minLines = 2,
                        )
                        if (available || selected) {
                            RadioButton(selected = selected, onClick = null, enabled = available)
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.ic_outline_vpn_key_24px),
                                contentDescription = sharedStringResource(Res.string.subscription_required),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
        dismissButton = {
            if (choices.any { !isAvailable(it.first) }) {
                TextButton(onClick = onUpgrade) { Text(sharedStringResource(Res.string.upgrade)) }
            }
        },
    )
}
