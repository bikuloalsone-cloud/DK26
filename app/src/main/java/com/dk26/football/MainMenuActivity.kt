package com.dk26.football

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Accueil principal DK26 : navigation claire, modes de jeu et contenu hors ligne. */
class MainMenuActivity : Activity() {
    private lateinit var progress: CareerProgress
    private lateinit var stats: TextView
    private lateinit var content: LinearLayout
    private var menuScroll: ScrollView? = null

    private val backgroundColor = Color.rgb(6, 17, 15)
    private val panelColor = Color.rgb(17, 43, 34)
    private val accentColor = Color.rgb(111, 231, 151)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE

        progress = CareerProgress(this)
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            background = loadSelectedStadiumBackground() ?: getDrawable(R.drawable.dk26_stadium_night)
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        menuScroll = scroll
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(16), dp(24), dp(24))
        }
        scroll.addView(content)

        // Identité visuelle et tableau de bord du club.
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(label("DK26", 38f, Color.WHITE, Gravity.START))
        brand.addView(label("THE OFFLINE FOOTBALL EXPERIENCE", 11f, accentColor, Gravity.START))
        topBar.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        topBar.addView(label("SAISON • CARRIÈRE • CLUB", 12f, Color.LTGRAY))
        content.addView(topBar)
        content.addView(spacer(12))

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(15), dp(20), dp(15))
            background = rounded(Color.rgb(20, 67, 46), Color.rgb(75, 177, 111), 18)
        }
        val heroText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        heroText.addView(label("TON CLUB. TON TERRAIN. TON HISTOIRE.", 20f, Color.WHITE, Gravity.START))
        heroText.addView(label("Construis ton équipe et écris ta légende, même hors ligne.", 12f, Color.rgb(208, 235, 216), Gravity.START))
        hero.addView(heroText, LinearLayout.LayoutParams(0, -2, 1f))
        hero.addView(label("⚽", 42f, Color.WHITE))
        content.addView(hero, wideParams())
        content.addView(spacer(8))

        stats = label("", 13f, Color.WHITE)
        stats.gravity = Gravity.CENTER_VERTICAL
        stats.setPadding(dp(14), dp(11), dp(14), dp(11))
        stats.background = rounded(panelColor, Color.rgb(48, 104, 73), 12)
        content.addView(stats, wideParams())
        refreshStats()

        addSection("CHOISIR TON MODE")
        addTileRow(
            Triple("MATCH RAPIDE", "Coup d'envoi immédiat", MatchSetup.Mode.QUICK_MATCH),
            Triple("CARRIÈRE", "Saison et progression", MatchSetup.Mode.CAREER)
        )
        addTileRow(
            Triple("TOURNOI", "Compétition hors ligne", MatchSetup.Mode.TOURNAMENT),
            Triple("ENTRAÎNEMENT", "Maîtrise les gestes", MatchSetup.Mode.TRAINING)
        )

        addActionRow("STADES & AMBIANCES", "5 enceintes • couleurs de tribunes • éclairages personnalisés") {
            showStadiumPicker()
        }

        addActionRow("QUALITÉ GRAPHIQUE", "Économique • Équilibré • Élevé") {
            showGraphicsPicker()
        }

        addSection("TON UNIVERS DK26")
        addActionRow("CHOISIR MON CLUB", "Sélectionner un club historique et son équipe de départ") {
            showHomeClubPicker()
        }
        addActionRow("CENTRE DE CLUB", "Formations • tactiques • infrastructures") {
            startActivity(Intent(this, ClubHubActivity::class.java))
        }
        addActionRow("ATLAS DES CLUBS", "36 clubs historiques • couleurs • stades • XI historiques") {
            startActivity(Intent(this, ClubCatalogActivity::class.java))
        }
        addActionRow("MARCHÉ DES TRANSFERTS", "30 légendes historiques • 1 000 jeunes prospects fictifs") {
            startActivity(Intent(this, TransferMarketActivity::class.java))
        }
        addActionRow("COLLECTION & BOUTIQUE", "Cartes • packs • gemmes • doublons") {
            startActivity(Intent(this, PackShopActivity::class.java))
        }
        addActionRow("DÉVELOPPEMENT DES JOUEURS", "Améliore les attributs et les compétences") {
            startActivity(Intent(this, PlayerDevelopmentActivity::class.java))
        }
        addActionRow("ÉVÉNEMENT : ÉTOILE DE TURIN", "Alessandro Del Piero • PlayStyles • défis") {
            startActivity(Intent(this, DelPieroEventActivity::class.java))
        }

        addSection("GESTION DE SAISON")
        val bottomRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        bottomRow.addView(secondaryButton("NOUVELLE SAISON", "Réinitialiser le classement") {
            android.app.AlertDialog.Builder(this)
                .setTitle("Commencer une nouvelle saison ?")
                .setMessage("Ton historique de saison sera réinitialisé. Cette action ne peut pas être annulée.")
                .setNegativeButton("ANNULER", null)
                .setPositiveButton("CONTINUER") { _, _ -> progress.startNewSeason(); refreshStats() }
                .show()
        }, tileParams())
        bottomRow.addView(secondaryButton("RENOMMER MON CLUB", "Personnaliser ton identité") {
            showRenameDialog()
        }, tileParams())
        content.addView(bottomRow, wideParams())
        setContentView(scroll)
        content.alpha = 0f
        content.translationY = dp(18).toFloat()
        content.animate().alpha(1f).translationY(0f).setDuration(520)
            .setInterpolator(android.view.animation.DecelerateInterpolator()).start()
    }

    private fun addTileRow(
        first: Triple<String, String, MatchSetup.Mode>,
        second: Triple<String, String, MatchSetup.Mode>
    ) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(modeButton(first.first, first.second, first.third), tileParams())
        row.addView(modeButton(second.first, second.second, second.third), tileParams())
        content.addView(row, wideParams())
    }

    private fun modeButton(title: String, subtitle: String, mode: MatchSetup.Mode): Button =
        styledButton("$title\n$subtitle", true).apply {
            minHeight = dp(82)
            setOnClickListener {
                if (mode == MatchSetup.Mode.TRAINING) {
                    launchMode(mode, MatchSetup.Difficulty.EASY)
                } else {
                    val levels = arrayOf(
                        "FACILE • pour débuter",
                        "NORMAL • équilibré",
                        "DIFFICILE • adversaire plus rapide",
                        "LÉGENDE • défi maximal"
                    )
                    android.app.AlertDialog.Builder(this@MainMenuActivity)
                        .setTitle("Choisir la difficulté")
                        .setItems(levels) { dialog, which ->
                            val difficulty = MatchSetup.Difficulty.values()[which]
                            if (mode == MatchSetup.Mode.QUICK_MATCH) {
                                showOpponentPicker(difficulty)
                            } else {
                                launchMode(mode, difficulty)
                            }
                            dialog.dismiss()
                        }
                        .setNegativeButton("ANNULER", null)
                        .show()
                }
            }
        }

    private fun showGraphicsPicker() {
        val qualities = GameVisualSettings.Quality.entries
        val selected = GameVisualSettings.load(this)
        val labels = qualities.map { "${it.label} — ${it.description}" }.toTypedArray()
        val selectedIndex = qualities.indexOf(selected).coerceAtLeast(0)
        android.app.AlertDialog.Builder(this)
            .setTitle("QUALITÉ GRAPHIQUE")
            .setSingleChoiceItems(labels, selectedIndex) { dialog, which ->
                GameVisualSettings.save(this, qualities[which])
                android.widget.Toast.makeText(
                    this,
                    "Profil ${qualities[which].label} enregistré pour le prochain match.",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
                dialog.dismiss()
            }
            .setNegativeButton("FERMER", null)
            .show()
    }

    private fun loadSelectedStadiumBackground(): android.graphics.drawable.Drawable? {
        val selectedId = getSharedPreferences("dk26_visual", MODE_PRIVATE)
            .getString("stadium_theme", "classic") ?: "classic"
        val asset = StadiumThemeCatalog.find(selectedId).backgroundAsset
        return try {
            val bitmap = assets.open(asset).use { stream ->
                android.graphics.BitmapFactory.decodeStream(stream)
            } ?: return null
            android.graphics.drawable.BitmapDrawable(resources, bitmap).apply {
                setGravity(Gravity.FILL)
                isFilterBitmap = true
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun showStadiumPicker() {
        val preferences = getSharedPreferences("dk26_visual", MODE_PRIVATE)
        val themes = StadiumThemeCatalog.themes
        val currentId = preferences.getString("stadium_theme", "classic") ?: "classic"
        val selectedIndex = themes.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val labels = themes.map { "${it.name}  •  ${it.description}" }.toTypedArray()

        android.app.AlertDialog.Builder(this)
            .setTitle("CHOISIR TON STADE")
            .setSingleChoiceItems(labels, selectedIndex) { dialog, which ->
                val selected = themes[which]
                preferences.edit().putString("stadium_theme", selected.id).apply()
                menuScroll?.background = loadSelectedStadiumBackground()
                    ?: getDrawable(R.drawable.dk26_stadium_night)
                android.widget.Toast.makeText(
                    this,
                    "${selected.name} sera utilisé au prochain match.",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
                dialog.dismiss()
            }
            .setNegativeButton("FERMER", null)
            .show()
    }

    private fun showHomeClubPicker() {
        val clubs = DK26ClubCatalog.clubs.sortedBy { it.name }
        val labels = clubs.map { "${it.name} • ${it.country} • ${it.league}" }.toTypedArray()
        android.app.AlertDialog.Builder(this)
            .setTitle("CHOISIR TON CLUB")
            .setItems(labels) { _, which ->
                progress.renameClub(clubs[which].name)
                refreshStats()
            }
            .setNegativeButton("ANNULER", null)
            .show()
    }

    private fun showOpponentPicker(difficulty: MatchSetup.Difficulty) {
        val clubs = DK26ClubCatalog.clubs.sortedBy { it.name }
        val labels = clubs.map { "${it.name} • ${it.country} • ${it.league}" }.toTypedArray()
        android.app.AlertDialog.Builder(this)
            .setTitle("CHOISIR LE CLUB ADVERSE")
            .setItems(labels) { _, which ->
                launchMode(MatchSetup.Mode.QUICK_MATCH, difficulty, clubs[which].id)
            }
            .setNegativeButton("ANNULER", null)
            .show()
    }

    private fun launchMode(
        mode: MatchSetup.Mode,
        difficulty: MatchSetup.Difficulty,
        opponentClubId: String? = null
    ) {
        val s = progress.load()
        val selectedClub = opponentClubId?.let { DK26ClubCatalog.find(it) }
        val away = when (mode) {
            MatchSetup.Mode.TRAINING -> "Entraînement"
            MatchSetup.Mode.CAREER -> OfflineCompetition.nextOpponent(s.played, s.clubName)
            MatchSetup.Mode.TOURNAMENT -> OfflineCompetition.nextOpponent(s.played / 2, s.clubName)
            else -> selectedClub?.name ?: DK26ClubCatalog.randomClub().name
        }
        startActivity(
            Intent(this, GameActivity::class.java)
                .putExtra(GameActivity.EXTRA_MATCH_SETUP, MatchSetup(mode, s.clubName, away, difficulty).toJson())
        )
    }

    private fun addActionRow(title: String, subtitle: String, action: () -> Unit) {
        val button = styledButton("$title     ›\n$subtitle", false).apply {
            minHeight = dp(58)
            setOnClickListener { action() }
        }
        content.addView(button, wideParams())
    }

    private fun secondaryButton(title: String, subtitle: String, action: () -> Unit) =
        styledButton("$title\n$subtitle", false).apply {
            minHeight = dp(66)
            setOnClickListener { action() }
        }

    private fun styledButton(textValue: String, featured: Boolean): Button = Button(this).apply {
        text = textValue
        textSize = if (featured) 14f else 12f
        isAllCaps = false
        gravity = Gravity.CENTER
        setLineSpacing(dp(3).toFloat(), 1f)
        setTextColor(Color.WHITE)
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        background = rounded(
            if (featured) Color.rgb(25, 91, 57) else panelColor,
            if (featured) accentColor else Color.rgb(48, 104, 73),
            13
        )
        stateListAnimator = null
        setPadding(dp(12), dp(8), dp(12), dp(8))
    }

    private fun addSection(title: String) {
        content.addView(label(title, 14f, accentColor, Gravity.START).apply {
            setPadding(dp(2), dp(13), 0, dp(5))
        }, wideParams())
    }

    private fun refreshStats() {
        val s = progress.load()
        stats.text = "${s.clubName.uppercase()}   •   SAISON ${s.season}     |     ${s.played} MJ     •     ${s.wins} V / ${s.draws} N / ${s.losses} D     •     ${s.points} PTS     |     ${s.coins} PIÈCES     •     ${PackEconomy(this).gems()} GEMMES"
    }

    private fun showRenameDialog() {
        val input = android.widget.EditText(this).apply {
            setText(progress.load().clubName)
            setSingleLine(true)
            setTextColor(Color.WHITE)
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Nom du club")
            .setView(input)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Enregistrer") { _, _ ->
                progress.renameClub(input.text.toString())
                refreshStats()
            }
            .show()
    }

    private fun label(value: String, size: Float, color: Int, gravity: Int = Gravity.CENTER) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            this.gravity = gravity
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }

    private fun rounded(fill: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), stroke)
    }

    private fun spacer(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun wideParams() = LinearLayout.LayoutParams(-1, -2).apply {
        setMargins(0, dp(4), 0, dp(4))
    }

    private fun tileParams() = LinearLayout.LayoutParams(0, -2, 1f).apply {
        setMargins(dp(4), dp(3), dp(4), dp(3))
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
