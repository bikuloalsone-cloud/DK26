package com.dk26.football

import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerKitDetailsTest {

    private fun player(number: Int): FootballPlayer {
        val attrs = PlayerAttributes(
            75, 75, 75, 75, 75, 75, 75, 75,
            75, 75, 75, 75, 75, 75, 75, 75,
            75, 75, 75, 75, 75, 75, 75, 75
        )
        return FootballPlayer(
            id = "kit-test-$number",
            firstName = "Test",
            lastName = "Player",
            nationality = "CD",
            birthYear = 2000,
            club = "DK26",
            shirtNumber = number,
            position = PlayerPosition.CENTRAL_MIDFIELDER,
            alternativePositions = emptyList(),
            preferredFoot = PreferredFoot.RIGHT,
            overallRating = 80,
            potential = 85,
            weakFoot = 4,
            skillMoves = 4,
            workRateAttack = 3,
            workRateDefense = 3,
            appearance = PlayerAppearance(
                skinTone = 2,
                heightCm = 178,
                weightKg = 74,
                headShape = 1,
                faceWidth = 1f,
                jawWidth = 1f,
                noseSize = 1f,
                eyeShape = 1,
                eyeColor = 0,
                hairStyle = 1,
                hairColor = 0,
                facialHair = 0,
                bodyType = 1
            ),
            attributes = attrs
        )
    }

    @Test
    fun kitContainsAVisibleNumberBadgeAndTrim() {
        val parts = PlayerKitDetails.generate(
            player(27),
            floatArrayOf(0.04f, 0.16f, 0.82f, 1f)
        )

        assertTrue(parts.any { it.name == "JerseyNumber" && it.vertices.isNotEmpty() })
        assertTrue(parts.any { it.name == "JerseyBackNumber" && it.vertices.isNotEmpty() })
        assertTrue(parts.any { it.name == "JerseyBadge" })
        assertTrue(parts.any { it.name == "JerseyTrim" })
        assertTrue(parts.flatMap { it.vertices.asIterable() }.all { it.isFinite() })
    }

    @Test
    fun twoDigitNumbersUseMoreGeometryThanSingleDigitNumbers() {
        val singleDigit = PlayerKitDetails.generate(
            player(7),
            floatArrayOf(0.04f, 0.16f, 0.82f, 1f)
        )
        val doubleDigit = PlayerKitDetails.generate(
            player(27),
            floatArrayOf(0.04f, 0.16f, 0.82f, 1f)
        )

        val singleVertices = singleDigit.filter { it.name == "JerseyNumber" }.sumOf { it.vertices.size }
        val doubleVertices = doubleDigit.filter { it.name == "JerseyNumber" }.sumOf { it.vertices.size }
        assertTrue(doubleVertices > singleVertices)
    }
}
