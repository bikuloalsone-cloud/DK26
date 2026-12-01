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
        assertEquals(98, ronaldo.overallRating)
        assertTrue(PlayStyle.POWER_SHOT in ronaldo.playStyles)
        assertEquals(98, pele.overallRating)
        assertTrue(PlayStyle.AERIAL_THREAT in pele.playStyles)
    }
}
