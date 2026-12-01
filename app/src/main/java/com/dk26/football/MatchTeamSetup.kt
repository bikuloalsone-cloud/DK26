package com.dk26.football

import kotlin.random.Random

enum class TeamSide { BLUE, RED }
data class MatchPlayer(val player:FootballPlayer,val team:TeamSide,var x:Float,var z:Float,val shirtColor:FloatArray,val model:Player3DModel)
data class MatchTeam(val name:String,val side:TeamSide,val players:List<MatchPlayer>)

/** Formation, saved user roster and randomized opponent strength are configured before GL starts. */
object MatchTeamSetup {
    private data class Slot(val number:Int,val position:PlayerPosition,val x:Float,val z:Float)
    private val formationSlots = mapOf(
        "4-2-3-1" to listOf(
            Slot(1,PlayerPosition.GOALKEEPER,0f,-47f), Slot(2,PlayerPosition.RIGHT_BACK,24f,-34f),
            Slot(3,PlayerPosition.CENTRE_BACK,8f,-35f), Slot(4,PlayerPosition.CENTRE_BACK,-8f,-35f),
            Slot(5,PlayerPosition.LEFT_BACK,-24f,-34f), Slot(6,PlayerPosition.DEFENSIVE_MIDFIELDER,0f,-22f),
            Slot(8,PlayerPosition.CENTRAL_MIDFIELDER,-12f,-12f), Slot(10,PlayerPosition.ATTACKING_MIDFIELDER,12f,-10f),
            Slot(7,PlayerPosition.RIGHT_WINGER,20f,12f), Slot(9,PlayerPosition.STRIKER,0f,20f), Slot(11,PlayerPosition.LEFT_WINGER,-20f,12f)
        ),
        "4-3-3" to listOf(
            Slot(1,PlayerPosition.GOALKEEPER,0f,-47f), Slot(2,PlayerPosition.RIGHT_BACK,24f,-34f),
            Slot(4,PlayerPosition.CENTRE_BACK,8f,-35f), Slot(5,PlayerPosition.CENTRE_BACK,-8f,-35f),
            Slot(3,PlayerPosition.LEFT_BACK,-24f,-34f), Slot(6,PlayerPosition.DEFENSIVE_MIDFIELDER,0f,-20f),
            Slot(8,PlayerPosition.CENTRAL_MIDFIELDER,-14f,-7f), Slot(10,PlayerPosition.CENTRAL_MIDFIELDER,14f,-7f),
            Slot(7,PlayerPosition.RIGHT_WINGER,22f,17f), Slot(9,PlayerPosition.STRIKER,0f,23f), Slot(11,PlayerPosition.LEFT_WINGER,-22f,17f)
        ),
        "3-5-2" to listOf(
            Slot(1,PlayerPosition.GOALKEEPER,0f,-47f), Slot(4,PlayerPosition.CENTRE_BACK,0f,-37f),
            Slot(2,PlayerPosition.RIGHT_BACK,20f,-32f), Slot(5,PlayerPosition.LEFT_BACK,-20f,-32f),
            Slot(7,PlayerPosition.RIGHT_WINGER,27f,-10f), Slot(6,PlayerPosition.DEFENSIVE_MIDFIELDER,0f,-18f),
            Slot(8,PlayerPosition.CENTRAL_MIDFIELDER,-12f,-5f), Slot(11,PlayerPosition.LEFT_WINGER,-27f,-10f),
            Slot(10,PlayerPosition.ATTACKING_MIDFIELDER,0f,9f), Slot(9,PlayerPosition.STRIKER,-10f,24f), Slot(19,PlayerPosition.STRIKER,10f,24f)
        ),
        "4-4-2" to listOf(
            Slot(1,PlayerPosition.GOALKEEPER,0f,-47f),
            Slot(2,PlayerPosition.RIGHT_BACK,24f,-34f), Slot(4,PlayerPosition.CENTRE_BACK,8f,-35f),
            Slot(5,PlayerPosition.CENTRE_BACK,-8f,-35f), Slot(3,PlayerPosition.LEFT_BACK,-24f,-34f),
            Slot(7,PlayerPosition.RIGHT_WINGER,22f,-7f), Slot(8,PlayerPosition.CENTRAL_MIDFIELDER,8f,-10f),
            Slot(6,PlayerPosition.CENTRAL_MIDFIELDER,-8f,-10f), Slot(11,PlayerPosition.LEFT_WINGER,-22f,-7f),
            Slot(9,PlayerPosition.STRIKER,-10f,21f), Slot(10,PlayerPosition.STRIKER,10f,21f)
        ),
        "4-1-2-1-2" to listOf(
            Slot(1,PlayerPosition.GOALKEEPER,0f,-47f),
            Slot(2,PlayerPosition.RIGHT_BACK,24f,-34f), Slot(4,PlayerPosition.CENTRE_BACK,8f,-35f),
            Slot(5,PlayerPosition.CENTRE_BACK,-8f,-35f), Slot(3,PlayerPosition.LEFT_BACK,-24f,-34f),
            Slot(6,PlayerPosition.DEFENSIVE_MIDFIELDER,0f,-19f),
            Slot(8,PlayerPosition.CENTRAL_MIDFIELDER,-15f,-7f), Slot(7,PlayerPosition.CENTRAL_MIDFIELDER,15f,-7f),
            Slot(10,PlayerPosition.ATTACKING_MIDFIELDER,0f,8f),
            Slot(9,PlayerPosition.STRIKER,-10f,23f), Slot(11,PlayerPosition.STRIKER,10f,23f)
        ),
        "4-2-2-2" to listOf(
            Slot(1,PlayerPosition.GOALKEEPER,0f,-47f),
            Slot(2,PlayerPosition.RIGHT_BACK,24f,-34f), Slot(4,PlayerPosition.CENTRE_BACK,8f,-35f),
            Slot(5,PlayerPosition.CENTRE_BACK,-8f,-35f), Slot(3,PlayerPosition.LEFT_BACK,-24f,-34f),
            Slot(6,PlayerPosition.DEFENSIVE_MIDFIELDER,-9f,-18f),
            Slot(8,PlayerPosition.DEFENSIVE_MIDFIELDER,9f,-18f),
            Slot(10,PlayerPosition.ATTACKING_MIDFIELDER,-17f,3f),
            Slot(11,PlayerPosition.ATTACKING_MIDFIELDER,17f,3f),
            Slot(9,PlayerPosition.STRIKER,-9f,23f), Slot(7,PlayerPosition.STRIKER,9f,23f)
        ),
        "5-3-2" to listOf(
            Slot(1,PlayerPosition.GOALKEEPER,0f,-47f),
            Slot(2,PlayerPosition.RIGHT_BACK,26f,-34f), Slot(4,PlayerPosition.CENTRE_BACK,13f,-37f),
            Slot(5,PlayerPosition.CENTRE_BACK,0f,-38f), Slot(15,PlayerPosition.CENTRE_BACK,-13f,-37f),
            Slot(3,PlayerPosition.LEFT_BACK,-26f,-34f),
            Slot(8,PlayerPosition.CENTRAL_MIDFIELDER,-16f,-7f),
            Slot(6,PlayerPosition.DEFENSIVE_MIDFIELDER,0f,-18f),
            Slot(10,PlayerPosition.CENTRAL_MIDFIELDER,16f,-7f),
            Slot(9,PlayerPosition.STRIKER,-10f,22f), Slot(11,PlayerPosition.STRIKER,10f,22f)
        )
    )
    private val blue=floatArrayOf(.035f,.16f,.85f,1f); private val red=floatArrayOf(.85f,.045f,.035f,1f)
    @Volatile private var userRoster:List<FootballPlayer> = emptyList()
    @Volatile private var difficulty=MatchSetup.Difficulty.NORMAL
    @Volatile private var selectedFormation="4-2-3-1"
    @Volatile private var selectedOpponentName: String? = null
    @Volatile private var selectedHomeTeamName: String = "DK UNITED"
    fun configure(owned:List<FootballPlayer>,level:MatchSetup.Difficulty,formation:String="4-2-3-1",opponentName:String?=null,homeTeamName:String?=null) {
        userRoster=owned.take(11); difficulty=level
        selectedFormation=formationSlots.keys.firstOrNull { it==formation } ?: "4-2-3-1"
        selectedOpponentName=opponentName?.trim()?.takeIf { it.isNotEmpty() }
        selectedHomeTeamName=homeTeamName?.trim()?.takeIf { it.isNotEmpty() } ?: "DK UNITED"
    }
    /** Données immuables utilisées par les tests de formation et l'écran tactique. */
    fun formationShirtNumbers(): Map<String, List<Int>> =
        formationSlots.mapValues { (_, slots) -> slots.map { it.number } }

