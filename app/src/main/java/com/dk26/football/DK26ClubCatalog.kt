package com.dk26.football

/**
 * Données de clubs historiques pour l'univers hors ligne DK26.
 * Les identités visuelles sont des créations typographiques DK26, pas des logos officiels.
 * Les XI sont des sélections historiques représentatives, pas des feuilles de match actuelles.
 */
data class DK26Club(
    val id: String,
    val name: String,
    val country: String,
    val league: String,
    val stadium: String,
    val formation: String,
    val crestLetters: String,
    val primaryRgb: Int,
    val secondaryRgb: Int,
    val startingEleven: List<String>
) {
    init {
        require(id.isNotBlank() && name.isNotBlank())
        require(crestLetters.length in 2..4)
        require(startingEleven.size == 11)
        require(startingEleven.distinct().size == 11)
    }
}

object DK26ClubCatalog {
    val clubs: List<DK26Club> = listOf(
        DK26Club("real_madrid","Real Madrid","Espagne","La Liga","Santiago Bernabéu","4-3-3","RM",0xFFF4F4F4.toInt(),0xFFB99A45.toInt(),listOf("Casillas","Sergio Ramos","Hierro","Pepe","Roberto Carlos","Makelele","Modrić","Zidane","Figo","Cristiano Ronaldo","Raúl")),
        DK26Club("barcelona","FC Barcelona","Espagne","La Liga","Spotify Camp Nou","4-3-3","FCB",0xFF17408B.toInt(),0xFFA71930.toInt(),listOf("Valdés","Dani Alves","Piqué","Puyol","Jordi Alba","Busquets","Xavi","Iniesta","Messi","Suárez","Ronaldinho")),
        DK26Club("man_united","Manchester United","Angleterre","Premier League","Old Trafford","4-4-2","MUN",0xFFDA291C.toInt(),0xFFF4F0E8.toInt(),listOf("Schmeichel","Gary Neville","Ferdinand","Vidic","Evra","Beckham","Scholes","Keane","Giggs","Rooney","Cantona")),
        DK26Club("liverpool","Liverpool FC","Angleterre","Premier League","Anfield","4-3-3","LFC",0xFFC8102E.toInt(),0xFFF4F0E8.toInt(),listOf("Alisson","Alexander-Arnold","Van Dijk","Carragher","Robertson","Gerrard","Mascherano","Alonso","Salah","Suárez","Mané")),
        DK26Club("arsenal","Arsenal FC","Angleterre","Premier League","Emirates Stadium","4-4-2","AFC",0xFFDB0007.toInt(),0xFFF4F0E8.toInt(),listOf("Seaman","Lauren","Tony Adams","Sol Campbell","Ashley Cole","Vieira","Gilberto Silva","Pires","Bergkamp","Henry","Wright")),
        DK26Club("chelsea","Chelsea FC","Angleterre","Premier League","Stamford Bridge","4-3-3","CFC",0xFF034694.toInt(),0xFFF4F4F4.toInt(),listOf("Čech","Azpilicueta","Terry","Carvalho","Ashley Cole","Makélélé","Lampard","Essien","Hazard","Drogba","Zola")),
        DK26Club("bayern","Bayern Munich","Allemagne","Bundesliga","Allianz Arena","4-2-3-1","FCB",0xFFDC052D.toInt(),0xFFF4F4F4.toInt(),listOf("Neuer","Lahm","Beckenbauer","Boateng","Alaba","Matthäus","Schweinsteiger","Robben","Müller","Ribéry","Lewandowski")),
        DK26Club("dortmund","Borussia Dortmund","Allemagne","Bundesliga","Signal Iduna Park","4-2-3-1","BVB",0xFFFDE100.toInt(),0xFF171717.toInt(),listOf("Weidenfeller","Piszczek","Hummels","Kohler","Dede","Kehl","Witsel","Reus","Mkhitaryan","Sancho","Lewandowski")),
        DK26Club("juventus","Juventus","Italie","Serie A","Allianz Stadium","3-5-2","JUV",0xFF171717.toInt(),0xFFF4F4F4.toInt(),listOf("Buffon","Lichtsteiner","Barzagli","Bonucci","Chiellini","Pirlo","Vidal","Pogba","Nedvěd","Del Piero","Trezeguet")),
        DK26Club("ac_milan","AC Milan","Italie","Serie A","San Siro","4-3-1-2","ACM",0xFFB20A18.toInt(),0xFF171717.toInt(),listOf("Dida","Cafu","Nesta","Maldini","Serginho","Gattuso","Pirlo","Seedorf","Kaká","Shevchenko","Van Basten")),
        DK26Club("inter","Inter Milan","Italie","Serie A","San Siro","4-3-1-2","INT",0xFF0068A8.toInt(),0xFF171717.toInt(),listOf("Julio César","Javier Zanetti","Samuel","Lucio","Maicon","Cambiasso","Stanković","Sneijder","Barella","Ronaldo","Milito")),
        DK26Club("psg","Paris Saint-Germain","France","Ligue 1","Parc des Princes","4-3-3","PSG",0xFF004170.toInt(),0xFFDA291C.toInt(),listOf("Donnarumma","Hakimi","Thiago Silva","Marquinhos","Maxwell","Verratti","Matuidi","Ronaldinho","Mbappé","Ibrahimović","Cavani")),
        DK26Club("ajax","Ajax Amsterdam","Pays-Bas","Eredivisie","Johan Cruyff Arena","4-3-3","AJA",0xFFD2122E.toInt(),0xFFF4F4F4.toInt(),listOf("Van der Sar","Reiziger","De Boer","Blind","Krol","Rijkaard","Seedorf","Litmanen","Finidi","Kluivert","Cruyff")),
        DK26Club("benfica","SL Benfica","Portugal","Liga Portugal","Estádio da Luz","4-3-3","SLB",0xFFE21B2D.toInt(),0xFFF4F4F4.toInt(),listOf("Oblak","Maxi Pereira","Luisão","Rúben Dias","Grimaldo","Matic","Rui Costa","Aimar","Di María","Eusébio","Nuno Gomes")),
        DK26Club("porto","FC Porto","Portugal","Liga Portugal","Estádio do Dragão","4-3-3","FCP",0xFF003DA5.toInt(),0xFFF4F4F4.toInt(),listOf("Casillas","João Pinto","Pepe","Ricardo Carvalho","Alex Sandro","Fernando","Deco","Lucho González","Hulk","Falcao","Jardel")),
        DK26Club("marseille","Olympique de Marseille","France","Ligue 1","Stade Vélodrome","4-3-3","OM",0xFF2FAEE0.toInt(),0xFFF4F4F4.toInt(),listOf("Mandanda","Beye","Desailly","Boli","Taiwo","Deschamps","Barton","Valbuena","Payet","Papin","Drogba"))
    )

    fun find(id: String): DK26Club? = clubs.firstOrNull { it.id == id }
    fun search(query: String): List<DK26Club> =
        clubs.filter { it.name.contains(query, true) || it.country.contains(query, true) || it.league.contains(query, true) }
    fun randomClub(): DK26Club = clubs.random()
}
