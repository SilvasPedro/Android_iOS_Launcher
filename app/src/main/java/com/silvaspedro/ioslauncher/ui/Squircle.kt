package com.silvaspedro.ioslauncher.ui

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/**
 * Superelipse (|x|^n + |y|^n = 1). Com n≈5 a curvatura fica contínua, como os
 * ícones do iOS, em vez de um retângulo com cantos arredondados simples.
 */
class SquircleShape(private val exponent: Double = 5.0) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val a = size.width / 2.0
        val b = size.height / 2.0
        val path = Path()
        val steps = 96
        for (i in 0..steps) {
            val t = 2 * PI * i / steps
            val c = cos(t)
            val s = sin(t)
            val x = (a + a * sign(c) * abs(c).pow(2.0 / exponent)).toFloat()
            val y = (b + b * sign(s) * abs(s).pow(2.0 / exponent)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

val IconShape = SquircleShape()
