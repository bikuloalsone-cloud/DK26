package com.dk26.football

import android.app.Activity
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
import android.widget.Toast

/** Marché hors ligne : légendes historiques et 1 000 jeunes prospects fictifs. */
class TransferMarketActivity : Activity() {
    private lateinit var progress: CareerProgress
    private lateinit var wallet: TextView
    private lateinit var list: LinearLayout
    private lateinit var pageLabel: TextView
    private var page = 0
    private val pageSize = 24
    private val allOffers get() = DK26MarketCatalog.allOffers

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        progress = CareerProgress(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(7, 18, 30))
            setPadding(dp(18), dp(8), dp(18), dp(6))
        }
        root.addView(text("MARCHÉ DES TRANSFERTS DK26", 24f, Color.WHITE))
        wallet = text("", 14f, Color.rgb(255, 215, 90))
        root.addView(wallet)
        root.addView(text("30 légendes + 1 000 prospects fictifs • cartes et PlayStyles", 12f, Color.LTGRAY))
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val nav = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        nav.addView(Button(this).apply { text = "PRÉCÉDENT"; setOnClickListener { if (page > 0) { page--; refresh() } } })
        pageLabel = text("", 13f, Color.WHITE)
        nav.addView(pageLabel, LinearLayout.LayoutParams(dp(170), -2))
        nav.addView(Button(this).apply { text = "SUIVANT"; setOnClickListener { if ((page + 1) * pageSize < allOffers.size) { page++; refresh() } } })
        root.addView(nav)
        root.addView(Button(this).apply { text = "RETOUR AU MENU"; setOnClickListener { finish() } },
            LinearLayout.LayoutParams(-1, dp(44)))
        setContentView(root)
        refresh()
    }

    private fun refresh() {
        wallet.text = "PIÈCES : ${progress.load().coins}     JOUEURS : ${allOffers.size}"
        list.removeAllViews()
        val start = page * pageSize
        val visible = allOffers.drop(start).take(pageSize)
        pageLabel.text = "${page + 1} / ${(allOffers.size + pageSize - 1) / pageSize}"
        visible.forEachIndexed { index, offer ->
            val recruited = progress.hasPlayer(offer.id)
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(7), dp(10), dp(7))
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(Color.rgb(17, 49, 75), Color.rgb(40, 28, 72), Color.rgb(104, 72, 26))
                ).apply { cornerRadius = dp(12).toFloat(); setStroke(dp(1), Color.rgb(232, 190, 96)) }
                cameraDistance = 8000f * resources.displayMetrics.density
            }
            val portraitPlayer = offer.toFootballPlayer()
            val portrait = PlayerPortraitView(this, portraitPlayer.appearance, offer.id.hashCode()).apply {
                contentDescription = "Portrait de ${offer.fullName}. Toucher pour afficher le joueur en 3D."
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    startActivity(
                        android.content.Intent(this@TransferMarketActivity, Player3DPreviewActivity::class.java)
                            .putExtra(Player3DPreviewActivity.EXTRA_PLAYER_ID, offer.id)
                    )
                }
            }
            card.addView(
                portrait,
                LinearLayout.LayoutParams(dp(72), dp(88)).apply { rightMargin = dp(10) }
            )
            val detail = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            val eraLabel = if (offer.era == "PROSPECT") "JEUNE PROSPECT" else "LÉGENDE • ${offer.era}"
            detail.addView(text("${offer.overall} GEN  •  ${offer.position.name.replace('_', ' ')}  •  $eraLabel", 12f, Color.rgb(255, 220, 110)))
            detail.addView(text(offer.fullName, 18f, Color.WHITE))
            detail.addView(text("${offer.country} • ${offer.preferredFoot.name} • ${offer.price} pièces", 11f, Color.LTGRAY))
            detail.addView(text(offer.styles.joinToString(" • ") { it.name.replace('_', ' ') }, 10f, Color.rgb(200, 230, 255)))
            detail.addView(text("TOUCHER LE PORTRAIT POUR VOIR LE MODÈLE 3D", 8f, Color.rgb(130, 225, 173)))
            card.addView(detail, LinearLayout.LayoutParams(0, -2, 1f))
            card.addView(Button(this).apply {
                text = if (recruited) "RECRUTÉ" else "RECRUTER"
                isEnabled = !recruited
                setOnClickListener {
                    if (progress.recruit(offer.id, offer.price)) {
                        Toast.makeText(this@TransferMarketActivity, "${offer.fullName} rejoint ton effectif", Toast.LENGTH_SHORT).show()
                        reveal(card)
                        refresh()
                    } else Toast.makeText(this@TransferMarketActivity, "Pièces insuffisantes ou joueur déjà recruté", Toast.LENGTH_SHORT).show()
                }
            })
            card.alpha = 0f
            card.translationY = dp(12).toFloat()
            list.addView(card, LinearLayout.LayoutParams(-1, dp(102)).apply { setMargins(0, dp(3), 0, dp(3)) })
            card.animate().alpha(1f).translationY(0f).setStartDelay((index.coerceAtMost(8) * 28L))
                .setDuration(240L).start()
            card.setOnClickListener { reveal(card) }
        }
    }

    private fun reveal(view: View) {
        view.animate().cancel()
        view.rotationY = -10f
        view.alpha = 0.84f
        view.scaleX = 0.98f
        view.scaleY = 0.98f
        view.animate().rotationY(0f).alpha(1f).scaleX(1f).scaleY(1f).setDuration(360L).start()
    }

    private fun text(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(5), dp(2), dp(5), dp(2))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
