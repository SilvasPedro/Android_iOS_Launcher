package com.silvaspedro.ioslauncher.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * Papel de parede próprio do launcher (gradiente abstrato, original). Ele é
 * desenhado pelo app para que os painéis de vidro possam desfocá-lo.
 */
fun DrawScope.drawWallpaper(screen: Size) {
    val w = screen.width
    val h = screen.height
    if (w <= 0f || h <= 0f) return
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0A1236), Color(0xFF1A0E3A), Color(0xFF2A0F2E))), size = screen)

    fun blob(color: Color, cx: Float, cy: Float, r: Float) {
        drawRect(
            Brush.radialGradient(
                colors = listOf(color, color.copy(alpha = 0f)),
                center = Offset(cx * w, cy * h),
                radius = r * w,
            ),
            size = screen,
        )
    }
    blob(Color(0xCC2F6BFF), 0.15f, 0.22f, 0.85f)
    blob(Color(0xAA8A5CFF), 0.85f, 0.08f, 0.7f)
    blob(Color(0xB0FF5FA2), 0.95f, 0.5f, 0.75f)
    blob(Color(0xA0FF9A3D), 0.25f, 0.88f, 0.8f)
    blob(Color(0x6633E0FF), 0.55f, 0.62f, 0.5f)
}
