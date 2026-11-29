package com.dk26.football

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout

interface GameCommandListener {
    fun onGameCommand(command: GameCommand)
}

enum class GameCommand {
    PASS_SHORT, PASS_THROUGH, PASS_LONG, CROSS,
    SHOOT, SHOOT_POWER, SHOOT_PLACED, SHOOT_CURVE, SHOOT_VOLLEY,
    TACKLE_STANDING, TACKLE_SLIDE, SKILL_STEP_OVER, SKILL_ROULETTE, SKILL_ELASTICO, SKILL_RAINBOW,
    SKILL_BALL_ROLL, SKILL_HEEL_TO_HEEL, SKILL_DRAG_BACK, HEADER, PRESSING_ON, PRESSING_OFF,
    PLAN_DEFENSIVE, PLAN_BALANCED, PLAN_ATTACKING, SWITCH_PLAYER, END_MATCH
}

/** Contrôles tactiles originaux DK26. Les boutons restent indépendants du rendu OpenGL. */
class GameControlsOverlay(context: Context, listener: GameCommandListener) : FrameLayout(context) {
    init {
        isClickable = false
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = GradientDrawable().apply {
                setColor(Color.argb(175, 5, 17, 13)); cornerRadius = dp(12).toFloat()
                setStroke(dp(1), Color.argb(180, 110, 190, 135))
            }
        }
        fun addRow(vararg entries: Pair<String, GameCommand>) {
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            entries.forEach { (label, command) ->
                val button = Button(context).apply {
                    text = label; textSize = 9f; isAllCaps = false; setTextColor(Color.WHITE)
                    typeface = Typeface.DEFAULT_BOLD
                    background = GradientDrawable().apply { setColor(Color.rgb(24, 91, 57)); cornerRadius = dp(8).toFloat() }
                    setOnClickListener { listener.onGameCommand(command) }
                    setPadding(dp(2), 0, dp(2), 0)
                }
                row.addView(button, LinearLayout.LayoutParams(dp(74), dp(35)).apply { setMargins(dp(1), dp(1), dp(1), dp(1)) })
            }
            panel.addView(row)
        }
        addRow("PASSE" to GameCommand.PASS_SHORT, "PROFONDE" to GameCommand.PASS_THROUGH)
        addRow("LONGUE" to GameCommand.PASS_LONG, "CENTRE" to GameCommand.CROSS)
        addRow("TIR" to GameCommand.SHOOT, "PUISSANT" to GameCommand.SHOOT_POWER)
        addRow("PLACÉ" to GameCommand.SHOOT_PLACED, "ENROULÉ" to GameCommand.SHOOT_CURVE)
        addRow("VOLÉE" to GameCommand.SHOOT_VOLLEY, "TÊTE" to GameCommand.HEADER)
        addRow("TACLE" to GameCommand.TACKLE_STANDING, "GLISSADE" to GameCommand.TACKLE_SLIDE)
        addRow("PASSEMENT" to GameCommand.SKILL_STEP_OVER, "ROULETTE" to GameCommand.SKILL_ROULETTE)
        addRow("ELASTICO" to GameCommand.SKILL_ELASTICO, "SOMBRERO" to GameCommand.SKILL_RAINBOW)
        addRow("BALL ROLL" to GameCommand.SKILL_BALL_ROLL, "TALON-TALON" to GameCommand.SKILL_HEEL_TO_HEEL)
        addRow("DRAG BACK" to GameCommand.SKILL_DRAG_BACK, "—" to GameCommand.SKILL_DRAG_BACK)
        addRow("PRESSING" to GameCommand.PRESSING_ON, "STOP PRESS" to GameCommand.PRESSING_OFF)
        addRow("DÉFENSIF" to GameCommand.PLAN_DEFENSIVE, "ÉQUILIBRÉ" to GameCommand.PLAN_BALANCED)
        addRow("OFFENSIF" to GameCommand.PLAN_ATTACKING, "CHANGER JOUEUR" to GameCommand.SWITCH_PLAYER)
        addRow("TERMINER" to GameCommand.END_MATCH)
        addView(panel, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.END).apply {
            setMargins(0, 0, dp(8), dp(8))
        })
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
