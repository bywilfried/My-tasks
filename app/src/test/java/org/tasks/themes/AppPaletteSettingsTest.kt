package org.tasks.themes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppPaletteSettingsTest {

    @Test
    fun linkedPaletteUsesDaySeedInBothModes() {
        val settings = AppPaletteSettings(daySeed = 0xFF123456.toInt(), nightSeed = 0xFFABCDEF.toInt())
        assertEquals(settings.daySeed, settings.manualSeed(false))
        assertEquals(settings.daySeed, settings.manualSeed(true))
    }

    @Test
    fun independentPaletteUsesNightSeedOnlyInDarkMode() {
        val settings = AppPaletteSettings(0xFF123456.toInt(), 0xFFABCDEF.toInt(), sameDayNight = false)
        assertEquals(settings.daySeed, settings.manualSeed(false))
        assertEquals(settings.nightSeed, settings.manualSeed(true))
    }

    @Test
    fun visualPickerCoordinatesClampToColorSurface() {
        assertEquals(0f, paletteUnitCoordinate(-20f, 200f), 0f)
        assertEquals(0.5f, paletteUnitCoordinate(100f, 200f), 0f)
        assertEquals(1f, paletteUnitCoordinate(250f, 200f), 0f)
        assertEquals(0f, paletteUnitCoordinate(10f, 0f), 0f)
    }

    @Test
    fun hexadecimalColorsRoundTripAsOpaqueSeeds() {
        assertEquals("#ABCDEF", paletteHex(0xFFABCDEF.toInt()))
        assertEquals(0xFFABCDEF.toInt(), parsePaletteHex("#abcdef"))
        assertEquals(0xFF123456.toInt(), parsePaletteHex("123456"))
        assertNull(parsePaletteHex("#123"))
        assertNull(parsePaletteHex("#GGGGGG"))
        assertNull(parsePaletteHex("#FF123456"))
    }
}
