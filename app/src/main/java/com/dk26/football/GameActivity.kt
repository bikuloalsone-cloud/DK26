package com.dk26.football

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import java.util.Locale

/** Match hors ligne : rendu 3D, commandes tactiles, tactiques et rapport de match. */
class GameActivity : Activity(), GameCommandListener {
    companion object {
        const val EXTRA_MATCH_SETUP = "com.dk26.football.MATCH_SETUP"
        private const val MATCH_DURATION_SECONDS = 90L * 60L
        private const val GAME_SECONDS_PER_REAL_SECOND = 15L
    }

    private lateinit var gameView: GLSurfaceView
    private lateinit var renderer: DK26Renderer
    private lateinit var statusText: TextView
    private lateinit var clockText: TextView
    private lateinit var staminaText: TextView
    private lateinit var staminaBar: ProgressBar
    private lateinit var setup: MatchSetup
    private lateinit var career: CareerProgress
    private lateinit var economy: PackEconomy
    private lateinit var clubProfile: ClubProfile
    private lateinit var audio: DK26AudioEngine
    private val handler = Handler(Looper.getMainLooper())
    private val renderHandler = Handler(Looper.getMainLooper())
    private var renderFrameIntervalMs = 22L
    private var seconds = 0L
    private var lastTick = 0L
    private var homeGoals = 0
    private var awayGoals = 0
    private var pressing = false
    private var lastAimX = 0f
    private var resultRecorded = false
    private var matchPaused = false

    /** Programme les images à la cadence du profil graphique sans effacer les images sautées. */
    private val renderPump = object : Runnable {
        override fun run() {
            if (!isFinishing && !resultRecorded && ::gameView.isInitialized) {
                gameView.requestRender()
                renderHandler.postDelayed(this, renderFrameIntervalMs)
            }
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            val now = SystemClock.elapsedRealtime()
            if (lastTick != 0L) {
                val elapsedRealSeconds = ((now - lastTick) / 1000L).coerceAtLeast(0L)
                seconds = (seconds + elapsedRealSeconds * GAME_SECONDS_PER_REAL_SECOND)
                    .coerceAtMost(MATCH_DURATION_SECONDS)
            }
            lastTick = now
            if (::renderer.isInitialized) renderer.setMatchMinute((seconds / 60L).toInt())
            clockText.text = String.format(
                Locale.ROOT,
                "MATCH %02d:%02d",
                seconds / 60,
                seconds % 60
            )
            if (seconds >= MATCH_DURATION_SECONDS) {
                finishMatch()
                return
            }
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemUi()

        setup = MatchSetup.fromJson(intent.getStringExtra(EXTRA_MATCH_SETUP))
            ?: MatchSetup(MatchSetup.Mode.QUICK_MATCH, "DK United", "Blue Comets")
        career = CareerProgress(this)
        economy = PackEconomy(this)
        clubProfile = ClubProfile(this)
        audio = DK26AudioEngine(this)

        val owned = career.load().roster.mapNotNull { id ->
            if (id == DelPieroStarEvent.PLAYER_ID) DelPieroStarEvent.player else DK26MarketCatalog.find(id)?.toFootballPlayer()
        }
        MatchTeamSetup.configure(owned, setup.difficulty, clubProfile.formation(), setup.awayTeam, setup.homeTeam)

        val root = FrameLayout(this)
        renderer = DK26Renderer()
        val savedStadium = getSharedPreferences("dk26_visual", MODE_PRIVATE)
            .getString("stadium_theme", "classic") ?: "classic"
        renderer.setStadiumTheme(savedStadium)
        val visualQuality = GameVisualSettings.load(this)
        renderer.setGraphicsQuality(visualQuality.id)
        renderFrameIntervalMs = visualQuality.frameIntervalMs
        val development = PlayerDevelopment(this)
        renderer.setDevelopmentBonuses(
            owned.associate { player ->
                player.id to PlayerDevelopment.Skill.entries.associate { skill ->
                    skill.action to development.ratingBonus(player.id, skill)
                }
            }
        )
        renderer.setTacticalMovementMultiplier(mentalityMultiplier())
        renderer.setTacticalStyle((mentalityMultiplier() - 1f) * 8f)
        renderer.onPlayerHud = { staminaRatio, playerName, action ->
            handler.post {
                if (!isFinishing && ::staminaText.isInitialized && ::staminaBar.isInitialized) {
                    val percent = (staminaRatio.coerceIn(0f, 1f) * 100f).toInt()
                    staminaBar.progress = percent
                    staminaText.text = "$playerName • ${action.replace('_', ' ')} • ENDURANCE $percent%"
                }
            }
        }
        renderer.onGoal = { event ->
            handler.post {
                if (isFinishing || resultRecorded) return@post
                audio.playGoal()
                if (event.position.z > 0f) homeGoals++ else awayGoals++
                updateScore("BUT !")
            }
        }
        renderer.onRestart = { message ->
            handler.post {
                if (!isFinishing && !resultRecorded) updateScore(message)
            }
        }
        gameView = GLSurfaceView(this).apply {
            setEGLContextClientVersion(2)
            setEGLConfigChooser(8, 8, 8, 8, 16, 0)
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
            preserveEGLContextOnPause = true
        }
        root.addView(gameView, FrameLayout.LayoutParams(-1, -1))

        val top = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        statusText = makeLabel("", 14f)
        top.addView(statusText)
        root.addView(top, FrameLayout.LayoutParams(-1, -2, Gravity.TOP).apply { topMargin = dp(5) })
        clockText = makeLabel("MATCH 00:00", 12f)
        root.addView(clockText, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply { setMargins(dp(8), dp(5), 0, 0) })

        val staminaRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        staminaText = makeLabel("ÉNERGIE 100% • IDLE", 10f)
        staminaRow.addView(staminaText, LinearLayout.LayoutParams(-2, -2))
        staminaBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 100
            progressTintList = android.content.res.ColorStateList.valueOf(Color.rgb(80, 220, 125))
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.argb(150, 20, 35, 28))
        }
        staminaRow.addView(staminaBar, LinearLayout.LayoutParams(dp(115), dp(10)).apply {
            leftMargin = dp(7)
        })
        top.addView(staminaRow)

