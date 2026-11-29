package com.silvaspedro.ioslauncher.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Tamanho da tela, usado para alinhar o wallpaper desfocado dentro do vidro. */
val LocalScreenSize = compositionLocalOf { Size.Zero }

private val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * Painel "Liquid Glass": desenha o wallpaper desfocado por trás, uma camada
 * de brilho e uma borda com reflexo especular.
 *
 * Abaixo do Android 12 não existe RenderEffect, então usamos um vidro fosco
 * mais opaco como alternativa.
 */
@Composable
fun GlassPanel(
    shape: Shape,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 28.dp,
    tint: Color = Color.White.copy(alpha = if (supportsBlur) 0.12f else 0.26f),
    content: @Composable BoxScope.() -> Unit = {},
) {
    val screen = LocalScreenSize.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier
            .onGloballyPositioned { origin = it.positionInRoot() }
            .clip(shape)
    ) {
        if (supportsBlur) {
            Box(
                Modifier
                    .matchParentSize()
                    .blur(blurRadius, BlurredEdgeTreatment.Rectangle)
                    .drawBehind { translate(-origin.x, -origin.y) { drawWallpaper(screen) } }
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(listOf(tint.copy(alpha = (tint.alpha * 1.4f).coerceAtMost(1f)), tint))
                )
        )
        Box(
            Modifier
                .matchParentSize()
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.55f),
                            Color.White.copy(alpha = 0.06f),
                            Color.White.copy(alpha = 0.06f),
                            Color.White.copy(alpha = 0.35f),
                        )
                    ),
                    shape = shape,
                )
        )
        content()
    }
}
