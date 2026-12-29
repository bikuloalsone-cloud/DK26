
package com.dk26.football

enum class SkillCategory {
    DRIBBLING,
    BALL_CONTROL,
    FINISHING,
    SHOT_POWER,
    PASSING,
    SPEED,
    AGILITY,
    DEFENDING,
    INTERCEPTIONS,
    HEADING,
    PHYSICAL,
    GOALKEEPING
}

enum class SkillAction {
    FINESSE_SHOT,
    POWER_SHOT,
    LONG_PASS,
    THROUGH_PASS,
    QUICK_CONTROL,
    TECHNICAL_DRIBBLE,
    SPEED_BURST,
    AERIAL_DUEL,
    INTERCEPTION,
    POWER_TACKLE,
    LONG_THROW,
    REFLEX_SAVE,
    GOALKEEPER_RUSH
}

data class PlayerSkillProfile(
    val playerId: String,
    val dribbling: Int,
    val ballControl: Int,
    val finishing: Int,
    val shotPower: Int,
    val passing: Int,
    val longPassing: Int,
    val speed: Int,
    val agility: Int,
    val defending: Int,
    val interceptions: Int,
    val heading: Int,
    val physical: Int,
    val goalkeeper: Int,
    val skillMoves: Int,
    val weakFoot: Int,
    val playStyles: Set<PlayStyle>
)

data class SkillEffect(
    val action: SkillAction,
    val powerMultiplier: Float,
    val accuracyMultiplier: Float,
    val speedMultiplier: Float,
    val controlMultiplier: Float
)

object PlayerSkills {

    fun createProfile(player: FootballPlayer): PlayerSkillProfile {
        val a = player.attributes
        val gk = player.goalkeeper

        val goalkeeperRating = if (gk != null) {
            (
                gk.diving +
                gk.handling +
                gk.kicking +
                gk.reflexes +
                gk.positioning
            ) / 5
        } else {
            1
        }

        return PlayerSkillProfile(
            playerId = player.id,
            dribbling = a.dribbling,
            ballControl = a.ballControl,
            finishing = a.finishing,
            shotPower = a.shotPower,
            passing = a.shortPassing,
            longPassing = a.longPassing,
            speed = (a.acceleration + a.sprintSpeed) / 2,
            agility = a.agility,
            defending = (
                a.defensiveAwareness +
                a.standingTackle +
                a.slidingTackle
            ) / 3,
            interceptions = a.interceptions,
            heading = a.heading,
            physical = (
                a.strength +
                a.stamina +
                a.balance
            ) / 3,
            goalkeeper = goalkeeperRating,
            skillMoves = player.skillMoves,
            weakFoot = player.weakFoot,
            playStyles = player.playStyles.toSet()
        )
    }

    fun getEffect(
        profile: PlayerSkillProfile,
        action: SkillAction
    ): SkillEffect {
        val style = playStyleFor(action)
        val hasPlayStyle = style != null && style in profile.playStyles
        val hasAgileDribbling = action == SkillAction.TECHNICAL_DRIBBLE &&
            PlayStyle.AGILE_DRIBBLING in profile.playStyles

        // Le dribble agile et le dribble technique ont des effets distincts :
        // l'un resserre les touches et accélère les changements d'appui,
        // l'autre favorise la conduite contrôlée et les grands changements de direction.
        fun bonus(value: Float): Float = when {
            hasAgileDribbling -> 1.28f
            hasPlayStyle -> value
            else -> 1f
        }

        val baseEffect = when (action) {
            SkillAction.FINESSE_SHOT -> SkillEffect(
                action, 0.90f * bonus(1.08f),
                multiplier(profile.finishing, bonus(1.16f)), 1f, 1f
            )
            SkillAction.POWER_SHOT -> SkillEffect(
                action, multiplier(profile.shotPower, bonus(1.18f)),
                multiplier(profile.finishing, bonus(1.06f)), 0.82f, 1f
            )
            SkillAction.LONG_PASS -> SkillEffect(
                action, multiplier(profile.longPassing, bonus(1.16f)),
                multiplier(profile.longPassing, bonus(1.14f)), 1f, 1f
            )
            SkillAction.THROUGH_PASS -> SkillEffect(
                action, 1f, multiplier(profile.passing, bonus(1.16f)),
                1f, multiplier(profile.passing, bonus(1.14f))
            )
            SkillAction.QUICK_CONTROL -> SkillEffect(
                action, 1f, 1f, 1f,
                multiplier(profile.ballControl, bonus(1.20f))
            )
            SkillAction.TECHNICAL_DRIBBLE -> SkillEffect(
                action, 1f, 1f,
                multiplier(profile.agility, bonus(1.14f)),
                multiplier(profile.dribbling, bonus(1.22f))
            )
            SkillAction.SPEED_BURST -> SkillEffect(
                action, 1f, 1f,
                multiplier(profile.speed, bonus(1.18f)),
                multiplier(profile.ballControl, bonus(1.10f))
            )
            SkillAction.AERIAL_DUEL -> SkillEffect(
                action, multiplier(profile.heading, bonus(1.16f)),
                multiplier(profile.heading, bonus(1.14f)), 1f,
                multiplier(profile.physical, bonus(1.12f))
            )
            SkillAction.INTERCEPTION -> SkillEffect(
                action, multiplier(profile.interceptions, bonus(1.20f)),
                multiplier(profile.defending, bonus(1.16f)), 1f,
                multiplier(profile.defending, bonus(1.12f))
            )
            SkillAction.POWER_TACKLE -> SkillEffect(
                action, multiplier(profile.physical, bonus(1.18f)),
                multiplier(profile.defending, bonus(1.12f)),
                multiplier(profile.speed, bonus(1.08f)), 1f
            )
            SkillAction.LONG_THROW -> SkillEffect(
                action, multiplier(profile.physical, bonus(1.16f)),
                multiplier(profile.passing, bonus(1.12f)), 1f, 1f
            )
            SkillAction.REFLEX_SAVE -> SkillEffect(
                action, multiplier(profile.goalkeeper, bonus(1.20f)),
                multiplier(profile.goalkeeper, bonus(1.18f)),
                multiplier(profile.goalkeeper, bonus(1.16f)),
                multiplier(profile.goalkeeper, bonus(1.14f))
            )
            SkillAction.GOALKEEPER_RUSH -> SkillEffect(
                action, 1f,
                multiplier(profile.goalkeeper, bonus(1.12f)),
                multiplier(profile.speed, bonus(1.16f)),
                multiplier(profile.goalkeeper, bonus(1.12f))
            )
        }
        return HiddenPlayerTraits.adjust(
            baseEffect,
            HiddenPlayerTraits.forPlayer(profile.playerId)
        )
    }

