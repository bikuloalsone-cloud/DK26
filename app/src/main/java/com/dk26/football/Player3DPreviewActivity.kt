package com.dk26.football

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.min

/** Aperçu 3D individuel avec rotation, morphologie et capacités cachées du joueur. */
class Player3DPreviewActivity : Activity() {
    companion object {
        const val EXTRA_PLAYER_ID = "com.dk26.football.PLAYER_ID"
    }

    private var modelView: GLSurfaceView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemUi()

        val playerId = intent.getStringExtra(EXTRA_PLAYER_ID).orEmpty()
        val player = DK26MarketCatalog.find(playerId)?.toFootballPlayer()
            ?: if (playerId == DelPieroStarEvent.PLAYER_ID) DelPieroStarEvent.player else null
        if (player == null) {
            Toast.makeText(this, "Joueur introuvable dans le catalogue.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(5, 17, 27), Color.rgb(8, 48, 37), Color.rgb(20, 25, 47))
            )
            setPadding(dp(14), dp(8), dp(14), dp(8))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val identity = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        identity.addView(label(player.fullName, 23f, Color.WHITE))
        identity.addView(label(
            "${player.overallRating} GEN  •  POTENTIEL ${player.potential}  •  ${player.position.name.replace('_',' ')}",
            11f, Color.rgb(222, 196, 113)
        ))
        identity.addView(label(
            player.playStyles.take(3).joinToString("  •  ") { it.name.replace('_', ' ') }.ifBlank { "STYLE DE JEU À DÉCOUVRIR" },
            9f, Color.rgb(171, 222, 190)
        ))
        header.addView(identity, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(actionButton("FERMER") { finish() }, LinearLayout.LayoutParams(dp(100), dp(42)))
        root.addView(header, LinearLayout.LayoutParams(-1, dp(54)))

        val stage = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(10, 43, 42), Color.rgb(9, 22, 42), Color.rgb(20, 25, 48))
            ).apply {
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.rgb(74, 158, 116))
            }
        }
        val gl = GLSurfaceView(this).apply {
            setEGLContextClientVersion(2)
            setEGLConfigChooser(8, 8, 8, 8, 16, 0)
            setRenderer(PlayerPreviewRenderer(player))
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            preserveEGLContextOnPause = true
        }
        modelView = gl
        stage.addView(gl, FrameLayout.LayoutParams(-1, -1))

        val hint = label("APERÇU 3D ROTATIF  •  MODÈLE PROCÉDURAL DK26", 10f, Color.rgb(207, 237, 220)).apply {
            setPadding(dp(10), dp(6), dp(10), dp(6))
            background = GradientDrawable().apply {
                setColor(0x99071519.toInt())
                cornerRadius = dp(8).toFloat()
            }
        }
        stage.addView(hint, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
            topMargin = dp(9)
        })
        root.addView(stage, LinearLayout.LayoutParams(-1, 0, 1f).apply {
            topMargin = dp(6)
            bottomMargin = dp(6)
        })

        val traits = HiddenPlayerTraits.forPlayer(player.id)
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(0xEE0A1A20.toInt())
                cornerRadius = dp(13).toFloat()
                setStroke(dp(1), Color.rgb(58, 113, 83))
            }
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        bottom.addView(label("COMPÉTENCES CACHÉES • PROFIL TECHNIQUE", 12f, Color.rgb(246, 213, 129)))
        val hiddenGrid = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        fun statColumn(name: String, value: Int): TextView =
            label("$name  $value", 10f, Color.WHITE).apply {
                setPadding(dp(5), dp(5), dp(5), dp(5))
                gravity = Gravity.CENTER
            }
        hiddenGrid.addView(statColumn("CONTRÔLE", traits.firstTouch), weightParams())
        hiddenGrid.addView(statColumn("SANG-FROID", traits.composure), weightParams())
        hiddenGrid.addView(statColumn("VISION", traits.vision), weightParams())
        hiddenGrid.addView(statColumn("EFFET", traits.curveTechnique), weightParams())
        hiddenGrid.addView(statColumn("LECTURE", traits.defensiveReading), weightParams())
        hiddenGrid.addView(statColumn("AÉRIEN", traits.aerialTiming), weightParams())
        hiddenGrid.addView(statColumn("CLUTCH", traits.clutch), weightParams())
        bottom.addView(hiddenGrid)

        bottom.addView(label("ATTRIBUTS DE MATCH", 10f, Color.rgb(175, 211, 228)).apply {
            setPadding(0, dp(5), 0, dp(2))
        })
        val matchStats = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val attributes = player.attributes
        matchStats.addView(statColumn("VITESSE", attributes.sprintSpeed), weightParams())
        matchStats.addView(statColumn("TIR", attributes.finishing), weightParams())
        matchStats.addView(statColumn("PASSE", attributes.shortPassing), weightParams())
        matchStats.addView(statColumn("DRIBBLE", attributes.dribbling), weightParams())
        matchStats.addView(statColumn("DÉFENSE", attributes.defensiveAwareness), weightParams())
        matchStats.addView(statColumn("ENDURANCE", attributes.stamina), weightParams())
        bottom.addView(matchStats)
        root.addView(bottom, LinearLayout.LayoutParams(-1, -2))

        setContentView(root)
    }

    override fun onPause() {
        modelView?.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        modelView?.onResume()
    }

    @Suppress("DEPRECATION")
    private fun hideSystemUi() {
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
    }

    private fun label(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        gravity = Gravity.CENTER_VERTICAL
        maxLines = 1
    }

    private fun actionButton(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        textSize = 11f
        isAllCaps = false
        setTextColor(Color.WHITE)
        background = GradientDrawable().apply {
            setColor(Color.rgb(26, 100, 64))
            cornerRadius = dp(10).toFloat()
            setStroke(dp(1), Color.rgb(117, 208, 146))
        }
        setOnClickListener { action() }
    }

    private fun weightParams() = LinearLayout.LayoutParams(0, -2, 1f)
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}

