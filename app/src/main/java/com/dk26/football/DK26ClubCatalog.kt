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
        DK26Club("marseille","Olympique de Marseille","France","Ligue 1","Stade Vélodrome","4-3-3","OM",0xFF2FAEE0.toInt(),0xFFF4F4F4.toInt(),listOf("Mandanda","Beye","Desailly","Boli","Taiwo","Deschamps","Barton","Valbuena","Payet","Papin","Drogba")),
        DK26Club("atletico_madrid","Atlético Madrid","Espagne","La Liga","Metropolitano","4-4-2","ATM",0xFFCE3524.toInt(),0xFF172B55.toInt(),listOf("Jan Oblak","Juanfran","Diego Godín","Miranda","Filipe Luís","Gabi","Tiago","Koke","Arda Turan","Antoine Griezmann","Fernando Torres")),
        DK26Club("valencia","Valencia CF","Espagne","La Liga","Mestalla","4-3-3","VCF",0xFFF5A623.toInt(),0xFF171717.toInt(),listOf("Santiago Cañizares","Miguel","Roberto Ayala","Carlos Marchena","Amedeo Carboni","David Albelda","Rubén Baraja","David Silva","Pablo Aimar","David Villa","Mario Kempes")),
        DK26Club("napoli","SSC Napoli","Italie","Serie A","Stadio Diego Armando Maradona","4-3-3","NAP",0xFF159BD7.toInt(),0xFFF4F4F4.toInt(),listOf("Pepe Reina","Christian Maggio","Kalidou Koulibaly","Alessandro Renica","Faouzi Ghoulam","Marek Hamšík","Jorginho","Allan","Lorenzo Insigne","Edinson Cavani","Diego Maradona")),
        DK26Club("roma","AS Roma","Italie","Serie A","Stadio Olimpico","4-2-3-1","ROM",0xFF8E1F2F.toInt(),0xFFF0A44B.toInt(),listOf("Alisson","Cafu","Aldair","Walter Samuel","Vincent Candela","Daniele De Rossi","Kevin Strootman","Mohamed Salah","Francesco Totti","Radja Nainggolan","Gabriel Batistuta")),
        DK26Club("lazio","SS Lazio","Italie","Serie A","Stadio Olimpico","4-3-3","LAZ",0xFF87CEEB.toInt(),0xFFF4F4F4.toInt(),listOf("Angelo Peruzzi","Massimo Oddo","Alessandro Nesta","Siniša Mihajlović","Giuseppe Favalli","Juan Sebastián Verón","Pavel Nedvěd","Diego Simeone","Tommaso Rocchi","Ciro Immobile","Giuseppe Signori")),
        DK26Club("leverkusen","Bayer Leverkusen","Allemagne","Bundesliga","BayArena","4-2-3-1","B04",0xFFE32219.toInt(),0xFF171717.toInt(),listOf("Bernd Leno","Dani Carvajal","Lucio","Jens Nowotny","Zé Roberto","Michael Ballack","Simon Rolfes","Kai Havertz","Son Heung-min","Dimitar Berbatov","Ulf Kirsten")),
        DK26Club("schalke","FC Schalke 04","Allemagne","Bundesliga","Veltins-Arena","4-2-3-1","S04",0xFF005CA9.toInt(),0xFFF4F4F4.toInt(),listOf("Manuel Neuer","Rafinha","Benedikt Höwedes","Marcelo Bordon","Sead Kolašinac","Leon Goretzka","Ivan Rakitić","Mesut Özil","Julian Draxler","Klaas-Jan Huntelaar","Raúl")),
        DK26Club("psv","PSV Eindhoven","Pays-Bas","Eredivisie","Philips Stadion","4-3-3","PSV",0xFFED1C24.toInt(),0xFFF4F4F4.toInt(),listOf("Hans van Breukelen","Stanislav Manolev","Alex","Jaap Stam","Erik Pieters","Mark van Bommel","Phillip Cocu","Willy van de Kerkhof","Arjen Robben","Romário","Ruud van Nistelrooy")),
        DK26Club("celtic","Celtic FC","Écosse","Scottish Premiership","Celtic Park","4-3-3","CEL",0xFF168B45.toInt(),0xFFF4F4F4.toInt(),listOf("Fraser Forster","Mikael Lustig","Virgil van Dijk","Tom Boyd","Kieran Tierney","Scott Brown","Victor Wanyama","Shunsuke Nakamura","Aiden McGeady","Henrik Larsson","Chris Sutton")),
        DK26Club("rangers","Rangers FC","Écosse","Scottish Premiership","Ibrox Stadium","4-4-2","RFC",0xFF1761A0.toInt(),0xFFF4F4F4.toInt(),listOf("Allan McGregor","Alan Hutton","Richard Gough","David Weir","Sasa Papac","Barry Ferguson","Paul Gascoigne","Lorenzo Amoruso","Brian Laudrup","Ally McCoist","Kris Boyd")),
        DK26Club("sporting","Sporting CP","Portugal","Liga Portugal","Estádio José Alvalade","4-3-3","SCP",0xFF168447.toInt(),0xFFF4F4F4.toInt(),listOf("Rui Patrício","João Pereira","Sebastián Coates","Beto","Nuno Valente","William Carvalho","João Moutinho","Bruno Fernandes","Luís Figo","Cristiano Ronaldo","Liedson")),
        DK26Club("river_plate","River Plate","Argentine","Primera División","El Monumental","4-3-3","CARP",0xFFF4F4F4.toInt(),0xFFC8102E.toInt(),listOf("Franco Armani","Gonzalo Montiel","Daniel Passarella","Roberto Ayala","Juan Pablo Sorín","Javier Mascherano","Enzo Francescoli","Ariel Ortega","Marcelo Gallardo","Gonzalo Higuaín","Ángel Labruna")),
        DK26Club("boca_juniors","Boca Juniors","Argentine","Primera División","La Bombonera","4-3-3","CABJ",0xFF003DA5.toInt(),0xFFF4C542.toInt(),listOf("Óscar Córdoba","Hugo Ibarra","Jorge Bermúdez","Walter Samuel","Clemente Rodríguez","Sebastián Battaglia","Juan Román Riquelme","Diego Maradona","Carlos Tévez","Martín Palermo","Claudio Caniggia")),
        DK26Club("flamengo","CR Flamengo","Brésil","Brasileirão","Maracanã","4-2-3-1","FLA",0xFFC8102E.toInt(),0xFF171717.toInt(),listOf("Júlio César","Leandro","Juan","Mozer","Júnior","Andrade","Adílio","Zico","Petković","Adriano","Romário")),
        DK26Club("santos","Santos FC","Brésil","Brasileirão","Vila Belmiro","4-3-3","SAN",0xFFF4F4F4.toInt(),0xFF171717.toInt(),listOf("Rodolfo Rodríguez","Carlos Alberto Torres","Alex","Mauro Ramos","Léo","Clodoaldo","Giovanni","Ganso","Robinho","Pelé","Neymar")),
        DK26Club("sao_paulo","São Paulo FC","Brésil","Brasileirão","Morumbi","4-3-3","SPFC",0xFFF4F4F4.toInt(),0xFFC8102E.toInt(),listOf("Rogério Ceni","Cafu","Diego Lugano","Miranda","Leonardo","Mineiro","Raí","Kaká","Müller","Luís Fabiano","Careca")),
        DK26Club("tp_mazembe","TP Mazembe","RD Congo","Linafoot","Stade TP Mazembe","4-4-2","TPM",0xFF171717.toInt(),0xFFF4F4F4.toInt(),listOf("Muteba Kidiaba","Kabwe Kasusula","Joël Kimwaki","Stophira Sunzu","Mwamba Kazadi","Mihayo Kazembe","Trésor Mputu","Rainford Kalaba","Given Singuluma","Alain Kaluyituka","Mulota Kabangu")),
        DK26Club("al_ahly","Al Ahly SC","Égypte","Egyptian Premier League","Cairo International Stadium","4-3-3","AHL",0xFFC8102E.toInt(),0xFFF4F4F4.toInt(),listOf("Essam El-Hadary","Ahmed Fathi","Wael Gomaa","Hossam Ashour","Sayed Moawad","Hossam Ghaly","Mohamed Shawky","Mohamed Barakat","Mohamed Aboutrika","Emad Moteab","Hossam Hassan")),
        DK26Club("wydad","Wydad AC","Maroc","Botola Pro","Stade Mohammed V","4-2-3-1","WAC",0xFFC8102E.toInt(),0xFFF4F4F4.toInt(),listOf("Ahmed Reda Tagnaouti","Achraf Dari","Amine Atouchi","Yahya Jabrane","Mohamed Nahiri","Walid El Karti","Ismail El Haddad","Aymane Hassouni","Youssef El Motie","Reda Hajhouj","Mohamed Ounajem")),
        DK26Club("orlando_pirates","Orlando Pirates","Afrique du Sud","Premier Soccer League","Orlando Stadium","4-3-3","OPFC",0xFF171717.toInt(),0xFFF4F4F4.toInt(),listOf("Senzo Meyiwa","Happy Jele","Siyabonga Sangweni","Rooi Mahamutsa","Thabo Matlaba","Oupa Manyisa","Andile Jali","Teko Modise","Daine Klate","Benni McCarthy","Jerry Sikhosana"))
    )

    fun find(id: String): DK26Club? = clubs.firstOrNull { it.id == id }
    fun search(query: String): List<DK26Club> =
        clubs.filter { it.name.contains(query, true) || it.country.contains(query, true) || it.league.contains(query, true) }
    fun randomClub(): DK26Club = clubs.random()
}
