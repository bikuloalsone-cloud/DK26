package com.dk26.football

/**
 * Profils de jeu personnalisés des légendes DK26.
 * Les notes sont des valeurs d'équilibrage du jeu, pas des statistiques officielles.
 */
object LegendAttributeProfiles {
    fun apply(id: String, base: PlayerAttributes): PlayerAttributes = when (id) {
        "legend_pelé" -> base.copy(acceleration=95,sprintSpeed=96,finishing=99,shotPower=99,longShots=98,positioning=99,shortPassing=94,longPassing=90,vision=96,dribbling=98,ballControl=99,agility=98,reactions=99,jumping=97,heading=97)
        "legend_eusebio" -> base.copy(acceleration=96,sprintSpeed=96,finishing=97,shotPower=99,longShots=98,positioning=98,dribbling=94,ballControl=95,agility=92,strength=92,heading=94)
        "legend_best" -> base.copy(acceleration=97,sprintSpeed=95,finishing=91,shotPower=90,longShots=91,positioning=92,vision=95,dribbling=99,ballControl=99,agility=99,balance=97)
        "legend_cruyff" -> base.copy(acceleration=94,sprintSpeed=92,finishing=93,shotPower=92,longShots=94,positioning=96,shortPassing=98,longPassing=96,vision=99,dribbling=98,ballControl=99,agility=99,balance=98)
        "legend_beckenbauer" -> base.copy(acceleration=82,sprintSpeed=84,finishing=78,shotPower=89,longShots=90,shortPassing=98,longPassing=99,vision=97,dribbling=91,ballControl=96,interceptions=99,defensiveAwareness=99,standingTackle=98,slidingTackle=95,heading=94)
        "legend_muller" -> base.copy(acceleration=88,sprintSpeed=85,finishing=99,shotPower=97,positioning=99,ballControl=94,reactions=99,strength=91,jumping=96,heading=98)
        "legend_zico" -> base.copy(acceleration=91,sprintSpeed=86,finishing=96,shotPower=96,longShots=98,positioning=96,shortPassing=98,longPassing=96,vision=99,dribbling=96,ballControl=97,agility=97)
        "legend_maradona" -> base.copy(acceleration=97,sprintSpeed=91,finishing=96,shotPower=94,longShots=96,positioning=96,shortPassing=98,longPassing=94,vision=99,dribbling=99,ballControl=99,agility=99,balance=98)
        "legend_platini" -> base.copy(acceleration=86,sprintSpeed=84,finishing=97,shotPower=98,longShots=99,positioning=98,shortPassing=99,longPassing=98,vision=99,crossing=96,dribbling=94,ballControl=97)
        "legend_vanbasten" -> base.copy(acceleration=84,sprintSpeed=83,finishing=99,shotPower=98,longShots=96,positioning=99,ballControl=98,reactions=99,strength=94,jumping=97,heading=98)
        "legend_maldini" -> base.copy(acceleration=87,sprintSpeed=88,finishing=74,shotPower=76,longShots=75,shortPassing=93,longPassing=91,vision=91,reactions=99,stamina=96,strength=94,interceptions=99,defensiveAwareness=99,standingTackle=99,slidingTackle=99,heading=95)
        "legend_baggio" -> base.copy(acceleration=93,sprintSpeed=86,finishing=96,shotPower=91,longShots=95,positioning=97,shortPassing=96,longPassing=91,vision=98,dribbling=99,ballControl=99,agility=98)
        "legend_romario" -> base.copy(acceleration=96,sprintSpeed=91,finishing=99,shotPower=94,positioning=99,shortPassing=86,vision=92,dribbling=97,ballControl=99,agility=98,balance=99,reactions=99)
        "legend_r9" -> base.copy(acceleration=99,sprintSpeed=99,finishing=99,shotPower=98,longShots=95,positioning=99,shortPassing=88,vision=92,dribbling=99,ballControl=99,agility=99,balance=97,reactions=99,strength=95)
        "legend_zidane" -> base.copy(acceleration=88,sprintSpeed=84,finishing=91,shotPower=94,longShots=95,positioning=93,shortPassing=99,longPassing=99,vision=99,crossing=95,dribbling=98,ballControl=99,agility=94,balance=98,strength=91)
        "legend_buffon" -> base.copy(reactions=99,stamina=92,strength=93,jumping=94,defensiveAwareness=96)
        "legend_henry" -> base.copy(acceleration=99,sprintSpeed=98,finishing=98,shotPower=96,longShots=96,positioning=99,shortPassing=91,vision=96,crossing=91,dribbling=98,ballControl=97,agility=98,stamina=95)
        "legend_ronaldinho" -> base.copy(acceleration=94,sprintSpeed=91,finishing=94,shotPower=95,longShots=97,positioning=93,shortPassing=99,longPassing=94,vision=99,crossing=96,dribbling=99,ballControl=99,agility=99,balance=98)
        "legend_rivaldo" -> base.copy(acceleration=90,sprintSpeed=87,finishing=97,shotPower=98,longShots=99,positioning=96,shortPassing=94,longPassing=91,vision=96,dribbling=96,ballControl=97,agility=93)
        "legend_kaka" -> base.copy(acceleration=97,sprintSpeed=96,finishing=94,shotPower=94,longShots=94,positioning=95,shortPassing=96,longPassing=93,vision=97,dribbling=97,ballControl=97,agility=96,stamina=94)
        "legend_xavi" -> base.copy(acceleration=77,sprintSpeed=75,finishing=78,shotPower=80,longShots=85,positioning=89,shortPassing=99,longPassing=99,vision=99,crossing=96,dribbling=92,ballControl=99,agility=93,balance=96,reactions=99,interceptions=87,defensiveAwareness=85)
        "legend_iniesta" -> base.copy(acceleration=90,sprintSpeed=84,finishing=88,shotPower=82,longShots=87,positioning=92,shortPassing=99,longPassing=96,vision=99,dribbling=99,ballControl=99,agility=99,balance=99,reactions=99)
        "legend_casillas" -> base.copy(reactions=99,agility=96,balance=94,jumping=92,defensiveAwareness=95)
        "legend_cristiano" -> base.copy(acceleration=98,sprintSpeed=98,finishing=99,shotPower=99,longShots=98,positioning=99,shortPassing=91,vision=94,crossing=91,dribbling=98,ballControl=98,agility=96,balance=95,reactions=99,stamina=98,strength=97,jumping=99,heading=99)
        "legend_messi" -> base.copy(acceleration=97,sprintSpeed=90,finishing=99,shotPower=94,longShots=98,positioning=99,shortPassing=99,longPassing=96,vision=99,crossing=93,dribbling=99,ballControl=99,agility=99,balance=98,reactions=99)
        "legend_modric" -> base.copy(acceleration=86,sprintSpeed=82,finishing=83,shotPower=84,longShots=88,positioning=91,shortPassing=99,longPassing=99,vision=99,crossing=91,dribbling=97,ballControl=98,agility=97,balance=99,reactions=98,stamina=98)
        "legend_neymar" -> base.copy(acceleration=96,sprintSpeed=92,finishing=94,shotPower=91,longShots=92,positioning=95,shortPassing=98,longPassing=91,vision=98,crossing=95,dribbling=99,ballControl=99,agility=99,balance=96)
        "legend_salah" -> base.copy(acceleration=98,sprintSpeed=97,finishing=97,shotPower=94,longShots=95,positioning=99,shortPassing=91,vision=93,crossing=90,dribbling=97,ballControl=97,agility=98,balance=96,reactions=98,stamina=94)
        "legend_mbappe" -> base.copy(acceleration=99,sprintSpeed=99,finishing=98,shotPower=96,longShots=93,positioning=99,shortPassing=88,vision=93,crossing=86,dribbling=99,ballControl=98,agility=99,balance=94,reactions=98,stamina=95)
        "legend_haaland" -> base.copy(acceleration=94,sprintSpeed=97,finishing=99,shotPower=99,longShots=91,positioning=99,shortPassing=82,vision=86,crossing=72,dribbling=91,ballControl=94,agility=86,balance=87,reactions=99,stamina=95,strength=99,jumping=98,heading=99)
        else -> base
    }

    fun goalkeeper(id: String): GoalkeeperAttributes? = when (id) {
        "legend_buffon" -> GoalkeeperAttributes(97, 97, 92, 99, 98, 83)
        "legend_casillas" -> GoalkeeperAttributes(95, 96, 90, 99, 96, 91)
        else -> null
    }
}
