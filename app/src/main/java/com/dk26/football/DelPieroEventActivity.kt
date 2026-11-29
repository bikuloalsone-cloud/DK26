package com.dk26.football

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/** Carte événement originale en noir et blanc, inspirée de l'époque turinoise du joueur. */
class DelPieroEventActivity : Activity() {
    private lateinit var progress: StarEventProgress
    private lateinit var status: TextView
    private lateinit var balance: TextView
    private lateinit var claimButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        progress = StarEventProgress(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(8), dp(18), dp(8))
            setBackgroundColor(Color.rgb(13, 13, 16))
        }
        root.addView(text("ÉVÉNEMENT LÉGENDE • ÉTOILE DE TURIN", 24f, Color.WHITE))
        root.addView(text("ALESSANDRO DEL PIERO • 99 GEN • 5 PLAYSTYLES ACTIFS", 14f, Color.LTGRAY))
        root.addView(StripedLegendCard(), LinearLayout.LayoutParams(dp(420), dp(220)).apply {
            setMargins(0, dp(8), 0, dp(8))
        })
        root.addView(text("10 compétences à 99 : finition, puissance, passes, vision, dribble, contrôle, vitesse, défense, tacle et jeu aérien", 12f, Color.WHITE))
        balance = text("", 14f, Color.rgb(255, 220, 120))
        root.addView(balance)
        status = text("", 13f, Color.WHITE)
        root.addView(status)
        claimButton = Button(this).apply {
            text = "DÉBLOQUER • 20 000 TOKENS"
            setOnClickListener {
                if (progress.claim()) {
                    status.text = "Del Piero rejoint ton effectif !"
                    Toast.makeText(this@DelPieroEventActivity, status.text, Toast.LENGTH_SHORT).show()
                    refresh()
                } else {
                    status.text = if (progress.isClaimed()) "Carte déjà débloquée." else "Il te faut 20 000 tokens. Gagne des tokens en jouant."
                    Toast.makeText(this@DelPieroEventActivity, status.text, Toast.LENGTH_LONG).show()
                }
            }
        }
        root.addView(claimButton)
        root.addView(Button(this).apply { text = "RETOUR"; setOnClickListener { finish() } })
        setContentView(root)
        refresh()
    }

    private fun refresh() {
        balance.text = "TON SOLDE : ${progress.tokens()} TOKENS"
        claimButton.isEnabled = !progress.isClaimed()
        claimButton.text = if (progress.isClaimed()) "CARTE DÉBLOQUÉE" else "DÉBLOQUER • 20 000 TOKENS"
    }

    private inner class StripedLegendCard : View(this@DelPieroEventActivity) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            val stripeWidth = w / 10f
            for (i in 0 until 10) {
                paint.color = if (i % 2 == 0) Color.BLACK else Color.WHITE
                canvas.drawRect(i * stripeWidth, 0f, (i + 1) * stripeWidth, h, paint)
            }
            paint.color = Color.argb(218, 8, 8, 10)
            canvas.drawRoundRect(w * .19f, h * .08f, w * .81f, h * .92f, dp(12).toFloat(), dp(12).toFloat(), paint)
            paint.color = Color.rgb(238, 238, 238)
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = dp(18).toFloat()
            canvas.drawText("JUVENTUS LEGEND", w / 2f, h * .25f, paint)
            paint.textSize = dp(48).toFloat()
            canvas.drawText("99", w / 2f, h * .52f, paint)
            paint.textSize = dp(23).toFloat()
            canvas.drawText("ALESSANDRO", w / 2f, h * .69f, paint)
            canvas.drawText("DEL PIERO", w / 2f, h * .81f, paint)
            paint.textSize = dp(10).toFloat()
            canvas.drawText("TREQUARTISTA • ITALIA • 10/11", w / 2f, h * .89f, paint)
        }
    }

    private fun text(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
