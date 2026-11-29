package com.dk26.football

import org.junit.Assert.assertTrue
import org.junit.Test

class SkillMoveRulesTest {

    private fun chance(
        dribbling: Int = 80,
        control: Int = 80,
        agility: Int = 80,
        skillMoves: Int = 4,
        awareness: Int = 70,
        interceptions: Int = 70,
        defenderAgility: Int = 70,
        tackling: Int = 70,
        controlMultiplier: Float = 1.10f,
        level: Int = 3
    ) = SkillMoveRules.successChance(
        dribbling, control, agility, skillMoves,
        awareness, interceptions, defenderAgility, tackling,
        controlMultiplier, level
    )

    @Test
    fun betterDribblerHasHigherChanceToBeatSameDefender() {
        val average = chance(dribbling = 55, control = 60, agility = 58)
        val elite = chance(dribbling = 96, control = 94, agility = 95)

        assertTrue("Les attributs de dribble doivent compter", elite > average)
    }

    @Test
    fun strongerDefenderReducesSkillMoveSuccessChance() {
        val ordinaryDefender = chance(
            awareness = 55, interceptions = 54,
            defenderAgility = 55, tackling = 56
        )
        val eliteDefender = chance(
            awareness = 96, interceptions = 95,
            defenderAgility = 93, tackling = 97
        )

        assertTrue("La lecture et le tacle du défenseur doivent compter", eliteDefender < ordinaryDefender)
    }

    @Test
    fun harderSkillMovesHaveLowerSuccessChance() {
        val basic = chance(level = 1, skillMoves = 5)
        val advanced = chance(level = 5, skillMoves = 5)

        assertTrue("Le sombrero doit être plus risqué qu'un geste de base", advanced < basic)
    }

    @Test
    fun successChanceAlwaysRemainsWithinPlayableBounds() {
        val minimum = chance(
            dribbling = 1, control = 1, agility = 1, skillMoves = 1,
            awareness = 99, interceptions = 99,
            defenderAgility = 99, tackling = 99,
            controlMultiplier = 0.70f, level = 5
        )
        val maximum = chance(
            dribbling = 99, control = 99, agility = 99, skillMoves = 5,
            awareness = 1, interceptions = 1,
            defenderAgility = 1, tackling = 1,
            controlMultiplier = 1.40f, level = 1
        )

        assertTrue(minimum in 0.24f..0.90f)
        assertTrue(maximum in 0.24f..0.90f)
    }
}