/** Rendu OpenGL ES 2 léger : un seul joueur 3D, rotation continue et éclairage doux. */
private class PlayerPreviewRenderer(private val player: FootballPlayer) : GLSurfaceView.Renderer {
    private data class MeshBuffer(val id: Int, val vertexCount: Int, val color: FloatArray)

    private var program = 0
    private var positionHandle = -1
    private var matrixHandle = -1
    private var colorHandle = -1
    private val projection = FloatArray(16)
    private val view = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val viewProjection = FloatArray(16)
    private val mvp = FloatArray(16)
    private val meshes = mutableListOf<MeshBuffer>()
    private var angle = 0f
    private var lastFrame = 0L

    private val vertexShader = """
        attribute vec3 aPosition;
        uniform mat4 uMvp;
        varying float vLight;
        void main() {
            gl_Position = uMvp * vec4(aPosition, 1.0);
            vLight = 0.78 + 0.22 * clamp(aPosition.y * 0.48, 0.0, 1.0);
        }
    """.trimIndent()

    private val fragmentShader = """
        precision mediump float;
        uniform vec4 uColor;
        varying float vLight;
        void main() {
            gl_FragColor = vec4(uColor.rgb * vLight, uColor.a);
        }
    """.trimIndent()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.012f, 0.045f, 0.052f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        program = linkProgram(vertexShader, fragmentShader)
        if (program == 0) return
        positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
        matrixHandle = GLES20.glGetUniformLocation(program, "uMvp")
        colorHandle = GLES20.glGetUniformLocation(program, "uColor")

        // Socle de présentation : plateau gazonné et anneau lumineux sous les crampons.
        val podium = diskGeometry(1.45f, -0.045f, 72)
        upload(podium).takeIf { it != 0 }?.let {
            meshes.add(MeshBuffer(it, podium.size / 3, floatArrayOf(0.025f, 0.11f, 0.075f, 1f)))
        }
        val accentRing = ringGeometry(1.44f, 1.50f, -0.025f, 72)
        upload(accentRing).takeIf { it != 0 }?.let {
            meshes.add(MeshBuffer(it, accentRing.size / 3, floatArrayOf(0.38f, 0.72f, 0.46f, 1f)))
        }

        val shirt = kitColour(player.id)
        val shorts = floatArrayOf(0.055f, 0.075f, 0.095f, 1f)
        val socks = floatArrayOf(0.91f, 0.93f, 0.90f, 1f)
        val boots = floatArrayOf(0.88f, 0.23f, 0.10f, 1f)
        val playerModel = Player3DModel.create(player, shirt, shorts, socks, boots)
        playerModel.setAction(PlayerAction.IDLE)

        playerModel.geometry.parts.forEach { part ->
            val buffer = upload(part.vertices)
            if (buffer != 0) meshes.add(MeshBuffer(buffer, part.vertices.size / 3, part.color.copyOf()))
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        val safeWidth = width.coerceAtLeast(1)
        val safeHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, safeWidth, safeHeight)
        Matrix.perspectiveM(projection, 0, 38f, safeWidth.toFloat() / safeHeight, 0.1f, 40f)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        if (program == 0 || meshes.isEmpty()) return
        val now = System.nanoTime()
        val dt = if (lastFrame == 0L) 0.016f else ((now - lastFrame) / 1_000_000_000f).coerceIn(0f, 0.05f)
        lastFrame = now
        angle = (angle + dt * 15f) % 360f