    /**
     * Multiplicateur de sprint réservé aux joueurs qui possèdent SPEED_BURST.
     * Le rythme de base du joueur est déjà appliqué par le moteur de déplacement ;
     * on ne renvoie donc ici que le bonus relatif du PlayStyle et de son entraînement.
     */
    fun getSprintMultiplier(
        profile: PlayerSkillProfile,
        trainingBonusPercent: Int = 0
    ): Float {
        if (PlayStyle.SPEED_BURST !in profile.playStyles) return 1f
        val baseSpeed = 0.70f + profile.speed.coerceIn(1, 99) / 100f
        val trainedSpeed = getEffect(profile, SkillAction.SPEED_BURST).speedMultiplier
        val trainingMultiplier = 1f + trainingBonusPercent.coerceIn(0, 20) / 100f
        return (trainedSpeed / baseSpeed * trainingMultiplier).coerceIn(1f, 1.40f)
    }

    /** Bonus relatif du style Long Throw, sans recompter la force de base. */
    fun getLongThrowMultiplier(profile: PlayerSkillProfile): Float {
        if (PlayStyle.LONG_THROW !in profile.playStyles) return 1f
        val basePhysical = 0.70f + profile.physical.coerceIn(1, 99) / 100f
        val trainedThrow = getEffect(profile, SkillAction.LONG_THROW).powerMultiplier
        return (trainedThrow / basePhysical).coerceIn(1f, 1.35f)
    }

    fun getWeakFootAccuracy(profile: PlayerSkillProfile): Float {
        return when (profile.weakFoot.coerceIn(1, 5)) {
            1 -> 0.55f
            2 -> 0.65f
            3 -> 0.75f
            4 -> 0.88f
            else -> 1f
        }
    }

    fun getSkillMoveLevel(profile: PlayerSkillProfile): Int {
        return profile.skillMoves.coerceIn(1, 5)
    }

    fun canPerformSkillMove(
        profile: PlayerSkillProfile,
        requiredLevel: Int
    ): Boolean {
        return profile.skillMoves >= requiredLevel &&
            requiredLevel in 1..5
    }

    private fun playStyleFor(action: SkillAction): PlayStyle? {
        return when (action) {
            SkillAction.FINESSE_SHOT -> PlayStyle.FINESSE_SHOT
            SkillAction.POWER_SHOT -> PlayStyle.POWER_SHOT
            SkillAction.LONG_PASS -> PlayStyle.LONG_PASS
            SkillAction.THROUGH_PASS -> PlayStyle.THROUGH_PASS
            SkillAction.QUICK_CONTROL -> PlayStyle.QUICK_CONTROL
            SkillAction.TECHNICAL_DRIBBLE -> PlayStyle.TECHNICAL_DRIBBLING
            SkillAction.SPEED_BURST -> PlayStyle.SPEED_BURST
            SkillAction.AERIAL_DUEL -> PlayStyle.AERIAL_THREAT
            SkillAction.INTERCEPTION -> PlayStyle.INTERCEPTOR
            SkillAction.POWER_TACKLE -> PlayStyle.POWER_TACKLE
            SkillAction.LONG_THROW -> PlayStyle.LONG_THROW
            SkillAction.REFLEX_SAVE -> PlayStyle.REFLEX_SAVES
            SkillAction.GOALKEEPER_RUSH -> PlayStyle.RUSH_OUT
        }
    }

    private fun multiplier(
        rating: Int,
        bonus: Float
    ): Float {
        return (0.70f + rating.coerceIn(1, 99) / 100f) * bonus
    }
}
