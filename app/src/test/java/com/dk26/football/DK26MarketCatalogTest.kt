package com.dk26.football

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DK26MarketCatalogTest {
    @Test
    fun everyLegendOfferHasUniqueIdentityPlayableAttributesAndAppearance() {
        assertEquals(30, DK26MarketCatalog.offers.size)
        assertEquals(
            DK26MarketCatalog.offers.size,
            DK26MarketCatalog.offers.map { it.id }.distinct().size
        )

        DK26MarketCatalog.offers.forEach { offer ->
            assertTrue(offer.overall in 1..99)
            assertTrue(offer.styles.isNotEmpty())
            val player = offer.toFootballPlayer()
            assertEquals(offer.id, player.id)
            assertEquals(offer.overall, player.overallRating)
            assertEquals(offer.position, player.position)
            assertNotNull(player.appearance)
            assertNotNull(player.attributes)
        }
    }

    @Test
    fun iconicLegendCardsKeepTheirDesignedPlayStyles() {
        val messi = DK26MarketCatalog.find("legend_messi")!!.toFootballPlayer()
        val ronaldo = DK26MarketCatalog.find("legend_cristiano")!!.toFootballPlayer()
        val pele = DK26MarketCatalog.find("legend_pelé")!!.toFootballPlayer()

        assertEquals(99, messi.overallRating)
        assertTrue(PlayStyle.TECHNICAL_DRIBBLING in messi.playStyles)
        assertTrue(PlayStyle.AGILE_DRIBBLING in messi.playStyles)
        assertEquals(98, ronaldo.overallRating)
        assertTrue(PlayStyle.POWER_SHOT in ronaldo.playStyles)
        assertTrue(PlayStyle.SPEED_BURST in ronaldo.playStyles)
        assertTrue(PlayStyle.AERIAL_THREAT in ronaldo.playStyles)
        assertTrue(PlayStyle.QUICK_CONTROL in ronaldo.playStyles)
        assertEquals(98, pele.overallRating)
        assertTrue(PlayStyle.AERIAL_THREAT in pele.playStyles)
    }
}

class AgileDribblingPlayStyleTest {
    @Test
    fun agileDribblingImprovesCloseControlBeyondTechnicalDribbling() {
        val attributes = PlayerAttributes(
            acceleration = 90, sprintSpeed = 90, finishing = 80, shotPower = 80,
            longShots = 80, positioning = 80, shortPassing = 80, longPassing = 80,
            vision = 80, crossing = 80, dribbling = 90, ballControl = 90,
            agility = 90, balance = 90, reactions = 85, stamina = 85,
            strength = 70, jumping = 75, aggression = 60, interceptions = 40,
            defensiveAwareness = 40, standingTackle = 40, slidingTackle = 40, heading = 80
        )
        val appearance = PlayerAppearance(2, 178, 72, 1, 1f, 1f, 1f, 1, 1, 1, 1, 0, 1)
        fun player(styles: Set<PlayStyle>) = FootballPlayer(
            id = "test", firstName = "Test", lastName = "Dribbler", nationality = "Test",
            birthYear = 2000, club = "DK26", shirtNumber = 10,
            position = PlayerPosition.LEFT_WINGER, alternativePositions = emptyList(),
            preferredFoot = PreferredFoot.RIGHT, overallRating = 90, potential = 90,
            weakFoot = 4, skillMoves = 5, workRateAttack = 90, workRateDefense = 50,
            appearance = appearance, attributes = attributes, playStyles = styles
        )
        val base = PlayerSkills.getEffect(
            PlayerSkills.createProfile(player(emptySet())), SkillAction.TECHNICAL_DRIBBLE
        )
        val agile = PlayerSkills.getEffect(
            PlayerSkills.createProfile(player(setOf(PlayStyle.AGILE_DRIBBLING))), SkillAction.TECHNICAL_DRIBBLE
        )
        assertTrue(agile.controlMultiplier > base.controlMultiplier)
        assertTrue(agile.speedMultiplier > base.speedMultiplier)
    }
}
