package com.silvaspedro.ioslauncher.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.silvaspedro.ioslauncher.data.AppInfo

/** Ações que um ícone pode disparar; coordenadas sempre relativas à raiz. */
class IconActions(
    val onTap: (app: AppInfo, iconBounds: Rect) -> Unit,
    val onRemove: (AppInfo) -> Unit,
    val onEnterEdit: () -> Unit,
    val onDragStart: (key: String, pointer: Offset, iconTopLeft: Offset) -> Unit,
    val onDrag: (pointer: Offset) -> Unit,
    val onDragEnd: () -> Unit,
    val onBounds: (key: String, bounds: Rect) -> Unit,
)

private class CoordsHolder {
    var item: LayoutCoordinates? = null
    var icon: LayoutCoordinates? = null
}

private val labelStyle = TextStyle(
    color = Color.White,
    fontSize = 11.5.sp,
    fontWeight = FontWeight.Medium,
    textAlign = TextAlign.Center,
    shadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 1f), 4f),
)

@Composable
fun AppIconImage(app: AppInfo, iconSize: Dp, modifier: Modifier = Modifier) {
    Image(
        bitmap = app.icon,
        contentDescription = app.label,
        contentScale = ContentScale.Crop,
        modifier = modifier.size(iconSize).clip(IconShape),
    )
}

@Composable
fun AppIcon(
    app: AppInfo,
    iconSize: Dp,
    showLabel: Boolean,
    editMode: Boolean,
    isDragged: Boolean,
    actions: IconActions,
    modifier: Modifier = Modifier,
) {
    val holder = remember { CoordsHolder() }
    val currentActions by rememberUpdatedState(actions)
    val currentEditMode by rememberUpdatedState(editMode)
    val haptics = LocalHapticFeedback.current

    // No modo de edição, basta segurar um instante para começar a arrastar.
    val baseConfig = LocalViewConfiguration.current
    val editConfig = remember(baseConfig) {
        object : ViewConfiguration by baseConfig {
            override val longPressTimeoutMillis: Long = 150L
        }
    }
    val jiggle = if (editMode && !isDragged) jiggleRotation(app.key) else null

    CompositionLocalProvider(LocalViewConfiguration provides if (editMode) editConfig else baseConfig) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = modifier
                .onGloballyPositioned {
                    holder.item = it
                    currentActions.onBounds(app.key, it.boundsInRoot())
                }
                .alpha(if (isDragged) 0f else 1f)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        val icon = holder.icon
                        if (!currentEditMode && icon != null) currentActions.onTap(app, icon.boundsInRoot())
                    })
                }
                .pointerInput(Unit) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = start@{ offset ->
                            val item = holder.item ?: return@start
                            val icon = holder.icon ?: return@start
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (!currentEditMode) currentActions.onEnterEdit()
                            currentActions.onDragStart(app.key, item.localToRoot(offset), icon.positionInRoot())
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            holder.item?.let { currentActions.onDrag(it.localToRoot(change.position)) }
                        },
                        onDragEnd = { currentActions.onDragEnd() },
                        onDragCancel = { currentActions.onDragEnd() },
                    )
                },
        ) {
            Box(
                Modifier.graphicsLayer { rotationZ = jiggle?.value ?: 0f }
            ) {
                AppIconImage(app, iconSize, Modifier.onGloballyPositioned { holder.icon = it })
                if (editMode) {
                    MinusBadge(
                        onClick = { currentActions.onRemove(app) },
                        modifier = Modifier.align(Alignment.TopStart).offset((-6).dp, (-6).dp),
                    )
                }
            }
            if (showLabel) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = app.label,
                    style = labelStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(iconSize + 18.dp),
                )
            }
        }
    }
}

@Composable
private fun MinusBadge(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(Color(0xE6505055))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        Box(
            Modifier
                .width(10.dp)
                .height(2.dp)
                .background(Color.White, CircleShape)
        )
    }
}

/** Tremida do modo de edição; cada ícone tem um ritmo levemente diferente. */
@Composable
private fun jiggleRotation(key: String): State<Float> {
    val phase = remember(key) { (key.hashCode() and 0xFF) / 255f }
    val transition = rememberInfiniteTransition(label = "jiggle")
    return transition.animateFloat(
        initialValue = -1.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 120 + (phase * 50).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "rotation",
    )
}
