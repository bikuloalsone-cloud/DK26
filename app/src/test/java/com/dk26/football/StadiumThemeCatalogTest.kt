package com.dk26.football

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StadiumThemeCatalogTest {
    @Test
    fun catalogContainsFiveDistinctOriginalStadiums() {
        assertEquals(5, StadiumThemeCatalog.themes.size)
        assertEquals(5, StadiumThemeCatalog.themes.map { it.id }.toSet().size)
        assertEquals(
            setOf("classic", "royal", "africa", "neon", "sunset"),
            StadiumThemeCatalog.themes.map { it.id }.toSet()
        )
    }

    @Test
    fun everyThemeHasFiveSeatAndCrowdColorVariants() {
        StadiumThemeCatalog.themes.forEach { theme ->
            assertEquals(5, theme.seatPalette.size)
            assertEquals(5, theme.fanPalette.size)
            (listOf(theme.concreteColor, theme.roofColor, theme.boardColor, theme.accentColor) +
                theme.seatPalette + theme.fanPalette).forEach { rgba ->
                assertEquals(4, rgba.size)
                rgba.forEach { channel -> assertTrue(channel in 0f..1f) }
            }
        }
    }

    @Test
    fun unknownThemeFallsBackToClassic() {
        assertEquals("classic", StadiumThemeCatalog.find("unknown").id)
    }

    @Test
    fun visualPalettesAreNotAllIdentical() {
        val classic = StadiumThemeCatalog.find("classic")
        val neon = StadiumThemeCatalog.find("neon")
        assertNotEquals(classic.accentColor.toList(), neon.accentColor.toList())
        assertNotEquals(classic.concreteColor.toList(), neon.concreteColor.toList())
    }
}
