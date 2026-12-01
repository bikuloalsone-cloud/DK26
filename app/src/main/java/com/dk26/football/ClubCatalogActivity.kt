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
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Encyclopédie hors ligne des clubs et de leurs XI historiques représentatifs. */
class ClubCatalogActivity : Activity() {
    private lateinit var list: LinearLayout
    private lateinit var count: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(10))
            setBackgroundColor(Color.rgb(7, 18, 16))
        }
        root.addView(text("ATLAS DES CLUBS DK26", 25f, Color.WHITE))
        root.addView(text("${DK26ClubCatalog.clubs.size} clubs historiques • identités DK26 • compositions de référence", 12f, Color.rgb(145, 220, 169)))
        val search = EditText(this).apply {
            hint = "Rechercher un club, un pays ou un championnat"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = rounded(Color.rgb(20, 43, 34), Color.rgb(69, 137, 91))
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(48)).apply { setMargins(0, dp(8), 0, dp(5)) })
        count = text("", 12f, Color.LTGRAY)
        root.addView(count)
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply {
            text = "RETOUR"
            gravity = Gravity.CENTER
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(0, dp(10), 0, dp(10))
            background = rounded(Color.rgb(24, 74, 49), Color.rgb(87, 176, 116))
            setOnClickListener { finish() }
        })
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = render(s?.toString().orEmpty())
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        setContentView(root)
        render("")
    }

    private fun render(query: String) {
        val clubs = if (query.isBlank()) DK26ClubCatalog.clubs else DK26ClubCatalog.search(query)
        count.text = "${clubs.size} CLUBS DISPONIBLES • SÉLECTIONNE UN CLUB POUR VOIR SON XI"
        list.removeAllViews()
        clubs.forEach { club ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(9), dp(12), dp(9))
                background = rounded(Color.rgb(18, 44, 35), Color.rgb(48, 100, 69))
                setOnClickListener { showClub(club) }
            }
            val crest = TextView(this).apply {
                text = club.crestLetters
                gravity = Gravity.CENTER
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (luminance(club.primaryRgb) > 0.55) Color.BLACK else Color.WHITE)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(club.primaryRgb)
                    setStroke(dp(3), club.secondaryRgb)
                }
            }
            row.addView(crest, LinearLayout.LayoutParams(dp(54), dp(54)))
            val detail = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), 0, 0, 0)
            }
            detail.addView(text(club.name, 17f, Color.WHITE))
            detail.addView(text("${club.country} • ${club.league}", 11f, Color.LTGRAY))
            detail.addView(text("${club.stadium} • ${club.formation}", 10f, Color.rgb(149, 221, 171)))
            row.addView(detail, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(text("XI  ›", 13f, Color.WHITE))
            list.addView(row, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(4), 0, dp(4)) })
        }
    }

    private fun showClub(club: DK26Club) {
        val lineup = club.startingEleven.mapIndexed { index, name -> "${index + 1}.  $name" }.joinToString("\n")
        AlertDialog.Builder(this)
            .setTitle("${club.name} • XI historique")
            .setMessage("STADE : ${club.stadium}\nSYSTÈME : ${club.formation}\n\n$lineup\n\nXI représentatif de plusieurs époques, non lié à une saison précise.")
            .setPositiveButton("FERMER", null)
            .show()
    }

    private fun text(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }

    private fun rounded(fill: Int, stroke: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(12).toFloat()
        setStroke(dp(1), stroke)
    }

    private fun luminance(color: Int): Float {
        val r = Color.red(color) / 255f
        val g = Color.green(color) / 255f
        val b = Color.blue(color) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
