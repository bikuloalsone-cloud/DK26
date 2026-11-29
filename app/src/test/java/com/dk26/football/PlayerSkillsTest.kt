package com.dk26.football

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerSkillsTest {

    private fun profile(
        styles: Set<PlayStyle> = emptySet(),
        speed: Int = 80
    ) = PlayerSkillProfile(
        playerId = "test-player",
        dribbling = 80,
        ballControl = 80,
        finishing = 80,
        shotPower = 80,
        passing = 80,
        longPassing = 80,
        speed = speed,
        agility = 80,
        defending = 80,
        interceptions = 80,
        heading = 80,
        physical = 80,
        goalkeeper = 80,
        skillMoves = 5,
        weakFoot = 4,
        playStyles = styles
    )

    @Test
    fun playerWithoutSpeedBurstNeverReceivesSprintPenalty() {
        val result = PlayerSkills.getSprintMultiplier(
            profile(styles = emptySet()),
            trainingBonusPercent = 0
        )

        assertEquals(
            "L'absence du PlayStyle ne doit jamais ralentir le sprint de base",
            1f,
            result,
            0.0001f
        )
    }

    @Test
    fun speedBurstAddsItsRelativeBonusWithoutDoubleCountingPace() {
        val result = PlayerSkills.getSprintMultiplier(
            profile(styles = setOf(PlayStyle.SPEED_BURST), speed = 80),
            trainingBonusPercent = 0
        )

        assertEquals(
            "Le style doit apporter son bonus propre, sans recalculer la vitesse de base",
            1.18f,
            result,
            0.001f
        )
    }

    @Test
    fun speedTrainingImprovesOnlyPlayersWhoOwnSpeedBurst() {
        val withoutStyle = PlayerSkills.getSprintMultiplier(
            profile(styles = emptySet()),
            trainingBonusPercent = 20
        )
        val trainedStyle = PlayerSkills.getSprintMultiplier(
            profile(styles = setOf(PlayStyle.SPEED_BURST)),
            trainingBonusPercent = 10
        )

        assertEquals(1f, withoutStyle, 0.0001f)
        assertTrue("L'entraînement doit renforcer le style vitesse", trainedStyle > 1.18f)
        assertTrue("Le bonus doit rester plafonné", trainedStyle <= 1.40f)
    }

    @Test
    fun unrelatedPlayStyleDoesNotGrantSprintAcceleration() {
        val result = PlayerSkills.getSprintMultiplier(
            profile(styles = setOf(PlayStyle.FINESSE_SHOT)),
            trainingBonusPercent = 10
        )

        assertEquals(1f, result, 0.0001f)
    }

    @Test
    fun speedBurstDoesNotImproveFinesseShot() {
        val standard = PlayerSkills.getEffect(
            profile(styles = emptySet()),
            SkillAction.FINESSE_SHOT
        )
        val speedSpecialist = PlayerSkills.getEffect(
            profile(styles = setOf(PlayStyle.SPEED_BURST)),
            SkillAction.FINESSE_SHOT
        )

        assertEquals(standard.powerMultiplier, speedSpecialist.powerMultiplier, 0.0001f)
        assertEquals(standard.accuracyMultiplier, speedSpecialist.accuracyMultiplier, 0.0001f)
    }

    @Test
    fun longThrowPlayStyleImprovesThrowPowerWithoutAffectingNormalPlayers() {
        val standard = PlayerSkills.getEffect(
            profile(styles = emptySet()),
            SkillAction.LONG_THROW
        )
        val specialist = PlayerSkills.getEffect(
            profile(styles = setOf(PlayStyle.LONG_THROW)),
            SkillAction.LONG_THROW
        )

        assertTrue(
            "Long Throw doit augmenter la puissance de remise en jeu",
            specialist.powerMultiplier > standard.powerMultiplier
        )
    }

    @Test
    fun longThrowBonusIsRelativeAndNeverPenalizesPlayersWithoutTheStyle() {
        val standard = PlayerSkills.getLongThrowMultiplier(
            profile(styles = emptySet())
        )
        val specialist = PlayerSkills.getLongThrowMultiplier(
            profile(styles = setOf(PlayStyle.LONG_THROW))
        )

        assertEquals(1f, standard, 0.0001f)
        assertTrue("Long Throw doit donner un avantage réel", specialist > 1f)
        assertTrue("Le bonus doit rester dans une limite raisonnable", specialist <= 1.35f)
    }
}
