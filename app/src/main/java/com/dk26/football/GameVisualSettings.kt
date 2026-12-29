package com.dk26.football

import android.content.Context

/** Préférences graphiques locales : aucune connexion réseau requise. */
object GameVisualSettings {
    const val PREFS = "dk26_visual"
    const val GRAPHICS_QUALITY = "graphics_quality"

    enum class Quality(
        val id: String,
        val label: String,
        val description: String,
        val frameIntervalMs: Long
    ) {
        LOW("low", "ÉCONOMIQUE", "30 images/s • ombres allégées • priorité à l'autonomie", 33L),
        BALANCED("balanced", "ÉQUILIBRÉ", "45 images/s • rendu complet • équilibre performances", 22L),
        HIGH("high", "ÉLEVÉ", "rendu fluide • toutes les ombres • charge plus élevée", 16L);

        companion object {
            fun fromId(id: String?): Quality = entries.firstOrNull { it.id == id } ?: BALANCED
        }
    }

    fun load(context: Context): Quality {
        val id = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(GRAPHICS_QUALITY, Quality.BALANCED.id)
        return Quality.fromId(id)
    }

    fun save(context: Context, quality: Quality) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(GRAPHICS_QUALITY, quality.id)
            .apply()
    }
}
