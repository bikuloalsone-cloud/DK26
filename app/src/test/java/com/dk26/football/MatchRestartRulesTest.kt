package com.dk26.football

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchRestartRulesTest {

    @Test
    fun throwInGoesToOpponentsOfLastTouch() {
        val result = MatchRestartRules.decide(
            outPosition = BallVector3(34.4f, 0.3f, 8f),
            lastTouchTeam = TeamSide.BLUE
        )

        assertEquals(TeamSide.RED, result.team)
        assertEquals(MatchRestartType.THROW_IN, result.type)
        assertTrue(result.ballPosition.x > 0f)
        assertEquals(8f, result.ballPosition.z, 0.001f)
    }

    @Test
    fun positiveEndlineProducesGoalKickWhenBlueTouchedLast() {
        val result = MatchRestartRules.decide(
            outPosition = BallVector3(4f, 0.2f, 53f),
            lastTouchTeam = TeamSide.BLUE
        )

        assertEquals(TeamSide.RED, result.team)
        assertEquals(MatchRestartType.GOAL_KICK, result.type)
        assertEquals(0f, result.ballPosition.x, 0.001f)
        assertTrue(result.ballPosition.z > 0f)
    }

    @Test
    fun positiveEndlineProducesBlueCornerWhenRedTouchedLast() {
        val result = MatchRestartRules.decide(
            outPosition = BallVector3(-35f, 0.2f, 53f),
            lastTouchTeam = TeamSide.RED
        )

        assertEquals(TeamSide.BLUE, result.team)
        assertEquals(MatchRestartType.CORNER, result.type)
        assertTrue(result.ballPosition.x < 0f)
        assertTrue(result.ballPosition.z > 0f)
    }

    @Test
    fun negativeEndlineProducesRedGoalKickWhenRedTouchedLast() {
        val result = MatchRestartRules.decide(
            outPosition = BallVector3(2f, 0.2f, -53f),
            lastTouchTeam = TeamSide.RED
        )

        assertEquals(TeamSide.BLUE, result.team)
        assertEquals(MatchRestartType.GOAL_KICK, result.type)
        assertTrue(result.ballPosition.z < 0f)
    }

    @Test
    fun negativeEndlineProducesRedCornerWhenBlueTouchedLast() {
        val result = MatchRestartRules.decide(
            outPosition = BallVector3(35f, 0.2f, -53f),
            lastTouchTeam = TeamSide.BLUE
        )

        assertEquals(TeamSide.RED, result.team)
        assertEquals(MatchRestartType.CORNER, result.type)
        assertTrue(result.ballPosition.x > 0f)
        assertTrue(result.ballPosition.z < 0f)
    }
}
