package org.tasks.themes

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.toArgb
import javax.inject.Inject

class Theme @Inject constructor(
    val themeBase: ThemeBase,
    val themeColor: ThemeColor,
) {
    private var cachedScheme: Pair<Boolean, ColorScheme>? = null

    fun colorScheme(activity: Activity): ColorScheme {
        val dark = themeBase.isDarkTheme(activity)
        return cachedScheme?.takeIf { it.first == dark }?.second
            ?: tasksColorScheme(themeBase.index, themeColor.primaryColor, dark).also {
                cachedScheme = dark to it
            }
    }

    fun getSettingsSurfaceColor(activity: Activity): Int = colorScheme(activity).surface.toArgb()

    fun applyPageTheme(activity: ComponentActivity) {
        applyTheme(activity)
        val light = colorScheme(activity).surface.luminance() > 0.5f
        val style = if (light) SystemBarStyle.light(0, 0) else SystemBarStyle.dark(0)
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    fun applyThemeAndStatusBarColor(activity: Activity) {
        applyTheme(activity)
        themeColor.applyToNavigationBar(activity)
    }

    fun applyTheme(activity: Activity) {
        themeBase.set(activity)
    }
}