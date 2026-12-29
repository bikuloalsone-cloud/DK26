package com.dk26.football

import kotlin.math.abs

/**
 * Attributs invisibles des cartes : ils modulent discrètement les actions en match.
 * Les profils sont déterministes : le même joueur conserve toujours ses qualités.
 */
data class HiddenPlayerTraits(
    val firstTouch: Int,
    val curveTechnique: Int,
    val composure: Int,
    val vision: Int,
    val defensiveReading: Int,
    val aerialTiming: Int,
    val goalkeeperAnticipation: Int,
    val clutch: Int,
    val setPieceTechnique: Int,
    val injuryResistance: Int
) {
    fun normalized(value: Int): Float = (0.86f + value.coerceIn(1, 99) * 0.0015f).coerceIn(0.90f, 1.02f)

    companion object {
        private val legends = mapOf(
            "legend_messi" to HiddenPlayerTraits(99,99,98,99,78,70,1,98,99,88),
            "legend_cristiano" to HiddenPlayerTraits(96,92,99,93,82,99,1,99,93,96),
            "legend_maradona" to HiddenPlayerTraits(99,98,97,99,72,75,1,98,99,82),
            "legend_zidane" to HiddenPlayerTraits(99,97,98,99,84,90,1,98,96,91),
            "legend_ronaldinho" to HiddenPlayerTraits(99,99,94,98,68,80,1,96,99,86),
            "legend_r9" to HiddenPlayerTraits(98,94,99,91,72,96,1,99,90,91),
            "legend_maldini" to HiddenPlayerTraits(90,75,99,90,99,96,1,99,75,99),
            "legend_xavi" to HiddenPlayerTraits(99,90,98,99,91,70,1,97,99,95),
            "legend_iniesta" to HiddenPlayerTraits(99,94,98,99,85,72,1,97,96,90),
            "legend_buffon" to HiddenPlayerTraits(82,60,98,90,95,88,99,99,75,96),
            "legend_casillas" to HiddenPlayerTraits(84,58,98,91,96,90,99,98,76,92),
            "legend_haaland" to HiddenPlayerTraits(91,74,98,85,65,99,1,97,78,97),
            "legend_mbappe" to HiddenPlayerTraits(96,88,96,91,69,92,1,98,87,93),
            "legend_henry" to HiddenPlayerTraits(96,94,98,95,76,94,1,98,91,92),
            "legend_xavi" to HiddenPlayerTraits(99,90,98,99,91,70,1,97,99,95)
        )

        fun forPlayer(playerId: String): HiddenPlayerTraits {
            legends[playerId]?.let { return it }
            val seed = abs(playerId.hashCode().toLong())
            fun stat(offset: Int): Int {
                val mixed = (seed * (31L + offset * 17L) + offset * 7919L) % 38L
                return (61L + mixed).toInt().coerceIn(61, 99)
            }
            val goalkeeper = playerId.contains("goalkeeper", true) || playerId.contains("keeper", true)
            return HiddenPlayerTraits(
                firstTouch = stat(1),
                curveTechnique = stat(2),
                composure = stat(3),
                vision = stat(4),
                defensiveReading = stat(5),
                aerialTiming = stat(6),
                goalkeeperAnticipation = if (goalkeeper) stat(7).coerceAtLeast(78) else stat(7) / 3,
                clutch = stat(8),
                setPieceTechnique = stat(9),
                injuryResistance = stat(10)
            )
        }

        fun adjust(effect: SkillEffect, traits: HiddenPlayerTraits): SkillEffect {
            fun factor(value: Int) = traits.normalized(value)
            return when (effect.action) {
                SkillAction.FINESSE_SHOT -> effect.copy(
                    accuracyMultiplier = effect.accuracyMultiplier * factor(traits.composure),
                    powerMultiplier = effect.powerMultiplier * factor(traits.curveTechnique)
                )
                SkillAction.POWER_SHOT -> effect.copy(
                    powerMultiplier = effect.powerMultiplier * factor(traits.composure)
                )
                SkillAction.LONG_PASS, SkillAction.THROUGH_PASS -> effect.copy(
                    accuracyMultiplier = effect.accuracyMultiplier * factor(traits.vision),
                    controlMultiplier = effect.controlMultiplier * factor(traits.vision)
                )
                SkillAction.QUICK_CONTROL, SkillAction.TECHNICAL_DRIBBLE -> effect.copy(
                    controlMultiplier = effect.controlMultiplier * factor(traits.firstTouch)
                )
                SkillAction.AERIAL_DUEL -> effect.copy(
                    powerMultiplier = effect.powerMultiplier * factor(traits.aerialTiming),
                    accuracyMultiplier = effect.accuracyMultiplier * factor(traits.aerialTiming)
                )
                SkillAction.INTERCEPTION, SkillAction.POWER_TACKLE -> effect.copy(
                    accuracyMultiplier = effect.accuracyMultiplier * factor(traits.defensiveReading)
                )
                SkillAction.REFLEX_SAVE, SkillAction.GOALKEEPER_RUSH -> effect.copy(
                    accuracyMultiplier = effect.accuracyMultiplier * factor(traits.goalkeeperAnticipation),
                    speedMultiplier = effect.speedMultiplier * factor(traits.goalkeeperAnticipation)
                )
                else -> effect
            }
        }

        /** Petit avantage de sang-froid pour les dernières minutes, plafonné. */
        fun lateMatchMultiplier(playerId: String, minute: Int): Float {
            if (minute < 75) return 1f
            val trait = forPlayer(playerId).clutch
            return (1f + (trait - 80) * 0.00025f).coerceIn(0.98f, 1.02f)
        }
    }
}
