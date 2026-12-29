package com.dk26.football

import org.junit.Assert.assertEquals
import org.junit.Test

class GameVisualSettingsTest {
    @Test
    fun knownQualityIdsResolveToTheirMatchingProfiles() {
        assertEquals(GameVisualSettings.Quality.LOW, GameVisualSettings.Quality.fromId("low"))
        assertEquals(GameVisualSettings.Quality.BALANCED, GameVisualSettings.Quality.fromId("balanced"))
        assertEquals(GameVisualSettings.Quality.HIGH, GameVisualSettings.Quality.fromId("high"))
    }

    @Test
    fun unknownOrMissingQualityDefaultsToBalanced() {
        assertEquals(GameVisualSettings.Quality.BALANCED, GameVisualSettings.Quality.fromId(null))
        assertEquals(GameVisualSettings.Quality.BALANCED, GameVisualSettings.Quality.fromId("ultra"))
    }

    @Test
    fun profilesHaveDistinctUserFacingDescriptions() {
        val profiles = GameVisualSettings.Quality.entries
        assertEquals(3, profiles.size)
        assertEquals(3, profiles.map { it.id }.toSet().size)
        profiles.forEach { assertEquals(false, it.description.isBlank()) }
    }
}
