package com.dk26.football

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LegendAttributeProfilesTest {
    private val neutral = PlayerAttributes(
        acceleration=70,sprintSpeed=70,finishing=70,shotPower=70,longShots=70,
        positioning=70,shortPassing=70,longPassing=70,vision=70,crossing=70,
        dribbling=70,ballControl=70,agility=70,balance=70,reactions=70,
        stamina=70,strength=70,jumping=70,aggression=70,interceptions=70,
        defensiveAwareness=70,standingTackle=70,slidingTackle=70,heading=70
    )

    @Test
    fun topLegendsHaveDistinctGameplayProfiles() {
        val messi = LegendAttributeProfiles.apply("legend_messi", neutral)
        val maldini = LegendAttributeProfiles.apply("legend_maldini", neutral)
        assertTrue(messi.dribbling > maldini.dribbling)
        assertTrue(maldini.defensiveAwareness > messi.defensiveAwareness)
        assertEquals(99, messi.vision)
    }

    @Test
    fun unknownPlayersKeepTheirBaseAttributes() {
        assertEquals(neutral, LegendAttributeProfiles.apply("academy_0042", neutral))
    }

    @Test
    fun legendaryGoalkeepersReceiveTheirSpecializedKeeperAttributes() {
        assertEquals(99, LegendAttributeProfiles.goalkeeper("legend_buffon")?.reflexes)
        assertEquals(99, LegendAttributeProfiles.goalkeeper("legend_casillas")?.reflexes)
        assertEquals(null, LegendAttributeProfiles.goalkeeper("legend_messi"))
    }
}