        Matrix.setLookAtM(view, 0, 0f, 1.22f, 5.4f, 0f, 0.96f, 0f, 0f, 1f, 0f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.rotateM(modelMatrix, 0, angle, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, 1.12f, 1.12f, 1.12f)
        Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0)
        Matrix.multiplyMM(mvp, 0, viewProjection, 0, modelMatrix, 0)

        GLES20.glUseProgram(program)
        GLES20.glUniformMatrix4fv(matrixHandle, 1, false, mvp, 0)
        meshes.forEach { mesh ->
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mesh.id)
            GLES20.glEnableVertexAttribArray(positionHandle)
            GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 0, 0)
            GLES20.glUniform4fv(colorHandle, 1, mesh.color, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
            GLES20.glDisableVertexAttribArray(positionHandle)
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    private fun upload(vertices: FloatArray): Int {
        if (vertices.isEmpty()) return 0
        val ids = IntArray(1)
        GLES20.glGenBuffers(1, ids, 0)
        if (ids[0] == 0) return 0
        val buffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
        buffer.put(vertices)
        buffer.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ids[0])
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertices.size * 4, buffer, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        return ids[0]
    }

    private fun linkProgram(vertex: String, fragment: String): Int {
        fun compile(type: Int, source: String): Int {
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, source)
            GLES20.glCompileShader(shader)
            val status = IntArray(1)
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
            if (status[0] == 0) {
                GLES20.glDeleteShader(shader)
                return 0
            }
            return shader
        }
        val vertexId = compile(GLES20.GL_VERTEX_SHADER, vertex)
        val fragmentId = compile(GLES20.GL_FRAGMENT_SHADER, fragment)
        if (vertexId == 0 || fragmentId == 0) return 0
        val linked = GLES20.glCreateProgram()
        GLES20.glAttachShader(linked, vertexId)
        GLES20.glAttachShader(linked, fragmentId)
        GLES20.glLinkProgram(linked)
        GLES20.glDeleteShader(vertexId)
        GLES20.glDeleteShader(fragmentId)
        val status = IntArray(1)
        GLES20.glGetProgramiv(linked, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            GLES20.glDeleteProgram(linked)
            return 0
        }
        return linked
    }

    private fun diskGeometry(radius: Float, y: Float, segments: Int): FloatArray {
        val out = ArrayList<Float>(segments * 9)
        for (i in 0 until segments) {
            val a1 = 2.0 * Math.PI * i / segments
            val a2 = 2.0 * Math.PI * (i + 1) / segments
            out.addAll(listOf(
                0f, y, 0f,
                (kotlin.math.cos(a1) * radius).toFloat(), y, (kotlin.math.sin(a1) * radius).toFloat(),
                (kotlin.math.cos(a2) * radius).toFloat(), y, (kotlin.math.sin(a2) * radius).toFloat()
            ))
        }
        return out.toFloatArray()
    }

    private fun ringGeometry(outer: Float, inner: Float, y: Float, segments: Int): FloatArray {
        val out = ArrayList<Float>(segments * 18)
        for (i in 0 until segments) {
            val a1 = 2.0 * Math.PI * i / segments
            val a2 = 2.0 * Math.PI * (i + 1) / segments
            val ox1 = (kotlin.math.cos(a1) * outer).toFloat()
            val oz1 = (kotlin.math.sin(a1) * outer).toFloat()
            val ox2 = (kotlin.math.cos(a2) * outer).toFloat()
            val oz2 = (kotlin.math.sin(a2) * outer).toFloat()
            val ix1 = (kotlin.math.cos(a1) * inner).toFloat()
            val iz1 = (kotlin.math.sin(a1) * inner).toFloat()
            val ix2 = (kotlin.math.cos(a2) * inner).toFloat()
            val iz2 = (kotlin.math.sin(a2) * inner).toFloat()
            out.addAll(listOf(
                ix1,y,iz1, ox1,y,oz1, ox2,y,oz2,
                ix1,y,iz1, ox2,y,oz2, ix2,y,iz2
            ))
        }
        return out.toFloatArray()
    }

    private fun kitColour(seed: String): FloatArray {
        val palette = arrayOf(
            floatArrayOf(0.04f,0.34f,0.82f,1f),
            floatArrayOf(0.08f,0.54f,0.30f,1f),
            floatArrayOf(0.70f,0.10f,0.16f,1f),
            floatArrayOf(0.36f,0.14f,0.68f,1f),
            floatArrayOf(0.88f,0.58f,0.12f,1f),
            floatArrayOf(0.90f,0.90f,0.88f,1f)
        )
        return palette[Math.floorMod(seed.hashCode(), palette.size)].copyOf()
    }
}
