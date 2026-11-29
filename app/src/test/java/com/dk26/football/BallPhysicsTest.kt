package com.dk26.football

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BallPhysicsTest {

    private fun goalFrames() = listOf(
        BallGoalFrame(goalLineZ = -52.5f),
        BallGoalFrame(goalLineZ = 52.5f)
    )

    @Test
    fun ballMovesForwardAfterKick() {
        val physics = BallPhysics()
        physics.reset(BallVector3(0f, 0.11f, 0f))
        physics.kick(BallVector3(0f, 0f, 1f), power = 0.45f, lift = 0.02f)

        physics.update(0.10f, goals = goalFrames())

        assertTrue("Le ballon doit avancer après la frappe", physics.position.z > 0f)
    }

    @Test
    fun positiveGoalLineCanBeCrossed() {
        val physics = BallPhysics()
        physics.reset(BallVector3(0f, 1.0f, 52.35f))
        physics.kick(BallVector3(0f, 0f, 1f), power = 0.50f, lift = 0.02f)

        val events = physics.update(0.10f, goals = goalFrames())

        assertTrue(
            "Un ballon entre les poteaux et sous la barre doit donner but",
            events.any { it.type == BallEventType.GOAL }
        )
    }

    @Test
    fun negativeGoalLineCanBeCrossed() {
        val physics = BallPhysics()
        physics.reset(BallVector3(0f, 1.0f, -52.35f))
        physics.kick(BallVector3(0f, 0f, -1f), power = 0.50f, lift = 0.02f)

        val events = physics.update(0.10f, goals = goalFrames())

        assertTrue(
            "Le but opposé doit utiliser la même règle de franchissement",
            events.any { it.type == BallEventType.GOAL }
        )
    }

    @Test
    fun leavingTheTouchlineEmitsAnOutOfBoundsEvent() {
        val physics = BallPhysics()
        physics.reset(BallVector3(33.5f, 0.11f, 0f))
        physics.kick(BallVector3(1f, 0f, 0f), power = 0.45f, lift = 0f)

        val events = physics.update(0.10f, goals = goalFrames())

        assertTrue(
            "Une sortie par la ligne de touche doit déclencher une remise en jeu",
            events.any { it.type == BallEventType.OUT_OF_BOUNDS }
        )
    }

    @Test
    fun playerCollisionReportsTheLastTouchPlayerId() {
        val physics = BallPhysics()
        physics.reset(BallVector3(0f, 0.11f, 0f))
        physics.kick(BallVector3(0f, 0f, 1f), power = 0.45f, lift = 0f)
        val player = BallPlayerCollider(
            position = BallVector3(0f, 0.42f, 0.40f),
            radius = 0.43f,
            playerId = "defender-12"
        )

        val events = physics.update(
            deltaSeconds = 0.10f,
            players = listOf(player),
            goals = goalFrames()
        )

        assertTrue(
            "Le contact doit identifier le joueur responsable de la déviation",
            events.any {
                it.type == BallEventType.PLAYER_COLLISION &&
                    it.playerId == "defender-12"
            }
        )
    }

    @Test
    fun shotOutsidePostsIsNotAGoal() {
        val physics = BallPhysics()
        physics.reset(BallVector3(4.2f, 1.0f, 52.35f))
        physics.kick(BallVector3(0f, 0f, 1f), power = 0.50f, lift = 0.02f)

        val events = physics.update(0.10f, goals = goalFrames())

        assertFalse(
            "Un tir à l'extérieur du cadre ne doit pas être validé",
            events.any { it.type == BallEventType.GOAL }
        )
    }
}
