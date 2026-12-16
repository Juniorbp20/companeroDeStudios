package com.example.studybuddy.compose.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Una barra del gráfico semanal. */
data class BarPoint(val label: String, val value: Int)

/**
 * Gráfico de barras animado (crecen con rebote al aparecer).
 * La barra [highlightIndex] (por defecto la última, hoy) va en el color secundario.
 */
@Composable
fun WeekBarChart(
    points: List<BarPoint>,
    modifier: Modifier = Modifier,
    highlightIndex: Int = points.lastIndex,
    height: Dp = 180.dp
) {
    val max = (points.maxOfOrNull { it.value } ?: 0).coerceAtLeast(1)
    // En vista previa o captura no hay animación: se dibuja ya crecido.
    val inspection = LocalInspectionMode.current
    val grow = remember { Animatable(if (inspection) 1f else 0f) }
    LaunchedEffect(points) {
        if (inspection) return@LaunchedEffect
        grow.snapTo(0f)
        grow.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    Row(
        modifier = modifier.fillMaxWidth().height(height),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        points.forEachIndexed { i, p ->
            val color = if (i == highlightIndex) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                if (p.value > 0) {
                    Text(
                        p.value.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                val fraction = (p.value / max.toFloat()) * grow.value
                Box(
                    Modifier
                        .padding(top = 4.dp)
                        .width(22.dp)
                        .fillMaxHeight(fraction = (fraction * 0.78f).coerceAtLeast(0.04f))
                        .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                        .background(if (p.value > 0) color else MaterialTheme.colorScheme.surfaceContainerHighest)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    p.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Anillo de progreso grueso con extremos redondeados y animación con rebote. */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    strokeWidth: Dp = 14.dp,
    content: @Composable () -> Unit = {}
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessVeryLow),
        label = "ring"
    )
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            val inset = strokeWidth.toPx() / 2
            val arcSize = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(trackColor, 0f, 360f, false, topLeft, arcSize, style = stroke)
            if (animated > 0f) {
                drawArc(color, -90f, 360f * animated, false, topLeft, arcSize, style = stroke)
            }
        }
        content()
    }
}

@Composable
fun MiniRing(progress: Float, color: Color, modifier: Modifier = Modifier.size(56.dp), content: @Composable () -> Unit = {}) =
    ProgressRing(progress, modifier, color = color, strokeWidth = 7.dp, content = content)
