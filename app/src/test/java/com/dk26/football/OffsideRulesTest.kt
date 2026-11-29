package com.dk26.football

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OffsideRulesTest {

    @Test
    fun blueAttackerBeyondBallAndSecondLastOpponentIsOffside() {
        assertTrue(
            OffsideRules.isOffside(
                attackerZ = 34f,
                ballZ = 20f,
                defendingPlayerZ = listOf(46f, 30f, 24f, 16f),
                attackDirection = 1f
            )
        )
    }

    @Test
    fun blueAttackerLevelWithSecondLastOpponentIsOnside() {
        assertFalse(
            OffsideRules.isOffside(
                attackerZ = 30f,
                ballZ = 20f,
                defendingPlayerZ = listOf(46f, 30f, 24f, 16f),
                attackDirection = 1f
            )
        )
    }

    @Test
    fun blueAttackerBehindBallIsOnsideEvenBeyondDefensiveLine() {
        assertFalse(
            OffsideRules.isOffside(
                attackerZ = 18f,
                ballZ = 20f,
                defendingPlayerZ = listOf(46f, 30f, 24f, 16f),
                attackDirection = 1f
            )
        )
    }

    @Test
    fun redAttackerBeyondBallAndSecondLastOpponentIsOffside() {
        assertTrue(
            OffsideRules.isOffside(
                attackerZ = -34f,
                ballZ = -20f,
                defendingPlayerZ = listOf(-46f, -30f, -24f, -16f),
                attackDirection = -1f
            )
        )
    }

    @Test
    fun attackerInOwnHalfIsNotOffside() {
        assertFalse(
            OffsideRules.isOffside(
                attackerZ = -4f,
                ballZ = 10f,
                defendingPlayerZ = listOf(46f, 30f, 24f, 16f),
                attackDirection = 1f
            )
        )
    }
}
