
package com.dk26.football

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

enum class PlayerAction {
    IDLE,
    WALK,
    RUN,
    SPRINT,
    JUMP,
    TURN,
    DRIBBLE,
    AGILE_DRIBBLE,
    SHOOT,
    DEFEND,
    STEP_OVER,
    ROULETTE,
    ELASTICO,
    RAINBOW_FLICK,
    SLIDE_TACKLE,
    FIRST_TOUCH,
    GOALKEEPER_DIVE,
    PASS,
    LONG_PASS,
    CROSS,
    POWER_SHOT,
    FINESSE_SHOT,
    VOLLEY,
    GOAL_CELEBRATION,
    GOALKEEPER_CATCH,
    THROW_IN,
    BALL_ROLL,
    HEEL_TO_HEEL,
    DRAG_BACK,
    HEADER
}

data class JointTransform(
    val rotationX: Float = 0f,
    val rotationY: Float = 0f,
    val rotationZ: Float = 0f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val offsetZ: Float = 0f
)

data class PlayerPose(
    val torso: JointTransform,
    val head: JointTransform,
    val leftArm: JointTransform,
    val rightArm: JointTransform,
    val leftLeg: JointTransform,
    val rightLeg: JointTransform
)

class PlayerAnimationController {

    private var phase = 0f
    private var actionTime = 0f
    private var currentAction = PlayerAction.IDLE

    private val twoPi = (2.0 * PI).toFloat()

    fun setAction(action: PlayerAction) {
        if (action != currentAction) {
            currentAction = action
            actionTime = 0f

            if (action in setOf(
                PlayerAction.JUMP,
                PlayerAction.SHOOT,
                PlayerAction.STEP_OVER,
                PlayerAction.ROULETTE,
                PlayerAction.ELASTICO,
                PlayerAction.RAINBOW_FLICK,
                PlayerAction.SLIDE_TACKLE,
                PlayerAction.FIRST_TOUCH,
                PlayerAction.GOALKEEPER_DIVE,
                PlayerAction.PASS,
                PlayerAction.LONG_PASS,
                PlayerAction.CROSS,
                PlayerAction.POWER_SHOT,
                PlayerAction.FINESSE_SHOT,
                PlayerAction.VOLLEY,
                PlayerAction.GOAL_CELEBRATION,
                PlayerAction.GOALKEEPER_CATCH,
                PlayerAction.THROW_IN,
                PlayerAction.BALL_ROLL,
                PlayerAction.HEEL_TO_HEEL,
                PlayerAction.DRAG_BACK,
                PlayerAction.HEADER
            )) {
                phase = 0f
            }
        }
    }

