package com.dk26.football

/**
 * Détection de position de hors-jeu au moment où la passe est jouée.
 * attackDirection vaut +1 pour BLUE (attaque vers +Z) et -1 pour RED (vers -Z).
 * La liste des défenseurs inclut le gardien.
 */
object OffsideRules {

    fun isOffside(
        attackerZ: Float,
        ballZ: Float,
        defendingPlayerZ: List<Float>,
        attackDirection: Float
    ): Boolean {
        if (attackDirection != 1f && attackDirection != -1f) return false
        if (defendingPlayerZ.size < 2) return false

        val secondLastOpponent = if (attackDirection > 0f) {
            defendingPlayerZ.sortedDescending().getOrNull(1) ?: return false
        } else {
            defendingPlayerZ.sorted().getOrNull(1) ?: return false
        }

        return if (attackDirection > 0f) {
            attackerZ > 0f &&
                attackerZ > ballZ + 0.001f &&
                attackerZ > secondLastOpponent + 0.001f
        } else {
            attackerZ < 0f &&
                attackerZ < ballZ - 0.001f &&
                attackerZ < secondLastOpponent - 0.001f
        }
    }
}
