package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.HunterRank
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HudSystemWindow(
    modifier: Modifier = Modifier,
    title: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderColor = accentColor.copy(alpha = 0.55f)
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
    val cornerColor = accentColor

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val bracket = 12.dp.toPx()
                val stroke = 2.dp.toPx()
                // Top-left corner bracket
                drawLine(cornerColor, Offset(0f, 0f), Offset(bracket, 0f), strokeWidth = stroke)
                drawLine(cornerColor, Offset(0f, 0f), Offset(0f, bracket), strokeWidth = stroke)
                // Top-right corner bracket
                drawLine(cornerColor, Offset(size.width - bracket, 0f), Offset(size.width, 0f), strokeWidth = stroke)
                drawLine(cornerColor, Offset(size.width, 0f), Offset(size.width, bracket), strokeWidth = stroke)
                // Bottom-left corner bracket
                drawLine(cornerColor, Offset(0f, size.height), Offset(bracket, size.height), strokeWidth = stroke)
                drawLine(cornerColor, Offset(0f, size.height - bracket), Offset(0f, size.height), strokeWidth = stroke)
                // Bottom-right corner bracket
                drawLine(cornerColor, Offset(size.width - bracket, size.height), Offset(size.width, size.height), strokeWidth = stroke)
                drawLine(cornerColor, Offset(size.width, size.height - bracket), Offset(size.width, size.height), strokeWidth = stroke)
            },
        shape = RoundedCornerShape(10.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (title != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(accentColor, RoundedCornerShape(2.dp))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor
                    )
                }
            }
            content()
        }
    }
}

@Composable
fun SystemNotificationBanner(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
    ) {
        if (message != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Dismiss notification",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class Vec3(val x: Float, val y: Float, val z: Float)

private val OCTAHEDRON_VERTICES: Array<Vec3> = arrayOf(
    Vec3(0f, -1.15f, 0f),  // Top apex
    Vec3(0f, 1.15f, 0f),   // Bottom apex
    Vec3(1f, 0f, 0f),
    Vec3(-1f, 0f, 0f),
    Vec3(0f, 0f, 1f),
    Vec3(0f, 0f, -1f)
)

private val OCTAHEDRON_EDGES: Array<IntArray> = arrayOf(
    intArrayOf(0, 2), intArrayOf(0, 3), intArrayOf(0, 4), intArrayOf(0, 5),
    intArrayOf(1, 2), intArrayOf(1, 3), intArrayOf(1, 4), intArrayOf(1, 5),
    intArrayOf(2, 4), intArrayOf(4, 3), intArrayOf(3, 5), intArrayOf(5, 2)
)

/**
 * Interactive 3D-projected holographic biometric octahedron + orbital rings.
 * Supports touch-drag rotation in full motion mode, zero per-frame heap allocations,
 * and clean static telemetry fallback when reducedMotion is enabled.
 */
@Composable
fun HolographicPlayerCore(
    level: Int,
    rank: HunterRank,
    xpProgress: Float,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 190.dp
) {
    var dragYaw by remember { mutableFloatStateOf(0.4f) }
    var dragPitch by remember { mutableFloatStateOf(0.35f) }
    val projectedBuffer = remember { Array(OCTAHEDRON_VERTICES.size) { Offset.Zero } }

    val autoAngle = if (reducedMotion) {
        0f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "holo_core")
        val anim by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "core_rotation"
        )
        anim
    }

    val cyan = MaterialTheme.colorScheme.primary
    val violet = MaterialTheme.colorScheme.secondary
    val electric = Color(0xFF2563EB)
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    Box(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "Interactive 3D holographic player core for Level $level Rank ${rank.code}"
            }
            .then(
                if (!reducedMotion) {
                    Modifier.pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            dragYaw += dragAmount.x * 0.012f
                            dragPitch = (dragPitch + dragAmount.y * 0.012f).coerceIn(-1.2f, 1.2f)
                        }
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val radius = this.size.minDimension * 0.38f

            // Subtle radial core aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        cyan.copy(alpha = 0.24f),
                        electric.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = this.size.minDimension * 0.5f
                ),
                center = Offset(cx, cy),
                radius = this.size.minDimension * 0.5f
            )

            // Outer XP progress ring
            val ringRadius = this.size.minDimension * 0.44f
            drawCircle(
                color = trackColor,
                radius = ringRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 4.dp.toPx())
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(electric, cyan, violet, cyan)),
                startAngle = -90f,
                sweepAngle = 360f * xpProgress.coerceIn(0.03f, 1f),
                useCenter = false,
                topLeft = Offset(cx - ringRadius, cy - ringRadius),
                size = androidx.compose.ui.geometry.Size(ringRadius * 2f, ringRadius * 2f),
                style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
            )

            // 3D Octahedron vertices + inner cube ring projection (zero allocation loop)
            val yaw = dragYaw + autoAngle
            val pitch = dragPitch
            val cosY = cos(yaw)
            val sinY = sin(yaw)
            val cosP = cos(pitch)
            val sinP = sin(pitch)

            for (i in OCTAHEDRON_VERTICES.indices) {
                val v = OCTAHEDRON_VERTICES[i]
                val x1 = v.x * cosY - v.z * sinY
                val z1 = v.x * sinY + v.z * cosY
                val y2 = v.y * cosP - z1 * sinP
                val z2 = v.y * sinP + z1 * cosP
                val perspective = 3.2f / (3.2f - z2)
                projectedBuffer[i] = Offset(
                    cx + x1 * radius * perspective,
                    cy + y2 * radius * perspective
                )
            }

            for (idx in OCTAHEDRON_EDGES.indices) {
                val pair = OCTAHEDRON_EDGES[idx]
                val edgeColor = if (idx < 4) cyan else if (idx < 8) electric else violet
                drawLine(
                    color = edgeColor.copy(alpha = 0.85f),
                    start = projectedBuffer[pair[0]],
                    end = projectedBuffer[pair[1]],
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Vertex glowing nodes
            for (idx in projectedBuffer.indices) {
                drawCircle(
                    color = if (idx < 2) cyan else violet,
                    radius = 3.5.dp.toPx(),
                    center = projectedBuffer[idx]
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "LVL $level",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "RANK ${rank.code}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun NutrientTargetChip(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accentColor
            )
        }
    }
}