        val stick = VirtualJoystickView(this).apply {
            onMove = { x, y ->
                if (kotlin.math.abs(x) > 0.10f) lastAimX = x.coerceIn(-1f, 1f)
                val multiplier = clubProfile.facilityBonus() * if (pressing) 1.12f else 1f
                gameView.queueEvent {
                    renderer.setMovementInput(
                        (x * multiplier).coerceIn(-1f, 1f),
                        (y * multiplier).coerceIn(-1f, 1f)
                    )
                }
            }
        }
        root.addView(stick, FrameLayout.LayoutParams(dp(150), dp(150), Gravity.BOTTOM or Gravity.START).apply { setMargins(dp(8), 0, 0, dp(8)) })
        root.addView(GameControlsOverlay(this, this), FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
        updateScore("${clubProfile.formation()} • ${clubProfile.mentality()}")
    }

    private fun mentalityMultiplier(): Float = when (clubProfile.mentality()) {
        "DÉFENSIF" -> 0.92f
        "OFFENSIF" -> 1.12f
        else -> 1f
    }

    override fun onGameCommand(command: GameCommand) {
        when (command) {
            GameCommand.PASS_SHORT -> kick("PASSE", SkillAction.QUICK_CONTROL) { renderer.passBall(aimX(), .35f) }
            GameCommand.PASS_THROUGH -> kick("PASSE EN PROFONDEUR", SkillAction.THROUGH_PASS) { renderer.throughPassBall(aimX(), .55f) }
            GameCommand.PASS_LONG -> kick("PASSE LONGUE", SkillAction.LONG_PASS) { renderer.longPassBall(aimX(), .72f) }
            GameCommand.CROSS -> kick("CENTRE", SkillAction.LONG_PASS) { renderer.crossBall(aimX(), .68f) }
            GameCommand.SHOOT -> kick("TIR", SkillAction.FINESSE_SHOT) { renderer.shootBall(aimX(), .65f, SkillAction.FINESSE_SHOT) }
            GameCommand.SHOOT_POWER -> kick("TIR PUISSANT", SkillAction.POWER_SHOT) { renderer.powerShotBall(aimX(), 1f) }
            GameCommand.SHOOT_PLACED -> kick("TIR PLACÉ", SkillAction.FINESSE_SHOT) { renderer.placedShotBall(aimX(), .62f) }
            GameCommand.SHOOT_CURVE -> kick("TIR ENROULÉ", SkillAction.FINESSE_SHOT) { renderer.placedShotBall(-aimX().coerceIn(-.85f, .85f), .75f) }
            GameCommand.SHOOT_VOLLEY -> kick("VOLÉE", SkillAction.AERIAL_DUEL) { renderer.shootBall(aimX(), .85f, SkillAction.AERIAL_DUEL) }
            GameCommand.HEADER -> attemptAction(
                "TÊTE RÉUSSIE",
                "TÊTE IMPOSSIBLE • BALLON HORS DE PORTÉE"
            ) { renderer.headerBall(aimX(), .62f) }
            GameCommand.SKILL_STEP_OVER -> performSkill(1, "PASSEMENT DE JAMBES")
            GameCommand.SKILL_ROULETTE -> performSkill(2, "ROULETTE")
            GameCommand.SKILL_ELASTICO -> performSkill(3, "ELASTICO")
            GameCommand.SKILL_RAINBOW -> performSkill(4, "SOMBRERO")
            GameCommand.SKILL_BALL_ROLL -> performSkill(5, "ROULÉ DE SEMELLE")
            GameCommand.SKILL_HEEL_TO_HEEL -> performSkill(6, "TALON-TALON")
            GameCommand.SKILL_DRAG_BACK -> performSkill(7, "DRAG BACK")
            GameCommand.TACKLE_STANDING -> attemptAction(
                "TACLE RÉUSSI",
                "TACLE IMPOSSIBLE • ADVERSAIRE TROP LOIN"
            ) { renderer.performTackle(false) }
            GameCommand.TACKLE_SLIDE -> attemptAction(
                "TACLE GLISSÉ RÉUSSI",
                "GLISSADE IMPOSSIBLE • VÉRIFIE LA DISTANCE"
            ) { renderer.performTackle(true) }
            GameCommand.PRESSING_ON -> {
                pressing = true
                renderer.setPressingActive(true)
                renderer.setTacticalMovementMultiplier(mentalityMultiplier() * 1.12f)
                show("PRESSING ACTIVÉ")
            }
            GameCommand.PRESSING_OFF -> {
                pressing = false
                renderer.setPressingActive(false)
                renderer.setTacticalMovementMultiplier(mentalityMultiplier())
                show("PRESSING ARRÊTÉ")
            }
            GameCommand.PLAN_DEFENSIVE -> setPlan("DÉFENSIF", .92f)
            GameCommand.PLAN_BALANCED -> setPlan("ÉQUILIBRÉ", 1f)
            GameCommand.PLAN_ATTACKING -> setPlan("OFFENSIF", 1.12f)
            GameCommand.SWITCH_PLAYER -> {
                gameView.queueEvent { renderer.switchControlledPlayer() }
                show("CHANGEMENT DE JOUEUR")
            }
            GameCommand.PAUSE_MATCH -> pauseMatch()
            GameCommand.END_MATCH -> finishMatch()
        }
    }

