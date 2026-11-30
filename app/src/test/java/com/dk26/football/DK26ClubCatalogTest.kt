package com.dk26.football

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DK26ClubCatalogTest {
    @Test
    fun everyHistoricalClubHasACompleteStartingElevenAndVisualIdentity() {
        assertTrue("Le catalogue doit déjà contenir plusieurs clubs historiques", DK26ClubCatalog.clubs.size >= 16)
        DK26ClubCatalog.clubs.forEach { club ->
            assertEquals(11, club.startingEleven.size)
            assertEquals(11, club.startingEleven.distinct().size)
            assertTrue(club.crestLetters.length in 2..4)
            assertNotNull(DK26ClubCatalog.find(club.id))
        }
    }

    @Test
    fun clubSearchFindsTeamsByNameAndCountry() {
        assertTrue(DK26ClubCatalog.search("Real Madrid").any { it.id == "real_madrid" })
        assertTrue(DK26ClubCatalog.search("Italie").any { it.id == "juventus" })
    }
}
