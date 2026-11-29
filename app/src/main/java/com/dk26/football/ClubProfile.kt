package com.dk26.football

import android.content.Context

/** Progression du club, entièrement hors ligne et sauvegardée sur l'appareil. */
class ClubProfile(context: Context) {
    private val prefs = context.getSharedPreferences("dk26_club_profile_v1", Context.MODE_PRIVATE)

    data class Facility(val id: String, val title: String, val description: String, val level: Int)

    fun formation(): String = prefs.getString(KEY_FORMATION, "4-2-3-1") ?: "4-2-3-1"
    fun mentality(): String = prefs.getString(KEY_MENTALITY, "ÉQUILIBRÉ") ?: "ÉQUILIBRÉ"
    fun managerName(): String = prefs.getString(KEY_MANAGER, "Coach DK") ?: "Coach DK"
    fun setFormation(value: String) { if (value in FORMATIONS) prefs.edit().putString(KEY_FORMATION, value).apply() }
    fun setMentality(value: String) { if (value in MENTALITIES) prefs.edit().putString(KEY_MENTALITY, value).apply() }
    fun setManagerName(value: String) { value.trim().take(24).takeIf { it.isNotEmpty() }?.let { prefs.edit().putString(KEY_MANAGER, it).apply() } }

    fun facilities(): List<Facility> = listOf(
        Facility("stadium", "Stade DK", "Capacité, ambiance et revenus du club", level("stadium")),
        Facility("training", "Centre d'entraînement", "Progression technique et physique", level("training")),
        Facility("medical", "Centre médical", "Récupération et endurance", level("medical")),
        Facility("commercial", "Centre commercial", "Revenus et récompenses du club", level("commercial"))
    )

    fun upgradeCost(id: String): Long? {
        if (id !in FACILITIES) return null
        val current = level(id)
        if (current >= MAX_FACILITY_LEVEL) return null
        return 1_500L * (current + 1) * (current + 1)
    }

    fun upgrade(id: String, career: CareerProgress): Boolean {
        val cost = upgradeCost(id) ?: return false
        if (!career.spendCoins(cost)) return false
        prefs.edit().putInt("facility_$id", level(id) + 1).apply()
        return true
    }

    fun trainingReward(economy: PackEconomy): Long {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).format(java.util.Date())
        return if (economy.claimDailyGems(today)) 50L else 0L
    }

    fun facilityBonus(): Float = 1f + level("training") * 0.025f

    private fun level(id: String) = prefs.getInt("facility_$id", 1).coerceIn(1, MAX_FACILITY_LEVEL)

    companion object {
        val FORMATIONS = listOf(
            "4-2-3-1", "4-3-3", "3-5-2",
            "4-4-2", "4-1-2-1-2", "4-2-2-2", "5-3-2"
        )
        val MENTALITIES = listOf("DÉFENSIF", "ÉQUILIBRÉ", "OFFENSIF")
        private val FACILITIES = setOf("stadium", "training", "medical", "commercial")
        private const val MAX_FACILITY_LEVEL = 5
        private const val KEY_FORMATION = "formation"
        private const val KEY_MENTALITY = "mentality"
        private const val KEY_MANAGER = "manager"
    }
}
