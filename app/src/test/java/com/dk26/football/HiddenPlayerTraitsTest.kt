package com.dk26.football

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenPlayerTraitsTest {
    @Test
    fun hiddenTraitsAreDeterministicForTheSamePlayerId() {
        assertEquals(
            HiddenPlayerTraits.forPlayer("academy_0042"),
            HiddenPlayerTraits.forPlayer("academy_0042")
        )
    }

    @Test
    fun hiddenTraitsStayWithinTheDesignedRatingsRange() {
        val traits = HiddenPlayerTraits.forPlayer("academy_0100")
        listOf(
            traits.firstTouch, traits.curveTechnique, traits.composure,
            traits.vision, traits.defensiveReading, traits.aerialTiming,
            traits.clutch, traits.setPieceTechnique, traits.injuryResistance
        ).forEach { assertTrue(it in 61..99) }
        assertTrue(traits.normalized(61) in 0.90f..1.02f)
        assertTrue(traits.normalized(99) in 0.90f..1.02f)
    }

    @Test
    fun legendsHaveRecognizableHiddenStrengths() {
        val messi = HiddenPlayerTraits.forPlayer("legend_messi")
        val maldini = HiddenPlayerTraits.forPlayer("legend_maldini")
        val buffon = HiddenPlayerTraits.forPlayer("legend_buffon")
        assertTrue(messi.firstTouch >= 98 && messi.vision >= 98)
        assertTrue(maldini.defensiveReading >= 98)
        assertTrue(buffon.goalkeeperAnticipation >= 98)
    }

    @Test
    fun hiddenTraitsModifyOnlyTheirRelevantActions() {
        val base = SkillEffect(SkillAction.FINESSE_SHOT, 1f, 1f, 1f, 1f)
        val modified = HiddenPlayerTraits.adjust(
            base,
            HiddenPlayerTraits.forPlayer("legend_messi")
        )
        assertTrue(modified.accuracyMultiplier > 1f)
        assertTrue(modified.powerMultiplier > 1f)
        assertEquals(1f, modified.speedMultiplier, 0.0001f)
    }

    @Test
    fun lateMatchClutchBonusIsSmallAndNeverAppliedTooEarly() {
        val playerId = "legend_cristiano"
        assertEquals(1f, HiddenPlayerTraits.lateMatchMultiplier(playerId, 74), 0.0001f)
        val late = HiddenPlayerTraits.lateMatchMultiplier(playerId, 88)
        assertTrue(late in 0.98f..1.02f)
    }
}
