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
    fun goalkeeperCatchesSlowCentralBall() {
        val physics = BallPhysics()
        physics.reset(BallVector3(0f, 0.11f, 0f))
        physics.kick(BallVector3(0f, 0f, 1f), power = 0.05f, lift = 0f)
        val keeper = BallPlayerCollider(
            position = BallVector3(0f, 0.42f, 0.72f),
            radius = 0.72f,
            playerId = "keeper-blue",
            isGoalkeeper = true,
            goalkeeperHandling = 99,
            goalkeeperReflexes = 90
        )

        val events = physics.update(0.10f, players = listOf(keeper), goals = goalFrames())

        assertTrue(
            "Un ballon lent et centré doit être capté",
            events.any {
                it.type == BallEventType.GOALKEEPER_CATCH &&
                    it.playerId == "keeper-blue"
            }
        )
        assertTrue("Le ballon doit être immobilisé après la capture", physics.velocity.length() < 0.001f)
    }

    @Test
    fun goalkeeperParriesPowerfulShotInsteadOfCatchingIt() {
        val physics = BallPhysics()
        physics.reset(BallVector3(0f, 0.11f, 0f))
        physics.kick(BallVector3(0f, 0f, 1f), power = 0.85f, lift = 0f)
        val keeper = BallPlayerCollider(
            position = BallVector3(0f, 0.42f, 0.72f),
            radius = 0.72f,
            playerId = "keeper-red",
            isGoalkeeper = true,
            goalkeeperHandling = 95,
            goalkeeperReflexes = 99
        )

        val events = physics.update(0.10f, players = listOf(keeper), goals = goalFrames())

        assertTrue(
            "Un tir puissant doit déclencher une parade",
            events.any {
                it.type == BallEventType.GOALKEEPER_SAVE &&
                    it.playerId == "keeper-red"
            }
        )
        assertFalse(
            "Un tir puissant ne doit pas être capté comme une passe lente",
            events.any { it.type == BallEventType.GOALKEEPER_CATCH }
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

    @Test
    fun outfieldCapsuleCanInterceptAnAerialBall() {
        val physics = BallPhysics()
        physics.reset(BallVector3(0f, 1.20f, 0.30f))
        physics.kick(BallVector3(0f, 0f, -1f), power = 0.10f, lift = 0f)
        val defender = BallPlayerCollider(
            position = BallVector3(0f, 0.78f, 0f),
            radius = 0.32f,
            playerId = "defender-aerial",
            halfHeight = 0.48f
        )

        val events = physics.update(
            deltaSeconds = 0.05f,
            players = listOf(defender),
            goals = goalFrames()
        )

        assertTrue(
            "Le corps du défenseur doit pouvoir dévier une passe aérienne",
            events.any {
                it.type == BallEventType.PLAYER_COLLISION &&
                    it.playerId == "defender-aerial"
            }
        )
    }

    @Test
    fun outfieldCapsuleStillControlsLowGroundBalls() {
        val physics = BallPhysics()
        physics.reset(BallVector3(0f, 0.11f, 0.30f))
        physics.kick(BallVector3(0f, 0f, -1f), power = 0.10f, lift = 0f)
        val defender = BallPlayerCollider(
            position = BallVector3(0f, 0.78f, 0f),
            radius = 0.32f,
            playerId = "defender-ground",
            halfHeight = 0.48f
        )

        val events = physics.update(
            deltaSeconds = 0.05f,
            players = listOf(defender),
            goals = goalFrames()
        )

        assertTrue(
            "La capsule ne doit pas supprimer les interceptions au sol",
            events.any {
                it.type == BallEventType.PLAYER_COLLISION &&
                    it.playerId == "defender-ground"
            }
        )
    }
}
