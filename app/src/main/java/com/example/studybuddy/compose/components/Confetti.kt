package com.example.studybuddy.compose.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Piece(val x: Float, val vx: Float, val vy: Float, val spin: Float, val color: Color, val w: Float, val h: Float)

/**
 * Lluvia de confeti que se dispara cada vez que cambia [trigger] (si no es 0).
 * No intercepta toques.
 */
@Composable
fun ConfettiOverlay(trigger: Int, modifier: Modifier = Modifier, colors: List<Color>) {
    if (trigger == 0) return
    val t = remember(trigger) { Animatable(0f) }
    val pieces = remember(trigger) {
        val r = Random(trigger)
        List(90) {
            Piece(
                x = r.nextFloat(),
                vx = (r.nextFloat() - 0.5f) * 0.6f,
                vy = 0.5f + r.nextFloat() * 0.9f,
                spin = r.nextFloat() * 720f - 360f,
                color = colors[r.nextInt(colors.size)],
                w = 8f + r.nextFloat() * 10f,
                h = 6f + r.nextFloat() * 8f
            )
        }
    }
    LaunchedEffect(trigger) {
        t.animateTo(1f, tween(durationMillis = 2200, easing = LinearEasing))
    }
    if (t.value >= 1f) return
    Canvas(modifier.fillMaxSize()) {
        val p = t.value
        pieces.forEach { pc ->
            val x = (pc.x + pc.vx * p + sin(p * 12f + pc.x * 10f) * 0.02f) * size.width
            val y = (-0.1f + pc.vy * p * 1.3f) * size.height
            val alpha = (1f - p).coerceIn(0f, 1f)
            rotate(pc.spin * p, pivot = Offset(x, y)) {
                drawRect(
                    color = pc.color.copy(alpha = alpha),
                    topLeft = Offset(x, y),
                    size = Size(pc.w * (0.6f + 0.4f * cos(p * 20f + pc.x * 5f)), pc.h)
                )
            }
        }
    }
}