    private fun aimX(): Float = (lastAimX * 0.78f).coerceIn(-0.72f, 0.72f)

    private fun setPlan(name: String, multiplier: Float) {
        clubProfile.setMentality(name)
        renderer.setTacticalStyle((multiplier - 1f) * 8f)
        renderer.setTacticalMovementMultiplier(multiplier * if (pressing) 1.12f else 1f)
        show("PLAN DE JEU : $name")
    }

    private fun performSkill(move: Int, label: String) {
        attemptAction(
            "$label RÉUSSI",
            "$label REFUSÉ • NIVEAU, DISTANCE OU ENDURANCE INSUFFISANTS"
        ) { renderer.performSkillMove(move) }
    }

    private fun attemptAction(
        successMessage: String,
        failureMessage: String,
        action: () -> Boolean
    ) {
        gameView.queueEvent {
            val succeeded = action()
            handler.post {
                if (!isFinishing && !resultRecorded) {
                    show(if (succeeded) successMessage else failureMessage)
                }
            }
        }
    }

    private fun kick(label: String, action: SkillAction, run: () -> Unit) {
        audio.playKick()
        gameView.queueEvent { run() }
        show(label + " • " + action.name)
    }

    private fun updateScore(message: String) {
        statusText.text = "${setup.homeTeam}  $homeGoals — $awayGoals  ${setup.awayTeam} • $message"
    }