    fun update(
        deltaSeconds: Float,
        movementSpeed: Float = 1f,
        direction: Float = 0f
    ): PlayerPose {

        val delta = deltaSeconds.coerceIn(0f, 0.1f)
        val speed = movementSpeed.coerceIn(0f, 1.5f)
        val turnDirection = direction.coerceIn(-1f, 1f)

        actionTime += delta

        val frequency = when (currentAction) {
            PlayerAction.IDLE -> 1.2f
            PlayerAction.WALK -> 5.2f
            PlayerAction.RUN -> 8.2f
            PlayerAction.SPRINT -> 10.8f
            PlayerAction.JUMP -> 4f
            PlayerAction.TURN -> 6f
            PlayerAction.DRIBBLE -> 8.8f
            PlayerAction.AGILE_DRIBBLE -> 12.4f
            PlayerAction.SHOOT -> 5f
            PlayerAction.DEFEND -> 3.8f
            PlayerAction.STEP_OVER -> 9.5f
            PlayerAction.ROULETTE -> 7.0f
            PlayerAction.ELASTICO -> 10.5f
            PlayerAction.RAINBOW_FLICK -> 5.5f
            PlayerAction.SLIDE_TACKLE -> 4.5f
            PlayerAction.FIRST_TOUCH -> 6.0f
            PlayerAction.GOALKEEPER_DIVE -> 5.0f
            PlayerAction.PASS -> 7.2f
            PlayerAction.LONG_PASS -> 5.2f
            PlayerAction.CROSS -> 5.4f
            PlayerAction.POWER_SHOT -> 4.4f
            PlayerAction.FINESSE_SHOT -> 6.0f
            PlayerAction.VOLLEY -> 6.8f
            PlayerAction.GOAL_CELEBRATION -> 4.4f
            PlayerAction.GOALKEEPER_CATCH -> 4.8f
            PlayerAction.THROW_IN -> 4.6f
            PlayerAction.BALL_ROLL -> 8.8f
            PlayerAction.HEEL_TO_HEEL -> 8.0f
            PlayerAction.DRAG_BACK -> 6.2f
            PlayerAction.HEADER -> 5.8f
        }

        val activity = when (currentAction) {
            PlayerAction.IDLE -> 0.15f
            PlayerAction.DEFEND -> 0.45f
            else -> 0.5f + speed
        }

        phase += delta * frequency * activity

        if (phase >= twoPi) {
            phase %= twoPi
        }

        val wave = sin(phase.toDouble()).toFloat()
        val oppositeWave = -wave
        val doubleWave = sin((phase * 2f).toDouble()).toFloat()

        var leftLeg = 0f
        var rightLeg = 0f
        var leftArm = 0f
        var rightArm = 0f
        var torsoLean = 0f
        var torsoTurn = 0f
        var jumpHeight = 0f
        var defensiveLean = 0f
        var bodyShiftX = 0f

        when (currentAction) {

            PlayerAction.IDLE -> {
                leftLeg = wave * 0.008f
                rightLeg = oppositeWave * 0.008f
                leftArm = wave * 0.018f
                rightArm = oppositeWave * 0.018f
                torsoLean = doubleWave * 0.006f
            }

            PlayerAction.WALK -> {
                leftLeg = wave * 0.38f
                rightLeg = oppositeWave * 0.38f
                leftArm = oppositeWave * 0.24f
                rightArm = wave * 0.24f
                torsoLean = 0.035f
                torsoTurn = wave * 0.025f
                jumpHeight = abs(wave) * 0.012f
            }

            PlayerAction.RUN -> {
                leftLeg = wave * 0.65f
                rightLeg = oppositeWave * 0.65f
                leftArm = oppositeWave * 0.43f
                rightArm = wave * 0.43f
                torsoLean = 0.13f
                torsoTurn = wave * 0.045f
                jumpHeight = abs(wave) * 0.025f
            }

            PlayerAction.SPRINT -> {
                leftLeg = wave * 0.90f
                rightLeg = oppositeWave * 0.90f
                leftArm = oppositeWave * 0.65f
                rightArm = wave * 0.65f
                torsoLean = 0.22f
                torsoTurn = wave * 0.065f
                jumpHeight = abs(wave) * 0.04f
            }

            PlayerAction.JUMP -> {
                // Saut ponctuel : impulsion, montée et retombée.
                val duration = 0.9f
                val progress = (actionTime / duration).coerceIn(0f, 1f)

                val jumpCurve = if (progress < 1f) {
                    sin(progress * PI).toFloat()
                } else {
                    0f
                }

                val preparation = (1f - progress).coerceIn(0f, 1f)

                leftLeg = -0.15f - jumpCurve * 0.28f
                rightLeg = -0.15f - jumpCurve * 0.28f

                leftArm = -0.45f - jumpCurve * 0.30f
                rightArm = -0.45f - jumpCurve * 0.30f

                torsoLean = -0.06f - preparation * 0.04f
                jumpHeight = jumpCurve * 0.42f
            }

            PlayerAction.TURN -> {
                leftLeg = wave * 0.30f
                rightLeg = oppositeWave * 0.30f
                leftArm = oppositeWave * 0.27f
                rightArm = wave * 0.27f
                torsoLean = 0.04f
                torsoTurn = turnDirection * 0.45f
            }

            PlayerAction.DRIBBLE -> {
                leftLeg = wave * 0.58f
                rightLeg = oppositeWave * 0.58f
                leftArm = oppositeWave * 0.32f
                rightArm = wave * 0.32f
                torsoLean = 0.11f

                torsoTurn = turnDirection * 0.14f +
                    doubleWave * 0.04f

                jumpHeight = abs(wave) * 0.018f
            }

            PlayerAction.AGILE_DRIBBLE -> {
                // Conduite courte : petits appuis rapides, centre de gravité bas,
                // bras ouverts et corrections fréquentes pour protéger le ballon.
                leftLeg = wave * 0.38f + doubleWave * 0.12f
                rightLeg = oppositeWave * 0.38f - doubleWave * 0.12f
                leftArm = -0.38f + oppositeWave * 0.10f
                rightArm = 0.38f + wave * 0.10f
                torsoLean = 0.17f
                torsoTurn = turnDirection * 0.22f + doubleWave * 0.075f
                jumpHeight = abs(wave) * 0.010f
                bodyShiftX = turnDirection * 0.035f
            }

            PlayerAction.SHOOT -> {
                // Une seule séquence : préparation, frappe, finition.
                val duration = 0.85f
                val progress = (actionTime / duration).coerceIn(0f, 1f)

                val preparation = when {
                    progress < 0.35f ->
                        progress / 0.35f

                    else -> 1f
                }

                val strike = when {
                    progress < 0.35f -> 0f
                    progress < 0.58f ->
                        (progress - 0.35f) / 0.23f
                    progress < 1f ->
                        1f - (progress - 0.58f) / 0.42f
                    else -> 0f
                }.coerceIn(0f, 1f)

                leftLeg = 0.12f + preparation * 0.18f
                rightLeg = -strike * 1.15f

                leftArm = -0.25f - strike * 0.30f
                rightArm = 0.25f + strike * 0.35f

                torsoLean = -0.10f - strike * 0.12f
                torsoTurn = turnDirection * 0.16f
                jumpHeight = strike * 0.025f
            }

            PlayerAction.DEFEND -> {
                leftLeg = wave * 0.13f
                rightLeg = oppositeWave * 0.13f
                leftArm = -0.12f + wave * 0.08f
                rightArm = -0.12f - wave * 0.08f
                torsoLean = 0.16f
                torsoTurn = turnDirection * 0.12f
                defensiveLean = 0.30f
            }

            PlayerAction.STEP_OVER -> {
                val progress = (actionTime / 0.68f).coerceIn(0f, 1f)
                val sweep = sin(progress * 2f * PI).toFloat()
                leftLeg = 0.22f + sweep * 0.82f
                rightLeg = -0.18f - sweep * 0.34f
                leftArm = -0.30f + sweep * 0.12f
                rightArm = 0.35f - sweep * 0.12f
                torsoLean = 0.10f
                torsoTurn = sweep * 0.28f
            }

            PlayerAction.ROULETTE -> {
                val progress = (actionTime / 0.82f).coerceIn(0f, 1f)
                val spinTurn = progress * (2f * PI.toFloat())
                leftLeg = wave * 0.58f
                rightLeg = oppositeWave * 0.58f
                leftArm = -0.48f
                rightArm = 0.48f
                torsoLean = 0.08f
                torsoTurn = spinTurn
                jumpHeight = abs(wave) * 0.035f
            }

            PlayerAction.ELASTICO -> {
                val progress = (actionTime / 0.56f).coerceIn(0f, 1f)
                val snap = sin(progress * PI * 2.0).toFloat()
                leftLeg = -0.12f + snap * 1.05f
                rightLeg = 0.20f - snap * 0.38f
                leftArm = -0.28f
                rightArm = 0.42f
                torsoLean = 0.12f
                torsoTurn = snap * 0.48f
            }

            PlayerAction.RAINBOW_FLICK -> {
                val progress = (actionTime / 0.88f).coerceIn(0f, 1f)
                val arc = if (progress < 1f) sin(progress * PI).toFloat() else 0f
                leftLeg = -0.38f - arc * 0.55f
                rightLeg = 0.30f + arc * 0.48f
                leftArm = -0.68f
                rightArm = -0.72f
                torsoLean = -0.08f
                torsoTurn = turnDirection * 0.16f
                jumpHeight = arc * 0.48f
            }

            PlayerAction.SLIDE_TACKLE -> {
                val progress = (actionTime / 0.76f).coerceIn(0f, 1f)
                val slide = sin(progress * PI).toFloat()
                leftLeg = -0.18f - slide * 0.92f
                rightLeg = 0.34f
                leftArm = -0.58f
                rightArm = 0.62f
                torsoLean = 0.58f
                torsoTurn = turnDirection * 0.30f
                jumpHeight = -slide * 0.09f
            }

            PlayerAction.FIRST_TOUCH -> {
                val progress = (actionTime / 0.40f).coerceIn(0f, 1f)
                val cushion = sin(progress * PI).toFloat()
                leftLeg = 0.16f + cushion * 0.28f
                rightLeg = -0.10f
                leftArm = -0.18f
                rightArm = 0.20f
                torsoLean = -0.06f
                jumpHeight = cushion * 0.018f
            }

            PlayerAction.GOALKEEPER_DIVE -> {
                val progress = (actionTime / 0.70f).coerceIn(0f, 1f)
                val dive = sin(progress * PI).toFloat()
                leftLeg = -0.30f
                rightLeg = 0.42f
                leftArm = -0.95f * if (turnDirection < 0f) 1f else 0.55f
                rightArm = -0.95f * if (turnDirection > 0f) 1f else 0.55f
                torsoLean = 0.22f
                torsoTurn = turnDirection * 0.70f
                bodyShiftX = turnDirection * dive * 0.42f
                jumpHeight = dive * 0.16f
            }

            PlayerAction.PASS -> {
                val progress = (actionTime / 0.52f).coerceIn(0f, 1f)
                val strike = sin(progress * PI).toFloat()
                leftLeg = 0.10f + strike * 0.12f
                rightLeg = -strike * 0.82f
                leftArm = -0.20f
                rightArm = 0.28f + strike * 0.10f
                torsoLean = -0.04f - strike * 0.07f
                torsoTurn = turnDirection * 0.18f
            }

            PlayerAction.LONG_PASS -> {
                val progress = (actionTime / 0.74f).coerceIn(0f, 1f)
                val strike = sin(progress * PI).toFloat()
                leftLeg = 0.18f + strike * 0.24f
                rightLeg = -strike * 1.02f
                leftArm = -0.48f
                rightArm = 0.50f
                torsoLean = -0.12f - strike * 0.13f
                torsoTurn = turnDirection * 0.28f
                jumpHeight = strike * 0.035f
            }

            PlayerAction.CROSS -> {
                val progress = (actionTime / 0.82f).coerceIn(0f, 1f)
                val strike = sin(progress * PI).toFloat()
                leftLeg = 0.20f + strike * 0.30f
                rightLeg = -strike * 1.12f
                leftArm = -0.62f
                rightArm = 0.64f
                torsoLean = -0.10f - strike * 0.18f
                torsoTurn = turnDirection * 0.42f
                jumpHeight = strike * 0.06f
            }

            PlayerAction.POWER_SHOT -> {
                val progress = (actionTime / 0.96f).coerceIn(0f, 1f)
                val windup = if (progress < 0.42f) progress / 0.42f else 1f
                val strike = when {
                    progress < 0.42f -> 0f
                    progress < 0.62f -> (progress - 0.42f) / 0.20f
                    else -> (1f - progress) / 0.38f
                }.coerceIn(0f, 1f)
                leftLeg = 0.20f + windup * 0.30f
                rightLeg = -strike * 1.28f
                leftArm = -0.72f - strike * 0.12f
                rightArm = 0.75f + strike * 0.12f
                torsoLean = -0.16f - strike * 0.20f
                torsoTurn = turnDirection * 0.25f
                jumpHeight = strike * 0.04f
            }

            PlayerAction.FINESSE_SHOT -> {
                val progress = (actionTime / 0.78f).coerceIn(0f, 1f)
                val strike = sin(progress * PI).toFloat()
                leftLeg = 0.12f + strike * 0.16f
                rightLeg = -strike * 0.90f
                leftArm = -0.46f
                rightArm = 0.48f
                torsoLean = -0.04f - strike * 0.10f
                torsoTurn = turnDirection * 0.48f
            }

            PlayerAction.VOLLEY -> {
                val progress = (actionTime / 0.72f).coerceIn(0f, 1f)
                val strike = sin(progress * PI).toFloat()
                leftLeg = -0.12f - strike * 0.45f
                rightLeg = -strike * 1.18f
                leftArm = -0.72f
                rightArm = 0.72f
                torsoLean = -0.04f - strike * 0.24f
                torsoTurn = turnDirection * 0.20f
                jumpHeight = strike * 0.18f
            }

            PlayerAction.GOAL_CELEBRATION -> {
                val bounce = abs(sin(actionTime * 8.2f).toDouble()).toFloat()
                leftLeg = -0.14f - bounce * 0.20f
                rightLeg = 0.12f + bounce * 0.18f
                leftArm = -1.18f + wave * 0.12f
                rightArm = -1.18f - wave * 0.12f
                torsoLean = -0.10f
                torsoTurn = turnDirection * 0.10f
                jumpHeight = bounce * 0.15f
            }

            PlayerAction.GOALKEEPER_CATCH -> {
                val gather = sin((actionTime / 0.48f).coerceIn(0f, 1f) * PI).toFloat()
                leftLeg = -0.10f + wave * 0.05f
                rightLeg = 0.10f - wave * 0.05f
                leftArm = -0.62f - gather * 0.28f
                rightArm = -0.62f - gather * 0.28f
                torsoLean = 0.18f
                torsoTurn = turnDirection * 0.08f
                jumpHeight = gather * 0.025f
            }

            PlayerAction.THROW_IN -> {
                val progress = (actionTime / 0.90f).coerceIn(0f, 1f)
                val release = if (progress < 0.48f) {
                    0f
                } else {
                    sin(((progress - 0.48f) / 0.52f).coerceIn(0f, 1f) * PI).toFloat()
                }
                leftLeg = 0.08f
                rightLeg = -0.08f
                leftArm = -1.18f + release * 0.74f
                rightArm = -1.18f + release * 0.74f
                torsoLean = -0.12f - release * 0.10f
                torsoTurn = turnDirection * 0.18f
                jumpHeight = release * 0.035f
            }

            PlayerAction.BALL_ROLL -> {
                val progress = (actionTime / 0.62f).coerceIn(0f, 1f)
                val sweep = sin(progress * PI * 2.0).toFloat()
                leftLeg = 0.18f + sweep * 0.92f
                rightLeg = -0.12f - sweep * 0.46f
                leftArm = -0.42f
                rightArm = 0.52f
                torsoLean = 0.10f
                torsoTurn = turnDirection * 0.38f + sweep * 0.16f
            }

            PlayerAction.HEEL_TO_HEEL -> {
                val progress = (actionTime / 0.72f).coerceIn(0f, 1f)
                val heel = if (progress < 0.42f) {
                    sin(progress / 0.42f * PI).toFloat()
                } else {
                    sin((progress - 0.42f) / 0.58f * PI).toFloat()
                }
                leftLeg = -0.20f - heel * 0.66f
                rightLeg = 0.12f + heel * 1.02f
                leftArm = -0.45f
                rightArm = 0.52f
                torsoLean = 0.14f
                torsoTurn = turnDirection * 0.12f
                jumpHeight = heel * 0.035f
            }

            PlayerAction.DRAG_BACK -> {
                val progress = (actionTime / 0.60f).coerceIn(0f, 1f)
                val pull = sin(progress * PI).toFloat()
                leftLeg = 0.12f + pull * 0.48f
                rightLeg = -0.10f - pull * 0.70f
                leftArm = -0.55f
                rightArm = 0.58f
                torsoLean = 0.24f
                torsoTurn = turnDirection * 0.30f
                defensiveLean = 0.12f
            }

            PlayerAction.HEADER -> {
                val progress = (actionTime / 0.68f).coerceIn(0f, 1f)
                val jump = sin(progress * PI).toFloat()
                val contact = if (progress in 0.32f..0.70f) 1f else 0f
                leftLeg = -0.16f - jump * 0.26f
                rightLeg = -0.10f + jump * 0.18f
                leftArm = -0.62f - jump * 0.12f
                rightArm = -0.62f - jump * 0.12f
                torsoLean = -0.24f - contact * 0.20f
                torsoTurn = turnDirection * 0.22f
                jumpHeight = jump * 0.34f
            }
        }

        val breathing = if (currentAction == PlayerAction.IDLE) {
            sin((phase * 0.7f).toDouble()).toFloat() * 0.012f
        } else {
            0f
        }

        val headTurn = when (currentAction) {
            PlayerAction.TURN -> turnDirection * 0.22f
            PlayerAction.DRIBBLE -> turnDirection * 0.10f
            PlayerAction.DEFEND -> turnDirection * 0.08f
            PlayerAction.STEP_OVER, PlayerAction.ELASTICO -> turnDirection * 0.16f
            PlayerAction.ROULETTE -> turnDirection * 0.26f
            PlayerAction.RAINBOW_FLICK -> turnDirection * 0.10f
            PlayerAction.SLIDE_TACKLE -> turnDirection * 0.24f
            PlayerAction.GOALKEEPER_DIVE -> turnDirection * 0.35f
            PlayerAction.PASS, PlayerAction.LONG_PASS -> turnDirection * 0.10f
            PlayerAction.CROSS, PlayerAction.FINESSE_SHOT -> turnDirection * 0.28f
            PlayerAction.POWER_SHOT -> turnDirection * 0.16f
            PlayerAction.VOLLEY -> turnDirection * 0.12f
            PlayerAction.GOALKEEPER_CATCH -> turnDirection * 0.08f
            PlayerAction.THROW_IN -> turnDirection * 0.18f
            PlayerAction.BALL_ROLL -> turnDirection * 0.30f
            PlayerAction.HEEL_TO_HEEL -> turnDirection * 0.14f
            PlayerAction.DRAG_BACK -> turnDirection * 0.26f
            PlayerAction.HEADER -> turnDirection * 0.18f
            else -> 0f
        }

        return PlayerPose(
            torso = JointTransform(
                rotationX = torsoLean,
                rotationY = torsoTurn,
                rotationZ = doubleWave * 0.02f,
                offsetX = bodyShiftX,
                offsetY = jumpHeight + breathing
            ),

            head = JointTransform(
                rotationX = -defensiveLean * 0.25f,
                rotationY = headTurn,
                rotationZ = -turnDirection * 0.04f
            ),

            leftArm = JointTransform(
                rotationX = leftArm,
                rotationY = -torsoTurn * 0.25f,
                rotationZ = 0.12f
            ),

            rightArm = JointTransform(
                rotationX = rightArm,
                rotationY = torsoTurn * 0.25f,
                rotationZ = -0.12f
            ),

            leftLeg = JointTransform(
                rotationX = leftLeg,
                rotationY = -torsoTurn * 0.15f,
                offsetY = jumpHeight * 0.5f
            ),

            rightLeg = JointTransform(
                rotationX = rightLeg,
                rotationY = torsoTurn * 0.15f,
                offsetY = jumpHeight * 0.5f
            )
        )
    }

    fun reset() {
        phase = 0f
        actionTime = 0f
        currentAction = PlayerAction.IDLE
    }

    fun getCurrentAction(): PlayerAction = currentAction
}
