package org.tasks.themes

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.dynamicColorScheme
import org.tasks.kmp.org.tasks.themes.ThemeColor
import org.tasks.kmp.org.tasks.themes.ColorProvider
import org.tasks.kmp.org.tasks.themes.ColorProvider.BLACK
import org.tasks.kmp.org.tasks.themes.ColorProvider.WHITE

const val BLUE = -14575885

@Composable
fun colorOn(color: Color) = colorOn(color.toArgb())

@Composable
fun colorOn(color: Int) = remember (color) { contentColorFor(color) }

val ThemeColorSpring: SpringSpec<Color> = spring(stiffness = Spring.StiffnessMedium)

private val LocalIsDarkTheme = compositionLocalOf<Boolean?> { null }

private val LocalThemeColor = compositionLocalOf { BLUE }

@Composable
@ReadOnlyComposable
private fun currentThemeColor(): Int = LocalThemeColor.current

@Composable
fun rememberThemeColor(filterTint: Int): ThemeColor {
    val isDark = isDarkTheme()
    val appColor = currentThemeColor()
    return remember(filterTint, isDark, appColor) {
        if (filterTint != 0) {
            ColorProvider.themeColor(seedColor = filterTint, isDark = isDark)
        } else {
            ColorProvider.themeColor(seedColor = appColor, isDark = isDark, adjust = false)
        }
    }
}

@Composable
@ReadOnlyComposable
fun isDarkTheme(): Boolean = LocalIsDarkTheme.current ?: isSystemInDarkTheme()

@Composable
fun isDarkTheme(theme: Int): Boolean = when (theme) {
    BaseTheme.LIGHT -> false
    BaseTheme.BLACK, BaseTheme.DARK, BaseTheme.WALLPAPER -> true
    else -> isSystemInDarkTheme()
}

/** One color scheme for Compose screens and the Android View-based pages. */
fun tasksColorScheme(theme: Int, primary: Int, isDark: Boolean): ColorScheme {
    val seedColor = if (primary == WHITE) BLACK else primary
    val generated = dynamicColorScheme(seedColor = Color(seedColor), isDark = isDark)
    return when (theme) {
        BaseTheme.BLACK -> generated.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF121212),
            surfaceContainer = Color(0xFF181818),
        )
        BaseTheme.WALLPAPER -> generated.copy(
            background = Color.Transparent,
            surface = Color(0x99000000),
        )
        else -> generated.copy(background = generated.surface)
    }
}

@Composable
fun TasksTheme(
    theme: Int = BaseTheme.DEFAULT,
    primary: Int = BLUE,
    content: @Composable () -> Unit,
) {
    val isDark = isDarkTheme(theme)
    val seedColor = if (primary == WHITE) BLACK else primary
    val colorScheme = remember(theme, primary, isDark) {
        tasksColorScheme(theme, primary, isDark)
    }
    MaterialTheme(colorScheme = colorScheme) {
        CompositionLocalProvider(
            LocalIsDarkTheme provides isDark,
            LocalThemeColor provides seedColor,
        ) {
            Box(
                modifier = Modifier.exposeTestTags(),
                propagateMinConstraints = true,
            ) {
                content()
            }
        }
    }
}

@Composable
fun FilterTheme(
    tint: Int,
    content: @Composable () -> Unit,
) {
    val current = MaterialTheme.colorScheme
    val isDark = isDarkTheme()
    val seedColor = rememberThemeColor(tint).primaryColor
    val colorScheme = if (tint == 0) {
        current
    } else {
        dynamicColorScheme(seedColor = Color(seedColor), isDark = isDark).copy(
            background = current.background,
            surface = current.surface,
            surfaceContainerLowest = current.surfaceContainerLowest,
            surfaceContainerLow = current.surfaceContainerLow,
            surfaceContainer = current.surfaceContainer,
            surfaceContainerHigh = current.surfaceContainerHigh,
            surfaceContainerHighest = current.surfaceContainerHighest,
        )
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}

val WarningColor = Color(0xFFFF9800)

// Retained for legacy Java callers of ThemeBase. Modern screens use tasksColorScheme.
const val SETTINGS_SURFACE_LIGHT = 0xFFF0F0F0.toInt()
const val SETTINGS_SURFACE_DARK = 0xFF0F1416.toInt()

@Composable
fun TasksSettingsTheme(
    theme: Int = BaseTheme.DEFAULT,
    primary: Int = BLUE,
    content: @Composable () -> Unit,
) = TasksTheme(theme = theme, primary = primary, content = content)
