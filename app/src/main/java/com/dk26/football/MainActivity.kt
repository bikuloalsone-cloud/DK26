
package com.dk26.football

import android.app.Activity
import android.content.pm.ActivityInfo
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.Locale
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class MainActivity : Activity() {

    private lateinit var gameView: GLSurfaceView
    private lateinit var renderer: DK26Renderer

    private var touchStartX = 0f
    private var touchStartY = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE

        renderer = DK26Renderer()

        gameView = GLSurfaceView(this).apply {
            setEGLContextClientVersion(2)
            setEGLConfigChooser(8, 8, 8, 8, 16, 0)
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }

        val root = FrameLayout(this)

        root.addView(
            gameView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        // Joystick virtuel
        val joystick = VirtualJoystickView(this)

        joystick.onMove = { horizontal, vertical ->
            gameView.queueEvent {
                renderer.setMovementInput(horizontal, vertical)
            }
        }

        val joystickSize =
            (326f * resources.displayMetrics.density).toInt()

        root.addView(
            joystick,
            FrameLayout.LayoutParams(
                joystickSize,
                joystickSize,
                Gravity.BOTTOM or Gravity.START
            )
        )

        // Glissement sur le terrain pour tirer
        gameView.setOnTouchListener { _, event ->

            when (event.actionMasked) {

                MotionEvent.ACTION_DOWN -> {
                    touchStartX = event.x
                    touchStartY = event.y
                    true
                }

                MotionEvent.ACTION_UP -> {
                    val dx = (event.x - touchStartX) /
                        gameView.width.coerceAtLeast(1)

                    val dy = (event.y - touchStartY) /
                        gameView.height.coerceAtLeast(1)

                    val distance = sqrt(dx * dx + dy * dy)

                    if (distance > 0.025f) {
                        val horizontalAim =
                            (dx * 2.4f).coerceIn(-0.85f, 0.85f)

                        val power =
                            (0.30f + distance * 1.8f)
                                .coerceIn(0.30f, 1f)

                        gameView.queueEvent {
                            renderer.shootBall(horizontalAim, power)
                        }
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> true
                else -> true
            }
        }

        setContentView(root)
    }

    override fun onPause() {
        super.onPause()
        if (::gameView.isInitialized) gameView.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (::gameView.isInitialized) gameView.onResume()
    }
}

internal class DK26Renderer : GLSurfaceView.Renderer {

    private var program = 0
    private var positionHandle = -1
    private var matrixHandle = -1
    private var colorHandle = -1

    private var pitchLightBuffer = 0
    private var pitchDarkBuffer = 0
    private var linesBuffer = 0
    private var stadiumBuffer = 0
    private var stadiumVertexCount = 0
    private var stadiumRoofBuffer = 0
    private var stadiumRoofVertexCount = 0
    private var blueSeatBuffer = 0
    private var blueSeatVertexCount = 0
    private var redSeatBuffer = 0
    private var redSeatVertexCount = 0
    private var floodlightBuffer = 0
    private var floodlightVertexCount = 0
    private var advertisingBoardBuffer = 0
    private var advertisingBoardVertexCount = 0
    private var goalFrameBuffer = 0
    private var goalFrameVertexCount = 0
    private var cornerFlagBuffer = 0
    private var cornerFlagVertexCount = 0
    private var ballBuffer = 0
    private var ballVertexCount = 0
    private var ballPanelBuffer = 0
    private var ballPanelVertexCount = 0
    private var ballRotationDegrees = 0f
    private var shadowBuffer = 0
    private var shadowVertexCount = 0
    private val shadowModelMatrix = FloatArray(16)
    private val shadowMvpMatrix = FloatArray(16)

    private val ballPhysics = BallPhysics()
    private val ballColor = floatArrayOf(0.96f, 0.96f, 0.91f, 1f)
    private val ballPanelColor = floatArrayOf(0.055f, 0.065f, 0.075f, 1f)
    private val shadowColor = floatArrayOf(0.008f, 0.018f, 0.012f, 0.30f)
    private val ballModelMatrix = FloatArray(16)
    private val ballMvpMatrix = FloatArray(16)

    private val goalFrames = listOf(
        BallGoalFrame(goalLineZ = -52.5f),
        BallGoalFrame(goalLineZ = 52.5f)
    )

    private val playerColliders = mutableListOf<BallPlayerCollider>()
    private val colliderByPlayerId = HashMap<String, BallPlayerCollider>()
    private val playerHomePositions = HashMap<String, Pair<Float, Float>>()
    private var aiKickCooldown = 0f
    private var tackleCooldown = 0f
    private var cpuTackleCooldown = 0f
    private var goalkeeperPossessionSeconds = 0f
    private var skillMoveCooldown = 0f
    private var skillMoveAnimationRemaining = 0f
    private var skillMoveAnimationAction = PlayerAction.DRIBBLE
    private var skillMoveElapsed = 0f
    private var skillMoveBallOffsetX = 0f
    private var skillMoveBallOffsetZ = 0f
    private var ballOwner: MatchPlayer? = null
    private var lastBallTouchTeam: TeamSide? = null
    private val offsidePlayersAtPass = HashSet<String>()
    private var offsideTeamAtPass: TeamSide? = null
    private var offsideExemptRestartTeam: TeamSide? = null
    private var pendingThrowInPlayer: MatchPlayer? = null
    private var throwInRemaining = 0f
    private val scriptedPlayerActions = HashMap<String, Pair<PlayerAction, Float>>()
    private var goalCelebrationRemaining = 0f
    private var pendingGoalRestart: TeamSide? = null
    private var cameraX = 0f
    private var cameraZ = 0f
    private var cameraInitialized = false
    private val stunnedCpuSeconds = HashMap<String, Float>()
    private val goalkeeperDiveSeconds = HashMap<String, Float>()
    private val goalkeeperDiveDirections = HashMap<String, Float>()
    private val staminaByPlayerId = HashMap<String, Float>()
    private val facingYawByPlayerId = HashMap<String, Float>()
    private var developmentBonuses: Map<String, Map<SkillAction, Int>> = emptyMap()

    private var pitchLightCount = 0
    private var pitchDarkCount = 0
    private var linesVertexCount = 0

    private data class PlayerBatch(
        val key: String,
        val bufferId: Int,
        var vertexCount: Int,
        val color: FloatArray,
        var stagingBuffer: FloatBuffer,
        var gpuCapacityBytes: Int
    )

    private data class AnimatedPlayer(
        val matchPlayer: MatchPlayer,
        val parts: List<PlayerGeometryPart>,
        val bindPositions: Map<PlayerBone, BonePosition>
    )

    private data class CpuPlayerBatch(
        val color: FloatArray,
        val vertices: FloatArrayBuilder
    )

    private data class StadiumGeometry(
        val structure: FloatArray,
        val roof: FloatArray,
        val blueSeats: FloatArray,
        val redSeats: FloatArray,
        val floodlights: FloatArray,
        val advertisingBoards: FloatArray,
        val goalFrames: FloatArray,
        val cornerFlags: FloatArray
    )

    private data class BonePartTransform(
        val bindPosition: BonePosition,
        val animatedBone: AnimatedBone
    )

    private val playerBatches = mutableListOf<PlayerBatch>()
    private val animatedPlayers = mutableListOf<AnimatedPlayer>()
    private val cpuPlayerBatches = LinkedHashMap<String, CpuPlayerBatch>()

    // Joueur contrôlé par le joystick
    private var controlledPlayer: MatchPlayer? = null
    private var controlledCollider: BallPlayerCollider? = null

    private var movementInputX = 0f
    private var movementInputY = 0f
    private var controlledVelocityX = 0f
    private var controlledVelocityZ = 0f
    @Volatile private var movementMultiplier = 1f
    @Volatile private var matchMinute = 0

    /** Synchronise la minute du match pour les qualités mentales de fin de rencontre. */
    fun setMatchMinute(minute: Int) {
        matchMinute = minute.coerceIn(0, 90)
    }
    @Volatile private var tacticalIntent = 0f
    @Volatile private var pressingActive = false
    @Volatile var onGoal: ((BallEvent) -> Unit)? = null
    @Volatile var onRestart: ((String) -> Unit)? = null
    @Volatile var onPlayerHud: ((Float, String, String) -> Unit)? = null
    private var playerHudAccumulator = 0f

    fun setTacticalMovementMultiplier(value: Float) {
        movementMultiplier = value.coerceIn(0.75f, 1.25f)
    }

    fun setTacticalStyle(value: Float) {
        tacticalIntent = value.coerceIn(-1f, 1f)
    }

    fun setPressingActive(active: Boolean) {
        pressingActive = active
    }

    fun setDevelopmentBonuses(bonuses: Map<String, Map<SkillAction, Int>>) {
        developmentBonuses = bonuses
    }

    private var currentControlledAction: PlayerAction? = null
    private var controlledFacingDirection: Float? = null
    private var controlledFacingRemaining = 0f

    private val projection = FloatArray(16)
    private val view = FloatArray(16)
    private val viewProjection = FloatArray(16)

    private var lastFrameNanos = 0L

    private val pitchLightColor =
        floatArrayOf(0.035f, 0.31f, 0.09f, 1f)

    private val pitchDarkColor =
        floatArrayOf(0.025f, 0.25f, 0.065f, 1f)

    private val lineColor =
        floatArrayOf(0.96f, 0.97f, 0.92f, 1f)

    @Volatile private var activeStadiumThemeId = "classic"
    @Volatile private var graphicsQuality = "balanced"
    @Volatile private var minimumFrameIntervalNanos = 22_222_222L

    /** Choisit un profil d'images/s et le niveau d'ombres pour ce téléphone. */
    fun setGraphicsQuality(qualityId: String) {
        graphicsQuality = when (qualityId.lowercase()) {
            "low" -> "low"
            "high" -> "high"
            else -> "balanced"
        }
        minimumFrameIntervalNanos = when (graphicsQuality) {
            "low" -> 33_333_333L
            "balanced" -> 22_222_222L
            else -> 0L
        }
    }
    private val stadiumColor = floatArrayOf(0.12f, 0.15f, 0.18f, 1f)
    private val stadiumRoofColor = floatArrayOf(0.025f, 0.04f, 0.06f, 1f)
    private val blueSeatColor = floatArrayOf(0.035f, 0.18f, 0.55f, 1f)
    private val redSeatColor = floatArrayOf(0.62f, 0.055f, 0.045f, 1f)
    private val floodlightColor = floatArrayOf(0.98f, 0.91f, 0.68f, 1f)
    private val advertisingBoardColor = floatArrayOf(0.05f, 0.36f, 0.28f, 1f)
    private val goalFrameColor = floatArrayOf(0.92f, 0.95f, 0.91f, 1f)
    private val cornerFlagColor = floatArrayOf(0.96f, 0.72f, 0.16f, 1f)

    /** Applique la palette du stade sélectionné au rendu 3D sans recréer les buffers OpenGL. */
    fun setStadiumTheme(themeId: String) {
        activeStadiumThemeId = StadiumThemeCatalog.find(themeId).id
        val theme = StadiumThemeCatalog.find(themeId)
        System.arraycopy(theme.concreteColor, 0, stadiumColor, 0, 4)
        System.arraycopy(theme.roofColor, 0, stadiumRoofColor, 0, 4)
        System.arraycopy(theme.seatPalette[0], 0, blueSeatColor, 0, 4)
        System.arraycopy(theme.seatPalette[1], 0, redSeatColor, 0, 4)
        System.arraycopy(theme.accentColor, 0, floodlightColor, 0, 4)
        System.arraycopy(theme.boardColor, 0, advertisingBoardColor, 0, 4)
        System.arraycopy(theme.accentColor, 0, cornerFlagColor, 0, 4)

        val light = when (theme.id) {
            "royal" -> floatArrayOf(0.10f, 0.22f, 0.36f, 1f)
            "africa" -> floatArrayOf(0.20f, 0.38f, 0.12f, 1f)
            "neon" -> floatArrayOf(0.08f, 0.32f, 0.40f, 1f)
            "sunset" -> floatArrayOf(0.42f, 0.22f, 0.12f, 1f)
            else -> floatArrayOf(0.035f, 0.31f, 0.09f, 1f)
        }
        val dark = when (theme.id) {
            "royal" -> floatArrayOf(0.05f, 0.12f, 0.25f, 1f)
            "africa" -> floatArrayOf(0.12f, 0.26f, 0.09f, 1f)
            "neon" -> floatArrayOf(0.035f, 0.18f, 0.25f, 1f)
            "sunset" -> floatArrayOf(0.28f, 0.13f, 0.08f, 1f)
            else -> floatArrayOf(0.025f, 0.25f, 0.065f, 1f)
        }
        System.arraycopy(light, 0, pitchLightColor, 0, 4)
        System.arraycopy(dark, 0, pitchDarkColor, 0, 4)
    }

    private val vertexShader = """
        attribute vec3 aPosition;
        uniform mat4 uMVP;
        varying float vLighting;

        void main() {
            gl_Position = uMVP * vec4(aPosition, 1.0);
            // Éclairage doux de sommet : les volumes gagnent un relief lisible
            // sans coûter une texture haute résolution aux téléphones modestes.
            vLighting = 0.78 + 0.22 * clamp(aPosition.y * 0.55 + 0.5, 0.0, 1.0);
        }
    """.trimIndent()

    private val fragmentShader = """
        precision mediump float;
        uniform vec4 uColor;
        varying float vLighting;

        void main() {
            gl_FragColor = vec4(uColor.rgb * vLighting, uColor.a);
        }
    """.trimIndent()

    // -------------------------------------------------
    // COMMANDE DU JOYSTICK
    // -------------------------------------------------

    fun setMovementInput(horizontal: Float, vertical: Float) {
        movementInputX = horizontal.coerceIn(-1f, 1f)
        movementInputY = vertical.coerceIn(-1f, 1f)
    }

    /** Passe au prochain joueur de champ bleu, comme le changement de joueur des jeux de football. */
    fun switchControlledPlayer() {
        val bluePlayers = animatedPlayers.filter {
            it.matchPlayer.team == TeamSide.BLUE &&
                it.matchPlayer.player.position != PlayerPosition.GOALKEEPER
        }
        if (bluePlayers.isEmpty()) return
        val previous = controlledPlayer
        val next = if (ballOwner?.team == TeamSide.RED) {
            // En phase défensive, sélectionne le défenseur disponible le plus proche du ballon.
            bluePlayers.minByOrNull {
                val dx = it.matchPlayer.x - ballPhysics.position.x
                val dz = it.matchPlayer.z - ballPhysics.position.z
                dx * dx + dz * dz
            }?.matchPlayer
        } else {
            val currentIndex = bluePlayers.indexOfFirst { it.matchPlayer === previous }
            bluePlayers[(currentIndex + 1).mod(bluePlayers.size)].matchPlayer
        } ?: return
        if (next === previous) return
        controlledPlayer = next
        controlledCollider = colliderByPlayerId[next.player.id]
        currentControlledAction = null
        movementInputX = 0f
        movementInputY = 0f
        controlledVelocityX = 0f
        controlledVelocityZ = 0f
    }

    /** Tentative de tacle : récupère le ballon si l'adversaire est réellement à portée. */
    fun performTackle(slide: Boolean): Boolean {
        if (tackleCooldown > 0f) return false
        val controlled = controlledPlayer ?: return false
        if (ballOwner?.team == TeamSide.BLUE) return false
        val opponent = (ballOwner?.takeIf { it.team == TeamSide.RED }?.let { owner ->
            animatedPlayers.firstOrNull { it.matchPlayer === owner }
        } ?: animatedPlayers
            .filter {
                it.matchPlayer.team == TeamSide.RED &&
                    it.matchPlayer.player.position != PlayerPosition.GOALKEEPER
            }
            .minByOrNull {
                val dx = it.matchPlayer.x - controlled.x
                val dz = it.matchPlayer.z - controlled.z
                dx * dx + dz * dz
            }) ?: return false
        val playerDx = opponent.matchPlayer.x - controlled.x
        val playerDz = opponent.matchPlayer.z - controlled.z
        val playerDistance = kotlin.math.sqrt(playerDx * playerDx + playerDz * playerDz)
        val ballDx = opponent.matchPlayer.x - ballPhysics.position.x
        val ballDz = opponent.matchPlayer.z - ballPhysics.position.z
        val ballDistance = kotlin.math.sqrt(ballDx * ballDx + ballDz * ballDz)
        val attributes = controlled.player.attributes
        val maxStamina = attributes.stamina.coerceIn(1, 99).toFloat()
        staminaByPlayerId[controlled.player.id] =
            ((staminaByPlayerId[controlled.player.id] ?: maxStamina) - if (slide) 7.5f else 4.0f).coerceAtLeast(0f)
        val tackleRating = if (slide) attributes.slidingTackle else attributes.standingTackle
        val tackleEffect = controlledSkillEffect(SkillAction.POWER_TACKLE)
        val interceptionEffect = controlledSkillEffect(SkillAction.INTERCEPTION)
        val styleBonus = (if (PlayStyle.POWER_TACKLE in controlled.player.playStyles) 0.10f else 0f) +
            (if (PlayStyle.INTERCEPTOR in controlled.player.playStyles) 0.08f else 0f)
        val tackleQuality = (0.52f + tackleRating / 270f + styleBonus +
            ((tackleEffect?.accuracyMultiplier ?: 1f) - 1f) * 0.08f +
            ((interceptionEffect?.accuracyMultiplier ?: 1f) - 1f) * 0.08f).coerceIn(0.52f, 0.97f)
        val reach = (if (slide) 3.25f else 2.25f) + tackleRating / 100f * 0.90f
        val ballReach = if (slide) 3.2f else 2.0f
        tackleCooldown = if (slide) 1.35f else 0.85f
        if (playerDistance > reach || ballDistance > ballReach) return false
        val roll = (System.nanoTime() % 1000L).toFloat() / 1000f
        if (roll > tackleQuality) {
            controlled.model.setAction(if (slide) PlayerAction.SLIDE_TACKLE else PlayerAction.DEFEND)
            skillMoveAnimationAction = if (slide) PlayerAction.SLIDE_TACKLE else PlayerAction.DEFEND
            skillMoveAnimationRemaining = if (slide) 0.76f else 0.42f
            currentControlledAction = skillMoveAnimationAction
            return false
        }
        ballOwner = controlled
        lastBallTouchTeam = controlled.team
        ballPhysics.control(
            BallVector3(
                controlled.x,
                ballPhysics.config.radius,
                controlled.z + 0.25f
            ),
            controlledCollider?.velocity ?: BallVector3.ZERO
        )
        skillMoveAnimationAction = if (slide) PlayerAction.SLIDE_TACKLE else PlayerAction.DEFEND
        skillMoveAnimationRemaining = if (slide) 0.76f else 0.42f
        skillMoveElapsed = 0f
        controlled.model.setAction(skillMoveAnimationAction)
        currentControlledAction = skillMoveAnimationAction
        opponent.matchPlayer.model.setAction(PlayerAction.TURN)
        return true
    }

    /** Geste technique animé : chaque mouvement possède sa propre pose et sa propre sortie de balle. */
    fun performSkillMove(move: Int): Boolean {
        if (skillMoveCooldown > 0f) return false
        val controlled = controlledPlayer ?: return false
        val profile = PlayerSkills.createProfile(controlled.player)
        val requiredLevel = when (move) {
            1 -> 1
            2 -> 3
            3 -> 4
            4 -> 5
            5 -> 2
            6 -> 3
            7 -> 2
            else -> return false
        }
        if (!PlayerSkills.canPerformSkillMove(profile, requiredLevel)) return false
        val ballDx = ballPhysics.position.x - controlled.x
        val ballDz = ballPhysics.position.z - controlled.z
        if (ballDx * ballDx + ballDz * ballDz > 5.76f || ballPhysics.position.y > 1.25f) return false

        val currentStamina = staminaByPlayerId[controlled.player.id] ?: profile.physical.toFloat()
        val skillCost = when (move) {
            1 -> 3.0f
            2 -> 5.0f
            3 -> 5.5f
            4 -> 7.0f
            5 -> 3.5f
            6 -> 5.0f
            else -> 3.5f
        }
        if (currentStamina < skillCost) return false
        staminaByPlayerId[controlled.player.id] = currentStamina - skillCost

        val defender = animatedPlayers
            .filter { it.matchPlayer.team == TeamSide.RED && it.matchPlayer.player.position != PlayerPosition.GOALKEEPER }
            .minByOrNull {
                val dx = it.matchPlayer.x - controlled.x
                val dz = it.matchPlayer.z - controlled.z
                dx * dx + dz * dz
            }
        val defenderDx = (defender?.matchPlayer?.x ?: controlled.x + 3f) - controlled.x
        val defenderDz = (defender?.matchPlayer?.z ?: controlled.z + 3f) - controlled.z
        val defenderDistance = sqrt(defenderDx * defenderDx + defenderDz * defenderDz)
        val escapeSide = if (defenderDx < 0f) 1f else -1f

        // Une feinte n'est pas automatiquement gagnante : technique et contrôle
        // affrontent la lecture défensive, les interceptions et le tacle adverse.
        if (defender != null && defenderDistance < 3.1f) {
            val dribbleEffect = controlledSkillEffect(SkillAction.TECHNICAL_DRIBBLE)
                ?: PlayerSkills.getEffect(profile, SkillAction.TECHNICAL_DRIBBLE)
            val defense = defender.matchPlayer.player.attributes
            val successChance = SkillMoveRules.successChance(
                dribbling = controlled.player.attributes.dribbling,
                ballControl = controlled.player.attributes.ballControl,
                agility = controlled.player.attributes.agility,
                skillMoves = controlled.player.skillMoves,
                defenderAwareness = defense.defensiveAwareness,
                defenderInterceptions = defense.interceptions,
                defenderAgility = defense.agility,
                defenderTackling = defense.standingTackle,
                controlMultiplier = dribbleEffect.controlMultiplier,
                requiredLevel = requiredLevel
            )
            if (kotlin.random.Random.nextFloat() > successChance) {
                // Feinte lue : le défenseur récupère la possession et le dribbleur
                // perd brièvement son équilibre, sans téléportation du ballon.
                ballOwner = defender.matchPlayer
                lastBallTouchTeam = defender.matchPlayer.team
                goalkeeperPossessionSeconds = 0f
                controlledVelocityX = 0f
                controlledVelocityZ = 0f
                controlled.model.setAction(PlayerAction.TURN)
                currentControlledAction = PlayerAction.TURN
                scriptedPlayerActions[controlled.player.id] = PlayerAction.TURN to 0.28f
                defender.matchPlayer.model.setAction(PlayerAction.DEFEND)
                skillMoveCooldown = 1.05f
                return false
            }
        }

        val action: PlayerAction
        val offsetX: Float
        val offsetZ: Float

        when (move) {
            1 -> {
                action = PlayerAction.STEP_OVER
                offsetX = escapeSide * 0.48f
                offsetZ = 0.60f
            }
            2 -> {
                action = PlayerAction.ROULETTE
                offsetX = escapeSide * 0.68f
                offsetZ = 0.30f
            }
            3 -> {
                action = PlayerAction.ELASTICO
                offsetX = -escapeSide * 0.72f
                offsetZ = 0.58f
            }
            4 -> {
                action = PlayerAction.RAINBOW_FLICK
                offsetX = escapeSide * 0.12f
                offsetZ = 0.62f
            }
            5 -> {
                action = PlayerAction.BALL_ROLL
                offsetX = escapeSide * 0.82f
                offsetZ = 0.18f
            }
            6 -> {
                action = PlayerAction.HEEL_TO_HEEL
                offsetX = -escapeSide * 0.14f
                offsetZ = 1.05f
            }
            else -> {
                action = PlayerAction.DRAG_BACK
                offsetX = escapeSide * 0.54f
                offsetZ = -0.48f
            }
        }

        skillMoveAnimationAction = action
        skillMoveAnimationRemaining = when (move) {
            1 -> 0.68f
            2 -> 0.82f
            3 -> 0.56f
            4 -> 0.88f
            5 -> 0.62f
            6 -> 0.72f
            else -> 0.60f
        }
        skillMoveElapsed = 0f
        skillMoveBallOffsetX = offsetX
        skillMoveBallOffsetZ = offsetZ
        controlled.model.setAction(action)
        currentControlledAction = action

        if (defender != null && defenderDistance < 3.1f && move != 4) {
            // La rotation plus longue de la roulette et de l'elastico ouvre davantage d'espace.
            val baseStun = when (move) {
                1 -> 0.48f
                2 -> 0.68f
                3 -> 0.60f
                5 -> 0.56f
                6 -> 0.50f
                else -> 0.52f
            }
            val defenderRecovery = (
                defender.matchPlayer.player.attributes.agility +
                    defender.matchPlayer.player.attributes.defensiveAwareness
                ) / 198f
            val stunDuration = (baseStun * (1.12f - defenderRecovery * 0.25f))
                .coerceIn(0.34f, 0.78f)
            stunnedCpuSeconds[defender.matchPlayer.player.id] = stunDuration
            defender.matchPlayer.model.setAction(PlayerAction.TURN)
        }

        lastBallTouchTeam = controlled.team

        // Chaque geste fait réellement gagner un peu de terrain au porteur.
        // L'amplitude est volontairement courte pour préserver le contrôle du ballon.
        val bodyShift = when (move) {
            1 -> 0.18f
            2 -> 0.25f
            3 -> 0.22f
            4 -> 0.10f
            5 -> 0.24f
            6 -> 0.20f
            else -> 0.19f
        }
        controlled.x = (controlled.x + offsetX * bodyShift).coerceIn(-32f, 32f)
        controlled.z = (controlled.z + offsetZ * bodyShift).coerceIn(-50f, 50f)
        controlledVelocityX = (controlledVelocityX + offsetX * 0.35f).coerceIn(-5.5f, 5.5f)
        controlledVelocityZ = (controlledVelocityZ + offsetZ * 0.35f).coerceIn(-5.5f, 5.5f)
        controlledCollider?.apply {
            position = BallVector3(controlled.x, colliderCenterHeight(controlled), controlled.z)
            velocity = BallVector3(controlledVelocityX, 0f, controlledVelocityZ)
        }

        if (move == 4) {
            // Le sombrero soulève réellement le ballon ; il quitte la possession jusqu'à sa retombée.
            ballOwner = null
            val flick = BallVector3(offsetX * 0.35f, 0f, 1f).normalized()
            ballPhysics.kick(flick, 0.34f, 0.58f)
        } else {
            ballOwner = controlled
            val touchDirection = BallVector3(offsetX, 0f, offsetZ).normalized()
            val touchPower = when (move) {
                1 -> 0.17f
                2 -> 0.22f
                5 -> 0.20f
                6 -> 0.29f
                7 -> 0.16f
                else -> 0.25f
            }
            // Une touche courte contourne le pied d'appui au lieu d'expédier le ballon loin.
            ballPhysics.kick(touchDirection, touchPower, 0.012f)
        }

        skillMoveCooldown = 1.05f
        return true
    }

    private fun controlledSkillEffect(action: SkillAction): SkillEffect? {
        val player = controlledPlayer?.player ?: return null
        val base = PlayerSkills.getEffect(PlayerSkills.createProfile(player), action)
        val clutch = HiddenPlayerTraits.lateMatchMultiplier(player.id, matchMinute)
        val composed = base.copy(
            powerMultiplier = base.powerMultiplier * clutch,
            accuracyMultiplier = base.accuracyMultiplier * clutch
        )
        val levelBonus = developmentBonuses[player.id]?.get(action) ?: 0
        if (levelBonus <= 0) return composed
        val trainedMultiplier = 1f + levelBonus.coerceIn(0, 20) / 100f
        return composed.copy(
            powerMultiplier = (composed.powerMultiplier * trainedMultiplier).coerceAtMost(1.50f),
            accuracyMultiplier = (composed.accuracyMultiplier * trainedMultiplier).coerceAtMost(1.50f),
            speedMultiplier = (composed.speedMultiplier * trainedMultiplier).coerceAtMost(1.50f),
            controlMultiplier = (composed.controlMultiplier * trainedMultiplier).coerceAtMost(1.50f)
        )
    }

    private fun applyControlledPower(action: SkillAction, base: Float): Float {
        val effect = controlledSkillEffect(action) ?: return base
        return (base * effect.powerMultiplier).coerceIn(0.10f, 1f)
    }

    private fun applyControlledAccuracy(horizontalAim: Float, action: SkillAction): Float {
        val player = controlledPlayer?.player ?: return horizontalAim.coerceIn(-0.85f, 0.85f)
        val profile = PlayerSkills.createProfile(player)
        val effect = controlledSkillEffect(action) ?: PlayerSkills.getEffect(profile, action)
        val ballSide = ballPhysics.position.x - controlledPlayer!!.x
        val ballIsOnLeft = if (controlledPlayer!!.team == TeamSide.BLUE) ballSide < -0.06f else ballSide > 0.06f
        val usesWeakFoot = when (player.preferredFoot) {
            PreferredFoot.BOTH -> false
            PreferredFoot.RIGHT -> ballIsOnLeft
            PreferredFoot.LEFT -> !ballIsOnLeft
        }
        val weakFoot = if (usesWeakFoot) PlayerSkills.getWeakFootAccuracy(profile) else 1f
        val quality = (effect.accuracyMultiplier * weakFoot).coerceIn(0.55f, 1.75f)
        val dispersion = (1.15f - quality / 1.75f).coerceIn(0.04f, 0.48f)
        val wobble = kotlin.math.sin(System.nanoTime() / 180_000_000.0).toFloat() * dispersion * 0.12f
        return (horizontalAim + wobble).coerceIn(-0.85f, 0.85f)
    }

    private fun playControlledAction(
        action: PlayerAction,
        duration: Float,
        horizontalAim: Float? = null
    ) {
        skillMoveAnimationAction = action
        skillMoveAnimationRemaining = duration
        skillMoveElapsed = 0f
        controlledFacingDirection = horizontalAim?.coerceIn(-0.85f, 0.85f)
        controlledFacingRemaining = if (horizontalAim != null) duration else 0f
        controlledPlayer?.model?.setAction(action)
        currentControlledAction = action
    }

    // -------------------------------------------------
    // INITIALISATION OPENGL
    // -------------------------------------------------

    override fun onSurfaceCreated(
        gl: GL10?,
        config: EGLConfig?
    ) {
        GLES20.glClearColor(0.025f, 0.12f, 0.045f, 1f)

        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_DITHER)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        program = createProgram(vertexShader, fragmentShader)

        if (program == 0) return

        positionHandle =
            GLES20.glGetAttribLocation(program, "aPosition")

        matrixHandle =
            GLES20.glGetUniformLocation(program, "uMVP")

        colorHandle =
            GLES20.glGetUniformLocation(program, "uColor")

        if (positionHandle < 0 ||
            matrixHandle < 0 ||
            colorHandle < 0
        ) {
            program = 0
            return
        }

        val pitch = buildPitch()

        pitchLightCount = pitch.first.size / 3
        pitchDarkCount = pitch.second.size / 3

        pitchLightBuffer = uploadStaticGeometry(pitch.first)
        pitchDarkBuffer = uploadStaticGeometry(pitch.second)

        val lines = buildPitchLines()

        linesVertexCount = lines.size / 3
        linesBuffer = uploadStaticGeometry(lines)

        val stadium = buildStadium()
        stadiumBuffer = uploadStaticGeometry(stadium.structure)
        stadiumVertexCount = stadium.structure.size / 3
        stadiumRoofBuffer = uploadStaticGeometry(stadium.roof)
        stadiumRoofVertexCount = stadium.roof.size / 3
        blueSeatBuffer = uploadStaticGeometry(stadium.blueSeats)
        blueSeatVertexCount = stadium.blueSeats.size / 3
        redSeatBuffer = uploadStaticGeometry(stadium.redSeats)
        redSeatVertexCount = stadium.redSeats.size / 3
        floodlightBuffer = uploadStaticGeometry(stadium.floodlights)
        floodlightVertexCount = stadium.floodlights.size / 3
        advertisingBoardBuffer = uploadStaticGeometry(stadium.advertisingBoards)
        advertisingBoardVertexCount = stadium.advertisingBoards.size / 3
        goalFrameBuffer = uploadStaticGeometry(stadium.goalFrames)
        goalFrameVertexCount = stadium.goalFrames.size / 3
        cornerFlagBuffer = uploadStaticGeometry(stadium.cornerFlags)
        cornerFlagVertexCount = stadium.cornerFlags.size / 3

        buildPlayers()

        val ballVertices = buildBallSphere()
        ballVertexCount = ballVertices.size / 3
        ballBuffer = uploadStaticGeometry(ballVertices)
        val ballPanels = buildBallPanels()
        ballPanelVertexCount = ballPanels.size / 3
        ballPanelBuffer = uploadStaticGeometry(ballPanels)

        val shadowVertices = buildShadowDisk()
        shadowVertexCount = shadowVertices.size / 3
        shadowBuffer = uploadStaticGeometry(shadowVertices)

        ballPhysics.reset(BallVector3(0f, 0.12f, 0f))

        lastFrameNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(
        gl: GL10?,
        width: Int,
        height: Int
    ) {
        val safeWidth = width.coerceAtLeast(1)
        val safeHeight = height.coerceAtLeast(1)

        GLES20.glViewport(0, 0, safeWidth, safeHeight)

        val aspect = safeWidth.toFloat() / safeHeight.toFloat()

        Matrix.perspectiveM(
            projection, 0, 48f, aspect, 0.5f, 220f
        )
        cameraInitialized = false
        updateCamera(0.016f)
    }

    // -------------------------------------------------
    // BOUCLE DE RENDU
    // -------------------------------------------------

    override fun onDrawFrame(gl: GL10?) {

        val now = System.nanoTime()
        val frameInterval = minimumFrameIntervalNanos
        // Skip before clearing the buffer, otherwise a throttled frame could flash black.
        if (frameInterval > 0L && lastFrameNanos != 0L && now - lastFrameNanos < frameInterval) return

        GLES20.glClear(
            GLES20.GL_COLOR_BUFFER_BIT or
                GLES20.GL_DEPTH_BUFFER_BIT
        )

        if (program == 0) return

        val deltaSeconds = if (lastFrameNanos == 0L) {
            0.016f
        } else {
            ((now - lastFrameNanos) / 1_000_000_000.0)
                .toFloat()
                .coerceIn(0f, 0.1f)
        }

        lastFrameNanos = now

        updateAnimatedPlayers(deltaSeconds)
        updateBall(deltaSeconds)
        updateCamera(deltaSeconds)

        GLES20.glUseProgram(program)

        drawStaticBuffer(
            stadiumBuffer,
            stadiumVertexCount,
            GLES20.GL_TRIANGLES,
            stadiumColor
        )
        drawStaticBuffer(
            stadiumRoofBuffer,
            stadiumRoofVertexCount,
            GLES20.GL_TRIANGLES,
            stadiumRoofColor
        )

        drawStaticBuffer(
            pitchLightBuffer,
            pitchLightCount,
            GLES20.GL_TRIANGLES,
            pitchLightColor
        )

        drawStaticBuffer(
            pitchDarkBuffer,
            pitchDarkCount,
            GLES20.GL_TRIANGLES,
            pitchDarkColor
        )

        GLES20.glLineWidth(2f)

        drawStaticBuffer(
            linesBuffer,
            linesVertexCount,
            GLES20.GL_LINES,
            lineColor
        )

        drawStaticBuffer(
            blueSeatBuffer,
            blueSeatVertexCount,
            GLES20.GL_TRIANGLES,
            blueSeatColor
        )
        drawStaticBuffer(
            redSeatBuffer,
            redSeatVertexCount,
            GLES20.GL_TRIANGLES,
            redSeatColor
        )
        drawStaticBuffer(
            floodlightBuffer,
            floodlightVertexCount,
            GLES20.GL_TRIANGLES,
            floodlightColor
        )
        drawStaticBuffer(
            advertisingBoardBuffer,
            advertisingBoardVertexCount,
            GLES20.GL_TRIANGLES,
            advertisingBoardColor
        )
        drawStaticBuffer(
            goalFrameBuffer,
            goalFrameVertexCount,
            GLES20.GL_TRIANGLES,
            goalFrameColor
        )
        drawStaticBuffer(
            cornerFlagBuffer,
            cornerFlagVertexCount,
            GLES20.GL_TRIANGLES,
            cornerFlagColor
        )

        // Les ombres coûtent plus cher sur les appareils modestes : profil économique = désactivées.
        if (graphicsQuality != "low") {
        // Ombres transparentes pour ancrer les joueurs et le ballon dans le terrain.
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        for (entry in animatedPlayers) {
            val action = entry.matchPlayer.model.animationController.getCurrentAction()
            val stretch = if (action == PlayerAction.SPRINT) 0.66f else if (action == PlayerAction.RUN) 0.58f else 0.48f
            drawShadow(entry.matchPlayer.x, entry.matchPlayer.z, 0.30f, stretch)
        }
        val ballPositionForShadow = ballPhysics.position
        val shadowHeight = (ballPositionForShadow.y - ballPhysics.config.radius).coerceAtLeast(0f)
        shadowColor[3] = (0.30f / (1f + shadowHeight * 0.72f)).coerceIn(0.08f, 0.30f)
        val ballShadowScale = (1f + shadowHeight * 0.10f).coerceIn(1f, 1.32f)
        drawShadow(
            ballPositionForShadow.x,
            ballPositionForShadow.z,
            0.15f * ballShadowScale,
            0.18f * ballShadowScale
        )
        shadowColor[3] = 0.30f
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)

        }
        for (batch in playerBatches) {
            drawStaticBuffer(
                batch.bufferId,
                batch.vertexCount,
                GLES20.GL_TRIANGLES,
                batch.color
            )
        }

        drawBall()

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    /** Caméra rapprochée qui suit le joueur actif comme dans un jeu de football mobile. */
    private fun updateCamera(deltaSeconds: Float) {
        val player = controlledPlayer
        val targetX = player?.x ?: 0f
        val targetZ = player?.z ?: 0f
        if (!cameraInitialized) {
            cameraX = targetX
            cameraZ = targetZ
            cameraInitialized = true
        } else {
            val follow = (deltaSeconds * 4.8f).coerceIn(0f, 1f)
            cameraX += (targetX - cameraX) * follow
            cameraZ += (targetZ - cameraZ) * follow
        }

        Matrix.setLookAtM(
            view, 0,
            cameraX * 0.92f, 22f, cameraZ - 26f,
            cameraX, 0.20f, cameraZ + 10f,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0)
    }

    /** Hauteur du centre des collisions selon le gabarit du joueur. */
    private fun colliderCenterHeight(player: MatchPlayer): Float =
        if (player.player.position == PlayerPosition.GOALKEEPER) 0.42f else 0.78f

    // -------------------------------------------------
    // CREATION DES JOUEURS
    // -------------------------------------------------

    private fun buildPlayers() {

        animatedPlayers.clear()
        playerColliders.clear()
        colliderByPlayerId.clear()
        playerHomePositions.clear()
        aiKickCooldown = 0f
        tackleCooldown = 0f
        cpuTackleCooldown = 0f
        skillMoveCooldown = 0f
        ballOwner = null
        stunnedCpuSeconds.clear()
        goalkeeperDiveSeconds.clear()
        goalkeeperDiveDirections.clear()
        staminaByPlayerId.clear()
        facingYawByPlayerId.clear()

        controlledPlayer = null
        controlledCollider = null
        currentControlledAction = null

        val teams = MatchTeamSetup.createMatch()

        var animationOffset = 0

        for (team in teams) {
            val blueStarter = if (team.side == TeamSide.BLUE) {
                team.players.filter { it.player.position != PlayerPosition.GOALKEEPER }
                    .maxByOrNull { it.player.overallRating }
            } else null
            for ((playerIndex, matchPlayer) in team.players.withIndex()) {

                val model = matchPlayer.model

                model.setAction(PlayerAction.RUN)

                model.update(
                    deltaSeconds = animationOffset * 0.003f,
                    movementSpeed = 0.85f
                )

                val bindPositions = buildBindPositions(
                    model.skeleton.bones
                )

                animatedPlayers.add(
                    AnimatedPlayer(
                        matchPlayer = matchPlayer,
                        parts = model.geometry.parts,
                        bindPositions = bindPositions
                    )
                )

                val keeperAttributes = matchPlayer.player.goalkeeper
                val isGoalkeeper = matchPlayer.player.position == PlayerPosition.GOALKEEPER
                val collider = BallPlayerCollider(
                    position = BallVector3(
                        matchPlayer.x,
                        colliderCenterHeight(matchPlayer),
                        matchPlayer.z
                    ),
                    radius = if (isGoalkeeper) 0.72f else 0.32f,
                    playerId = matchPlayer.player.id,
                    isGoalkeeper = isGoalkeeper,
                    goalkeeperHandling = keeperAttributes?.handling ?: 60,
                    goalkeeperReflexes = keeperAttributes?.reflexes ?: 60,
                    halfHeight = if (isGoalkeeper) 0f else 0.48f
                )

                playerColliders.add(collider)
                colliderByPlayerId[matchPlayer.player.id] = collider
                playerHomePositions[matchPlayer.player.id] = matchPlayer.x to matchPlayer.z
                staminaByPlayerId[matchPlayer.player.id] =
                    matchPlayer.player.attributes.stamina.coerceIn(1, 99).toFloat()

                // Le meilleur joueur de champ disponible est contrôlé au coup d'envoi.
                if (matchPlayer === blueStarter) {
                    controlledPlayer = matchPlayer
                    controlledCollider = collider
                }

                animationOffset++
            }
        }
    }

    // -------------------------------------------------
    // POSITIONS DE REPOS DES OS
    // -------------------------------------------------

    private fun buildBindPositions(
        definitions: List<BoneDefinition>
    ): Map<PlayerBone, BonePosition> {

        val positions = HashMap<PlayerBone, BonePosition>(
            definitions.size
        )

        for (definition in definitions) {

            val local = definition.bindPosition
            val parent = definition.parent

            val worldPosition = if (parent == null) {

                BonePosition(local.x, local.y, local.z)

            } else {

                val parentPosition = positions[parent]
                    ?: continue

                BonePosition(
                    parentPosition.x + local.x,
                    parentPosition.y + local.y,
                    parentPosition.z + local.z
                )
            }

            positions[definition.bone] = worldPosition
        }

        return positions
    }

    // -------------------------------------------------
    // DÉPLACEMENT DU JOUEUR CONTRÔLÉ
    // -------------------------------------------------

    private fun updateControlledPlayer(deltaSeconds: Float) {
        val scriptedAction = controlledPlayer?.player?.id?.let { scriptedPlayerActions[it] }
        if (scriptedAction != null) {
            controlledPlayer?.model?.setAction(scriptedAction.first)
            controlledCollider?.velocity = BallVector3.ZERO
            controlledVelocityX = 0f
            controlledVelocityZ = 0f
            return
        }
        if (goalCelebrationRemaining > 0f) {
            controlledCollider?.velocity = BallVector3.ZERO
            controlledVelocityX = 0f
            controlledVelocityZ = 0f
            return
        }
        val player = controlledPlayer ?: return
        val collider = controlledCollider ?: return
        val dt = deltaSeconds.coerceIn(0f, 0.05f)
        val inputLength = sqrt(
            movementInputX * movementInputX +
                movementInputY * movementInputY
        ).coerceAtMost(1f)

        skillMoveAnimationRemaining = (skillMoveAnimationRemaining - dt).coerceAtLeast(0f)
        controlledFacingRemaining = (controlledFacingRemaining - dt).coerceAtLeast(0f)
        if (controlledFacingRemaining <= 0f) controlledFacingDirection = null
        skillMoveElapsed += dt
        if (skillMoveAnimationRemaining <= 0f) {
            skillMoveBallOffsetX = 0f
            skillMoveBallOffsetZ = 0f
        }

        val profile = PlayerSkills.createProfile(player.player)
        val maxStamina = player.player.attributes.stamina.coerceIn(1, 99).toFloat()
        val currentStamina = staminaByPlayerId[player.player.id] ?: maxStamina
        val sprintIntent = inputLength > 0.86f && skillMoveAnimationRemaining <= 0f
        // Endurance réglée sur le temps de match accéléré (15 secondes de jeu par seconde réelle).
        val staminaChange = if (sprintIntent) -0.58f
            else if (inputLength > 0.08f) -0.12f
            else 0.20f
        val stamina = (currentStamina + staminaChange * dt).coerceIn(0f, maxStamina)
        staminaByPlayerId[player.player.id] = stamina

        val staminaRatio = stamina / maxStamina.coerceAtLeast(1f)
        val fatigueMultiplier = when {
            staminaRatio < 0.12f -> 0.72f
            staminaRatio < 0.30f -> 0.84f
            staminaRatio < 0.50f -> 0.93f
            else -> 1f
        }
        val speedRating = (0.88f + profile.speed / 650f).coerceIn(0.94f, 1.06f) * fatigueMultiplier
        val speedTrainingBonus = developmentBonuses[player.player.id]
            ?.get(SkillAction.SPEED_BURST) ?: 0
        val speedStyle = if (sprintIntent && staminaRatio > 0.12f) {
            PlayerSkills.getSprintMultiplier(profile, speedTrainingBonus)
        } else 1f

        val maxSpeed = 7.2f * movementMultiplier * speedRating * speedStyle
        val targetVelocityX = if (inputLength > 0.08f) movementInputX / inputLength * maxSpeed else 0f
        val targetVelocityZ = if (inputLength > 0.08f) movementInputY / inputLength * maxSpeed else 0f

        // Accélération, freinage et changement de direction selon l'agilité du joueur.
        val agility = player.player.attributes.agility.coerceIn(1, 99)
        val agileDribble = ballOwner === player && PlayStyle.AGILE_DRIBBLING in profile.playStyles
        val technicalDribble = ballOwner === player && PlayStyle.TECHNICAL_DRIBBLING in profile.playStyles
        val dribbleResponse = when {
            agileDribble -> 1.20f
            technicalDribble -> 1.10f
            else -> 1f
        }
        val acceleration = ((11.5f + agility * 0.095f) * dribbleResponse).coerceIn(12f, 24f)
        val braking = ((15f + agility * 0.065f) * dribbleResponse).coerceIn(15f, 25.5f)
        val response = if (inputLength > 0.08f) acceleration else braking
        val deltaVX = targetVelocityX - controlledVelocityX
        val deltaVZ = targetVelocityZ - controlledVelocityZ
        val velocityChange = sqrt(deltaVX * deltaVX + deltaVZ * deltaVZ)
        val maximumChange = response * dt
        if (velocityChange > maximumChange && velocityChange > 0.0001f) {
            val scale = maximumChange / velocityChange
            controlledVelocityX += deltaVX * scale
            controlledVelocityZ += deltaVZ * scale
        } else {
            controlledVelocityX = targetVelocityX
            controlledVelocityZ = targetVelocityZ
        }

        val nextX = player.x + controlledVelocityX * dt
        val nextZ = player.z + controlledVelocityZ * dt
        player.x = nextX.coerceIn(-32f, 32f)
        player.z = nextZ.coerceIn(-50f, 50f)
        if (player.x != nextX) controlledVelocityX = 0f
        if (player.z != nextZ) controlledVelocityZ = 0f

        val currentSpeed = sqrt(
            controlledVelocityX * controlledVelocityX +
                controlledVelocityZ * controlledVelocityZ
        )
        val normalizedSpeed = (currentSpeed / maxSpeed.coerceAtLeast(0.1f)).coerceIn(0f, 1.2f)
        val action = when {
            skillMoveAnimationRemaining > 0f -> skillMoveAnimationAction
            normalizedSpeed < 0.07f -> PlayerAction.IDLE
            sprintIntent && staminaRatio > 0.12f && normalizedSpeed > 0.55f -> PlayerAction.SPRINT
            ballOwner === player && agileDribble && normalizedSpeed > 0.07f -> PlayerAction.AGILE_DRIBBLE
            ballOwner === player && normalizedSpeed > 0.07f -> PlayerAction.DRIBBLE
            normalizedSpeed < 0.45f -> PlayerAction.WALK
            else -> PlayerAction.RUN
        }
        if (currentControlledAction != action) {
            player.model.setAction(action)
            currentControlledAction = action
        }

        playerHudAccumulator += dt
        if (playerHudAccumulator >= 0.20f) {
            playerHudAccumulator = 0f
            onPlayerHud?.invoke(staminaRatio, player.player.fullName, action.name)
        }

        // La vitesse réelle alimente les collisions et la conduite de balle.
        collider.velocity = BallVector3(controlledVelocityX, 0f, controlledVelocityZ)
        collider.position = BallVector3(player.x, colliderCenterHeight(player), player.z)
    }

    // -------------------------------------------------
    // INTELLIGENCE ARTIFICIELLE DES ÉQUIPES CPU
    // -------------------------------------------------

    /**
     * Les joueurs non contrôlés se replacent, proposent des solutions de passe
     * et l'adversaire le plus proche presse le ballon. Le comportement reste
     * volontairement léger pour préserver les téléphones modestes.
     */
    private fun updateCpuTeams(deltaSeconds: Float) {
        val dt = deltaSeconds.coerceIn(0f, 0.05f)
        if (dt <= 0f || goalCelebrationRemaining > 0f) return
        aiKickCooldown = (aiKickCooldown - dt).coerceAtLeast(0f)
        tackleCooldown = (tackleCooldown - dt).coerceAtLeast(0f)
        cpuTackleCooldown = (cpuTackleCooldown - dt).coerceAtLeast(0f)
        skillMoveCooldown = (skillMoveCooldown - dt).coerceAtLeast(0f)
        val stunnedIterator = stunnedCpuSeconds.keys.toList()
        stunnedIterator.forEach { id ->
            val left = (stunnedCpuSeconds[id] ?: 0f) - dt
            if (left <= 0f) stunnedCpuSeconds.remove(id) else stunnedCpuSeconds[id] = left
        }
        val diveIterator = goalkeeperDiveSeconds.keys.toList()
        diveIterator.forEach { id ->
            val left = (goalkeeperDiveSeconds[id] ?: 0f) - dt
            if (left <= 0f) {
                goalkeeperDiveSeconds.remove(id)
                goalkeeperDiveDirections.remove(id)
            } else goalkeeperDiveSeconds[id] = left
        }

        val ball = ballPhysics.position
        var distributingKeeper: MatchPlayer? = null
        val keeperCarrier = ballOwner?.takeIf {
            it.player.position == PlayerPosition.GOALKEEPER
        }
        if (keeperCarrier != null) {
            goalkeeperPossessionSeconds += dt
            if (goalkeeperPossessionSeconds >= 1.30f) {
                val attackDirection = if (keeperCarrier.team == TeamSide.BLUE) 1f else -1f
                val teammates = animatedPlayers.filter {
                    it.matchPlayer.team == keeperCarrier.team &&
                        it.matchPlayer.player.position != PlayerPosition.GOALKEEPER
                }
                val outletZ = keeperCarrier.z + attackDirection * 9f
                val receiver = teammates.minByOrNull {
                    val dx = it.matchPlayer.x
                    val dz = it.matchPlayer.z - outletZ
                    dx * dx + dz * dz
                }
                val direction = if (receiver != null) {
                    BallVector3(
                        receiver.matchPlayer.x - keeperCarrier.x,
                        0.16f,
                        receiver.matchPlayer.z - keeperCarrier.z
                    ).normalized()
                } else {
                    BallVector3(0f, 0.16f, attackDirection).normalized()
                }
                markOffsideAtPass(keeperCarrier.team)
                lastBallTouchTeam = keeperCarrier.team
                ballOwner = null
                ballPhysics.kick(direction, 0.64f, 0.24f)
                keeperCarrier.model.setAction(PlayerAction.LONG_PASS)
                distributingKeeper = keeperCarrier
                goalkeeperPossessionSeconds = 0f
                aiKickCooldown = 1.20f
            }
        } else {
            goalkeeperPossessionSeconds = 0f
        }
        val wingBackFormation = MatchTeamSetup.currentFormation() in setOf("3-5-2", "5-3-2")
        val redTeamPlayers = animatedPlayers.filter {
            it.matchPlayer.team == TeamSide.RED
        }
        val redPlayers = redTeamPlayers.filter {
            it.matchPlayer.player.position != PlayerPosition.GOALKEEPER
        }
        val blueSupport = animatedPlayers.filter {
            it.matchPlayer.team == TeamSide.BLUE && it.matchPlayer !== controlledPlayer
        }
        val nearestBlueDefender = blueSupport
            .filter { it.matchPlayer.player.position != PlayerPosition.GOALKEEPER }
            .minByOrNull {
                val dx = it.matchPlayer.x - ball.x
                val dz = it.matchPlayer.z - ball.z
                dx * dx + dz * dz
            }
        val redCarrier = ballOwner?.takeIf {
            it.team == TeamSide.RED &&
                it.player.position != PlayerPosition.GOALKEEPER
        }
        // Le porteur rouge reste la référence offensive, même si un coéquipier
        // traverse brièvement sa trajectoire ou se trouve plus près du ballon.
        val nearestRed = redCarrier?.let { carrier ->
            redPlayers.firstOrNull { it.matchPlayer === carrier }
        } ?: redPlayers.minByOrNull {
            val dx = it.matchPlayer.x - ball.x
            val dz = it.matchPlayer.z - ball.z
            dx * dx + dz * dz
        }

        // Le CPU peut réellement récupérer le ballon par un tacle/interception.
        val blueCarrier = ballOwner?.takeIf { it.team == TeamSide.BLUE }
        if (blueCarrier != null && nearestRed != null && cpuTackleCooldown <= 0f) {
            val defender = nearestRed.matchPlayer
            val dx = defender.x - blueCarrier.x
            val dz = defender.z - blueCarrier.z
            val defenderDistance = sqrt(dx * dx + dz * dz)
            val ballDx = defender.x - ball.x
            val ballDz = defender.z - ball.z
            val ballDistance = sqrt(ballDx * ballDx + ballDz * ballDz)
            if (defenderDistance < 1.55f && ballDistance < 1.85f) {
                val profile = PlayerSkills.createProfile(defender.player)
                val interception = PlayerSkills.getEffect(profile, SkillAction.INTERCEPTION)
                val styleBonus = if (PlayStyle.INTERCEPTOR in profile.playStyles) 0.13f else 0f
                val tackleChance = (0.20f +
                    defender.player.attributes.standingTackle / 160f +
                    (interception.accuracyMultiplier - 1f) * 0.16f +
                    styleBonus
                ).coerceIn(0.25f, 0.84f)
                val carrierId = blueCarrier.player.id
                if (kotlin.random.Random.nextFloat() < tackleChance) {
                    ballOwner = defender
                    lastBallTouchTeam = defender.team
                    defender.model.setAction(PlayerAction.DEFEND)
                    blueCarrier.model.setAction(PlayerAction.TURN)
                    stunnedCpuSeconds[carrierId] = 0.30f
                    // Le joueur bleu le plus proche reprend immédiatement la défense.
                    val replacement = animatedPlayers
                        .filter {
                            it.matchPlayer.team == TeamSide.BLUE &&
                                it.matchPlayer !== blueCarrier &&
                                it.matchPlayer.player.position != PlayerPosition.GOALKEEPER
                        }
                        .minByOrNull {
                            val sx = it.matchPlayer.x - ball.x
                            val sz = it.matchPlayer.z - ball.z
                            sx * sx + sz * sz
                        }
                    if (replacement != null) {
                        controlledPlayer = replacement.matchPlayer
                        controlledCollider = colliderByPlayerId[replacement.matchPlayer.player.id]
                        currentControlledAction = null
                        controlledVelocityX = 0f
                        controlledVelocityZ = 0f
                        movementInputX = 0f
                        movementInputY = 0f
                    }
                    cpuTackleCooldown = 1.05f
                } else {
                    cpuTackleCooldown = 0.48f
                }
            }
        }

        fun moveCpu(entry: AnimatedPlayer, targetX: Float, targetZ: Float, speedLimit: Float) {
            val player = entry.matchPlayer
            val collider = colliderByPlayerId[player.player.id]
            val scripted = scriptedPlayerActions[player.player.id]
            if (scripted != null) {
                player.model.setAction(scripted.first)
                if (collider != null) collider.velocity = BallVector3.ZERO
                return
            }
            if ((stunnedCpuSeconds[player.player.id] ?: 0f) > 0f) {
                entry.matchPlayer.model.setAction(PlayerAction.TURN)
                if (collider != null) collider.velocity = BallVector3.ZERO
                return
            }
            val oldX = player.x
            val oldZ = player.z
            val dx = targetX - player.x
            val dz = targetZ - player.z
            val distance = kotlin.math.sqrt(dx * dx + dz * dz)
            val maxStamina = player.player.attributes.stamina.coerceIn(1, 99).toFloat()
            val currentStamina = staminaByPlayerId[player.player.id] ?: maxStamina
            val staminaDelta = if (distance > 7f) -0.22f else 0.18f
            val stamina = (currentStamina + staminaDelta * dt).coerceIn(0f, maxStamina)
            staminaByPlayerId[player.player.id] = stamina
            val staminaRatio = stamina / maxStamina.coerceAtLeast(1f)
            val fatigue = if (staminaRatio < 0.15f) 0.76f else if (staminaRatio < 0.35f) 0.88f else 1f
            val maxStep = speedLimit * MatchTeamSetup.aiIntensity() * fatigue * dt
            if (distance > 0.08f) {
                val step = distance.coerceAtMost(maxStep)
                player.x = (player.x + dx / distance * step).coerceIn(-32f, 32f)
                player.z = (player.z + dz / distance * step).coerceIn(-50f, 50f)
                val diving = (goalkeeperDiveSeconds[player.player.id] ?: 0f) > 0f
                entry.matchPlayer.model.setAction(
                    if (diving) PlayerAction.GOALKEEPER_DIVE
                    else if (distance > 9f) PlayerAction.SPRINT
                    else if (distance > 7f) PlayerAction.RUN
                    else PlayerAction.WALK
                )
            } else {
                val diving = (goalkeeperDiveSeconds[player.player.id] ?: 0f) > 0f
                entry.matchPlayer.model.setAction(
                    if (diving) PlayerAction.GOALKEEPER_DIVE else PlayerAction.IDLE
                )
            }
            if (collider != null) {
                val diving = (goalkeeperDiveSeconds[player.player.id] ?: 0f) > 0f
                if (player.player.position == PlayerPosition.GOALKEEPER) {
                    collider.radius = if (diving) {
                        (1.02f + (player.player.goalkeeper?.diving ?: 70) / 430f).coerceIn(1.12f, 1.27f)
                    } else 0.72f
                }
                // En plongeon, le centre de collision monte pour intercepter aussi les tirs aériens.
                val colliderHeight = if (
                    player.player.position == PlayerPosition.GOALKEEPER && diving
                ) 0.96f else colliderCenterHeight(player)
                collider.position = BallVector3(player.x, colliderHeight, player.z)
                collider.velocity = BallVector3(
                    (player.x - oldX) / dt.coerceAtLeast(0.0001f),
                    0f,
                    (player.z - oldZ) / dt.coerceAtLeast(0.0001f)
                )
            }
        }

        // L'équipe rouge : un joueur presse, les autres protègent les espaces.
        redTeamPlayers.forEach { entry ->
            val player = entry.matchPlayer
            val home = playerHomePositions[player.player.id] ?: (player.x to player.z)
            if (player.player.position == PlayerPosition.GOALKEEPER) {
                // Le gardien ajuste sa ligne, anticipe les frappes et peut sortir sur le ballon.
                val gk = PlayerSkills.createProfile(player.player)
                val rush = PlayStyle.RUSH_OUT in gk.playStyles
                val redTimeToLine = if (kotlin.math.abs(ballPhysics.velocity.z) > 0.2f) {
                    ((52.0f - ball.z) / ballPhysics.velocity.z).coerceIn(0f, 1.25f)
                } else 0f
                val predictedCrossingX = (ball.x + ballPhysics.velocity.x * redTimeToLine).coerceIn(-3.4f, 3.4f)
                val danger = ball.z > 37f && ballPhysics.velocity.z > 0.8f && ball.y < 3.2f
                if (danger && (goalkeeperDiveSeconds[player.player.id] ?: 0f) <= 0f) {
                    val reflexEffect = PlayerSkills.getEffect(gk, SkillAction.REFLEX_SAVE)
                    goalkeeperDiveSeconds[player.player.id] =
                        (0.30f + reflexEffect.speedMultiplier.coerceIn(0.8f, 1.6f) * 0.38f).coerceIn(0.58f, 0.92f)
                    goalkeeperDiveDirections[player.player.id] = if (predictedCrossingX >= player.x) 1f else -1f
                }
                val keeperDiving = (goalkeeperDiveSeconds[player.player.id] ?: 0f) > 0f
                val keeperX = if (keeperDiving) predictedCrossingX else (ball.x * 0.82f).coerceIn(-3.35f, 3.35f)
                val rushStep = if (rush && ball.z > 34f && ball.z < 45f) 5.2f else 3.6f
                val keeperZ = (home.second - rushStep).coerceAtLeast(39f)
                val diving = (goalkeeperDiveSeconds[player.player.id] ?: 0f) > 0f
                moveCpu(entry, keeperX, keeperZ, if (diving) 8.2f else 4.8f)
                if (ballOwner === player) player.model.setAction(PlayerAction.GOALKEEPER_CATCH)
            } else if (entry === nearestRed && ballOwner === player) {
                // Le porteur rouge conduit le ballon et cherche une sortie latérale
                // lorsque le défenseur se rapproche, au lieu de foncer tout droit.
                val defender = nearestBlueDefender?.matchPlayer
                val defenderDistance = defender?.let {
                    val dx = it.x - player.x
                    val dz = it.z - player.z
                    sqrt(dx * dx + dz * dz)
                } ?: 12f
                val dribbling = player.player.attributes.dribbling.coerceIn(1, 99) / 99f
                val escapeSide = if (defender != null && defender.x >= player.x) -1f else 1f
                val pressureRatio = ((6.5f - defenderDistance) / 6.5f).coerceIn(0f, 1f)
                val escapeOffset = pressureRatio * (1.0f + dribbling * 2.4f)
                val forwardLane = (player.x * 0.18f).coerceIn(-2.8f, 2.8f)
                val targetX = (player.x + escapeSide * escapeOffset - forwardLane * 0.10f)
                    .coerceIn(-27f, 27f)
                val targetZ = (player.z - 14f).coerceAtLeast(-48f)
                val carrySpeed = 4.9f + dribbling * 0.55f
                moveCpu(entry, targetX, targetZ, carrySpeed)
            } else if (entry === nearestRed) {
                // Sans possession, l'attaquant reste derrière le ballon pour le presser.
                moveCpu(entry, ball.x, ball.z + 0.8f, 5.4f)
            } else {
                val wideAttacker = player.player.position == PlayerPosition.STRIKER ||
                    player.player.position == PlayerPosition.LEFT_WINGER ||
                    player.player.position == PlayerPosition.RIGHT_WINGER
                val wingBack = wingBackFormation &&
                    (player.player.position == PlayerPosition.LEFT_BACK ||
                        player.player.position == PlayerPosition.RIGHT_BACK)
                val forwardRun = when {
                    wideAttacker -> 5.5f
                    wingBack -> 4.0f
                    else -> 0f
                }
                val targetX = home.first + (ball.x * 0.12f).coerceIn(-4f, 4f)
                val targetZ = home.second - forwardRun +
                    ((ball.z - home.second) * 0.08f).coerceIn(-3f, 3f)
                moveCpu(entry, targetX, targetZ, 3.2f)
            }
        }

        // Les coéquipiers bleus se démarquent et leur gardien protège sa ligne.
        blueSupport.forEachIndexed { index, entry ->
            val player = entry.matchPlayer
            val home = playerHomePositions[player.player.id]
                ?: (player.x to player.z)
            if (player.player.position == PlayerPosition.GOALKEEPER) {
                val gk = PlayerSkills.createProfile(player.player)
                val rush = PlayStyle.RUSH_OUT in gk.playStyles
                val blueTimeToLine = if (kotlin.math.abs(ballPhysics.velocity.z) > 0.2f) {
                    ((-52.0f - ball.z) / ballPhysics.velocity.z).coerceIn(0f, 1.25f)
                } else 0f
                val predictedCrossingX = (ball.x + ballPhysics.velocity.x * blueTimeToLine).coerceIn(-3.4f, 3.4f)
                val danger = ball.z < -37f && ballPhysics.velocity.z < -0.8f && ball.y < 3.2f
                if (danger && (goalkeeperDiveSeconds[player.player.id] ?: 0f) <= 0f) {
                    val reflexEffect = PlayerSkills.getEffect(gk, SkillAction.REFLEX_SAVE)
                    goalkeeperDiveSeconds[player.player.id] =
                        (0.30f + reflexEffect.speedMultiplier.coerceIn(0.8f, 1.6f) * 0.38f).coerceIn(0.58f, 0.92f)
                    goalkeeperDiveDirections[player.player.id] = if (predictedCrossingX >= player.x) 1f else -1f
                }
                val keeperDiving = (goalkeeperDiveSeconds[player.player.id] ?: 0f) > 0f
                val keeperX = if (keeperDiving) predictedCrossingX else (ball.x * 0.82f).coerceIn(-3.35f, 3.35f)
                val rushStep = if (rush && ball.z < -34f && ball.z > -45f) 5.2f else 3.6f
                val keeperZ = (home.second + rushStep).coerceAtMost(-39f)
                val diving = (goalkeeperDiveSeconds[player.player.id] ?: 0f) > 0f
                moveCpu(entry, keeperX, keeperZ, if (diving) 8.2f else 4.8f)
                if (ballOwner === player) player.model.setAction(PlayerAction.GOALKEEPER_CATCH)
            } else if (ballOwner === player) {
                // Un porteur bleu non sélectionné continue à progresser vers le but adverse.
                moveCpu(entry, player.x, (player.z + 14f).coerceAtMost(48f), 4.9f)
            } else if (ballOwner?.team == TeamSide.RED && entry === nearestBlueDefender) {
                // Le premier défenseur presse davantage lorsque le plan collectif l'ordonne.
                val pressureSpeed = 4.7f * (if (pressingActive) 1.24f else 1f) *
                    (1f + tacticalIntent * 0.08f)
                moveCpu(entry, ball.x, ball.z - 0.85f, pressureSpeed)
            } else {
                val lane = if (index % 2 == 0) -1f else 1f
                val wingBack = wingBackFormation &&
                    (player.player.position == PlayerPosition.LEFT_BACK ||
                        player.player.position == PlayerPosition.RIGHT_BACK)
                val isAttacker = player.player.position == PlayerPosition.STRIKER ||
                    player.player.position == PlayerPosition.LEFT_WINGER ||
                    player.player.position == PlayerPosition.RIGHT_WINGER ||
                    player.player.position == PlayerPosition.ATTACKING_MIDFIELDER ||
                    wingBack
                val targetX = (
                    home.first * 0.72f + ball.x * 0.28f + lane * (2.2f + tacticalIntent * 0.6f)
                ).coerceIn(-29f, 29f)
                val attackDepth = tacticalIntent * (if (isAttacker) 5.5f else 2.5f) +
                    (if (wingBack) 3.5f else 0f)
                val targetZ = if (ballOwner?.team == TeamSide.RED) {
                    (home.second * 0.88f + ball.z * 0.12f + attackDepth * 0.35f).coerceIn(-46f, 46f)
                } else {
                    (home.second * 0.78f + (ball.z + 5f) * 0.22f + attackDepth).coerceIn(-46f, 46f)
                }
                moveCpu(entry, targetX, targetZ, 3.5f * (if (pressingActive) 1.08f else 1f))
            }
        }

        // L'IA garde la balle, progresse, combine avec un partenaire et choisit son moment de tir.
        if (aiKickCooldown <= 0f && nearestRed != null &&
            ballOwner === nearestRed.matchPlayer && ball.y < 1.8f
        ) {
            val carrier = nearestRed.matchPlayer
            val distanceToGoal = kotlin.math.abs(-52.5f - ball.z)
            val inShootingZone = ball.z < -25f && distanceToGoal < 28f
            val redPassingOptions = redPlayers.filter {
                it.matchPlayer !== carrier &&
                    it.matchPlayer.z < carrier.z - 3.0f &&
                    isReceiverOnside(it.matchPlayer, TeamSide.RED, ball.z)
            }
            // Choisit le partenaire selon la distance, la progression et l'espace
            // disponible, plutôt que de passer systématiquement au plus proche.
            val redDefenders = blueSupport.filter {
                it.matchPlayer.player.position != PlayerPosition.GOALKEEPER
            }
            val receiver = redPassingOptions.minByOrNull { entry ->
                val teammate = entry.matchPlayer
                val dx = teammate.x - carrier.x
                val dz = teammate.z - carrier.z
                val distance = sqrt(dx * dx + dz * dz)
                val forwardGain = (carrier.z - teammate.z).coerceAtLeast(0f)
                val nearestPressure = redDefenders.minOfOrNull { defender ->
                    val px = defender.matchPlayer.x - teammate.x
                    val pz = defender.matchPlayer.z - teammate.z
                    sqrt(px * px + pz * pz)
                } ?: 12f
                val spacePenalty = (5.5f - nearestPressure).coerceAtLeast(0f) * 1.35f
                val distancePenalty = distance * 0.62f
                val lateralPenalty = kotlin.math.abs(dx) * 0.16f
                distancePenalty + lateralPenalty + spacePenalty - forwardGain * 0.48f
            }
            val shotRoll = kotlin.random.Random.nextFloat()
            val shootingSkill = (
                carrier.player.attributes.finishing * 0.62f +
                    carrier.player.attributes.shotPower * 0.38f
                ) / 99f
            val shootingConfidence = (0.30f + shootingSkill * 0.42f +
                if (distanceToGoal < 17f) 0.16f else 0f).coerceIn(0.28f, 0.88f)
            val shouldShoot = inShootingZone &&
                (receiver == null || shotRoll < shootingConfidence)
            if (shouldShoot) {
                val aimX = (-ball.x / 35f).coerceIn(-0.52f, 0.52f)
                val profile = PlayerSkills.createProfile(carrier.player)
                val shotEffect = PlayerSkills.getEffect(profile, SkillAction.FINESSE_SHOT)
                val shotPower = (0.68f + carrier.player.attributes.shotPower / 310f).coerceIn(0.72f, 0.96f)
                val spread = (1.10f - shotEffect.accuracyMultiplier).coerceIn(0.02f, 0.28f)
                val adjustedAim = (aimX + (kotlin.random.Random.nextFloat() - 0.5f) * spread).coerceIn(-0.60f, 0.60f)
                markOffsideAtPass(TeamSide.RED)
                ballOwner = null
                ballPhysics.shoot(
                    direction = BallVector3(adjustedAim, 0f, -1f).normalized(),
                    power = shotPower,
                    lift = if (ball.z < -36f) 0.10f else 0.18f
                )
                carrier.model.setAction(PlayerAction.FINESSE_SHOT)
                aiKickCooldown = 1.8f
            } else if (receiver != null && (ball.z < 4f || shotRoll > 0.72f)) {
                val teammate = receiver.matchPlayer
                val dx = teammate.x - ball.x
                val dz = teammate.z - ball.z
                val distance = sqrt(dx * dx + dz * dz).coerceAtLeast(0.1f)
                val lead = (distance * 0.16f).coerceIn(0.8f, 4.0f)
                val passDirection = BallVector3(dx, 0f, dz - lead).normalized()
                markOffsideAtPass(TeamSide.RED)
                ballOwner = null
                ballPhysics.throughPass(passDirection, 0.52f)
                carrier.model.setAction(PlayerAction.LONG_PASS)
                aiKickCooldown = 1.15f
            }
        }
        distributingKeeper?.model?.setAction(PlayerAction.LONG_PASS)
    }

    /** Résout les contacts corps-à-corps pour empêcher les joueurs de se traverser. */
    private fun resolvePlayerCollisions() {
        for (i in 0 until animatedPlayers.size) {
            val first = animatedPlayers[i].matchPlayer
            for (j in i + 1 until animatedPlayers.size) {
                val second = animatedPlayers[j].matchPlayer
                var dx = first.x - second.x
                var dz = first.z - second.z
                var distanceSquared = dx * dx + dz * dz
                val firstKeeper = first.player.position == PlayerPosition.GOALKEEPER
                val secondKeeper = second.player.position == PlayerPosition.GOALKEEPER
                val minimumDistance = if (firstKeeper || secondKeeper) 0.92f else 0.78f
                if (distanceSquared >= minimumDistance * minimumDistance) continue

                if (distanceSquared < 0.0001f) {
                    dx = if (i % 2 == 0) 0.02f else -0.02f
                    dz = if (j % 2 == 0) 1f else -1f
                    distanceSquared = dx * dx + dz * dz
                }
                val distance = sqrt(distanceSquared).coerceAtLeast(0.001f)
                val overlap = minimumDistance - distance
                val nx = dx / distance
                val nz = dz / distance
                val firstResistance = 1f + first.player.attributes.strength / 100f
                val secondResistance = 1f + second.player.attributes.strength / 100f
                val resistanceTotal = firstResistance + secondResistance
                val firstShare = secondResistance / resistanceTotal
                val secondShare = firstResistance / resistanceTotal

                first.x = (first.x + nx * overlap * firstShare).coerceIn(-32f, 32f)
                first.z = (first.z + nz * overlap * firstShare).coerceIn(-50f, 50f)
                second.x = (second.x - nx * overlap * secondShare).coerceIn(-32f, 32f)
                second.z = (second.z - nz * overlap * secondShare).coerceIn(-50f, 50f)

                colliderByPlayerId[first.player.id]?.position = BallVector3(first.x, colliderCenterHeight(first), first.z)
                colliderByPlayerId[second.player.id]?.position = BallVector3(second.x, colliderCenterHeight(second), second.z)
                if (first === controlledPlayer) {
                    controlledVelocityX *= 0.72f
                    controlledVelocityZ *= 0.72f
                    colliderByPlayerId[first.player.id]?.velocity =
                        BallVector3(controlledVelocityX, 0f, controlledVelocityZ)
                } else if (second === controlledPlayer) {
                    controlledVelocityX *= 0.72f
                    controlledVelocityZ *= 0.72f
                    colliderByPlayerId[second.player.id]?.velocity =
                        BallVector3(controlledVelocityX, 0f, controlledVelocityZ)
                }

                if (first.team != second.team) {
                    val weaker = if (firstResistance < secondResistance) first else second
                    if (weaker === controlledPlayer) {
                        // Met à jour aussi le suivi d'action, sinon le joueur peut rester
                        // bloqué en animation TURN après la collision.
                        playControlledAction(PlayerAction.TURN, 0.18f)
                    } else {
                        weaker.model.setAction(PlayerAction.TURN)
                    }
                }
            }
        }
    }

    // -------------------------------------------------
    // ANIMATION DES 22 JOUEURS
    // -------------------------------------------------

    private fun updateAnimatedPlayers(deltaSeconds: Float) {

        if (goalCelebrationRemaining <= 0f && pendingThrowInPlayer == null) {
            updateControlledPlayer(deltaSeconds)
            updateCpuTeams(deltaSeconds)
            resolvePlayerCollisions()
        } else if (pendingThrowInPlayer != null) {
            pendingThrowInPlayer?.model?.setAction(PlayerAction.THROW_IN)
        }

        // Les animations scénarisées (ex. lancer de touche) résistent
        // aux changements d'action de l'IA pendant leur courte séquence.
        val scriptedIds = scriptedPlayerActions.keys.toList()
        scriptedIds.forEach { id ->
            val current = scriptedPlayerActions[id] ?: return@forEach
            val remaining = current.second - deltaSeconds.coerceAtLeast(0f)
            if (remaining <= 0f) {
                scriptedPlayerActions.remove(id)
            } else {
                scriptedPlayerActions[id] = current.first to remaining
                animatedPlayers.firstOrNull { it.matchPlayer.player.id == id }
                    ?.matchPlayer?.model?.setAction(current.first)
            }
        }

        // Réutilise les lots CPU entre les images pour limiter le garbage collector.
        cpuPlayerBatches.values.forEach { it.vertices.clear() }
        val groups = cpuPlayerBatches
        val transformed = FloatArray(3)

        for (animatedPlayer in animatedPlayers) {

            val matchPlayer = animatedPlayer.matchPlayer
            val model = matchPlayer.model

            val actualPlayerSpeed =
                colliderByPlayerId[matchPlayer.player.id]?.velocity?.length() ?: 0f
            val movementSpeed = (actualPlayerSpeed / 7.2f).coerceIn(0f, 1.5f)

            val animationDirection = when {
                matchPlayer.player.position == PlayerPosition.GOALKEEPER ->
                    (goalkeeperDiveDirections[matchPlayer.player.id] ?: 0f) *
                        if (matchPlayer.team == TeamSide.RED) -1f else 1f
                matchPlayer === controlledPlayer && controlledFacingRemaining > 0f ->
                    controlledFacingDirection ?: movementInputX
                matchPlayer === controlledPlayer && skillMoveAnimationRemaining > 0f ->
                    if (skillMoveBallOffsetX >= 0f) 1f else -1f
                matchPlayer === controlledPlayer -> movementInputX
                else -> (colliderByPlayerId[matchPlayer.player.id]?.velocity?.x ?: 0f)
                    .div(6f).coerceIn(-1f, 1f)
            }
            model.update(
                deltaSeconds = deltaSeconds,
                movementSpeed = movementSpeed,
                direction = animationDirection
            )

            val animatedBones = model.animatedBones
            if (animatedBones.isEmpty()) continue

            val redTeam = matchPlayer.team == TeamSide.RED
            val defaultYaw = if (redTeam) Math.PI.toFloat() else 0f
            val playerVelocity = colliderByPlayerId[matchPlayer.player.id]?.velocity ?: BallVector3.ZERO
            val targetYaw = when {
                // Pendant la préparation d'une passe ou d'un tir, la visée prime
                // sur l'inertie : le joueur arme bien vers sa cible.
                matchPlayer === controlledPlayer && controlledFacingRemaining > 0f ->
                    kotlin.math.atan2(
                        controlledFacingDirection ?: 0f,
                        if (redTeam) -1f else 1f
                    )
                playerVelocity.length() > 0.45f ->
                    kotlin.math.atan2(playerVelocity.x, playerVelocity.z)
                else -> defaultYaw
            }
            val previousYaw = facingYawByPlayerId[matchPlayer.player.id] ?: defaultYaw
            val yawDifference = kotlin.math.atan2(
                sin(targetYaw - previousYaw),
                cos(targetYaw - previousYaw)
            )
            val yawBlend = (deltaSeconds * 9f).coerceIn(0f, 1f)
            val playerYaw = previousYaw + yawDifference * yawBlend
            facingYawByPlayerId[matchPlayer.player.id] = playerYaw
            val facingCos = cos(playerYaw)
            val facingSin = sin(playerYaw)

            for (part in animatedPlayer.parts) {

                val vertices = part.vertices
                val color = part.color

                if (color.size < 4 || vertices.size < 9) continue

                val boneTransform = getPartBoneTransform(
                    part.name,
                    animatedPlayer.bindPositions,
                    animatedBones
                )

                val key = part.batchKey
                val batch = groups.getOrPut(key) {
                    CpuPlayerBatch(
                        color = color.copyOf(),
                        vertices = FloatArrayBuilder()
                    )
                }

                var index = 0

                while (index + 2 < vertices.size) {

                    val originalX = vertices[index]
                    val originalY = vertices[index + 1]
                    val originalZ = vertices[index + 2]

                    if (boneTransform != null) {
                        transformVertex(
                            originalX,
                            originalY,
                            originalZ,
                            boneTransform,
                            transformed
                        )
                    } else {
                        transformed[0] = originalX
                        transformed[1] = originalY
                        transformed[2] = originalZ
                    }

                    // Rotation complète autour de l'axe vertical :
                    // le joueur regarde réellement dans le sens de sa course.
                    val worldX = matchPlayer.x +
                        facingCos * transformed[0] +
                        facingSin * transformed[2]
                    val worldZ = matchPlayer.z -
                        facingSin * transformed[0] +
                        facingCos * transformed[2]

                    batch.vertices.add(
                        worldX,
                        transformed[1] + 0.025f,
                        worldZ
                    )

                    index += 3
                }
            }
        }

        updatePlayerGpuBuffers(groups)
    }

    // -------------------------------------------------
    // ASSOCIATION DES PARTIES DU CORPS AUX ARTICULATIONS
    // -------------------------------------------------

    private fun getPartBoneTransform(
        partName: String,
        bindPositions: Map<PlayerBone, BonePosition>,
        animatedBones: List<AnimatedBone>
    ): BonePartTransform? {

        val name = partName.lowercase(Locale.ROOT)

        val bone = when {

            name.contains("leftforearm") ->
                PlayerBone.LEFT_FOREARM

            name.contains("lefthand") ->
                PlayerBone.LEFT_HAND

            name.contains("leftupperarm") ||
                name.contains("leftsleeve") ->
                PlayerBone.LEFT_UPPER_ARM

            name.contains("leftshoulder") ||
                name.contains("leftarm") ->
                PlayerBone.LEFT_SHOULDER

            name.contains("rightforearm") ->
                PlayerBone.RIGHT_FOREARM

            name.contains("righthand") ->
                PlayerBone.RIGHT_HAND

            name.contains("rightupperarm") ||
                name.contains("rightsleeve") ->
                PlayerBone.RIGHT_UPPER_ARM

            name.contains("rightshoulder") ||
                name.contains("rightarm") ->
                PlayerBone.RIGHT_SHOULDER

            name.contains("leftfoot") ||
                name.contains("leftboot") ->
                PlayerBone.LEFT_FOOT

            name.contains("leftcalf") ||
                name.contains("leftsock") ->
                PlayerBone.LEFT_CALF

            name.contains("leftthigh") ||
                name.contains("leftleg") ->
                PlayerBone.LEFT_THIGH

            name.contains("rightfoot") ||
                name.contains("rightboot") ->
                PlayerBone.RIGHT_FOOT

            name.contains("rightcalf") ||
                name.contains("rightsock") ->
                PlayerBone.RIGHT_CALF

            name.contains("rightthigh") ||
                name.contains("rightleg") ->
                PlayerBone.RIGHT_THIGH

            name.contains("neck") ->
                PlayerBone.NECK

            name.contains("head") ||
                name.contains("jaw") ||
                name.contains("ear") ||
                name.contains("nose") ||
                name.contains("eye") ||
                name.contains("iris") ||
                name.contains("pupil") ||
                name.contains("eyebrow") ||
                name.contains("mouth") ||
                name.contains("lip") ||
                name.contains("hair") ||
                name.contains("beard") ||
                name.contains("cheek") ||
                name.contains("chin") ->
                PlayerBone.HEAD

            name.contains("torso") ||
                name.contains("chest") ||
                name.contains("jersey") ->
                PlayerBone.CHEST

            name.contains("shorts") ||
                name.contains("pelvis") ->
                PlayerBone.PELVIS

            else -> null
        } ?: return null

        val bindPosition = bindPositions[bone]
            ?: return null

        val animatedBone = animatedBones.firstOrNull {
            it.bone == bone
        } ?: return null

        return BonePartTransform(
            bindPosition = bindPosition,
            animatedBone = animatedBone
        )
    }

    // -------------------------------------------------
    // TRANSFORMATION DES SOMMETS AVEC LES OS
    // -------------------------------------------------

    private fun transformVertex(
        x: Float,
        y: Float,
        z: Float,
        transform: BonePartTransform,
        output: FloatArray
    ) {

        val bind = transform.bindPosition
        val animated = transform.animatedBone

        val localX = x - bind.x
        val localY = y - bind.y
        val localZ = z - bind.z

        val rotation = animated.rotation

        val cx = cos(rotation.x)
        val sx = sin(rotation.x)

        val cy = cos(rotation.y)
        val sy = sin(rotation.y)

        val cz = cos(rotation.z)
        val sz = sin(rotation.z)

        val x1 = localX
        val y1 = localY * cx - localZ * sx
        val z1 = localY * sx + localZ * cx

        val x2 = x1 * cy + z1 * sy
        val y2 = y1
        val z2 = -x1 * sy + z1 * cy

        val x3 = x2 * cz - y2 * sz
        val y3 = x2 * sz + y2 * cz

        output[0] = animated.position.x + x3
        output[1] = animated.position.y + y3
        output[2] = animated.position.z + z2
    }

    // -------------------------------------------------
    // BUFFERS GPU DES JOUEURS
    // -------------------------------------------------

    private fun updatePlayerGpuBuffers(
        groups: LinkedHashMap<String, CpuPlayerBatch>
    ) {

        for (batch in playerBatches) {
            batch.vertexCount = 0
        }

        for ((key, cpuBatch) in groups) {

            val data = cpuBatch.vertices.toArray()

            var gpuBatch = playerBatches.find {
                it.key == key
            }

            if (gpuBatch == null) {

                val upload = uploadDynamicGeometry(data, 0)
                val bufferId = upload.first

                if (bufferId != 0) {
                    gpuBatch = PlayerBatch(
                        key = key,
                        bufferId = bufferId,
                        vertexCount = data.size / 3,
                        color = cpuBatch.color,
                        stagingBuffer = upload.second,
                        gpuCapacityBytes = upload.third
                    )

                    playerBatches.add(gpuBatch)
                }

            } else {

                val upload = uploadDynamicGeometry(
                    data,
                    gpuBatch.bufferId,
                    gpuBatch.stagingBuffer,
                    gpuBatch.gpuCapacityBytes
                )
                gpuBatch.stagingBuffer = upload.second
                gpuBatch.gpuCapacityBytes = upload.third
                gpuBatch.vertexCount = data.size / 3
            }
        }
    }

    private fun uploadDynamicGeometry(
        vertices: FloatArray,
        existingBuffer: Int,
        existingStaging: FloatBuffer? = null,
        existingCapacityBytes: Int = 0
    ): Triple<Int, FloatBuffer, Int> {

        var bufferId = existingBuffer
        var capacityBytes = existingCapacityBytes
        if (vertices.isEmpty()) {
            val emptyBuffer = existingStaging ?: ByteBuffer
                .allocateDirect(3 * Float.SIZE_BYTES)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
            return Triple(bufferId, emptyBuffer, capacityBytes)
        }

        if (bufferId == 0) {
            val ids = IntArray(1)
            GLES20.glGenBuffers(1, ids, 0)
            bufferId = ids[0]
        }
        if (bufferId == 0) {
            val fallback = existingStaging ?: ByteBuffer
                .allocateDirect(vertices.size * Float.SIZE_BYTES)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
            return Triple(0, fallback, capacityBytes)
        }

        // Le FloatBuffer direct est conservé par lot GPU et redimensionné seulement si nécessaire.
        var staging = existingStaging
        if (staging == null || staging.capacity() < vertices.size) {
            val nextCapacity = maxOf(
                vertices.size,
                (staging?.capacity() ?: 0) * 2
            )
            staging = ByteBuffer
                .allocateDirect(nextCapacity * Float.SIZE_BYTES)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
        }

        staging.clear()
        staging.put(vertices)
        staging.position(0)
        staging.limit(vertices.size)

        val dataBytes = vertices.size * Float.SIZE_BYTES
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, bufferId)
        if (dataBytes > capacityBytes) {
            GLES20.glBufferData(
                GLES20.GL_ARRAY_BUFFER,
                dataBytes,
                staging,
                GLES20.GL_DYNAMIC_DRAW
            )
            capacityBytes = dataBytes
        } else {
            GLES20.glBufferSubData(
                GLES20.GL_ARRAY_BUFFER,
                0,
                dataBytes,
                staging
            )
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)

        staging.clear()
        return Triple(bufferId, staging, capacityBytes)
    }

    // -------------------------------------------------
    // COMMANDES DU BALLON
    // -------------------------------------------------

    fun shootBall(horizontalAim: Float, power: Float, action: SkillAction = SkillAction.FINESSE_SHOT) {
        (controlledPlayer?.team ?: ballOwner?.team)?.let { markOffsideAtPass(it) }
        lastBallTouchTeam = controlledPlayer?.team ?: ballOwner?.team ?: lastBallTouchTeam
        ballOwner = null
        val animation = when (action) {
            SkillAction.POWER_SHOT -> PlayerAction.POWER_SHOT
            SkillAction.FINESSE_SHOT -> PlayerAction.FINESSE_SHOT
            SkillAction.AERIAL_DUEL -> PlayerAction.VOLLEY
            else -> PlayerAction.SHOOT
        }
        val duration = when (animation) {
            PlayerAction.POWER_SHOT -> 0.96f
            PlayerAction.FINESSE_SHOT -> 0.78f
            PlayerAction.VOLLEY -> 0.72f
            else -> 0.85f
        }
        val accuracyAim = applyControlledAccuracy(horizontalAim, action)
        playControlledAction(animation, duration, accuracyAim)
        val direction = createBallDirection(accuracyAim)
        ballPhysics.shoot(
            direction = direction,
            power = applyControlledPower(action, power).coerceIn(0.25f, 1f),
            lift = if (action == SkillAction.POWER_SHOT) 0.08f else 0.12f
        )
    }

    /** Mémorise les joueurs en position de hors-jeu à l'instant précis de la passe. */
    private fun markOffsideAtPass(attackingTeam: TeamSide) {
        offsidePlayersAtPass.clear()
        offsideTeamAtPass = null
        if (offsideExemptRestartTeam == attackingTeam) {
            // Pas de hors-jeu direct sur touche, corner ou six mètres.
            offsideExemptRestartTeam = null
            return
        }
        offsideExemptRestartTeam = null
        offsideTeamAtPass = attackingTeam
        val defendingTeam = if (attackingTeam == TeamSide.BLUE) TeamSide.RED else TeamSide.BLUE
        val defenders = animatedPlayers
            .filter { it.matchPlayer.team == defendingTeam }
            .map { it.matchPlayer.z }
        val ballZ = ballPhysics.position.z
        val direction = if (attackingTeam == TeamSide.BLUE) 1f else -1f
        val currentCarrierId = ballOwner?.player?.id
        animatedPlayers.forEach { entry ->
            val player = entry.matchPlayer
            if (
                player.team == attackingTeam &&
                player.player.position != PlayerPosition.GOALKEEPER &&
                player.player.id != currentCarrierId &&
                OffsideRules.isOffside(
                    attackerZ = player.z,
                    ballZ = ballZ,
                    defendingPlayerZ = defenders,
                    attackDirection = direction
                )
            ) {
                offsidePlayersAtPass.add(player.player.id)
            }
        }
    }

    private fun clearOffsidePhase() {
        offsidePlayersAtPass.clear()
        offsideTeamAtPass = null
    }

    /** Le hors-jeu est sanctionné lorsqu'un joueur marqué intervient réellement sur le ballon. */
    private fun restartForOffside(offendingTeam: TeamSide) {
        val restartTeam = if (offendingTeam == TeamSide.BLUE) TeamSide.RED else TeamSide.BLUE
        val ball = ballPhysics.position
        val restartPlayer = animatedPlayers
            .filter {
                it.matchPlayer.team == restartTeam &&
                    it.matchPlayer.player.position != PlayerPosition.GOALKEEPER
            }
            .minByOrNull {
                val dx = it.matchPlayer.x - ball.x
                val dz = it.matchPlayer.z - ball.z
                dx * dx + dz * dz
            }?.matchPlayer ?: return

        val attackDirection = if (restartTeam == TeamSide.BLUE) 1f else -1f
        restartPlayer.x = ball.x.coerceIn(-30f, 30f)
        restartPlayer.z = (ball.z - attackDirection * 0.58f).coerceIn(-49f, 49f)
        colliderByPlayerId[restartPlayer.player.id]?.apply {
            position = BallVector3(restartPlayer.x, colliderCenterHeight(restartPlayer), restartPlayer.z)
            velocity = BallVector3.ZERO
        }

        clearOffsidePhase()
        offsideExemptRestartTeam = null
        pendingThrowInPlayer = null
        throwInRemaining = 0f
        scriptedPlayerActions.clear()
        ballOwner = restartPlayer
        lastBallTouchTeam = restartTeam
        ballPhysics.reset(
            BallVector3(
                restartPlayer.x,
                ballPhysics.config.radius,
                restartPlayer.z + attackDirection * 0.58f
            )
        )
        aiKickCooldown = 0.70f
        cpuTackleCooldown = 0.70f
        controlledVelocityX = 0f
        controlledVelocityZ = 0f
        movementInputX = 0f
        movementInputY = 0f
        skillMoveAnimationRemaining = 0f
        currentControlledAction = null
        restartPlayer.model.setAction(PlayerAction.FIRST_TOUCH)

        val blueControl = if (restartTeam == TeamSide.BLUE) {
            restartPlayer
        } else {
            animatedPlayers
                .filter {
                    it.matchPlayer.team == TeamSide.BLUE &&
                        it.matchPlayer.player.position != PlayerPosition.GOALKEEPER
                }
                .minByOrNull {
                    val dx = it.matchPlayer.x - restartPlayer.x
                    val dz = it.matchPlayer.z - restartPlayer.z
                    dx * dx + dz * dz
                }?.matchPlayer
        }
        if (blueControl != null) {
            controlledPlayer = blueControl
            controlledCollider = colliderByPlayerId[blueControl.player.id]
        }
        cameraInitialized = false
        onRestart?.invoke("COUP FRANC • HORS-JEU")
    }

    private fun isReceiverOnside(
        receiver: MatchPlayer,
        attackingTeam: TeamSide,
        ballZ: Float
    ): Boolean {
        val defendingTeam = if (attackingTeam == TeamSide.BLUE) TeamSide.RED else TeamSide.BLUE
        val defendingLine = animatedPlayers
            .filter { it.matchPlayer.team == defendingTeam }
            .map { it.matchPlayer.z }
        val direction = if (attackingTeam == TeamSide.BLUE) 1f else -1f
        return !OffsideRules.isOffside(
            attackerZ = receiver.z,
            ballZ = ballZ,
            defendingPlayerZ = defendingLine,
            attackDirection = direction
        )
    }

    private fun createTeammatePassDirection(horizontalAim: Float, lead: Float): BallVector3 {
        val carrier = controlledPlayer ?: return createBallDirection(horizontalAim)
        val ball = ballPhysics.position
        val candidates = animatedPlayers.filter {
            it.matchPlayer.team == TeamSide.BLUE &&
                it.matchPlayer !== carrier &&
                isReceiverOnside(it.matchPlayer, TeamSide.BLUE, ball.z)
        }
        val target = candidates.minByOrNull { entry ->
            val teammate = entry.matchPlayer
            val dx = teammate.x - ball.x
            val dz = teammate.z - ball.z
            val distance = sqrt(dx * dx + dz * dz)
            val forwardPenalty = if (dz < -2f) 1.35f else 0f
            val lanePenalty = kotlin.math.abs(dx - horizontalAim * 8f) * 0.16f
            distance + forwardPenalty + lanePenalty
        } ?: return createBallDirection(horizontalAim)

        val receiver = target.matchPlayer
        val dx = receiver.x - ball.x
        val dz = receiver.z - ball.z
        val distance = sqrt(dx * dx + dz * dz).coerceAtLeast(0.1f)
        val leadDistance = (distance * lead).coerceIn(0.4f, 5.5f)
        return BallVector3(
            dx + horizontalAim.coerceIn(-0.5f, 0.5f) * distance * 0.18f,
            0f,
            dz + leadDistance
        ).normalized()
    }

    fun passBall(horizontalAim: Float, power: Float = 0.35f) {
        (controlledPlayer?.team ?: ballOwner?.team)?.let { markOffsideAtPass(it) }
        lastBallTouchTeam = controlledPlayer?.team ?: ballOwner?.team ?: lastBallTouchTeam
        ballOwner = null
        val aim = applyControlledAccuracy(horizontalAim, SkillAction.QUICK_CONTROL)
        playControlledAction(PlayerAction.PASS, 0.52f, aim)
        val direction = createTeammatePassDirection(aim, 0.035f)
        ballPhysics.pass(direction, applyControlledPower(SkillAction.QUICK_CONTROL, power).coerceIn(0.15f, 0.65f))
    }

    fun throughPassBall(horizontalAim: Float, power: Float = 0.55f) {
        (controlledPlayer?.team ?: ballOwner?.team)?.let { markOffsideAtPass(it) }
        lastBallTouchTeam = controlledPlayer?.team ?: ballOwner?.team ?: lastBallTouchTeam
        ballOwner = null
        val aim = applyControlledAccuracy(horizontalAim, SkillAction.THROUGH_PASS)
        playControlledAction(PlayerAction.PASS, 0.52f, aim)
        val direction = createTeammatePassDirection(aim, 0.18f)
        ballPhysics.throughPass(direction, applyControlledPower(SkillAction.THROUGH_PASS, power).coerceIn(0.30f, 0.80f))
    }

    fun longPassBall(horizontalAim: Float, power: Float = 0.72f) {
        (controlledPlayer?.team ?: ballOwner?.team)?.let { markOffsideAtPass(it) }
        lastBallTouchTeam = controlledPlayer?.team ?: ballOwner?.team ?: lastBallTouchTeam
        ballOwner = null
        val aim = applyControlledAccuracy(horizontalAim, SkillAction.LONG_PASS)
        playControlledAction(PlayerAction.LONG_PASS, 0.74f, aim)
        val direction = createTeammatePassDirection(aim, 0.08f)
        ballPhysics.kick(
            direction = direction,
            power = applyControlledPower(SkillAction.LONG_PASS, power).coerceIn(0.45f, 0.90f),
            lift = 0.30f
        )
    }

    fun crossBall(side: Float, power: Float = 0.68f) {
        (controlledPlayer?.team ?: ballOwner?.team)?.let { markOffsideAtPass(it) }
        lastBallTouchTeam = controlledPlayer?.team ?: ballOwner?.team ?: lastBallTouchTeam
        ballOwner = null
        val aim = applyControlledAccuracy(side, SkillAction.LONG_PASS)
        playControlledAction(PlayerAction.CROSS, 0.82f, aim)
        val carrier = controlledPlayer
        val ball = ballPhysics.position
        val receiver = if (carrier == null) null else animatedPlayers
            .filter { it.matchPlayer.team == TeamSide.BLUE && it.matchPlayer !== carrier }
            .filter { it.matchPlayer.z - ball.z > 2f }
            .filter { isReceiverOnside(it.matchPlayer, TeamSide.BLUE, ball.z) }
            .minByOrNull {
                val dx = it.matchPlayer.x - ball.x
                val dz = it.matchPlayer.z - ball.z
                val distance = sqrt(dx * dx + dz * dz)
                distance + kotlin.math.abs(dx - aim * 9f) * 0.24f
            }
        val direction = if (receiver != null) {
            val dx = receiver.matchPlayer.x - ball.x
            val dz = receiver.matchPlayer.z - ball.z
            BallVector3(dx + aim * 1.4f, 0f, dz + 1.8f).normalized()
        } else createBallDirection(aim)
        ballPhysics.kick(
            direction = direction,
            power = applyControlledPower(SkillAction.LONG_PASS, power).coerceIn(0.40f, 0.85f),
            lift = 0.42f
        )
    }

    fun placedShotBall(horizontalAim: Float, power: Float = 0.62f) {
        (controlledPlayer?.team ?: ballOwner?.team)?.let { markOffsideAtPass(it) }
        lastBallTouchTeam = controlledPlayer?.team ?: ballOwner?.team ?: lastBallTouchTeam
        ballOwner = null
        val aim = applyControlledAccuracy(horizontalAim, SkillAction.FINESSE_SHOT)
        playControlledAction(PlayerAction.FINESSE_SHOT, 0.78f, aim)
        val direction = createBallDirection(aim)
        val profile = controlledPlayer?.player?.let { PlayerSkills.createProfile(it) }
        val curve = if (profile?.playStyles?.contains(PlayStyle.FINESSE_SHOT) == true) 5.2f else 3.5f
        ballPhysics.curveShoot(
            direction = direction,
            power = applyControlledPower(SkillAction.FINESSE_SHOT, power).coerceIn(0.35f, 0.80f),
            curve = curve,
            lift = 0.12f
        )
    }

    fun powerShotBall(horizontalAim: Float, power: Float = 1f) {
        shootBall(horizontalAim, power.coerceIn(0.70f, 1f), SkillAction.POWER_SHOT)
    }

    /** Tête jouable uniquement quand le ballon arrive réellement à portée aérienne. */
    fun headerBall(horizontalAim: Float, power: Float = 0.62f): Boolean {
        val player = controlledPlayer ?: return false
        val ball = ballPhysics.position
        if (ball.y !in 0.72f..2.65f) return false
        val dx = ball.x - player.x
        val dz = ball.z - player.z
        if (dx * dx + dz * dz > 3.24f) return false

        val action = SkillAction.AERIAL_DUEL
        val aim = applyControlledAccuracy(horizontalAim, action)
        val direction = BallVector3(aim, 0f, 1f).normalized()
        val effect = controlledSkillEffect(action)
            ?: PlayerSkills.getEffect(PlayerSkills.createProfile(player.player), action)

        // Heading, puissance physique et PlayStyle Aerial Threat donnent
        // une vraie différence entre les joueurs dans les duels aériens.
        val basePower = (power + player.player.attributes.heading / 500f).coerceIn(0.48f, 0.92f)
        val finalPower = (basePower * effect.powerMultiplier).coerceIn(0.42f, 1f)
        val goalZone = if (player.team == TeamSide.BLUE) ball.z > 33f else ball.z < -33f
        val lift = if (goalZone) 0.10f else 0.24f

        markOffsideAtPass(player.team)
        lastBallTouchTeam = player.team
        ballOwner = null
        playControlledAction(PlayerAction.HEADER, 0.68f, aim)
        ballPhysics.kick(direction, finalPower, lift)
        return true
    }

    private fun createBallDirection(horizontalAim: Float): BallVector3 {
        return BallVector3(horizontalAim.coerceIn(-0.85f, 0.85f), 0f, 1f).normalized()
    }

    private fun updateBall(deltaSeconds: Float) {
        if (goalCelebrationRemaining > 0f) {
            goalCelebrationRemaining = (goalCelebrationRemaining - deltaSeconds.coerceAtLeast(0f))
                .coerceAtLeast(0f)
            if (goalCelebrationRemaining <= 0f) {
                val scoringSide = pendingGoalRestart
                pendingGoalRestart = null
                if (scoringSide != null) resetForKickoff(scoringSide)
            }
            return
        }

        val thrower = pendingThrowInPlayer
        if (thrower != null) {
            throwInRemaining = (throwInRemaining - deltaSeconds.coerceAtLeast(0f)).coerceAtLeast(0f)
            val attackDirection = if (thrower.team == TeamSide.BLUE) 1f else -1f
            val handBallPosition = BallVector3(
                thrower.x,
                1.72f,
                thrower.z + attackDirection * 0.32f
            )
            ballPhysics.reset(handBallPosition)

            if (throwInRemaining <= 0f) {
                val teammates = animatedPlayers.filter {
                    it.matchPlayer.team == thrower.team &&
                        it.matchPlayer !== thrower &&
                        it.matchPlayer.player.position != PlayerPosition.GOALKEEPER
                }
                val receiver = teammates.minByOrNull {
                    val dx = it.matchPlayer.x - thrower.x
                    val dz = it.matchPlayer.z - thrower.z
                    val forwardPenalty = if ((it.matchPlayer.z - thrower.z) * attackDirection < 0f) 8f else 0f
                    dx * dx + dz * dz + forwardPenalty
                }
                val direction = if (receiver != null) {
                    BallVector3(
                        receiver.matchPlayer.x - thrower.x,
                        0.26f,
                        receiver.matchPlayer.z - thrower.z
                    ).normalized()
                } else {
                    BallVector3(0f, 0.26f, attackDirection).normalized()
                }
                lastBallTouchTeam = thrower.team
                offsideExemptRestartTeam = thrower.team
                ballOwner = null

                // Long Throw augmente réellement la distance, pondérée par la force.
                val throwProfile = PlayerSkills.createProfile(thrower.player)
                val longThrowBonus = PlayerSkills.getLongThrowMultiplier(throwProfile)
                val baseThrowPower = (0.28f +
                    thrower.player.attributes.strength.coerceIn(1, 99) / 300f).coerceIn(0.40f, 0.70f)
                val throwPower = (baseThrowPower * longThrowBonus).coerceIn(0.40f, 0.90f)
                val throwLift = if (PlayStyle.LONG_THROW in throwProfile.playStyles) 0.34f else 0.42f
                ballPhysics.kick(direction, throwPower, throwLift)
                thrower.model.setAction(PlayerAction.THROW_IN)
                scriptedPlayerActions[thrower.player.id] = PlayerAction.THROW_IN to 0.78f
                pendingThrowInPlayer = null
            }
            return
        }

        updateBallPossession(deltaSeconds)

        val events = ballPhysics.update(
            deltaSeconds = deltaSeconds,
            players = playerColliders,
            goals = goalFrames
        )

        // Une déviation par un adversaire modifie le dernier toucher réel,
        // indispensable pour décider entre corner et six mètres.
        events.lastOrNull {
            it.type in setOf(
                BallEventType.PLAYER_COLLISION,
                BallEventType.GOALKEEPER_SAVE,
                BallEventType.GOALKEEPER_CATCH
            ) && it.playerId != null
        }?.playerId?.let { playerId ->
            animatedPlayers.firstOrNull { it.matchPlayer.player.id == playerId }?.let { toucher ->
                lastBallTouchTeam = toucher.matchPlayer.team
            }
        }

        events.firstOrNull {
            it.type == BallEventType.GOALKEEPER_CATCH && it.playerId != null
        }?.playerId?.let { keeperId ->
            animatedPlayers.firstOrNull { it.matchPlayer.player.id == keeperId }?.let { keeper ->
                ballOwner = keeper.matchPlayer
                lastBallTouchTeam = keeper.matchPlayer.team
                goalkeeperPossessionSeconds = 0f
                keeper.matchPlayer.model.setAction(PlayerAction.GOALKEEPER_CATCH)
            }
        }

        ballRotationDegrees = (ballRotationDegrees +
            ballPhysics.velocity.length() * deltaSeconds * 175f) % 360f

        val goalsScored = events.filter { it.type == BallEventType.GOAL }
        goalsScored.forEach { event -> onGoal?.invoke(event) }
        goalsScored.firstOrNull()?.let { event ->
            val scoringSide = if (event.position.z > 0f) TeamSide.BLUE else TeamSide.RED
            startGoalCelebration(scoringSide)
        } ?: events.firstOrNull { it.type == BallEventType.OUT_OF_BOUNDS }?.let { event ->
            restartFromOutOfBounds(event.position)
        }
    }

    /** Arrête brièvement le jeu et anime les joueurs de l'équipe qui vient de marquer. */
    private fun startGoalCelebration(scoringSide: TeamSide) {
        ballOwner = null
        lastBallTouchTeam = scoringSide
        ballPhysics.reset(BallVector3(0f, ballPhysics.config.radius, 0f))
        pendingGoalRestart = scoringSide
        goalCelebrationRemaining = 2.2f
        controlledVelocityX = 0f
        controlledVelocityZ = 0f
        movementInputX = 0f
        movementInputY = 0f
        skillMoveAnimationRemaining = 0f
        skillMoveBallOffsetX = 0f
        skillMoveBallOffsetZ = 0f
        animatedPlayers.forEach { entry ->
            entry.matchPlayer.model.setAction(
                if (entry.matchPlayer.team == scoringSide) {
                    PlayerAction.GOAL_CELEBRATION
                } else {
                    PlayerAction.IDLE
                }
            )
        }
    }

    /** Reprise automatique correcte sur touche, corner ou six mètres. */
    private fun restartFromOutOfBounds(outPosition: BallVector3) {
        clearOffsidePhase()
        val config = ballPhysics.config
        val decision = MatchRestartRules.decide(
            outPosition = outPosition,
            lastTouchTeam = lastBallTouchTeam,
            pitchHalfWidth = config.pitchHalfWidth,
            pitchHalfLength = config.pitchHalfLength,
            ballRadius = config.radius
        )
        val side = decision.team
        val restartPosition = decision.ballPosition
        val goalKick = decision.type == MatchRestartType.GOAL_KICK
        offsideExemptRestartTeam = side
        val message = when (decision.type) {
            MatchRestartType.THROW_IN ->
                if (side == TeamSide.BLUE) "TOUCHE DK26" else "TOUCHE ADVERSE"
            MatchRestartType.CORNER ->
                if (side == TeamSide.BLUE) "CORNER DK26" else "CORNER ADVERSE"
            MatchRestartType.GOAL_KICK ->
                if (side == TeamSide.BLUE) "SIX MÈTRES DK26" else "SIX MÈTRES ADVERSE"
        }

        val candidates = animatedPlayers.filter { entry ->
            val isKeeper = entry.matchPlayer.player.position == PlayerPosition.GOALKEEPER
            entry.matchPlayer.team == side && (if (goalKick) isKeeper else !isKeeper)
        }
        val restartPlayer = candidates.minByOrNull {
            val dx = it.matchPlayer.x - restartPosition.x
            val dz = it.matchPlayer.z - restartPosition.z
            dx * dx + dz * dz
        }?.matchPlayer ?: return

        val attackDirection = if (side == TeamSide.BLUE) 1f else -1f
        val playerOffsetX = if (!goalKick) {
            if (restartPosition.x > 0f) -0.38f else 0.38f
        } else 0f
        restartPlayer.x = restartPosition.x + playerOffsetX
        restartPlayer.z = restartPosition.z - attackDirection * 0.62f
        colliderByPlayerId[restartPlayer.player.id]?.apply {
            position = BallVector3(restartPlayer.x, 0.42f, restartPlayer.z)
            velocity = BallVector3.ZERO
        }

        lastBallTouchTeam = side
        goalkeeperPossessionSeconds = 0f
        scriptedPlayerActions.clear()
        if (decision.type == MatchRestartType.THROW_IN) {
            pendingThrowInPlayer = restartPlayer
            throwInRemaining = 0.72f
            ballOwner = null
            ballPhysics.reset(
                BallVector3(
                    restartPlayer.x,
                    1.72f,
                    restartPlayer.z + attackDirection * 0.32f
                )
            )
            restartPlayer.model.setAction(PlayerAction.THROW_IN)
        } else {
            pendingThrowInPlayer = null
            throwInRemaining = 0f
            ballOwner = restartPlayer
            ballPhysics.reset(restartPosition)
        }
        aiKickCooldown = 0.65f
        cpuTackleCooldown = 0.65f
        controlledVelocityX = 0f
        controlledVelocityZ = 0f
        movementInputX = 0f
        movementInputY = 0f
        skillMoveAnimationRemaining = 0f
        skillMoveBallOffsetX = 0f
        skillMoveBallOffsetZ = 0f
        currentControlledAction = null
        restartPlayer.model.setAction(PlayerAction.FIRST_TOUCH)

        val blueControl = if (side == TeamSide.BLUE) {
            restartPlayer
        } else {
            animatedPlayers.filter {
                it.matchPlayer.team == TeamSide.BLUE &&
                    it.matchPlayer.player.position != PlayerPosition.GOALKEEPER
            }.minByOrNull {
                val dx = it.matchPlayer.x - restartPlayer.x
                val dz = it.matchPlayer.z - restartPlayer.z
                dx * dx + dz * dz
            }?.matchPlayer
        }
        if (blueControl != null) {
            controlledPlayer = blueControl
            controlledCollider = colliderByPlayerId[blueControl.player.id]
        }
        cameraInitialized = false
        onRestart?.invoke(message)
    }

    /** Replace les deux équipes et prépare un vrai engagement après chaque but. */
    private fun resetForKickoff(scoringSide: TeamSide) {
        clearOffsidePhase()
        offsideExemptRestartTeam = null
        pendingThrowInPlayer = null
        throwInRemaining = 0f
        scriptedPlayerActions.clear()
        goalCelebrationRemaining = 0f
        pendingGoalRestart = null
        animatedPlayers.forEach { entry ->
            val player = entry.matchPlayer
            val home = playerHomePositions[player.player.id] ?: (player.x to player.z)
            player.x = home.first
            player.z = home.second
            val collider = colliderByPlayerId[player.player.id]
            collider?.position = BallVector3(player.x, colliderCenterHeight(player), player.z)
            collider?.velocity = BallVector3.ZERO
            player.model.setAction(PlayerAction.IDLE)
        }

        controlledVelocityX = 0f
        controlledVelocityZ = 0f
        movementInputX = 0f
        movementInputY = 0f
        skillMoveAnimationRemaining = 0f
        skillMoveBallOffsetX = 0f
        skillMoveBallOffsetZ = 0f
        currentControlledAction = null

        val kickoffSide = if (scoringSide == TeamSide.BLUE) TeamSide.RED else TeamSide.BLUE
        val kickoffPlayer = animatedPlayers
            .filter {
                it.matchPlayer.team == kickoffSide &&
                    it.matchPlayer.player.position != PlayerPosition.GOALKEEPER
            }
            .minByOrNull {
                val dx = it.matchPlayer.x
                val dz = it.matchPlayer.z
                dx * dx + dz * dz
            }?.matchPlayer ?: return

        // Le joueur est placé juste derrière le ballon, face au but adverse.
        kickoffPlayer.x = 0f
        kickoffPlayer.z = if (kickoffSide == TeamSide.BLUE) -0.62f else 0.62f
        colliderByPlayerId[kickoffPlayer.player.id]?.position =
            BallVector3(kickoffPlayer.x, colliderCenterHeight(kickoffPlayer), kickoffPlayer.z)
        ballPhysics.reset(BallVector3(0f, ballPhysics.config.radius, 0f))
        ballOwner = kickoffPlayer
        goalkeeperPossessionSeconds = 0f
        kickoffPlayer.model.setAction(PlayerAction.FIRST_TOUCH)

        val blueControl = if (kickoffSide == TeamSide.BLUE) {
            kickoffPlayer
        } else {
            animatedPlayers
                .filter {
                    it.matchPlayer.team == TeamSide.BLUE &&
                        it.matchPlayer.player.position != PlayerPosition.GOALKEEPER
                }
                .minByOrNull {
                    val dx = it.matchPlayer.x
                    val dz = it.matchPlayer.z
                    dx * dx + dz * dz
                }?.matchPlayer
        }
        if (blueControl != null) {
            controlledPlayer = blueControl
            controlledCollider = colliderByPlayerId[blueControl.player.id]
        }
        cameraInitialized = false
    }

    /** Acquiert puis maintient le ballon près du pied avec une touche adaptée aux statistiques. */
    private fun updateBallPossession(deltaSeconds: Float) {
        val ball = ballPhysics.position
        if (ballOwner == null && ball.y < 1.15f && ballPhysics.velocity.length() < 5.8f) {
            // Tous les joueurs de champ peuvent recevoir une passe, pas seulement le joueur contrôlé.
            val candidates = animatedPlayers.filter {
                it.matchPlayer.player.position != PlayerPosition.GOALKEEPER
            }
            val nearest = candidates.minByOrNull {
                val dx = it.matchPlayer.x - ball.x
                val dz = it.matchPlayer.z - ball.z
                dx * dx + dz * dz
            }
            if (nearest != null) {
                val dx = nearest.matchPlayer.x - ball.x
                val dz = nearest.matchPlayer.z - ball.z
                if (dx * dx + dz * dz < 1.75f) {
                    // L'exception s'arrête dès qu'un joueur a contrôlé la remise en jeu.
                    if (offsideExemptRestartTeam != null) {
                        offsideExemptRestartTeam = null
                    }
                    val markedOffside = nearest.matchPlayer.player.id in offsidePlayersAtPass &&
                        nearest.matchPlayer.team == offsideTeamAtPass
                    if (markedOffside) {
                        restartForOffside(nearest.matchPlayer.team)
                        return
                    }
                    if (offsideTeamAtPass != null && nearest.matchPlayer.team != offsideTeamAtPass) {
                        clearOffsidePhase()
                    }
                    ballOwner = nearest.matchPlayer
                    nearest.matchPlayer.model.setAction(PlayerAction.FIRST_TOUCH)
                    if (nearest.matchPlayer.team == TeamSide.BLUE && nearest.matchPlayer !== controlledPlayer) {
                        // Le receveur devient immédiatement le joueur commandé, comme après une passe réussie.
                        controlledPlayer = nearest.matchPlayer
                        controlledCollider = colliderByPlayerId[nearest.matchPlayer.player.id]
                        currentControlledAction = PlayerAction.FIRST_TOUCH
                        controlledVelocityX = 0f
                        controlledVelocityZ = 0f
                        movementInputX = 0f
                        movementInputY = 0f
                        playControlledAction(PlayerAction.FIRST_TOUCH, 0.40f)
                    } else if (nearest.matchPlayer === controlledPlayer) {
                        playControlledAction(PlayerAction.FIRST_TOUCH, 0.40f)
                    } else if (nearest.matchPlayer.team == TeamSide.RED) {
                        // Bascule automatiquement sur le joueur bleu le mieux placé en défense.
                        val defender = animatedPlayers
                            .filter {
                                it.matchPlayer.team == TeamSide.BLUE &&
                                    it.matchPlayer.player.position != PlayerPosition.GOALKEEPER
                            }
                            .minByOrNull {
                                val sx = it.matchPlayer.x - ball.x
                                val sz = it.matchPlayer.z - ball.z
                                sx * sx + sz * sz
                            }
                        if (defender != null) {
                            controlledPlayer = defender.matchPlayer
                            controlledCollider = colliderByPlayerId[defender.matchPlayer.player.id]
                            currentControlledAction = null
                            controlledVelocityX = 0f
                            controlledVelocityZ = 0f
                            movementInputX = 0f
                            movementInputY = 0f
                        }
                    }
                }
            }
        }

        val owner = ballOwner ?: return
        lastBallTouchTeam = owner.team
        if (owner.player.position == PlayerPosition.GOALKEEPER) {
            val attackDirection = if (owner.team == TeamSide.BLUE) 1f else -1f
            ballPhysics.control(
                BallVector3(
                    owner.x,
                    1.18f,
                    owner.z + attackDirection * 1.42f
                ),
                BallVector3.ZERO
            )
            return
        }
        goalkeeperPossessionSeconds = 0f
        val controlled = owner === controlledPlayer
        val inputLength = sqrt(movementInputX * movementInputX + movementInputY * movementInputY)
        val direction = if (controlled && inputLength > 0.08f) {
            BallVector3(movementInputX / inputLength, 0f, movementInputY / inputLength)
        } else {
            BallVector3(0f, 0f, if (owner.team == TeamSide.BLUE) 1f else -1f)
        }
        val profile = PlayerSkills.createProfile(owner.player)
        val controlAction = if (controlled && inputLength > 0.08f) {
            SkillAction.TECHNICAL_DRIBBLE
        } else {
            SkillAction.QUICK_CONTROL
        }
        val effect = if (controlled) {
            controlledSkillEffect(controlAction) ?: PlayerSkills.getEffect(profile, controlAction)
        } else {
            PlayerSkills.getEffect(profile, controlAction)
        }
        val touchDistance = (0.82f - (effect.controlMultiplier - 1f) * 0.10f).coerceIn(0.58f, 0.86f)
        val skillDuration = when (skillMoveAnimationAction) {
            PlayerAction.STEP_OVER -> 0.68f
            PlayerAction.ROULETTE -> 0.82f
            PlayerAction.ELASTICO -> 0.56f
            PlayerAction.RAINBOW_FLICK -> 0.88f
            else -> 0.85f
        }
        val skillProgress = (skillMoveElapsed / skillDuration).coerceIn(0f, 1f)
        val moveEnvelope = if (controlled && skillMoveAnimationRemaining > 0f) {
            sin(skillProgress * Math.PI).toFloat()
        } else 0f
        val moveOffsetX = skillMoveBallOffsetX * moveEnvelope
        val moveOffsetZ = skillMoveBallOffsetZ * moveEnvelope
        val target = BallVector3(
            owner.x + direction.x * touchDistance + moveOffsetX,
            ballPhysics.config.radius,
            owner.z + direction.z * touchDistance + moveOffsetZ
        )
        val collider = colliderByPlayerId[owner.player.id]
        val inheritedVelocity = collider?.velocity ?: BallVector3.ZERO
        ballPhysics.control(target, inheritedVelocity * 0.82f)
    }

    // -------------------------------------------------
    // CONSTRUCTION DU BALLON
    // -------------------------------------------------

    /** Petits panneaux sombres intégrés à la sphère et tournant avec le ballon. */
    private fun buildBallPanels(): FloatArray {
        val output = FloatArrayBuilder(1600)
        val latitudeSegments = 10
        val longitudeSegments = 14
        fun point(theta: Double, phi: Double): FloatArray {
            val st = sin(theta)
            val radius = 1.018f
            return floatArrayOf(
                radius * (st * cos(phi)).toFloat(),
                radius * cos(theta).toFloat(),
                radius * (st * sin(phi)).toFloat()
            )
        }
        for (lat in 1 until latitudeSegments - 1) {
            val theta1 = Math.PI * lat / latitudeSegments
            val theta2 = Math.PI * (lat + 1) / latitudeSegments
            for (lon in 0 until longitudeSegments) {
                if ((lat * 7 + lon * 11) % 9 != 0) continue
                val phi1 = 2.0 * Math.PI * lon / longitudeSegments
                val phi2 = 2.0 * Math.PI * (lon + 1) / longitudeSegments
                val a = point(theta1, phi1)
                val b = point(theta2, phi1)
                val c = point(theta2, phi2)
                val d = point(theta1, phi2)
                output.add(
                    a[0], a[1], a[2], b[0], b[1], b[2], c[0], c[1], c[2],
                    a[0], a[1], a[2], c[0], c[1], c[2], d[0], d[1], d[2]
                )
            }
        }
        return output.toArray()
    }

    private fun buildBallSphere(): FloatArray {

        val output = FloatArrayBuilder(10 * 14 * 18)

        val latitudeSegments = 10
        val longitudeSegments = 14

        fun vertex(theta: Double, phi: Double): FloatArray {
            val st = sin(theta)

            return floatArrayOf(
                (st * cos(phi)).toFloat(),
                cos(theta).toFloat(),
                (st * sin(phi)).toFloat()
            )
        }

        for (lat in 0 until latitudeSegments) {

            val theta1 = Math.PI * lat / latitudeSegments
            val theta2 = Math.PI * (lat + 1) / latitudeSegments

            for (lon in 0 until longitudeSegments) {

                val phi1 = 2.0 * Math.PI * lon / longitudeSegments
                val phi2 = 2.0 * Math.PI * (lon + 1) / longitudeSegments

                val a = vertex(theta1, phi1)
                val b = vertex(theta2, phi1)
                val c = vertex(theta2, phi2)
                val d = vertex(theta1, phi2)

                output.add(
                    a[0], a[1], a[2],
                    b[0], b[1], b[2],
                    c[0], c[1], c[2]
                )

                output.add(
                    a[0], a[1], a[2],
                    c[0], c[1], c[2],
                    d[0], d[1], d[2]
                )
            }
        }

        return output.toArray()
    }

    private fun buildShadowDisk(): FloatArray {
        val vertices = FloatArrayBuilder(40 * 9)
        val segments = 40
        for (i in 0 until segments) {
            val a1 = 2.0 * Math.PI * i / segments
            val a2 = 2.0 * Math.PI * (i + 1) / segments
            vertices.add(
                0f, 0f, 0f,
                cos(a1).toFloat(), 0f, sin(a1).toFloat(),
                cos(a2).toFloat(), 0f, sin(a2).toFloat()
            )
        }
        return vertices.toArray()
    }

    private fun drawShadow(x: Float, z: Float, radiusX: Float, radiusZ: Float) {
        if (shadowBuffer == 0 || shadowVertexCount == 0) return
        Matrix.setIdentityM(shadowModelMatrix, 0)
        Matrix.translateM(shadowModelMatrix, 0, x, 0.038f, z)
        Matrix.scaleM(shadowModelMatrix, 0, radiusX, 1f, radiusZ)
        Matrix.multiplyMM(shadowMvpMatrix, 0, viewProjection, 0, shadowModelMatrix, 0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, shadowBuffer)
        GLES20.glEnableVertexAttribArray(positionHandle)
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 0, 0)
        GLES20.glUniformMatrix4fv(matrixHandle, 1, false, shadowMvpMatrix, 0)
        GLES20.glUniform4fv(colorHandle, 1, shadowColor, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, shadowVertexCount)
        GLES20.glDisableVertexAttribArray(positionHandle)
    }

    private fun drawBall() {

        if (ballBuffer == 0 || ballVertexCount == 0) return

        val ballPosition = ballPhysics.position

        Matrix.setIdentityM(ballModelMatrix, 0)

        Matrix.translateM(
            ballModelMatrix, 0,
            ballPosition.x,
            ballPosition.y,
            ballPosition.z
        )
        Matrix.rotateM(ballModelMatrix, 0, ballRotationDegrees, 1f, 0.35f, 0.15f)
        Matrix.scaleM(
            ballModelMatrix, 0,
            0.11f, 0.11f, 0.11f
        )

        Matrix.multiplyMM(
            ballMvpMatrix, 0,
            viewProjection, 0,
            ballModelMatrix, 0
        )

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ballBuffer)

        GLES20.glEnableVertexAttribArray(positionHandle)

        GLES20.glVertexAttribPointer(
            positionHandle,
            3,
            GLES20.GL_FLOAT,
            false,
            0,
            0
        )

        GLES20.glUniformMatrix4fv(
            matrixHandle, 1, false, ballMvpMatrix, 0
        )

        GLES20.glUniform4fv(colorHandle, 1, ballColor, 0)

        GLES20.glDrawArrays(
            GLES20.GL_TRIANGLES, 0, ballVertexCount
        )

        if (ballPanelBuffer != 0 && ballPanelVertexCount > 0) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ballPanelBuffer)
            GLES20.glEnableVertexAttribArray(positionHandle)
            GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 0, 0)
            GLES20.glUniformMatrix4fv(matrixHandle, 1, false, ballMvpMatrix, 0)
            GLES20.glUniform4fv(colorHandle, 1, ballPanelColor, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, ballPanelVertexCount)
            GLES20.glDisableVertexAttribArray(positionHandle)
        }

        GLES20.glDisableVertexAttribArray(positionHandle)
    }

    // -------------------------------------------------
    // TERRAIN
    // -------------------------------------------------

    /**
     * Petit stade procédural : tribunes en gradins et blocs de sièges.
     * Géométrie statique générée une seule fois au démarrage OpenGL.
     */
    private fun buildStadium(): StadiumGeometry {
        val structure = FloatArrayBuilder()
        val roof = FloatArrayBuilder()
        val blueSeats = FloatArrayBuilder()
        val redSeats = FloatArrayBuilder()
        val floodlights = FloatArrayBuilder()
        val advertisingBoards = FloatArrayBuilder()
        val goalFrames = FloatArrayBuilder()
        val cornerFlags = FloatArrayBuilder()
        val standRows = when (activeStadiumThemeId) {
            "royal" -> 7
            "africa" -> 5
            "neon" -> 6
            "sunset" -> 4
            else -> 6
        }

        // Panneaux périphériques à faible polygones, en quatre segments par côté.
        for (segment in 0 until 16) {
            val z0 = -50f + segment * 6.25f
            val z1 = z0 + 6.05f
            addBox(advertisingBoards, -34.75f, 0.28f, z0, -34.48f, 1.12f, z1)
            addBox(advertisingBoards, 34.48f, 0.28f, z0, 34.75f, 1.12f, z1)
        }
        for (segment in 0 until 8) {
            val x0 = -30f + segment * 7.5f
            val x1 = x0 + 7.25f
            addBox(advertisingBoards, x0, 0.28f, -52.82f, x1, 1.12f, -52.55f)
            addBox(advertisingBoards, x0, 0.28f, 52.55f, x1, 1.12f, 52.82f)
        }

        // Cadres de buts en volume, traverses et filet géométrique simplifié.
        for (goalZ in listOf(-52.5f, 52.5f)) {
            val direction = if (goalZ < 0f) -1f else 1f
            val backZ = goalZ + direction * 2.35f
            addBox(goalFrames, -3.78f, 0f, goalZ - 0.09f, -3.62f, 2.44f, goalZ + 0.09f)
            addBox(goalFrames, 3.62f, 0f, goalZ - 0.09f, 3.78f, 2.44f, goalZ + 0.09f)
            addBox(goalFrames, -3.78f, 2.28f, goalZ - 0.09f, 3.78f, 2.44f, goalZ + 0.09f)
            addBox(goalFrames, -3.62f, 0.06f, backZ - 0.07f, -3.50f, 2.36f, backZ + 0.07f)
            addBox(goalFrames, 3.50f, 0.06f, backZ - 0.07f, 3.62f, 2.36f, backZ + 0.07f)
            addBox(goalFrames, -3.62f, 2.24f, backZ - 0.07f, 3.62f, 2.36f, backZ + 0.07f)
            addBox(goalFrames, -3.62f, 0.04f, goalZ, 3.62f, 0.16f, backZ)
            for (i in 1 until 10) {
                val x = -3.62f + i * 0.724f
                addBox(goalFrames, x, 0.10f, backZ - 0.045f, x + 0.035f, 2.30f, backZ + 0.045f)
            }
            for (row in 1 until 6) {
                val y = row * 0.36f
                addBox(goalFrames, -3.58f, y, backZ - 0.045f, 3.58f, y + 0.025f, backZ + 0.045f)
            }
            for (i in 1 until 7) {
                val x = -3.62f + i * 1.03f
                addBox(goalFrames, x, 0.10f, goalZ + direction * 0.15f, x + 0.025f, 2.30f, backZ)
            }
        }

        // Drapeaux de coin : petit mât et triangle coloré pour chaque angle.
        for (x in listOf(-34f, 34f)) {
            for (z in listOf(-52.5f, 52.5f)) {
                addBox(cornerFlags, x - 0.035f, 0.05f, z - 0.035f, x + 0.035f, 2.0f, z + 0.035f)
                val direction = if (x < 0f) 1f else -1f
                val forward = if (z < 0f) 1f else -1f
                cornerFlags.add(
                    x, 1.92f, z,
                    x + direction * 0.78f, 1.63f, z,
                    x, 1.32f, z + forward * 0.18f
                )
            }
        }

        // Gradins latéraux.
        for (row in 0 until standRows) {
            val inner = 37.2f + row * 1.15f
            val outer = inner + 0.92f
            val bottom = 0.25f + row * 0.72f
            val top = bottom + 0.62f
            addBox(structure, -outer, bottom, -58f, -inner, top, 58f)
            addBox(structure, inner, bottom, -58f, outer, top, 58f)
            var z = -56f
            var seatIndex = 0
            while (z < 56f) {
                val target = if ((row + seatIndex) % 2 == 0) blueSeats else redSeats
                addBox(target, -outer + 0.12f, top, z, -inner - 0.12f, top + 0.34f, z + 1.45f)
                addBox(target, inner + 0.12f, top, z, outer - 0.12f, top + 0.34f, z + 1.45f)
                z += 3.1f
                seatIndex++
            }
        }

        // Gradins derrière les deux buts.
        for (row in 0 until standRows) {
            val inner = 54.2f + row * 1.15f
            val outer = inner + 0.92f
            val bottom = 0.25f + row * 0.72f
            val top = bottom + 0.62f
            addBox(structure, -35f, bottom, -outer, 35f, top, -inner)
            addBox(structure, -35f, bottom, inner, 35f, top, outer)
            var x = -33f
            var seatIndex = 0
            while (x < 33f) {
                val target = if ((row + seatIndex) % 2 == 0) blueSeats else redSeats
                addBox(target, x, top, -outer + 0.12f, x + 1.45f, top + 0.34f, -inner - 0.12f)
                addBox(target, x, top, inner + 0.12f, x + 1.45f, top + 0.34f, outer - 0.12f)
                x += 3.1f
                seatIndex++
            }
        }

        // Toiture périphérique du stade : couvertures latérales et derrière les buts.
        val roofBottom = when (activeStadiumThemeId) {
            "royal" -> 8.00f
            "africa" -> 6.65f
            "neon" -> 7.75f
            "sunset" -> 6.90f
            else -> 7.35f
        }
        val roofTop = roofBottom + 0.72f
        val beamBottom = roofBottom - 0.60f
        val beamTop = roofBottom + 0.10f
        val supportTop = roofBottom - 0.45f
        val fasciaBottom = roofBottom - 0.70f
        val fasciaTop = roofBottom - 0.10f
        val lightBottom = roofBottom - 0.23f
        val lightTop = roofBottom - 0.13f
        addBox(roof, -48f, roofBottom, -62f, -40f, roofTop, 62f)
        addBox(roof, 40f, roofBottom, -62f, 48f, roofTop, 62f)
        addBox(roof, -40f, roofBottom, -63f, 40f, roofTop, -55f)
        addBox(roof, -40f, roofBottom, 55f, 40f, roofTop, 63f)

        // Poutres maîtresses sous les deux longues tribunes.
        addBox(roof, -46f, beamBottom, -61f, -44.8f, beamTop, 61f)
        addBox(roof, 44.8f, beamBottom, -61f, 46f, beamTop, 61f)
        addBox(roof, -40f, beamBottom, -60f, 40f, beamTop, -58.8f)
        addBox(roof, -40f, beamBottom, 58.8f, 40f, beamTop, 60f)

        // Poteaux de soutien espacés pour donner de la profondeur aux tribunes.
        for (z in listOf(-52f, -26f, 0f, 26f, 52f)) {
            addBox(structure, -45.8f, 0.2f, z - 0.34f, -45.1f, supportTop, z + 0.34f)
            addBox(structure, 45.1f, 0.2f, z - 0.34f, 45.8f, supportTop, z + 0.34f)
        }
        for (x in listOf(-30f, -15f, 0f, 15f, 30f)) {
            addBox(structure, x - 0.34f, 0.2f, -59.6f, x + 0.34f, supportTop, -58.9f)
            addBox(structure, x - 0.34f, 0.2f, 58.9f, x + 0.34f, supportTop, 59.6f)
        }

        // Bandeau supérieur continu au-dessus des sièges.
        addBox(roof, -47.5f, fasciaBottom, -62f, -46.5f, fasciaTop, 62f)
        addBox(roof, 46.5f, fasciaBottom, -62f, 47.5f, fasciaTop, 62f)

        // Barres lumineuses fixées sous le toit, tournées vers la pelouse.
        for (z in listOf(-50f, -30f, -10f, 10f, 30f, 50f)) {
            addBox(floodlights, -43.8f, lightBottom, z - 0.72f, -41.0f, lightTop, z + 0.72f)
            addBox(floodlights, 41.0f, lightBottom, z - 0.72f, 43.8f, lightTop, z + 0.72f)
        }
        for (x in listOf(-28f, -14f, 0f, 14f, 28f)) {
            addBox(floodlights, x - 0.72f, lightBottom, -59.0f, x + 0.72f, lightTop, -56.8f)
            addBox(floodlights, x - 0.72f, lightBottom, 56.8f, x + 0.72f, lightTop, 59.0f)
        }

        return StadiumGeometry(
            structure = structure.toArray(),
            roof = roof.toArray(),
            blueSeats = blueSeats.toArray(),
            redSeats = redSeats.toArray(),
            floodlights = floodlights.toArray(),
            advertisingBoards = advertisingBoards.toArray(),
            goalFrames = goalFrames.toArray(),
            cornerFlags = cornerFlags.toArray()
        )
    }

    /** Ajoute un parallélépipède fermé, composé de 12 triangles. */
    private fun addBox(
        out: FloatArrayBuilder,
        left: Float, bottom: Float, nearZ: Float,
        right: Float, top: Float, farZ: Float
    ) {
        val a = floatArrayOf(left, bottom, nearZ)
        val b = floatArrayOf(right, bottom, nearZ)
        val c = floatArrayOf(right, top, nearZ)
        val d = floatArrayOf(left, top, nearZ)
        val e = floatArrayOf(left, bottom, farZ)
        val f = floatArrayOf(right, bottom, farZ)
        val g = floatArrayOf(right, top, farZ)
        val h = floatArrayOf(left, top, farZ)
        fun tri(p: FloatArray, q: FloatArray, r: FloatArray) {
            out.add(p[0], p[1], p[2], q[0], q[1], q[2], r[0], r[1], r[2])
        }
        tri(a, b, c); tri(a, c, d)
        tri(e, g, f); tri(e, h, g)
        tri(a, e, f); tri(a, f, b)
        tri(d, c, g); tri(d, g, h)
        tri(a, d, h); tri(a, h, e)
        tri(b, f, g); tri(b, g, c)
    }

    private fun buildPitch(): Pair<FloatArray, FloatArray> {

        val light = FloatArrayBuilder()
        val dark = FloatArrayBuilder()

        for (i in 0 until 10) {

            val left = -34f + i * 6.8f
            val right = left + 6.8f

            val destination = if (i % 2 == 0) light else dark

            addRectangle(
                destination,
                left, -52.5f,
                right, 52.5f,
                0.015f
            )
        }

        return Pair(light.toArray(), dark.toArray())
    }

    private fun addRectangle(
        list: FloatArrayBuilder,
        left: Float,
        nearZ: Float,
        right: Float,
        farZ: Float,
        y: Float
    ) {
        list.add(
            left, y, nearZ,
            right, y, nearZ,
            left, y, farZ,

            right, y, nearZ,
            right, y, farZ,
            left, y, farZ
        )
    }

    // -------------------------------------------------
    // LIGNES ET BUTS
    // -------------------------------------------------

    private fun buildPitchLines(): FloatArray {

        val lines = FloatArrayBuilder()
        val y = 0.045f

        addLine(lines, -34f, y, -52.5f, 34f, y, -52.5f)
        addLine(lines, 34f, y, -52.5f, 34f, y, 52.5f)
        addLine(lines, 34f, y, 52.5f, -34f, y, 52.5f)
        addLine(lines, -34f, y, 52.5f, -34f, y, -52.5f)

        addLine(lines, -34f, y, 0f, 34f, y, 0f)
        addCircle(lines, 0f, y, 0f, 9.15f)

        addLine(lines, -20.16f, y, -52.5f, -20.16f, y, -36f)
        addLine(lines, 20.16f, y, -52.5f, 20.16f, y, -36f)
        addLine(lines, -20.16f, y, -36f, 20.16f, y, -36f)

        addLine(lines, -20.16f, y, 52.5f, -20.16f, y, 36f)
        addLine(lines, 20.16f, y, 52.5f, 20.16f, y, 36f)
        addLine(lines, -20.16f, y, 36f, 20.16f, y, 36f)

        addLine(lines, -9.16f, y, -52.5f, -9.16f, y, -47f)
        addLine(lines, 9.16f, y, -52.5f, 9.16f, y, -47f)
        addLine(lines, -9.16f, y, -47f, 9.16f, y, -47f)

        addLine(lines, -9.16f, y, 52.5f, -9.16f, y, 47f)
        addLine(lines, 9.16f, y, 52.5f, 9.16f, y, 47f)
        addLine(lines, -9.16f, y, 47f, 9.16f, y, 47f)

        addCircle(lines, 0f, y, -41.5f, 0.18f)
        addCircle(lines, 0f, y, 41.5f, 0.18f)

        addGoal(lines, -52.5f)
        addGoal(lines, 52.5f)

        return lines.toArray()
    }

    private fun addGoal(
        lines: FloatArrayBuilder,
        z: Float
    ) {

        val halfWidth = 3.66f
        val height = 2.44f
        val direction = if (z < 0f) -1f else 1f
        val backZ = z + direction * 2.5f

        addLine(lines, -halfWidth, 0f, z, -halfWidth, height, z)
        addLine(lines, halfWidth, 0f, z, halfWidth, height, z)
        addLine(lines, -halfWidth, height, z, halfWidth, height, z)

        addLine(lines, -halfWidth, 0f, z, -halfWidth, 0f, backZ)
        addLine(lines, halfWidth, 0f, z, halfWidth, 0f, backZ)

        addLine(lines, -halfWidth, height, z, -halfWidth, height, backZ)
        addLine(lines, halfWidth, height, z, halfWidth, height, backZ)

        addLine(lines, -halfWidth, height, backZ, halfWidth, height, backZ)
        addLine(lines, -halfWidth, 0f, backZ, halfWidth, 0f, backZ)

        // Maillage arrière du filet et lignes de profondeur latérales.
        for (i in 1 until 8) {
            val x = -halfWidth + (2f * halfWidth * i / 8f)
            addLine(lines, x, 0f, backZ, x, height, backZ)
            addLine(lines, x, height, z, x, height, backZ)
        }
        for (row in 1 until 5) {
            val y = height * row / 5f
            addLine(lines, -halfWidth, y, backZ, halfWidth, y, backZ)
        }
        addLine(lines, -halfWidth, 0f, z, -halfWidth, height, backZ)
        addLine(lines, halfWidth, 0f, z, halfWidth, height, backZ)
    }

    private fun addLine(
        list: FloatArrayBuilder,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float
    ) {
        list.add(x1, y1, z1, x2, y2, z2)
    }

    private fun addCircle(
        list: FloatArrayBuilder,
        cx: Float,
        y: Float,
        cz: Float,
        radius: Float
    ) {

        val segments = 96

        for (i in 0 until segments) {

            val a1 = 2.0 * Math.PI * i / segments
            val a2 = 2.0 * Math.PI * (i + 1) / segments

            addLine(
                list,
                cx + radius * cos(a1).toFloat(),
                y,
                cz + radius * sin(a1).toFloat(),

                cx + radius * cos(a2).toFloat(),
                y,
                cz + radius * sin(a2).toFloat()
            )
        }
    }

    // -------------------------------------------------
    // GPU STATIQUE
    // -------------------------------------------------

    private fun uploadStaticGeometry(vertices: FloatArray): Int {

        if (vertices.isEmpty()) return 0

        val ids = IntArray(1)
        GLES20.glGenBuffers(1, ids, 0)

        if (ids[0] == 0) return 0

        val buffer = ByteBuffer
            .allocateDirect(vertices.size * Float.SIZE_BYTES)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()

        buffer.put(vertices)
        buffer.position(0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ids[0])

        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER,
            vertices.size * Float.SIZE_BYTES,
            buffer,
            GLES20.GL_STATIC_DRAW
        )

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)

        return ids[0]
    }

    // -------------------------------------------------
    // RENDU DES BUFFERS
    // -------------------------------------------------

    private fun drawStaticBuffer(
        bufferId: Int,
        vertexCount: Int,
        mode: Int,
        color: FloatArray
    ) {

        if (bufferId == 0 || vertexCount == 0) return

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, bufferId)

        GLES20.glEnableVertexAttribArray(positionHandle)

        GLES20.glVertexAttribPointer(
            positionHandle,
            3,
            GLES20.GL_FLOAT,
            false,
            0,
            0
        )

        GLES20.glUniformMatrix4fv(
            matrixHandle,
            1,
            false,
            viewProjection,
            0
        )

        GLES20.glUniform4fv(colorHandle, 1, color, 0)

        GLES20.glDrawArrays(mode, 0, vertexCount)

        GLES20.glDisableVertexAttribArray(positionHandle)
    }

    // -------------------------------------------------
    // SHADERS
    // -------------------------------------------------

    private fun createProgram(
        vertexSource: String,
        fragmentSource: String
    ): Int {

        val vertex = compileShader(
            GLES20.GL_VERTEX_SHADER,
            vertexSource
        )

        val fragment = compileShader(
            GLES20.GL_FRAGMENT_SHADER,
            fragmentSource
        )

        if (vertex == 0 || fragment == 0) {
            if (vertex != 0) GLES20.glDeleteShader(vertex)
            if (fragment != 0) GLES20.glDeleteShader(fragment)
            return 0
        }

        val result = GLES20.glCreateProgram()

        GLES20.glAttachShader(result, vertex)
        GLES20.glAttachShader(result, fragment)
        GLES20.glLinkProgram(result)

        val status = IntArray(1)

        GLES20.glGetProgramiv(
            result,
            GLES20.GL_LINK_STATUS,
            status,
            0
        )

        GLES20.glDeleteShader(vertex)
        GLES20.glDeleteShader(fragment)

        if (status[0] == 0) {
            GLES20.glDeleteProgram(result)
            return 0
        }

        return result
    }

    private fun compileShader(
        type: Int,
        source: String
    ): Int {

        val shader = GLES20.glCreateShader(type)

        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)

        val status = IntArray(1)

        GLES20.glGetShaderiv(
            shader,
            GLES20.GL_COMPILE_STATUS,
            status,
            0
        )

        if (status[0] == 0) {
            GLES20.glDeleteShader(shader)
            return 0
        }

        return shader
    }
}

// -----------------------------------------------------
// CONSTRUCTEUR DE TABLEAUX
// -----------------------------------------------------

private class FloatArrayBuilder(initialCapacity: Int = 1024) {

    private var values = FloatArray(initialCapacity)
    private var count = 0

    fun add(vararg data: Float) {

        ensureCapacity(data.size)

        for (value in data) {
            values[count++] = value
        }
    }

    private fun ensureCapacity(extra: Int) {

        val required = count + extra

        if (required > values.size) {

            var newSize = values.size * 2

            while (newSize < required) {
                newSize *= 2
            }

            values = values.copyOf(newSize)
        }
    }

    fun clear() {
        count = 0
    }

    fun toArray(): FloatArray {
        return values.copyOf(count)
    }
}
