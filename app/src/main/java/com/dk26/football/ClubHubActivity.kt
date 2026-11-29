package com.dk26.football

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Centre de gestion du club : tactiques, infrastructures, manager et entraînement quotidien. */
class ClubHubActivity : Activity() {
    private lateinit var career: CareerProgress
    private lateinit var profile: ClubProfile
    private lateinit var economy: PackEconomy
    private lateinit var content: LinearLayout
    private lateinit var summary: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        career = CareerProgress(this)
        profile = ClubProfile(this)
        economy = PackEconomy(this)
        val scroll = ScrollView(this).apply { isFillViewport = true; setBackgroundColor(Color.rgb(7, 19, 18)) }
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(22), dp(14), dp(22), dp(20)) }
        scroll.addView(content)
        content.addView(label("CENTRE DE CLUB DK26", 30f, Color.WHITE))
        content.addView(label("GÉRE TON ÉQUIPE • TON STADE • TA PROGRESSION", 12f, Color.rgb(139, 224, 170)))
        summary = label("", 14f, Color.WHITE).apply { setPadding(dp(12), dp(10), dp(12), dp(10)); background = panel() }
        content.addView(summary, wideParams())
        addSection("TACTIQUES ET IDENTITÉ")
        addAction(
            "FORMATION : ${profile.formation()}",
            "4-2-3-1 • 4-3-3 • 3-5-2 • 4-4-2 • 4-1-2-1-2 • 4-2-2-2 • 5-3-2"
        ) { chooseFormation() }
        addAction("MENTALITÉ : ${profile.mentality()}", "Défensif, équilibré ou offensif") { chooseMentality() }
        addAction("ENTRAÎNEUR : ${profile.managerName()}", "Personnaliser le nom du manager") { editManager() }
        addSection("INFRASTRUCTURES DU CLUB")
        profile.facilities().forEach { facility ->
            val cost = profile.upgradeCost(facility.id)
            val subtitle = if (cost == null) "Niveau maximum atteint" else "Niveau ${facility.level}/5 • Amélioration : ${cost} pièces"
            addAction("${facility.title.uppercase()} • NIVEAU ${facility.level}", "${facility.description}\n$subtitle") {
                if (profile.upgrade(facility.id, career)) {
                    toast("${facility.title} amélioré !")
                    rebuild()
                } else toast("Amélioration impossible : vérifie tes pièces.")
            }
        }
        addSection("ENTRAÎNEMENT ET RÉCOMPENSES")
        addAction("ENTRAÎNEMENT QUOTIDIEN", "Terminer la séance et réclamer 50 gemmes une fois par jour") {
            val reward = profile.trainingReward(economy)
            if (reward > 0) toast("Séance terminée : +$reward gemmes !") else toast("Séance quotidienne déjà réclamée.")
            refreshSummary()
        }
        addAction("OUVRIR LA BOUTIQUE DE CARTES", "Packs, collection et doublons") {
            startActivity(android.content.Intent(this, PackShopActivity::class.java))
        }
        addAction("MARCHÉ DES TRANSFERTS", "Recruter des joueurs pour ton effectif") {
            startActivity(android.content.Intent(this, TransferMarketActivity::class.java))
        }
        addAction("RETOUR AU MENU", "Revenir au centre principal") { finish() }
        refreshSummary()
        setContentView(scroll)
    }

    private fun rebuild() {
        // Recreate the screen so the facility levels and costs are refreshed consistently.
        recreate()
    }

    private fun chooseFormation() {
        val values = ClubProfile.FORMATIONS.toTypedArray()
        AlertDialog.Builder(this).setTitle("Formation de l'équipe")
            .setSingleChoiceItems(values, values.indexOf(profile.formation()).coerceAtLeast(0)) { dialog, which ->
                profile.setFormation(values[which]); dialog.dismiss(); rebuild()
            }.setNegativeButton("Annuler", null).show()
    }

    private fun chooseMentality() {
        val values = ClubProfile.MENTALITIES.toTypedArray()
        AlertDialog.Builder(this).setTitle("Plan de jeu")
            .setSingleChoiceItems(values, values.indexOf(profile.mentality()).coerceAtLeast(0)) { dialog, which ->
                profile.setMentality(values[which]); dialog.dismiss(); rebuild()
            }.setNegativeButton("Annuler", null).show()
    }

    private fun editManager() {
        val field = EditText(this).apply { setSingleLine(true); setText(profile.managerName()); setTextColor(Color.WHITE); setHintTextColor(Color.LTGRAY); hint = "Nom du manager" }
        AlertDialog.Builder(this).setTitle("Personnaliser le manager").setView(field)
            .setNegativeButton("Annuler", null).setPositiveButton("Enregistrer") { _, _ -> profile.setManagerName(field.text.toString()); rebuild() }.show()
    }

    private fun refreshSummary() {
        val s = career.load()
        summary.text = "${s.clubName}  •  SAISON ${s.season}\n${s.played} matchs  |  ${s.wins} V • ${s.draws} N • ${s.losses} D\n${s.points} points  •  ${s.coins} pièces  •  ${economy.gems()} gemmes\nManager : ${profile.managerName()}"
    }

    private fun addSection(title: String) {
        content.addView(label(title, 16f, Color.rgb(126, 224, 159)).apply { gravity = Gravity.START; setPadding(0, dp(14), 0, dp(5)) }, wideParams())
    }

    private fun addAction(title: String, subtitle: String, action: () -> Unit) {
        val button = Button(this).apply {
            text = "$title\n$subtitle"; textSize = 13f; isAllCaps = false; gravity = Gravity.CENTER_VERTICAL
            setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; background = panel()
            setOnClickListener { action() }
        }
        content.addView(button, wideParams(dp(66)))
    }

    private fun label(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color); gravity = Gravity.CENTER; typeface = Typeface.DEFAULT_BOLD
    }

    private fun panel() = GradientDrawable().apply {
        setColor(Color.rgb(18, 53, 39)); cornerRadius = dp(12).toFloat(); setStroke(dp(1), Color.rgb(57, 131, 84))
    }

    private fun wideParams(height: Int = -2) = LinearLayout.LayoutParams(dp(560), height).apply { setMargins(dp(3), dp(4), dp(3), dp(4)) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(message: String) = android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
}
