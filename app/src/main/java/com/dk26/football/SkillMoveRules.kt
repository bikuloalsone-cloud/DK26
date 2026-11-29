package com.dk26.football

import kotlin.math.abs

/**
 * Évalue la qualité d'une feinte face au défenseur le plus proche.
 * Les attributs techniques, le niveau de gestes et le contrôle du ballon
 * déterminent l'avantage du dribbleur ; la lecture défensive répond à cet avantage.
 */
object SkillMoveRules {

    fun successChance(
        dribbling: Int,
        ballControl: Int,
        agility: Int,
        skillMoves: Int,
        defenderAwareness: Int,
        defenderInterceptions: Int,
        defenderAgility: Int,
        defenderTackling: Int,
        controlMultiplier: Float,
        requiredLevel: Int
    ): Float {
        val technique = (
            dribbling.coerceIn(1, 99) * 0.34f +
                ballControl.coerceIn(1, 99) * 0.25f +
                agility.coerceIn(1, 99) * 0.23f +
                skillMoves.coerceIn(1, 5) * 3.6f
            ) + ((controlMultiplier - 1f) * 42f).coerceIn(-8f, 12f)

        val defensiveRead = (
            defenderAwareness.coerceIn(1, 99) * 0.36f +
                defenderInterceptions.coerceIn(1, 99) * 0.24f +
                defenderAgility.coerceIn(1, 99) * 0.18f +
                defenderTackling.coerceIn(1, 99) * 0.22f
            )

        val difficultyPenalty = when (requiredLevel.coerceIn(1, 5)) {
            1 -> 0f
            2 -> 0.025f
            3 -> 0.055f
            4 -> 0.085f
            else -> 0.12f
        }
        val advantage = (technique - defensiveRead) / 220f
        return (0.62f + advantage - difficultyPenalty).coerceIn(0.24f, 0.90f)
    }
}