    private fun show(message: String) = updateScore(message)

    private fun pauseMatch() {
        if (resultRecorded || matchPaused || isFinishing) return
        matchPaused = true
        handler.removeCallbacks(tick)
        lastTick = 0L
        renderHandler.removeCallbacks(renderPump)
        if (::gameView.isInitialized) gameView.onPause()
        if (::audio.isInitialized) audio.pauseAmbient()

        AlertDialog.Builder(this)
            .setTitle("MATCH EN PAUSE")
            .setMessage("Le chronomètre et la simulation sont arrêtés.")
            .setCancelable(false)
            .setPositiveButton("REPRENDRE") { _, _ -> resumeMatch() }
            .setNegativeButton("ABANDONNER LE MATCH") { _, _ -> finishMatch() }
            .show()
    }

    private fun resumeMatch() {
        if (resultRecorded || !matchPaused) return
        matchPaused = false
        if (::gameView.isInitialized) {
            gameView.onResume()
            renderHandler.removeCallbacks(renderPump)
            renderHandler.post(renderPump)
        }
        if (::audio.isInitialized) audio.startAmbient()
        lastTick = SystemClock.elapsedRealtime()
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    private fun finishMatch() {
        if (resultRecorded) { finish(); return }
        resultRecorded = true
        matchPaused = false
        handler.removeCallbacks(tick)
        renderHandler.removeCallbacks(renderPump)
        career.recordResult(homeGoals, awayGoals)
        val won = homeGoals > awayGoals
        val drew = homeGoals == awayGoals
        val tokens = economy.awardMatchGems(setup.difficulty)
        val reward = if (won) 100 else if (drew) 50 else 25
        audio.playWhistle()
        audio.pauseAmbient()
        AlertDialog.Builder(this)
            .setTitle(if (won) "VICTOIRE DK26 !" else if (drew) "MATCH NUL" else "FIN DU MATCH")
            .setMessage("${setup.homeTeam}  $homeGoals — $awayGoals  ${setup.awayTeam}\n\nRécompenses : +$reward pièces et +$tokens tokens (difficulté ${setup.difficulty.name}).\nFormation : ${clubProfile.formation()} • Plan : ${clubProfile.mentality()}")
            .setCancelable(false)
            .setPositiveButton("CONTINUER") { _, _ -> finish() }
            .show()
    }

    private fun makeLabel(value: String, size: Float) = TextView(this).apply {
        text = value; textSize = size; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER; setPadding(dp(10), dp(6), dp(10), dp(6))
        background = GradientDrawable().apply { setColor(Color.argb(205, 5, 20, 12)); cornerRadius = dp(9).toFloat() }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    @Suppress("DEPRECATION")
    private fun hideSystemUi() {
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
    }

    override fun onResume() {
        super.onResume()
        if (::gameView.isInitialized && !matchPaused) {
            gameView.onResume()
            renderHandler.removeCallbacks(renderPump)
            if (!resultRecorded) renderHandler.post(renderPump)
        }
        if (::audio.isInitialized && !resultRecorded && !matchPaused) audio.startAmbient()
        if (::clockText.isInitialized && !resultRecorded && !matchPaused) {
            lastTick = SystemClock.elapsedRealtime(); handler.removeCallbacks(tick); handler.post(tick)
        }
    }

    override fun onPause() {
        handler.removeCallbacks(tick); lastTick = 0L
        renderHandler.removeCallbacks(renderPump)
        if (::gameView.isInitialized) gameView.onPause()
        if (::audio.isInitialized) audio.pauseAmbient()
        super.onPause()
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (resultRecorded) {
            super.onBackPressed()
        } else {
            pauseMatch()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        renderHandler.removeCallbacks(renderPump)
        if (::audio.isInitialized) audio.release()
        super.onDestroy()
    }
}
