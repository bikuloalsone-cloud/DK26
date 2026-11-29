package com.dk26.football

/**
 * Génère un vivier déterministe de jeunes joueurs fictifs.
 * Ces profils sont clairement séparés des légendes historiques du catalogue.
 * Aucun nom, visage, club ou attribut officiel n'est revendiqué.
 */
internal object DK26ProspectGenerator {
    private val firstNames = listOf(
        "Noah", "Ethan", "Lucas", "Adam", "Liam", "Milan", "Elias", "Hugo", "Sami", "Yanis",
        "Amir", "Ibrahim", "Nathan", "Gabriel", "Theo", "Enzo", "Moussa", "Ismael", "Rayan", "Karim",
        "Ayo", "Kofi", "Malik", "Dario", "Diego", "Mateo", "Tiago", "Joao", "Andre", "Rafael",
        "Leon", "Felix", "Jonas", "Nico", "Marco", "Alex", "Daniel", "David", "Samuel", "Aaron",
        "Jules", "Benoit", "Clement", "Omar", "Zayd", "Tariq", "Kylian", "Ilyas", "Victor", "Sacha"
    )
    private val lastNames = listOf(
        "Moreau", "Diallo", "Mensah", "Okafor", "N'Diaye", "Kamara", "Silva", "Costa", "Rossi", "Marin",
        "Petrov", "Novak", "Kovac", "Muller", "Schmidt", "Garcia", "Lopez", "Santos", "Fernandez", "Torres",
        "Mabiala", "Banza", "Kabasele", "Mwamba", "Nsimba", "Kanku", "Ilunga", "Tshibola", "Moke", "Lukaku",
        "Bello", "Adeyemi", "Sow", "Traore", "Keita", "Fofana", "Bakayoko", "Camara", "Barry", "Sarr",
        "Andersson", "Eriksen", "Lind", "Jensen", "Haddad", "Hassan", "Rahimi", "Aziz", "Tanaka", "Sato"
    )
    private val countries = listOf(
        "France", "RD Congo", "Sénégal", "Côte d'Ivoire", "Nigeria", "Ghana", "Maroc", "Algérie",
        "Brésil", "Argentine", "Portugal", "Espagne", "Italie", "Allemagne", "Belgique", "Pays-Bas",
        "Angleterre", "Japon", "Corée du Sud", "Cameroun"
    )
    private val positions = PlayerPosition.entries
    private val styleSets = listOf(
        setOf(PlayStyle.SPEED_BURST, PlayStyle.TECHNICAL_DRIBBLING),
        setOf(PlayStyle.FINESSE_SHOT, PlayStyle.QUICK_CONTROL),
        setOf(PlayStyle.THROUGH_PASS, PlayStyle.LONG_PASS),
        setOf(PlayStyle.INTERCEPTOR, PlayStyle.POWER_TACKLE),
        setOf(PlayStyle.POWER_SHOT, PlayStyle.AERIAL_THREAT),
        setOf(PlayStyle.REFLEX_SAVES, PlayStyle.RUSH_OUT)
    )

    val offers: List<MarketOffer> = List(1_000) { index ->
        val first = firstNames[index % firstNames.size]
        val last = lastNames[(index / firstNames.size) % lastNames.size]
        val position = positions[(index * 7 + index / 11) % positions.size]
        val rating = 65 + ((index * 17 + index / 7) % 24)
        val styles = when (position) {
            PlayerPosition.GOALKEEPER -> styleSets[5]
            PlayerPosition.CENTRE_BACK, PlayerPosition.LEFT_BACK, PlayerPosition.RIGHT_BACK,
            PlayerPosition.DEFENSIVE_MIDFIELDER -> styleSets[3]
            PlayerPosition.STRIKER -> styleSets[4]
            PlayerPosition.LEFT_WINGER, PlayerPosition.RIGHT_WINGER -> styleSets[0]
            PlayerPosition.ATTACKING_MIDFIELDER -> styleSets[1]
            PlayerPosition.CENTRAL_MIDFIELDER -> styleSets[2]
        }
        val id = "prospect_%04d".format(java.util.Locale.ROOT, index + 1)
        MarketOffer(
            id = id,
            firstName = first,
            lastName = last,
            era = "PROSPECT",
            country = countries[(index * 13) % countries.size],
            position = position,
            overall = rating,
            price = 250 + (rating - 65) * 85,
            styles = styles,
            preferredFoot = if (index % 3 == 0) PreferredFoot.LEFT else PreferredFoot.RIGHT
        )
    }
}