    fun aiIntensity(): Float = when (difficulty) {
        MatchSetup.Difficulty.EASY -> 0.82f
        MatchSetup.Difficulty.NORMAL -> 1f
        MatchSetup.Difficulty.HARD -> 1.12f
        MatchSetup.Difficulty.LEGEND -> 1.25f
    }
    fun currentFormation(): String = selectedFormation
    fun selectedOpponentStartingEleven(): List<String> = DK26ClubCatalog.clubs
        .firstOrNull { it.name.equals(selectedOpponentName, ignoreCase = true) }?.startingEleven.orEmpty()
    fun selectedHomeStartingEleven(): List<String> = DK26ClubCatalog.clubs
        .firstOrNull { it.name.equals(selectedHomeTeamName, ignoreCase = true) }?.startingEleven.orEmpty()
    fun createMatch()=listOf(createTeam(TeamSide.BLUE),createTeam(TeamSide.RED))

    private fun createTeam(side:TeamSide):MatchTeam {
        val name=if(side==TeamSide.BLUE)selectedHomeTeamName else opponentName()
        val teamClub = DK26ClubCatalog.clubs.firstOrNull {
            it.name.equals(name, ignoreCase = true)
        }
        val fallbackColor = if (side == TeamSide.BLUE) blue else red
        val color = teamClub?.primaryRgb?.let { rgb ->
            floatArrayOf(
                ((rgb shr 16) and 0xFF) / 255f,
                ((rgb shr 8) and 0xFF) / 255f,
                (rgb and 0xFF) / 255f,
                1f
            )
        } ?: fallbackColor
        val available=if(side==TeamSide.BLUE)userRoster.toMutableList() else mutableListOf()
        val players=formationSlots[selectedFormation]!!.mapIndexed { index,slot ->
            val owned=if(side==TeamSide.BLUE) available.filter { it.position==slot.position||slot.position in it.alternativePositions }.maxByOrNull { it.overallRating }?.also { available.remove(it) } else null
            val historicalName = if (side == TeamSide.RED) {
                selectedOpponentStartingEleven().getOrNull(index)
            } else {
                selectedHomeStartingEleven().getOrNull(index)
            }
            val playerId = "${side.name.lowercase()}-${slot.number}-${if(side==TeamSide.RED)Random.nextInt(1_000_000) else 0}"
            val historicalPlayer = historicalOfferPlayer(historicalName, playerId, name, slot.number, slot.position)
            val player=owned?:historicalPlayer?:createPlayer(playerId,slot.number,slot.position,name,index,side==TeamSide.RED,historicalName)
            val direction=if(side==TeamSide.BLUE)1f else -1f
            MatchPlayer(player,side,slot.x,slot.z*direction,color.copyOf(),Player3DModel.create(player,color))
        }
        return MatchTeam(name,side,players)
    }
    private fun opponentName() = selectedOpponentName ?: DK26ClubCatalog.randomClub().name

