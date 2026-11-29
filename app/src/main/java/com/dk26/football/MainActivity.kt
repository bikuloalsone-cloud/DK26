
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
    private var blueSeatBuffer = 0
    private var blueSeatVertexCount = 0
    private var redSeatBuffer = 0
    private var redSeatVertexCount = 0
    private var ballBuffer = 0
    private var ballVertexCount = 0

    private val ballPhysics = BallPhysics()
    private val ballColor = floatArrayOf(0.96f, 0.96f, 0.91f, 1f)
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
    private var skillMoveCooldown = 0f
    private var skillMoveAnimationRemaining = 0f
    private var skillMoveAnimationAction = PlayerAction.DRIBBLE

    private var pitchLightCount = 0
    private var pitchDarkCount = 0
    private var linesVertexCount = 0

    private data class PlayerBatch(
        val key: String,
        val bufferId: Int,
        var vertexCount: Int,
        val color: FloatArray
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

    private data class BonePartTransform(
        val bindPosition: BonePosition,
        val animatedBone: AnimatedBone
    )

    private val playerBatches = mutableListOf<PlayerBatch>()
    private val animatedPlayers = mutableListOf<AnimatedPlayer>()

    // Joueur contrôlé par le joystick
    private var controlledPlayer: MatchPlayer? = null
    private var controlledCollider: BallPlayerCollider? = null

    private var movementInputX = 0f
    private var movementInputY = 0f
    @Volatile private var movementMultiplier = 1f
    @Volatile var onGoal: ((BallEvent) -> Unit)? = null

    fun setTacticalMovementMultiplier(value: Float) {
        movementMultiplier = value.coerceIn(0.75f, 1.25f)
    }

    private var currentControlledAction: PlayerAction? = null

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

    private val stadiumColor = floatArrayOf(0.12f, 0.15f, 0.18f, 1f)
    private val blueSeatColor = floatArrayOf(0.035f, 0.18f, 0.55f, 1f)
    private val redSeatColor = floatArrayOf(0.62f, 0.055f, 0.045f, 1f)

    private val vertexShader = """
        attribute vec3 aPosition;
        uniform mat4 uMVP;

        void main() {
            gl_Position = uMVP * vec4(aPosition, 1.0);
        }
    """.trimIndent()

    private val fragmentShader = """
        precision mediump float;
        uniform vec4 uColor;

        void main() {
            gl_FragColor = uColor;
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
        val bluePlayers = animatedPlayers.filter { it.matchPlayer.team == TeamSide.BLUE }
        if (bluePlayers.isEmpty()) return
        val currentIndex = bluePlayers.indexOfFirst { it.matchPlayer === controlledPlayer }
        val next = bluePlayers[(currentIndex + 1).mod(bluePlayers.size)]
        controlledPlayer = next.matchPlayer
        controlledCollider = colliderByPlayerId[next.matchPlayer.player.id]
        currentControlledAction = null
        movementInputX = 0f
        movementInputY = 0f
    }

    /** Tentative de tacle : récupère le ballon si l'adversaire est réellement à portée. */
    fun performTackle(slide: Boolean): Boolean {
        if (tackleCooldown > 0f) return false
        val controlled = controlledPlayer ?: return false
        val opponent = animatedPlayers
            .filter { it.matchPlayer.team == TeamSide.RED }
            .minByOrNull {
                val dx = it.matchPlayer.x - controlled.x
                val dz = it.matchPlayer.z - controlled.z
                dx * dx + dz * dz
            } ?: return false
        val playerDx = opponent.matchPlayer.x - controlled.x
        val playerDz = opponent.matchPlayer.z - controlled.z
        val playerDistance = kotlin.math.sqrt(playerDx * playerDx + playerDz * playerDz)
        val ballDx = opponent.matchPlayer.x - ballPhysics.position.x
        val ballDz = opponent.matchPlayer.z - ballPhysics.position.z
        val ballDistance = kotlin.math.sqrt(ballDx * ballDx + ballDz * ballDz)
        val reach = if (slide) 4.2f else 2.7f
        val ballReach = if (slide) 3.2f else 2.0f
        tackleCooldown = if (slide) 1.35f else 0.85f
        if (playerDistance > reach || ballDistance > ballReach) return false
        val clearance = BallVector3(
            (-playerDx * 0.08f).coerceIn(-0.25f, 0.25f),
            0f,
            -1f
        ).normalized()
        ballPhysics.kick(clearance, if (slide) 0.48f else 0.36f, 0.025f)
        controlled.model.setAction(PlayerAction.DEFEND)
        opponent.matchPlayer.model.setAction(PlayerAction.TURN)
        return true
    }

    /** Geste technique contextuel : la réussite dépend du niveau de gestes et de la proximité du ballon. */
    fun performSkillMove(move: Int): Boolean {
        if (skillMoveCooldown > 0f) return false
        val controlled = controlledPlayer ?: return false
        val profile = PlayerSkills.createProfile(controlled.player)
        val requiredLevel = when (move) {
            1 -> 1 // passement de jambes
            2 -> 3 // roulette
            3 -> 4 // elastico
            4 -> 5 // sombrero
            else -> return false
        }
        if (!PlayerSkills.canPerformSkillMove(profile, requiredLevel)) return false

        val ballDx = ballPhysics.position.x - controlled.x
        val ballDz = ballPhysics.position.z - controlled.z
        if (ballDx * ballDx + ballDz * ballDz > 5.76f || ballPhysics.position.y > 1.25f) return false

        val defender = animatedPlayers
            .filter { it.matchPlayer.team == TeamSide.RED }
            .minByOrNull {
                val dx = it.matchPlayer.x - controlled.x
                val dz = it.matchPlayer.z - controlled.z
                dx * dx + dz * dz
            }
        val escapeSide = if (defender != null && defender.matchPlayer.x < controlled.x) 1f else -1f
        val forwardZ = -1f
        val direction: BallVector3
        val power: Float
        val lift: Float
        when (move) {
            1 -> {
                direction = BallVector3(escapeSide * 0.72f, 0f, forwardZ).normalized()
                power = 0.18f
                lift = 0.015f
            }
            2 -> {
                direction = BallVector3(escapeSide, 0f, forwardZ * 0.55f).normalized()
                power = 0.24f
                lift = 0.02f
            }
            3 -> {
                direction = BallVector3(-escapeSide * 0.88f, 0f, forwardZ).normalized()
                power = 0.27f
                lift = 0.025f
            }
            else -> {
                direction = BallVector3(escapeSide * 0.18f, 0f, forwardZ).normalized()
                power = 0.34f
                lift = 0.58f
            }
        }
        ballPhysics.kick(direction, power, lift)
        skillMoveAnimationAction = if (move == 4) PlayerAction.JUMP else PlayerAction.DRIBBLE
        skillMoveAnimationRemaining = if (move == 4) 0.82f else 0.68f
        controlled.model.setAction(skillMoveAnimationAction)
        currentControlledAction = skillMoveAnimationAction
        defender?.matchPlayer?.model?.setAction(PlayerAction.TURN)
        skillMoveCooldown = 1.05f
        return true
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
        stadiumBuffer = uploadStaticGeometry(stadium.first)
        stadiumVertexCount = stadium.first.size / 3
        blueSeatBuffer = uploadStaticGeometry(stadium.second)
        blueSeatVertexCount = stadium.second.size / 3
        redSeatBuffer = uploadStaticGeometry(stadium.third)
        redSeatVertexCount = stadium.third.size / 3

        buildPlayers()

        val ballVertices = buildBallSphere()
        ballVertexCount = ballVertices.size / 3
        ballBuffer = uploadStaticGeometry(ballVertices)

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
            projection, 0, 48f, aspect, 1f, 250f
        )

        Matrix.setLookAtM(
            view,
            0,
            0f, 66f, 112f,
            0f, 0f, 0f,
            0f, 1f, 0f
        )

        Matrix.multiplyMM(
            viewProjection, 0,
            projection, 0,
            view, 0
        )
    }

    // -------------------------------------------------
    // BOUCLE DE RENDU
    // -------------------------------------------------

    override fun onDrawFrame(gl: GL10?) {

        GLES20.glClear(
            GLES20.GL_COLOR_BUFFER_BIT or
                GLES20.GL_DEPTH_BUFFER_BIT
        )

        if (program == 0) return

        val now = System.nanoTime()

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

        GLES20.glUseProgram(program)

        drawStaticBuffer(
            stadiumBuffer,
            stadiumVertexCount,
            GLES20.GL_TRIANGLES,
            stadiumColor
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

        controlledPlayer = null
        controlledCollider = null
        currentControlledAction = null

        val teams = MatchTeamSetup.createMatch()

        var animationOffset = 0

        for (team in teams) {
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

                val collider = BallPlayerCollider(
                    position = BallVector3(
                        matchPlayer.x,
                        0.42f,
                        matchPlayer.z
                    ),
                    radius = if (matchPlayer.player.position == PlayerPosition.GOALKEEPER) 0.72f else 0.43f
                )

                playerColliders.add(collider)
                colliderByPlayerId[matchPlayer.player.id] = collider
                playerHomePositions[matchPlayer.player.id] = matchPlayer.x to matchPlayer.z

                // Le dernier joueur de l'équipe bleue
                // devient le joueur commandé.
                if (
                    matchPlayer.team == TeamSide.BLUE &&
                    playerIndex == team.players.lastIndex
                ) {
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

        val player = controlledPlayer ?: return
        val collider = controlledCollider ?: return

        val inputLength = sqrt(
            movementInputX * movementInputX +
                movementInputY * movementInputY
        ).coerceAtMost(1f)

        skillMoveAnimationRemaining = (skillMoveAnimationRemaining - deltaSeconds).coerceAtLeast(0f)
        val action = when {
            skillMoveAnimationRemaining > 0f -> skillMoveAnimationAction
            inputLength < 0.08f -> PlayerAction.IDLE
            inputLength < 0.55f -> PlayerAction.WALK
            else -> PlayerAction.RUN
        }

        if (currentControlledAction != action) {
            player.model.setAction(action)
            currentControlledAction = action
        }

        if (inputLength > 0.01f) {

            val speed = 7.2f * movementMultiplier * deltaSeconds

            player.x = (
                player.x +
                    movementInputX / inputLength * speed
                ).coerceIn(-32f, 32f)

            // Le haut du joystick avance vers le but adverse.
            player.z = (
                player.z -
                    movementInputY / inputLength * speed
                ).coerceIn(-50f, 50f)
        }

        // Synchronisation avec les collisions du ballon.
        collider.position = BallVector3(
            player.x,
            0.42f,
            player.z
        )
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
        if (dt <= 0f) return
        aiKickCooldown = (aiKickCooldown - dt).coerceAtLeast(0f)
        tackleCooldown = (tackleCooldown - dt).coerceAtLeast(0f)
        skillMoveCooldown = (skillMoveCooldown - dt).coerceAtLeast(0f)

        val ball = ballPhysics.position
        val redPlayers = animatedPlayers.filter { it.matchPlayer.team == TeamSide.RED }
        val blueSupport = animatedPlayers.filter {
            it.matchPlayer.team == TeamSide.BLUE && it.matchPlayer !== controlledPlayer
        }
        val nearestRed = redPlayers.minByOrNull {
            val dx = it.matchPlayer.x - ball.x
            val dz = it.matchPlayer.z - ball.z
            dx * dx + dz * dz
        }

        fun moveCpu(entry: AnimatedPlayer, targetX: Float, targetZ: Float, speedLimit: Float) {
            val player = entry.matchPlayer
            val dx = targetX - player.x
            val dz = targetZ - player.z
            val distance = kotlin.math.sqrt(dx * dx + dz * dz)
            val maxStep = speedLimit * MatchTeamSetup.aiIntensity() * dt
            if (distance > 0.08f) {
                val step = distance.coerceAtMost(maxStep)
                player.x = (player.x + dx / distance * step).coerceIn(-32f, 32f)
                player.z = (player.z + dz / distance * step).coerceIn(-50f, 50f)
                entry.matchPlayer.model.setAction(
                    if (distance > 7f) PlayerAction.RUN else PlayerAction.WALK
                )
            } else {
                entry.matchPlayer.model.setAction(PlayerAction.IDLE)
            }
            colliderByPlayerId[player.player.id]?.position =
                BallVector3(player.x, 0.42f, player.z)
        }

        // L'équipe rouge : un joueur presse, les autres protègent les espaces.
        redPlayers.forEach { entry ->
            val player = entry.matchPlayer
            val home = playerHomePositions[player.player.id] ?: (player.x to player.z)
            if (player.player.position == PlayerPosition.GOALKEEPER) {
                // Le gardien suit la trajectoire latérale sans abandonner sa ligne.
                val keeperX = (ball.x * 0.72f).coerceIn(-3.1f, 3.1f)
                val keeperZ = (home.second - 3.6f).coerceAtLeast(40f)
                moveCpu(entry, keeperX, keeperZ, 4.8f)
            } else if (entry === nearestRed) {
                moveCpu(entry, ball.x, ball.z + 0.8f, 5.4f)
            } else {
                val forwardRun = if (player.player.position == PlayerPosition.STRIKER ||
                    player.player.position == PlayerPosition.LEFT_WINGER ||
                    player.player.position == PlayerPosition.RIGHT_WINGER) 5.5f else 0f
                val targetX = home.first + (ball.x * 0.12f).coerceIn(-4f, 4f)
                val targetZ = home.second + forwardRun +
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
                val keeperX = (ball.x * 0.72f).coerceIn(-3.1f, 3.1f)
                val keeperZ = (home.second + 3.6f).coerceAtMost(-40f)
                moveCpu(entry, keeperX, keeperZ, 4.8f)
            } else {
                val lane = if (index % 2 == 0) -1f else 1f
                val targetX = (home.first * 0.72f + ball.x * 0.28f + lane * 2.2f)
                    .coerceIn(-29f, 29f)
                val targetZ = (home.second * 0.78f + (ball.z + 5f) * 0.22f)
                    .coerceIn(-46f, 46f)
                moveCpu(entry, targetX, targetZ, 3.5f)
            }
        }

        // L'adversaire tente une frappe lorsqu'il récupère le ballon près du but.
        if (aiKickCooldown <= 0f && nearestRed != null) {
            val dx = nearestRed.matchPlayer.x - ball.x
            val dz = nearestRed.matchPlayer.z - ball.z
            val closeEnough = dx * dx + dz * dz < 2.0f
            val ballLow = ball.y < 1.8f
            if (closeEnough && ballLow) {
                val aimX = (-ball.x / 30f).coerceIn(-0.45f, 0.45f)
                val isShootingRange = ball.z > 27f
                val direction = BallVector3(aimX, 0f, 1f).normalized()
                ballPhysics.kick(
                    direction = direction,
                    power = if (isShootingRange) 0.78f else 0.46f,
                    lift = if (isShootingRange) 0.16f else 0.04f
                )
                aiKickCooldown = if (isShootingRange) 2.0f else 1.35f
                nearestRed.matchPlayer.model.setAction(PlayerAction.SHOOT)
            }
        }
    }

    // -------------------------------------------------
    // ANIMATION DES 22 JOUEURS
    // -------------------------------------------------

    private fun updateAnimatedPlayers(deltaSeconds: Float) {

        updateControlledPlayer(deltaSeconds)
        updateCpuTeams(deltaSeconds)

        val groups = LinkedHashMap<String, CpuPlayerBatch>()

        for (animatedPlayer in animatedPlayers) {

            val matchPlayer = animatedPlayer.matchPlayer
            val model = matchPlayer.model

            val movementSpeed =
                if (matchPlayer === controlledPlayer) {
                    sqrt(
                        movementInputX * movementInputX +
                            movementInputY * movementInputY
                    ).coerceIn(0f, 1f)
                } else {
                    0.85f
                }

            model.update(
                deltaSeconds = deltaSeconds,
                movementSpeed = movementSpeed
            )

            val animatedBones = model.animatedBones
            if (animatedBones.isEmpty()) continue

            val redTeam = matchPlayer.team == TeamSide.RED

            for (part in animatedPlayer.parts) {

                val vertices = part.vertices
                val color = part.color

                if (color.size < 4 || vertices.size < 9) continue

                val boneTransform = getPartBoneTransform(
                    part.name,
                    animatedPlayer.bindPositions,
                    animatedBones
                )

                val key = color.joinToString("|") {
                    java.lang.Float.floatToIntBits(it).toString()
                }

                val batch = groups.getOrPut(key) {
                    CpuPlayerBatch(
                        color = color.copyOf(),
                        vertices = FloatArrayBuilder()
                    )
                }

                val transformed = FloatArray(3)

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

                    val worldX = if (redTeam) {
                        matchPlayer.x - transformed[0]
                    } else {
                        matchPlayer.x + transformed[0]
                    }

                    val worldZ = if (redTeam) {
                        matchPlayer.z - transformed[2]
                    } else {
                        matchPlayer.z + transformed[2]
                    }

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

                val bufferId = uploadDynamicGeometry(data, 0)

                if (bufferId != 0) {
                    gpuBatch = PlayerBatch(
                        key = key,
                        bufferId = bufferId,
                        vertexCount = data.size / 3,
                        color = cpuBatch.color
                    )

                    playerBatches.add(gpuBatch)
                }

            } else {

                uploadDynamicGeometry(data, gpuBatch.bufferId)
                gpuBatch.vertexCount = data.size / 3
            }
        }
    }

    private fun uploadDynamicGeometry(
        vertices: FloatArray,
        existingBuffer: Int
    ): Int {

        if (vertices.isEmpty()) return existingBuffer

        var bufferId = existingBuffer

        if (bufferId == 0) {
            val ids = IntArray(1)
            GLES20.glGenBuffers(1, ids, 0)
            bufferId = ids[0]
        }

        if (bufferId == 0) return 0

        val buffer = ByteBuffer
            .allocateDirect(vertices.size * Float.SIZE_BYTES)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()

        buffer.put(vertices)
        buffer.position(0)

        GLES20.glBindBuffer(
            GLES20.GL_ARRAY_BUFFER,
            bufferId
        )

        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER,
            vertices.size * Float.SIZE_BYTES,
            buffer,
            GLES20.GL_DYNAMIC_DRAW
        )

        GLES20.glBindBuffer(
            GLES20.GL_ARRAY_BUFFER,
            0
        )

        return bufferId
    }

    // -------------------------------------------------
    // COMMANDES DU BALLON
    // -------------------------------------------------

    fun shootBall(horizontalAim: Float, power: Float) {
        val direction = BallVector3(
            horizontalAim.coerceIn(-0.85f, 0.85f),
            0f,
            -1f
        ).normalized()

        ballPhysics.shoot(
            direction = direction,
            power = power.coerceIn(0.25f, 1f),
            lift = 0.12f
        )
    }

    /**
     * Trouve un coéquipier réellement disponible et oriente la passe vers lui.
     * Le léger biais horizontal permet de conserver une intention directionnelle
     * tout en évitant les passes systématiquement envoyées dans le vide.
     */
    private fun createTeammatePassDirection(horizontalAim: Float, lead: Float): BallVector3 {
        val carrier = controlledPlayer ?: return createBallDirection(horizontalAim)
        val ball = ballPhysics.position
        val candidates = animatedPlayers.filter {
            it.matchPlayer.team == TeamSide.BLUE && it.matchPlayer !== carrier
        }
        val target = candidates.minByOrNull { entry ->
            val teammate = entry.matchPlayer
            val dx = teammate.x - ball.x
            val dz = teammate.z - ball.z
            val distance = sqrt(dx * dx + dz * dz)
            val forwardPenalty = if (dz > 2f) 1.35f else 0f
            val lanePenalty = kotlin.math.abs(dx - horizontalAim * 8f) * 0.16f
            distance + forwardPenalty + lanePenalty
        } ?: return createBallDirection(horizontalAim)

        val receiver = target.matchPlayer
        val dx = receiver.x - ball.x
        val dz = receiver.z - ball.z
        val distance = sqrt(dx * dx + dz * dz).coerceAtLeast(0.1f)
        val leadDistance = (distance * lead).coerceIn(0.4f, 5.5f)
        val direction = BallVector3(
            dx + horizontalAim.coerceIn(-0.5f, 0.5f) * distance * 0.18f,
            0f,
            dz - leadDistance
        ).normalized()
        return if (direction.length() < 0.01f) createBallDirection(horizontalAim) else direction
    }

    fun passBall(horizontalAim: Float, power: Float = 0.35f) {
        val direction = createTeammatePassDirection(horizontalAim, 0.035f)
        ballPhysics.pass(
            direction = direction,
            power = power.coerceIn(0.15f, 0.65f)
        )
    }

    fun throughPassBall(horizontalAim: Float, power: Float = 0.55f) {
        val direction = createTeammatePassDirection(horizontalAim, 0.18f)
        ballPhysics.throughPass(
            direction = direction,
            power = power.coerceIn(0.30f, 0.80f)
        )
    }

    fun longPassBall(horizontalAim: Float, power: Float = 0.72f) {
        val direction = createTeammatePassDirection(horizontalAim, 0.08f)
        ballPhysics.kick(
            direction = direction,
            power = power.coerceIn(0.45f, 0.90f),
            lift = 0.30f
        )
    }

    fun crossBall(side: Float, power: Float = 0.68f) {
        val direction = createBallDirection(
            horizontalAim = side.coerceIn(-0.85f, 0.85f)
        )

        ballPhysics.kick(
            direction = direction,
            power = power.coerceIn(0.40f, 0.85f),
            lift = 0.42f
        )
    }

    fun placedShotBall(horizontalAim: Float, power: Float = 0.62f) {
        val direction = createBallDirection(horizontalAim)

        ballPhysics.curveShoot(
            direction = direction,
            power = power.coerceIn(0.35f, 0.80f),
            curve = 3.5f,
            lift = 0.12f
        )
    }

    fun powerShotBall(horizontalAim: Float, power: Float = 1f) {
        shootBall(horizontalAim, power.coerceIn(0.70f, 1f))
    }

    private fun createBallDirection(horizontalAim: Float): BallVector3 {
        return BallVector3(
            horizontalAim.coerceIn(-0.85f, 0.85f),
            0f,
            -1f
        ).normalized()
    }

    private fun updateBall(deltaSeconds: Float) {

        val events = ballPhysics.update(
            deltaSeconds = deltaSeconds,
            players = playerColliders,
            goals = goalFrames
        )

        val goalsScored = events.filter { it.type == BallEventType.GOAL }
        goalsScored.forEach { event -> onGoal?.invoke(event) }
        if (goalsScored.isNotEmpty()) {
            ballPhysics.reset(BallVector3(0f, 0.12f, 0f))
        }
    }

    // -------------------------------------------------
    // CONSTRUCTION DU BALLON
    // -------------------------------------------------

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

        GLES20.glDisableVertexAttribArray(positionHandle)
    }

    // -------------------------------------------------
    // TERRAIN
    // -------------------------------------------------

    /**
     * Petit stade procédural : tribunes en gradins et blocs de sièges.
     * Géométrie statique générée une seule fois au démarrage OpenGL.
     */
    private fun buildStadium(): Triple<FloatArray, FloatArray, FloatArray> {
        val structure = FloatArrayBuilder()
        val blueSeats = FloatArrayBuilder()
        val redSeats = FloatArrayBuilder()

        // Gradins latéraux.
        for (row in 0 until 6) {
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
        for (row in 0 until 6) {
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
        return Triple(structure.toArray(), blueSeats.toArray(), redSeats.toArray())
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

    fun toArray(): FloatArray {
        return values.copyOf(count)
    }
}
