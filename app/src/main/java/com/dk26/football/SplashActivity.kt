package com.dk26.football

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/** Écran d'ouverture animé, léger et entièrement hors ligne. */
class SplashActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var launched = false

    private val launchMenu = Runnable {
        if (!isFinishing && !launched) {
            launched = true
            startActivity(Intent(this, MainMenuActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE

        val root = FrameLayout(this).apply {
            setBackgroundResource(R.drawable.dk26_stadium_night)
            setOnClickListener { launchMenu.run() }
        }
        val shade = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xAA06110F.toInt(), 0x5506110F, 0xDD06110F.toInt())
            )
        }
        root.addView(shade, FrameLayout.LayoutParams(-1, -1))

        val center = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            alpha = 0f
            scaleX = 0.94f
            scaleY = 0.94f
            setPadding(dp(24), dp(16), dp(24), dp(16))
        }
        val emblem = TextView(this).apply {
            text = "⚽"
            textSize = 42f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(29, 119, 69), Color.rgb(7, 39, 29))
            ).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(2), Color.rgb(191, 232, 177))
            }
            setPadding(dp(18), dp(12), dp(18), dp(12))
        }
        center.addView(emblem, LinearLayout.LayoutParams(dp(92), dp(92)))
        val title = TextView(this).apply {
            text = "DK26"
            textSize = 54f
            letterSpacing = 0.12f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setShadowLayer(dp(12).toFloat(), 0f, dp(4).toFloat(), 0xCC000000.toInt())
        }
        center.addView(title)
        val subtitle = TextView(this).apply {
            text = "THE OFFLINE FOOTBALL EXPERIENCE"
            textSize = 12f
            letterSpacing = 0.20f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(184, 239, 197))
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }
        center.addView(subtitle)
        val line = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0x001CEB83, 0xFF7CE6A2.toInt(), 0x001CEB83)
            )
        }
        val lineParams = LinearLayout.LayoutParams(dp(210), dp(3)).apply {
            topMargin = dp(18)
        }
        center.addView(line, lineParams)
        val loading = TextView(this).apply {
            text = "PRÉPARATION DU STADE…"
            textSize = 10f
            letterSpacing = 0.16f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }
        center.addView(loading, LinearLayout.LayoutParams(-1, dp(34)))
        root.addView(center, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))

        val footer = TextView(this).apply {
            text = "DK26  •  FOOTBALL  •  100 % HORS LIGNE"
            textSize = 10f
            letterSpacing = 0.12f
            gravity = Gravity.CENTER
            setTextColor(0xFFD1E7D6.toInt())
        }
        root.addView(footer, FrameLayout.LayoutParams(-1, dp(42), Gravity.BOTTOM))
        setContentView(root)

        center.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(750)
            .setInterpolator(AccelerateDecelerateInterpolator()).start()
        emblem.animate().rotationBy(360f).setDuration(1250)
            .setInterpolator(AccelerateDecelerateInterpolator()).start()
        line.animate().alpha(0.35f).setDuration(700).withEndAction {
            line.animate().alpha(1f).setDuration(700).start()
        }.start()
        handler.postDelayed(launchMenu, 2100L)
    }

    override fun onDestroy() {
        handler.removeCallbacks(launchMenu)
        super.onDestroy()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
