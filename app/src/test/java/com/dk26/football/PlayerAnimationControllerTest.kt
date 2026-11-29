package com.dk26.football

import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PlayerAnimationControllerTest {

    @Test
    fun everyGameplayActionProducesFiniteJointTransforms() {
        PlayerAction.values().forEach { action ->
            val controller = PlayerAnimationController()
            controller.setAction(action)
            repeat(12) {
                val pose = controller.update(
                    deltaSeconds = 1f / 60f,
                    movementSpeed = 0.9f,
                    direction = -0.7f
                )
                val values = listOf(
                    pose.torso.rotationX, pose.torso.rotationY, pose.torso.rotationZ,
                    pose.torso.offsetX, pose.torso.offsetY, pose.torso.offsetZ,
                    pose.head.rotationX, pose.head.rotationY, pose.head.rotationZ,
                    pose.leftArm.rotationX, pose.leftArm.rotationY, pose.leftArm.rotationZ,
                    pose.rightArm.rotationX, pose.rightArm.rotationY, pose.rightArm.rotationZ,
                    pose.leftLeg.rotationX, pose.leftLeg.rotationY, pose.leftLeg.rotationZ,
                    pose.rightLeg.rotationX, pose.rightLeg.rotationY, pose.rightLeg.rotationZ
                )
                assertTrue("$action contient une valeur non finie", values.all { it.isFinite() })
            }
        }
    }

    @Test
    fun goalkeeperDiveExtendsTheBodyLaterally() {
        val controller = PlayerAnimationController()
        controller.setAction(PlayerAction.GOALKEEPER_DIVE)

        var pose = controller.update(
            deltaSeconds = 0.10f,
            movementSpeed = 1f,
            direction = 1f
        )
        repeat(3) {
            pose = controller.update(
                deltaSeconds = 0.10f,
                movementSpeed = 1f,
                direction = 1f
            )
        }

        assertTrue("Le plongeon doit déplacer le corps vers le côté choisi", abs(pose.torso.offsetX) > 0.20f)
    }

    @Test
    fun goalCelebrationRaisesBothArmsAndBounces() {
        val controller = PlayerAnimationController()
        controller.setAction(PlayerAction.GOAL_CELEBRATION)
        val pose = controller.update(
            deltaSeconds = 0.10f,
            movementSpeed = 1f,
            direction = 0f
        )

        assertTrue("La célébration doit lever le bras gauche", pose.leftArm.rotationX < -0.8f)
        assertTrue("La célébration doit lever le bras droit", pose.rightArm.rotationX < -0.8f)
        assertTrue("La célébration doit inclure un saut visible", pose.torso.offsetY > 0.05f)
    }

    @Test
    fun signatureSkillMovesHaveDifferentPoses() {
        val stepOver = PlayerAnimationController().apply {
            setAction(PlayerAction.STEP_OVER)
        }.update(0.12f, 1f, -0.8f)

        val roulette = PlayerAnimationController().apply {
            setAction(PlayerAction.ROULETTE)
        }.update(0.12f, 1f, -0.8f)

        assertNotEquals(stepOver.leftLeg.rotationX, roulette.leftLeg.rotationX, 0.001f)
        assertNotEquals(stepOver.torso.rotationY, roulette.torso.rotationY, 0.001f)
    }

    @Test
    fun expandedSkillMoveSetHasDistinctBodyPoses() {
        fun pose(action: PlayerAction) = PlayerAnimationController().apply {
            setAction(action)
        }.update(
            deltaSeconds = 0.16f,
            movementSpeed = 1f,
            direction = 0.85f
        )

        val ballRoll = pose(PlayerAction.BALL_ROLL)
        val heelToHeel = pose(PlayerAction.HEEL_TO_HEEL)
        val dragBack = pose(PlayerAction.DRAG_BACK)

        assertTrue(
            "Ball roll doit avoir son propre mouvement de jambe",
            abs(ballRoll.leftLeg.rotationX - heelToHeel.leftLeg.rotationX) > 0.02f
        )
        assertTrue(
            "Heel-to-heel doit se distinguer du drag back",
            abs(heelToHeel.rightLeg.rotationX - dragBack.rightLeg.rotationX) > 0.02f
        )
        assertTrue(
            "Le drag back doit incliner davantage le torse",
            abs(dragBack.torso.rotationX) > abs(ballRoll.torso.rotationX)
        )
    }

    @Test
    fun aerialHeaderIncludesAVisibleJumpAndForwardContactPose() {
        val controller = PlayerAnimationController()
        controller.setAction(PlayerAction.HEADER)

        var pose = controller.update(
            deltaSeconds = 0.10f,
            movementSpeed = 1f,
            direction = 0.45f
        )
        pose = controller.update(0.10f, 1f, 0.45f)
        pose = controller.update(0.10f, 1f, 0.45f)

        assertTrue("La tête doit provoquer une impulsion verticale", pose.torso.offsetY > 0.15f)
        assertTrue("Le buste doit accompagner le contact aérien", pose.torso.rotationX < -0.25f)
        assertTrue("Les bras doivent aider à l'équilibre", pose.leftArm.rotationX < -0.55f)
    }
}
