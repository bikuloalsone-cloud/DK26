package com.dk26.football

/**
 * Détails de maillot générés en géométrie : numéro visible sur la poitrine,
 * écusson et bandes latérales. Aucun bitmap ou asset externe requis.
 */
object PlayerKitDetails {

    private val digits = mapOf(
        '0' to listOf("111", "101", "101", "101", "111"),
        '1' to listOf("010", "110", "010", "010", "111"),
        '2' to listOf("111", "001", "111", "100", "111"),
        '3' to listOf("111", "001", "111", "001", "111"),
        '4' to listOf("101", "101", "111", "001", "001"),
        '5' to listOf("111", "100", "111", "001", "111"),
        '6' to listOf("111", "100", "111", "101", "111"),
        '7' to listOf("111", "001", "010", "010", "010"),
        '8' to listOf("111", "101", "111", "101", "111"),
        '9' to listOf("111", "101", "111", "001", "111")
    )

    fun generate(
        player: FootballPlayer,
        shirtColor: FloatArray
    ): List<PlayerGeometryPart> {
        if (shirtColor.size < 3) return emptyList()
        val parts = mutableListOf<PlayerGeometryPart>()
        val numberColor = if (
            shirtColor[0] * 0.30f + shirtColor[1] * 0.59f + shirtColor[2] * 0.11f > 0.58f
        ) {
            floatArrayOf(0.035f, 0.045f, 0.055f, 1f)
        } else {
            floatArrayOf(0.97f, 0.97f, 0.92f, 1f)
        }
        val darkTrim = floatArrayOf(
            (shirtColor[0] * 0.48f).coerceIn(0f, 1f),
            (shirtColor[1] * 0.48f).coerceIn(0f, 1f),
            (shirtColor[2] * 0.48f).coerceIn(0f, 1f),
            1f
        )

        // Numéro de poitrine en police géométrique 3 x 5, de 1 à 99.
        val text = player.shirtNumber.coerceIn(0, 99).toString()
        val cellWidth = 0.013f
        val cellHeight = 0.018f
        val cellGapX = 0.0035f
        val cellGapY = 0.004f
        val digitWidth = 3f * cellWidth + 2f * cellGapX
        val totalWidth = text.length * digitWidth + (text.length - 1) * 0.009f
        var cursorX = -totalWidth * 0.5f
        val topY = 1.285f
        val frontZ = 0.1535f
        val numberVertices = ArrayList<Float>()
        val backNumberVertices = ArrayList<Float>()

        text.forEach { digit ->
            val pattern = digits[digit] ?: digits['0']!!
            for (row in pattern.indices) {
                for (column in 0 until 3) {
                    if (pattern[row][column] != '1') continue
                    val x = cursorX + column * (cellWidth + cellGapX) + cellWidth * 0.5f
                    val y = topY - row * (cellHeight + cellGapY) - cellHeight * 0.5f
                    numberVertices.addAll(quad(x, y, frontZ, cellWidth, cellHeight).asIterable())
                    backNumberVertices.addAll(quad(x, y, -frontZ, cellWidth, cellHeight).asIterable())
                }
            }
            cursorX += digitWidth + 0.009f
        }
        if (numberVertices.isNotEmpty()) {
            parts.add(
                PlayerGeometryPart(
                    name = "JerseyNumber",
                    vertices = numberVertices.toFloatArray(),
                    color = numberColor.copyOf()
                )
            )
            parts.add(
                PlayerGeometryPart(
                    name = "JerseyBackNumber",
                    vertices = backNumberVertices.toFloatArray(),
                    color = numberColor.copyOf()
                )
            )
        }

        // Petit écusson rond sur le côté gauche de la poitrine.
        parts.add(
            PlayerGeometryPart(
                name = "JerseyBadge",
                vertices = disk(-0.155f, 1.30f, 0.151f, 0.025f, 0.025f),
                color = numberColor.copyOf()
            )
        )
        parts.add(
            PlayerGeometryPart(
                name = "JerseyBadgeCenter",
                vertices = disk(-0.155f, 1.30f, 0.154f, 0.011f, 0.011f),
                color = darkTrim
            )
        )

        // Liserés verticaux discrets sur les côtés du maillot.
        val trimWidth = 0.012f
        for (side in listOf(-1f, 1f)) {
            parts.add(
                PlayerGeometryPart(
                    name = "JerseyTrim",
                    vertices = quad(side * 0.222f, 1.16f, 0.137f, trimWidth, 0.42f),
                    color = numberColor.copyOf()
                )
            )
        }

        return parts
    }

    private fun quad(
        centerX: Float,
        centerY: Float,
        z: Float,
        width: Float,
        height: Float
    ): FloatArray {
        val left = centerX - width * 0.5f
        val right = centerX + width * 0.5f
        val bottom = centerY - height * 0.5f
        val top = centerY + height * 0.5f
        return floatArrayOf(
            left, bottom, z,
            right, bottom, z,
            right, top, z,
            left, bottom, z,
            right, top, z,
            left, top, z
        )
    }

    private fun disk(
        centerX: Float,
        centerY: Float,
        z: Float,
        radiusX: Float,
        radiusY: Float
    ): FloatArray {
        val output = ArrayList<Float>(36 * 9)
        val segments = 12
        for (i in 0 until segments) {
            val a1 = 2.0 * Math.PI * i / segments
            val a2 = 2.0 * Math.PI * (i + 1) / segments
            val x1 = centerX + kotlin.math.cos(a1).toFloat() * radiusX
            val y1 = centerY + kotlin.math.sin(a1).toFloat() * radiusY
            val x2 = centerX + kotlin.math.cos(a2).toFloat() * radiusX
            val y2 = centerY + kotlin.math.sin(a2).toFloat() * radiusY
            output.add(centerX); output.add(centerY); output.add(z)
            output.add(x1); output.add(y1); output.add(z)
            output.add(x2); output.add(y2); output.add(z)
        }
        return output.toFloatArray()
    }
}
