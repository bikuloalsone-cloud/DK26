package com.dk26.football

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View

/** Portrait original stylisé : généré localement à partir de l'apparence du joueur. */
class PlayerPortraitView(
    context: Context,
    private val appearance: PlayerAppearance,
    private val seed: Int
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val skin = intArrayOf(
        0xFFF1C8A8.toInt(), 0xFFD49A70.toInt(), 0xFFAD704B.toInt(),
        0xFF70432F.toInt(), 0xFF42291F.toInt()
    )[appearance.skinTone.coerceIn(0, 4)]
    private val hair = intArrayOf(
        0xFF171411.toInt(), 0xFF57331F.toInt(), 0xFF9A5A2C.toInt(),
        0xFF292929.toInt(), 0xFFB17B39.toInt(), 0xFF263D64.toInt()
    )[appearance.hairColor.coerceIn(0, 5)]
    private val shirt = intArrayOf(
        0xFF176A43.toInt(), 0xFF174C8B.toInt(), 0xFF8E2636.toInt(),
        0xFF5C378E.toInt(), 0xFFB47A24.toInt()
    )[Math.floorMod(seed, 5)]

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val save = canvas.save()
        val radius = w * 0.16f
        canvas.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, w, h), radius, radius, Path.Direction.CW) })

        paint.color = intArrayOf(0xFF102A27.toInt(), 0xFF172C47.toInt(), 0xFF34223F.toInt(), 0xFF263B31.toInt())[Math.floorMod(seed ushr 3, 4)]
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.color = 0x5537D98A
        canvas.drawCircle(w * 0.5f, h * 0.35f, w * 0.48f, paint)

        // Épaules et maillot.
        paint.color = shirt
        canvas.drawRoundRect(w * 0.08f, h * 0.70f, w * 0.92f, h * 1.12f, w * 0.24f, w * 0.24f, paint)
        paint.color = 0xFFDBE9D8.toInt()
        canvas.drawRect(w * 0.475f, h * 0.76f, w * 0.525f, h * 0.98f, paint)

        // Cou et oreilles.
        paint.color = skin
        canvas.drawRoundRect(w * 0.41f, h * 0.56f, w * 0.59f, h * 0.79f, w * 0.06f, w * 0.06f, paint)
        canvas.drawOval(w * 0.245f, h * 0.30f, w * 0.37f, h * 0.53f, paint)
        canvas.drawOval(w * 0.63f, h * 0.30f, w * 0.755f, h * 0.53f, paint)

        // Visage et mâchoire.
        val faceWidth = appearance.faceWidth.coerceIn(0.84f, 1.18f)
        val faceLeft = w * (0.5f - 0.255f * faceWidth)
        val faceRight = w * (0.5f + 0.255f * faceWidth)
        paint.color = skin
        canvas.drawOval(faceLeft, h * 0.19f, faceRight, h * 0.67f, paint)

        // Coiffure variable, sans reproduire le visage d'une personne réelle.
        paint.color = hair
        val hairPath = Path().apply {
            when (appearance.hairStyle % 5) {
                0 -> {
                    moveTo(faceLeft, h * 0.34f); quadTo(w * 0.5f, h * 0.10f, faceRight, h * 0.34f)
                    lineTo(faceRight, h * 0.25f); quadTo(w * 0.5f, h * 0.08f, faceLeft, h * 0.25f); close()
                }
                1 -> {
                    moveTo(faceLeft, h * 0.34f); quadTo(w * 0.5f, h * 0.02f, faceRight, h * 0.34f)
                    lineTo(faceRight, h * 0.24f); lineTo(faceLeft, h * 0.24f); close()
                }
                2 -> {
                    moveTo(faceLeft, h * 0.34f); quadTo(w * 0.5f, h * 0.13f, faceRight, h * 0.34f)
                    lineTo(faceRight, h * 0.20f); lineTo(faceLeft, h * 0.20f); close()
                }
                3 -> {
                    moveTo(faceLeft, h * 0.37f); quadTo(w * 0.5f, h * 0.06f, faceRight, h * 0.37f)
                    lineTo(faceRight, h * 0.18f); quadTo(w * 0.5f, h * 0.03f, faceLeft, h * 0.18f); close()
                }
                else -> {
                    moveTo(faceLeft, h * 0.36f); quadTo(w * 0.5f, h * 0.16f, faceRight, h * 0.36f)
                    lineTo(faceRight, h * 0.22f); lineTo(faceLeft, h * 0.22f); close()
                }
            }
        }
        canvas.drawPath(hairPath, paint)

        // Yeux, nez et bouche.
        paint.color = 0xFF24201D.toInt()
        canvas.drawOval(w * 0.37f, h * 0.405f, w * 0.445f, h * 0.445f, paint)
        canvas.drawOval(w * 0.555f, h * 0.405f, w * 0.63f, h * 0.445f, paint)
        paint.color = 0x447A3E2A
        canvas.drawOval(w * 0.475f, h * 0.42f, w * 0.525f, h * 0.55f, paint)
        paint.color = 0xFF713C35.toInt()
        canvas.drawRoundRect(w * 0.435f, h * 0.585f, w * 0.565f, h * 0.602f, h * 0.01f, h * 0.01f, paint)

        if (appearance.facialHair > 0) {
            paint.color = hair
            canvas.drawOval(w * 0.37f, h * 0.57f, w * 0.63f, h * 0.69f, paint)
            paint.color = skin
            canvas.drawOval(w * 0.425f, h * 0.56f, w * 0.575f, h * 0.645f, paint)
        }

        // Liseré et note visuelle.
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = (resources.displayMetrics.density * 1.4f)
        paint.color = 0xFFB9E7C2.toInt()
        canvas.drawRoundRect(RectF(1f, 1f, w - 1f, h - 1f), radius, radius, paint)
        paint.style = Paint.Style.FILL
        canvas.restoreToCount(save)
    }
}
