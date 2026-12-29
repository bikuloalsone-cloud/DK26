package com.dk26.football

/** Identités visuelles des stades utilisées directement par le rendu OpenGL. */
data class StadiumTheme(
    val id: String,
    val name: String,
    val description: String,
    val backgroundAsset: String,
    val concreteColor: FloatArray,
    val roofColor: FloatArray,
    val boardColor: FloatArray,
    val accentColor: FloatArray,
    val seatPalette: List<FloatArray>,
    val fanPalette: List<FloatArray>
)

object StadiumThemeCatalog {
    val themes: List<StadiumTheme> = listOf(
        StadiumTheme(
            "classic", "DK CLASSIC", "Tribunes vertes et panneaux émeraude",
            "textures/stadium_classic.jpg",
            floatArrayOf(.18f,.21f,.23f,1f), floatArrayOf(.055f,.075f,.085f,1f),
            floatArrayOf(.08f,.48f,.30f,1f), floatArrayOf(.96f,.76f,.16f,1f),
            listOf(floatArrayOf(.82f,.84f,.88f,1f),floatArrayOf(.10f,.27f,.72f,1f),floatArrayOf(.78f,.12f,.10f,1f),floatArrayOf(.92f,.72f,.18f,1f),floatArrayOf(.12f,.52f,.30f,1f)),
            listOf(floatArrayOf(.045f,.18f,.76f,1f),floatArrayOf(.78f,.055f,.065f,1f),floatArrayOf(.91f,.64f,.12f,1f),floatArrayOf(.075f,.43f,.20f,1f),floatArrayOf(.82f,.84f,.88f,1f))
        ),
        StadiumTheme(
            "royal", "ROYAL NIGHT", "Bleu profond, or et éclairage nocturne",
            "textures/stadium_royal.jpg",
            floatArrayOf(.13f,.15f,.22f,1f), floatArrayOf(.025f,.035f,.085f,1f),
            floatArrayOf(.10f,.20f,.52f,1f), floatArrayOf(.98f,.70f,.16f,1f),
            listOf(floatArrayOf(.06f,.12f,.35f,1f),floatArrayOf(.12f,.22f,.52f,1f),floatArrayOf(.78f,.60f,.18f,1f),floatArrayOf(.82f,.84f,.90f,1f),floatArrayOf(.10f,.10f,.16f,1f)),
            listOf(floatArrayOf(.08f,.18f,.72f,1f),floatArrayOf(.88f,.68f,.20f,1f),floatArrayOf(.90f,.90f,.94f,1f),floatArrayOf(.70f,.12f,.16f,1f),floatArrayOf(.12f,.38f,.72f,1f))
        ),
        StadiumTheme(
            "africa", "AFRICA ARENA", "Vert, or et rouge pour une ambiance africaine",
            "textures/stadium_africa.jpg",
            floatArrayOf(.19f,.20f,.16f,1f), floatArrayOf(.055f,.085f,.055f,1f),
            floatArrayOf(.10f,.43f,.20f,1f), floatArrayOf(.98f,.72f,.12f,1f),
            listOf(floatArrayOf(.10f,.48f,.22f,1f),floatArrayOf(.92f,.70f,.12f,1f),floatArrayOf(.78f,.10f,.10f,1f),floatArrayOf(.90f,.88f,.78f,1f),floatArrayOf(.08f,.16f,.12f,1f)),
            listOf(floatArrayOf(.08f,.48f,.18f,1f),floatArrayOf(.94f,.72f,.12f,1f),floatArrayOf(.82f,.10f,.08f,1f),floatArrayOf(.09f,.18f,.78f,1f),floatArrayOf(.92f,.90f,.82f,1f))
        ),
        StadiumTheme(
            "neon", "NEON CITY", "Tribunes cyan et panneaux lumineux violets",
            "textures/stadium_neon.jpg",
            floatArrayOf(.12f,.16f,.20f,1f), floatArrayOf(.025f,.045f,.08f,1f),
            floatArrayOf(.08f,.40f,.52f,1f), floatArrayOf(.72f,.24f,.94f,1f),
            listOf(floatArrayOf(.04f,.45f,.62f,1f),floatArrayOf(.22f,.18f,.55f,1f),floatArrayOf(.72f,.22f,.75f,1f),floatArrayOf(.12f,.68f,.68f,1f),floatArrayOf(.86f,.88f,.92f,1f)),
            listOf(floatArrayOf(.08f,.66f,.88f,1f),floatArrayOf(.82f,.22f,.72f,1f),floatArrayOf(.90f,.90f,.94f,1f),floatArrayOf(.52f,.28f,.86f,1f),floatArrayOf(.08f,.42f,.42f,1f))
        ),
        StadiumTheme(
            "sunset", "SUNSET BOWL", "Rouge profond, cuivre et lumière du coucher de soleil",
            "textures/stadium_sunset.jpg",
            floatArrayOf(.22f,.17f,.15f,1f), floatArrayOf(.08f,.045f,.045f,1f),
            floatArrayOf(.62f,.20f,.10f,1f), floatArrayOf(.98f,.52f,.16f,1f),
            listOf(floatArrayOf(.55f,.12f,.08f,1f),floatArrayOf(.82f,.28f,.10f,1f),floatArrayOf(.94f,.58f,.18f,1f),floatArrayOf(.18f,.24f,.28f,1f),floatArrayOf(.82f,.78f,.68f,1f)),
            listOf(floatArrayOf(.82f,.14f,.08f,1f),floatArrayOf(.96f,.56f,.14f,1f),floatArrayOf(.92f,.82f,.66f,1f),floatArrayOf(.08f,.24f,.26f,1f),floatArrayOf(.26f,.10f,.08f,1f))
        )
    )

    fun find(id: String): StadiumTheme = themes.firstOrNull { it.id == id } ?: themes.first()
}