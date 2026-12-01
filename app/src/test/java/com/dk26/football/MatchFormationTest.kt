package com.dk26.football

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchFormationTest {

    @Test
    fun everySupportedFormationHasElevenUniqueShirtNumbers() {
        val formations = MatchTeamSetup.formationShirtNumbers()

        assertEquals(7, formations.size)
        formations.forEach { (name, numbers) ->
            assertEquals("$name doit aligner onze joueurs", 11, numbers.size)
            assertEquals("$name doit avoir onze numéros uniques", 11, numbers.toSet().size)
        }
    }

    @Test
    fun tacticalFormationChoicesAreAllAvailable() {
        val names = MatchTeamSetup.formationShirtNumbers().keys
        assertTrue(names.containsAll(ClubProfile.FORMATIONS))
    }
    @Test
    fun selectedHistoricalOpponentProvidesItsStartingEleven() {
        MatchTeamSetup.configure(emptyList(), MatchSetup.Difficulty.NORMAL, "4-3-3", "FC Barcelona")
        val eleven = MatchTeamSetup.selectedOpponentStartingEleven()
        assertEquals(11, eleven.size)
        assertTrue(eleven.contains("Messi"))
    }

    @Test
    fun selectedHomeClubUsesItsHistoricalLineupAndKit() {
        MatchTeamSetup.configure(emptyList(), MatchSetup.Difficulty.NORMAL, "4-3-3", "FC Barcelona", "Santos FC")
        val eleven = MatchTeamSetup.selectedHomeStartingEleven()
        assertEquals(11, eleven.size)
        assertTrue(eleven.contains("Pelé"))

        val home = MatchTeamSetup.createMatch().first()
        val pele = home.players.first { it.player.fullName.contains("Pelé", ignoreCase = true) }.player
        assertEquals("Santos FC", home.name)
        assertEquals(98, pele.overallRating)
        assertEquals("Santos FC", pele.club)

        val rgb = DK26ClubCatalog.find("santos")!!.primaryRgb
        val kit = home.players.first().shirtColor
        assertEquals(((rgb shr 16) and 0xFF) / 255f, kit[0], 0.001f)
        assertEquals(((rgb shr 8) and 0xFF) / 255f, kit[1], 0.001f)
        assertEquals((rgb and 0xFF) / 255f, kit[2], 0.001f)
    }

    @Test
    fun historicalLineupUsesExistingRatedLegendCardsWhenAvailable() {
        MatchTeamSetup.configure(emptyList(), MatchSetup.Difficulty.NORMAL, "4-3-3", "FC Barcelona", "DK UNITED")
        val opponent = MatchTeamSetup.createMatch().last()
        val messi = opponent.players.first { it.player.fullName.contains("Messi", ignoreCase = true) }.player

        assertEquals("FC Barcelona", opponent.name)
        assertEquals(99, messi.overallRating)
        assertTrue(messi.playStyles.contains(PlayStyle.TECHNICAL_DRIBBLING))
        assertEquals("FC Barcelona", messi.club)
        val rgb = DK26ClubCatalog.find("barcelona")!!.primaryRgb
        val kit = opponent.players.first().shirtColor
        assertEquals(((rgb shr 16) and 0xFF) / 255f, kit[0], 0.001f)
        assertEquals(((rgb shr 8) and 0xFF) / 255f, kit[1], 0.001f)
        assertEquals((rgb and 0xFF) / 255f, kit[2], 0.001f)
    }

    @Test
    fun realMadridLineupUsesCristianoRonaldoLegendCard() {
        MatchTeamSetup.configure(emptyList(), MatchSetup.Difficulty.LEGEND, "4-3-3", "Real Madrid", "DK UNITED")
        val opponent = MatchTeamSetup.createMatch().last()
        val cristiano = opponent.players.first { it.player.fullName.contains("Cristiano", ignoreCase = true) }.player

        assertEquals(98, cristiano.overallRating)
        assertTrue(cristiano.playStyles.contains(PlayStyle.POWER_SHOT))
        assertEquals("Real Madrid", cristiano.club)
    }

}
