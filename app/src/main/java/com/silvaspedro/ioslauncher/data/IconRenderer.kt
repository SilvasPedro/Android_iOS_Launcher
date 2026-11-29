package com.silvaspedro.ioslauncher.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable

/**
 * Converte o ícone do app num bitmap quadrado "full-bleed", pronto para ser
 * recortado no formato squircle do iOS.
 */
object IconRenderer {

    fun render(drawable: Drawable, size: Int): Bitmap {
        if (drawable is AdaptiveIconDrawable) return renderAdaptive(drawable, size)
        return renderLegacy(drawable, size)
    }

    /**
     * Ícones adaptativos têm 108 unidades, das quais só as 72 centrais são
     * visíveis. Ampliamos as camadas em 1,5x para que a área visível preencha
     * todo o bitmap, igual aos ícones do iOS.
     */
    private fun renderAdaptive(drawable: AdaptiveIconDrawable, size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val inset = size / 4
        drawable.background?.let {
            it.setBounds(-inset, -inset, size + inset, size + inset)
            it.draw(canvas)
        }
        drawable.foreground?.let {
            it.setBounds(-inset, -inset, size + inset, size + inset)
            it.draw(canvas)
        }
        return bmp
    }

    /**
     * Ícones antigos: se o desenho já preenche os cantos, usamos como está;
     * senão, centralizamos sobre um fundo branco (como o iOS faria).
     */
    private fun renderLegacy(drawable: Drawable, size: Int): Bitmap {
        val probe = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(Canvas(probe))

        val m = (size * 0.08f).toInt()
        val last = size - 1 - m
        val fillsCorners = listOf(m to m, last to m, m to last, last to last)
            .all { (x, y) -> Color.alpha(probe.getPixel(x, y)) > 200 }
        if (fillsCorners) return probe

        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        val pad = (size * 0.16f).toInt()
        drawable.setBounds(pad, pad, size - pad, size - pad)
        drawable.draw(canvas)
        probe.recycle()
        return bmp
    }
}