    /** Reuse les cartes de légendes déjà notées dans le jeu quand un nom du XI correspond exactement. */
    private fun historicalOfferPlayer(
        historicalName: String?,
        id: String,
        team: String,
        number: Int,
        position: PlayerPosition
    ): FootballPlayer? {
        val query = historicalName?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val offer = DK26MarketCatalog.offers.firstOrNull {
            it.fullName.equals(query, ignoreCase = true) ||
                it.firstName.equals(query, ignoreCase = true) ||
                (it.lastName.isNotBlank() && it.lastName.equals(query, ignoreCase = true))
        } ?: return null
        return offer.toFootballPlayer().copy(
            id = id,
            club = team,
            shirtNumber = number,
            position = position
        )
    }

    private fun createPlayer(id:String,number:Int,pos:PlayerPosition,team:String,index:Int,opponent:Boolean,historicalName:String?=null):FootballPlayer {
        val floor=when(difficulty){MatchSetup.Difficulty.EASY->64;MatchSetup.Difficulty.NORMAL->72;MatchSetup.Difficulty.HARD->82;MatchSetup.Difficulty.LEGEND->90}
        val rating=(floor+Random.nextInt(if(opponent) 0 else 8,if(opponent) 9 else 16)).coerceAtMost(98)
        fun s(v:Int)=v.coerceIn(1,99)
        val gk=pos==PlayerPosition.GOALKEEPER
        val def=pos in setOf(PlayerPosition.CENTRE_BACK,PlayerPosition.LEFT_BACK,PlayerPosition.RIGHT_BACK,PlayerPosition.DEFENSIVE_MIDFIELDER)
        val wide=pos==PlayerPosition.LEFT_WINGER||pos==PlayerPosition.RIGHT_WINGER
        val attrs=PlayerAttributes(s(if(wide)rating+2 else rating-6),s(if(wide)rating+2 else rating-5),s(if(pos==PlayerPosition.STRIKER)rating+1 else rating-8),s(rating),s(rating-3),s(rating),s(rating-2),s(rating-4),s(rating-1),s(rating-5),s(if(wide)rating+1 else rating-3),s(rating-1),s(rating-2),s(rating-2),s(rating),s(rating-3),s(if(def)rating else rating-8),s(rating-2),s(rating-4),s(if(def)rating+1 else rating-14),s(if(def)rating else rating-12),s(if(def)rating else rating-15),s(if(def)rating-2 else rating-17),s(if(pos==PlayerPosition.STRIKER||pos==PlayerPosition.CENTRE_BACK)rating else rating-8))
        val appearance=PlayerAppearance(index%6,if(gk||pos==PlayerPosition.CENTRE_BACK)187 else 180,76,index%4,1f,1f,1f,index%3,0,index%8,index%5,index%4,1)
        val styles=when {gk->setOf(PlayStyle.REFLEX_SAVES,PlayStyle.RUSH_OUT);def->setOf(PlayStyle.INTERCEPTOR,PlayStyle.POWER_TACKLE,PlayStyle.AERIAL_THREAT);wide->setOf(PlayStyle.SPEED_BURST,PlayStyle.TECHNICAL_DRIBBLING,PlayStyle.FINESSE_SHOT);pos==PlayerPosition.STRIKER->setOf(PlayStyle.POWER_SHOT,PlayStyle.AERIAL_THREAT);else->setOf(PlayStyle.THROUGH_PASS,PlayStyle.LONG_PASS,PlayStyle.QUICK_CONTROL)}
        val nameParts = historicalName?.trim()?.split(Regex("\\s+")).orEmpty()
        val firstName = nameParts.firstOrNull().orEmpty().ifBlank { "Joueur" }
        val lastName = nameParts.drop(1).joinToString(" ")
        val nationality = DK26ClubCatalog.clubs.firstOrNull { it.name.equals(team, true) }?.country ?: "DK26"
        return FootballPlayer(id,firstName,lastName,nationality,2000,team,number,pos,emptyList(),if(number%2==0)PreferredFoot.RIGHT else PreferredFoot.LEFT,rating,(rating+5).coerceAtMost(99),3,if(wide)4 else 3,3,3,appearance,attrs,if(gk)GoalkeeperAttributes(rating,rating-2,rating-4,rating,rating-1,rating-8) else null,styles)
    }
}
