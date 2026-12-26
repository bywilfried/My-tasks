package org.tasks.themes

import java.util.Locale
import org.tasks.kmp.org.tasks.themes.ColorProvider as KmpColorProvider

/** Stores the seeds, not the derived Material colors. A linked night palette follows every
 * change to the daytime seed; the last independent night seed is retained for later use.
 */
data class AppPaletteSettings(
    val daySeed: Int = KmpColorProvider.BLUE_500,
    val nightSeed: Int = daySeed,
    val sameDayNight: Boolean = true,
    val useSystem: Boolean = false,
) {
    fun manualSeed(isDark: Boolean): Int = if (isDark && !sameDayNight) nightSeed else daySeed
}

fun paletteHex(color: Int): String =
    String.format(Locale.ROOT, "#%06X", color and 0xFFFFFF)

fun parsePaletteHex(value: String): Int? {
    val digits = value.trim().removePrefix("#")
    if (digits.length != 6 || !digits.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
    return digits.toIntOrNull(16)?.or(0xFF000000.toInt())
}
