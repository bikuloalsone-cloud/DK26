package com.dk26.football

enum class MatchRestartType {
    THROW_IN,
    CORNER,
    GOAL_KICK
}

data class MatchRestartDecision(
    val team: TeamSide,
    val type: MatchRestartType,
    val ballPosition: BallVector3
)

/**
 * Règles pures de remise en jeu après une sortie.
 * L'équipe qui attaque vers +Z est BLUE ; l'équipe qui attaque vers -Z est RED.
 */
object MatchRestartRules {

    fun decide(
        outPosition: BallVector3,
        lastTouchTeam: TeamSide?,
        pitchHalfWidth: Float = 34f,
        pitchHalfLength: Float = 52.5f,
        ballRadius: Float = 0.11f
    ): MatchRestartDecision {
        require(pitchHalfWidth > 2f)
        require(pitchHalfLength > 12f)
        require(ballRadius > 0f)

        val lastTouch = lastTouchTeam ?: TeamSide.BLUE
        val outsideEndline = kotlin.math.abs(outPosition.z) >= pitchHalfLength

        if (!outsideEndline) {
            val restartTeam = opposite(lastTouch)
            val lineX = if (outPosition.x >= 0f) 1f else -1f
            val position = BallVector3(
                lineX * (pitchHalfWidth - 1.2f),
                ballRadius,
                outPosition.z.coerceIn(
                    -pitchHalfLength + 4f,
                    pitchHalfLength - 4f
                )
            )
            return MatchRestartDecision(
                restartTeam,
                MatchRestartType.THROW_IN,
                position
            )
        }

        val attackingSide = if (outPosition.z > 0f) TeamSide.BLUE else TeamSide.RED
        val defendingSide = opposite(attackingSide)
        val endDirection = if (outPosition.z > 0f) 1f else -1f

        return if (lastTouch == attackingSide) {
            MatchRestartDecision(
                team = defendingSide,
                type = MatchRestartType.GOAL_KICK,
                ballPosition = BallVector3(
                    0f,
                    ballRadius,
                    endDirection * (pitchHalfLength - 9.5f)
                )
            )
        } else {
            val cornerX = if (outPosition.x >= 0f) 1f else -1f
            MatchRestartDecision(
                team = attackingSide,
                type = MatchRestartType.CORNER,
                ballPosition = BallVector3(
                    cornerX * (pitchHalfWidth - 1.3f),
                    ballRadius,
                    endDirection * (pitchHalfLength - 1.4f)
                )
            )
        }
    }

    private fun opposite(team: TeamSide): TeamSide =
        if (team == TeamSide.BLUE) TeamSide.RED else TeamSide.BLUE
}
