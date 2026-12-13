package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.ExerciseDiagramType
import com.example.ui.theme.CardBorder
import com.example.ui.theme.PrimaryAccent
import com.example.ui.theme.SecondaryAccent
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftLavenderSurface
import com.example.ui.theme.SuccessGreen

/**
 * Clean, accurate minimalist biomechanical posture diagram for each exercise type.
 * Uses deterministic vector geometry (never misleading AI-generated exercise photos)
 * to illustrate body alignment, joint angles, equipment path, and target muscle focus.
 */
@Composable
fun ExerciseFormIllustration(
    diagramType: ExerciseDiagramType,
    musclesTargeted: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SoftLavenderSurface.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, CardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FORM & POSTURE GUIDE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryAccent
                )
                Text(
                    text = musclesTargeted.split(",").firstOrNull()?.trim().orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                val w = size.width
                val h = size.height
                val floorY = h * 0.86f
                val bodyColor = Color(0xFF2D2A3E)
                val accent = PrimaryAccent
                val equipColor = Color(0xFF6B7280)
                val motionColor = SuccessGreen
                val guideColor = SecondaryAccent.copy(alpha = 0.45f)

                // Floor reference line
                drawLine(
                    color = CardBorder,
                    start = Offset(w * 0.08f, floorY),
                    end = Offset(w * 0.92f, floorY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                when (diagramType) {
                    ExerciseDiagramType.BENCH_PRESS -> {
                        // Bench
                        drawLine(equipColor, Offset(w * 0.28f, h * 0.64f), Offset(w * 0.70f, h * 0.64f), 6.dp.toPx(), StrokeCap.Round)
                        drawLine(equipColor, Offset(w * 0.34f, h * 0.64f), Offset(w * 0.34f, floorY), 4.dp.toPx(), StrokeCap.Round)
                        drawLine(equipColor, Offset(w * 0.64f, h * 0.64f), Offset(w * 0.64f, floorY), 4.dp.toPx(), StrokeCap.Round)
                        // Supine lifter
                        drawCircle(bodyColor, 7.dp.toPx(), Offset(w * 0.33f, h * 0.52f))
                        drawLine(bodyColor, Offset(w * 0.38f, h * 0.56f), Offset(w * 0.62f, h * 0.56f), 5.dp.toPx(), StrokeCap.Round)
                        drawLine(bodyColor, Offset(w * 0.62f, h * 0.56f), Offset(w * 0.72f, h * 0.66f), 4.dp.toPx(), StrokeCap.Round)
                        drawLine(bodyColor, Offset(w * 0.72f, h * 0.66f), Offset(w * 0.74f, floorY), 4.dp.toPx(), StrokeCap.Round)
                        // Pressing arm + bar
                        drawLine(accent, Offset(w * 0.44f, h * 0.54f), Offset(w * 0.44f, h * 0.25f), 4.5.dp.toPx(), StrokeCap.Round)
                        drawLine(equipColor, Offset(w * 0.38f, h * 0.24f), Offset(w * 0.50f, h * 0.24f), 5.dp.toPx(), StrokeCap.Round)
                        drawMotionArrow(Offset(w * 0.54f, h * 0.46f), Offset(w * 0.54f, h * 0.20f), motionColor)
                    }

                    ExerciseDiagramType.SHOULDER_PRESS -> {
                        // Bench backrest
                        drawLine(equipColor, Offset(w * 0.40f, h * 0.32f), Offset(w * 0.42f, h * 0.68f), 5.dp.toPx(), StrokeCap.Round)
                        drawLine(equipColor, Offset(w * 0.42f, h * 0.68f), Offset(w * 0.58f, h * 0.68f), 5.dp.toPx(), StrokeCap.Round)
                        drawLine(equipColor, Offset(w * 0.45f, h * 0.68f), Offset(w * 0.45f, floorY), 4.dp.toPx(), StrokeCap.Round)
                        // Seated lifter
                        drawCircle(bodyColor, 7.dp.toPx(), Offset(w * 0.48f, h * 0.30f))
                        drawLine(bodyColor, Offset(w * 0.48f, h * 0.38f), Offset(w * 0.48f, h * 0.62f), 5.dp.toPx(), StrokeCap.Round)
                        drawLine(bodyColor, Offset(w * 0.48f, h * 0.62f), Offset(w * 0.60f, h * 0.66f), 4.dp.toPx(), StrokeCap.Round)
                        drawLine(bodyColor, Offset(w * 0.60f, h * 0.66f), Offset(w * 0.60f, floorY), 4.dp.toPx(), StrokeCap.Round)
                        // Arms pressing overhead
                        drawLine(accent, Offset(w * 0.48f, h * 0.42f), Offset(w * 0.54f, h * 0.16f), 4.dp.toPx(), StrokeCap.Round)
                        drawCircle(equipColor, 4.5.dp.toPx(), Offset(w * 0.54f, h * 0.14f))
                        drawMotionArrow(Offset(w * 0.64f, h * 0.42f), Offset(w * 0.64f, h * 0.14f), motionColor)
                    }

                    ExerciseDiagramType.DIPS_PUSHUP -> {
                        // Clean straight-line push-up posture
                        drawCircle(bodyColor, 7.dp.toPx(), Offset(w * 0.29f, h * 0.42f))
                        drawLine(bodyColor, Offset(w * 0.34f, h * 0.48f), Offset(w * 0.72f, floorY - 4.dp.toPx()), 5.dp.toPx(), StrokeCap.Round)
                        drawLine(accent, Offset(w * 0.38f, h * 0.52f), Offset(w * 0.35f, floorY), 4.5.dp.toPx(), StrokeCap.Round)
                        // Alignment dashed cue
                        drawLine(
                            color = guideColor,
                            start = Offset(w * 0.30f, h * 0.40f),
                            end = Offset(w * 0.74f, h * 0.78f),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )
                        drawMotionArrow(Offset(w * 0.22f, h * 0.68f), Offset(w * 0.22f, h * 0.38f), motionColor)
                    }

                    ExerciseDiagramType.PULL_UP_LAT -> {
                        // Overhead bar
                        drawLine(equipColor, Offset(w * 0.30f, h * 0.14f), Offset(w * 0.70f, h * 0.14f), 5.dp.toPx(), StrokeCap.Round)
                        // Arms gripping bar
                        drawLine(accent, Offset(w * 0.42f, h * 0.14f), Offset(w * 0.46f, h * 0.36f), 4.dp.toPx(), StrokeCap.Round)
                        drawLine(accent, Offset(w * 0.58f, h * 0.14f), Offset(w * 0.54f, h * 0.36f), 4.dp.toPx(), StrokeCap.Round)
                        // Head & torso
                        drawCircle(bodyColor, 7.dp.toPx(), Offset(w * 0.50f, h * 0.28f))
                        drawLine(bodyColor, Offset(w * 0.50f, h * 0.36f), Offset(w * 0.50f, h * 0.60f), 5.5.dp.toPx(), StrokeCap.Round)
                        drawLine(bodyColor, Offset(w * 0.50f, h * 0.60f), Offset(w * 0.46f, h * 0.80f), 4.dp.toPx(), StrokeCap.Round)
                        drawLine(bodyColor, Offset(w * 0.50f, h * 0.60f), Offset(w * 0.54f, h * 0.80f), 4.dp.toPx(), StrokeCap.Round)
                        drawMotionArrow(Offset(w * 0.68f, h * 0.55f), Offset(w * 0.68f, h * 0.24f), motionColor)
                    }

                    ExerciseDiagramType.CABLE_ROW -> {
                        // Cable pulley tower + horizontal cable
                        drawLine(equipColor, Offset(w * 0.22f, h * 0.20f), Offset(w * 0.22f, floorY), 5.dp.toPx(), StrokeCap.Round)
                        drawLine(guideColor, Offset(w * 0.22f, h * 0.54f), Offset(w * 0.48f, h * 0.54f), 2.5.dp.toPx())
                        // Seated upright rower
                        drawCircle(bodyColor, 7.dp.toPx(), Offset(w * 0.62f, h * 0.34f))
                        drawLine(bodyColor, Offset(w * 0.62f, h * 0.42f), Offset(w * 0.62f, h * 0.68f), 5.dp.toPx(), StrokeCap.Round)
                        drawLine(bodyColor, Offset(w * 0.62f, h * 0.68f), Offset(w * 0.40f, h * 0.72f), 4.dp.toPx(), StrokeCap.Round)
                        drawLine(bodyColor, Offset(w * 0.40f, h * 0.72f), Offset(w * 0.28f, h * 0.66f), 4.dp.toPx(), StrokeCap.Round)
                        // Pulling arm
                        drawLine(accent, Offset(w * 0.62f, h * 0.48f), Offset(w * 0.48f, h * 0.54f), 4.5.dp.toPx(), StrokeCap.Round)
                        drawMotionArrow(Offset(w * 0.36f, h * 0.38f), Offset(w * 0.54f, h * 0.38f), motionColor)
                    }

                    ExerciseDiagramType.BICEP_CURL -> {
                        // Standing posture with elbows anchored
                        drawCircle(bodyColor, 7.dp.toPx(), Offset(w * 0.46f, h * 0.22f))
                        drawLine(bodyColor, Offset(w * 0.46f, h * 0.30f), Offset(w * 0.46f, h * 0.58f), 5.dp.toPx(), StrokeCap.Round)
                        drawLine(bodyColor, Offset(w * 0.46f, h * 0.58f), Offset(w * 0.44f, floorY), 4.dp.toPx(), StrokeCap.Round)
                        drawLine(bodyColor, Offset(w * 0.46f, h * 0.58f), Offset(w * 0.50f, floorY), 4.dp.toPx(), StrokeCap.Round)
                        // Upper arm fixed + curling forearm
                        drawLine(accent, Offset(w * 0.46f, h * 0.36f), Offset(w * 0.48f, h * 0.52f), 4.5.dp.toPx(), StrokeCap.Round)
                        drawLine(accent, Offset(w * 0.48f, h * 0.52f), Offset(w * 0.58f, h * 0.40f), 4.5.dp.toPx(), StrokeCap.Round)
                        drawCircle(equipColor, 4.5.dp.toPx(), Offset(w * 0.59f, h * 0.39f))
                        drawMotionArrow(Offset(w * 0.63f, h * 0.58f), Offset(w * 0.63f, h * 0.34f), motionColor)
                    }

                    ExerciseDiagramType.SQUAT_LUNGE -> {
                        // Squat alignment: upright chest, hips back, knees over mid-foot
                        drawCircle(bodyColor, 7.dp.toPx(), Offset(w * 0.50f, h * 0.26f))
                        drawLine(bodyColor, Offset(w * 0.48f, h * 0.34f), Offset(w * 0.42f, h * 0.58f), 5.dp.toPx(), StrokeCap.Round)
                        drawLine(accent, Offset(w * 0.42f, h * 0.58f), Offset(w * 0.56f, h * 0.62f), 5.dp.toPx(), StrokeCap.Round)
                        drawLine(accent, Offset(w * 0.56f, h * 0.62f), Offset(w * 0.51f, floorY), 4.5.dp.toPx(), StrokeCap.Round)
                        // Barbell dot on upper traps
                        drawCircle(equipColor, 5.dp.toPx(), Offset(w * 0.46f, h * 0.35f))
                        drawMotionArrow(Offset(w * 0.66f, h * 0.32f), Offset(w * 0.66f, h * 0.64f), motionColor)
                    }

                    ExerciseDiagramType.ROMANIAN_DEADLIFT -> {
                        // Flat-back hip hinge
                        drawCircle(bodyColor, 7.dp.toPx(), Offset(w * 0.58f, h * 0.32f))
                        drawLine(bodyColor, Offset(w * 0.54f, h * 0.38f), Offset(w * 0.38f, h * 0.52f), 5.5.dp.toPx(), StrokeCap.Round)
                        drawLine(accent, Offset(w * 0.38f, h * 0.52f), Offset(w * 0.44f, h * 0.70f), 4.5.dp.toPx(), StrokeCap.Round)
                        drawLine(accent, Offset(w * 0.44f, h * 0.70f), Offset(w * 0.44f, floorY), 4.5.dp.toPx(), StrokeCap.Round)
                        // Hanging arms close to shins
                        drawLine(bodyColor, Offset(w * 0.52f, h * 0.40f), Offset(w * 0.50f, h * 0.72f), 4.dp.toPx(), StrokeCap.Round)
                        drawCircle(equipColor, 5.dp.toPx(), Offset(w * 0.50f, h * 0.73f))
                        drawMotionArrow(Offset(w * 0.34f, h * 0.42f), Offset(w * 0.24f, h * 0.42f), motionColor)
                    }

                    ExerciseDiagramType.CALF_RAISE -> {
                        // Raised step block
                        drawLine(equipColor, Offset(w * 0.38f, floorY - 8.dp.toPx()), Offset(w * 0.58f, floorY - 8.dp.toPx()), 7.dp.toPx(), StrokeCap.Round)
                        drawCircle(bodyColor, 7.dp.toPx(), Offset(w * 0.48f, h * 0.18f))
                        drawLine(bodyColor, Offset(w * 0.48f, h * 0.26f), Offset(w * 0.48f, h * 0.54f), 5.dp.toPx(), StrokeCap.Round)
                        drawLine(accent, Offset(w * 0.48f, h * 0.54f), Offset(w * 0.48f, floorY - 12.dp.toPx()), 4.5.dp.toPx(), StrokeCap.Round)
                        drawMotionArrow(Offset(w * 0.62f, h * 0.72f), Offset(w * 0.62f, h * 0.46f), motionColor)
                    }

                    ExerciseDiagramType.CORE_FLOOR -> {
                        // Supine core curl / leg raise posture
                        drawCircle(bodyColor, 7.dp.toPx(), Offset(w * 0.30f, h * 0.66f))
                        drawLine(bodyColor, Offset(w * 0.35f, h * 0.72f), Offset(w * 0.54f, floorY - 4.dp.toPx()), 5.dp.toPx(), StrokeCap.Round)
                        drawLine(accent, Offset(w * 0.54f, floorY - 4.dp.toPx()), Offset(w * 0.66f, h * 0.46f), 4.5.dp.toPx(), StrokeCap.Round)
                        drawMotionArrow(Offset(w * 0.72f, h * 0.68f), Offset(w * 0.68f, h * 0.40f), motionColor)
                    }

                    ExerciseDiagramType.PLANK_CLIMBER -> {
                        // Forearm plank neutral line
                        drawCircle(bodyColor, 7.dp.toPx(), Offset(w * 0.28f, h * 0.58f))
                        drawLine(accent, Offset(w * 0.34f, h * 0.62f), Offset(w * 0.72f, floorY - 4.dp.toPx()), 5.5.dp.toPx(), StrokeCap.Round)
                        drawLine(bodyColor, Offset(w * 0.36f, h * 0.64f), Offset(w * 0.36f, floorY), 4.dp.toPx(), StrokeCap.Round)
                        drawLine(bodyColor, Offset(w * 0.36f, floorY), Offset(w * 0.28f, floorY), 4.dp.toPx(), StrokeCap.Round)
                        drawLine(
                            color = motionColor,
                            start = Offset(w * 0.32f, h * 0.52f),
                            end = Offset(w * 0.74f, h * 0.74f),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                        )
                    }

                    ExerciseDiagramType.BURPEE_JUMP -> {
                        // Athletic jump / upward drive
                        drawCircle(bodyColor, 7.dp.toPx(), Offset(w * 0.50f, h * 0.22f))
                        drawLine(bodyColor, Offset(w * 0.50f, h * 0.30f), Offset(w * 0.50f, h * 0.54f), 5.dp.toPx(), StrokeCap.Round)
                        drawLine(accent, Offset(w * 0.50f, h * 0.34f), Offset(w * 0.40f, h * 0.16f), 4.dp.toPx(), StrokeCap.Round)
                        drawLine(accent, Offset(w * 0.50f, h * 0.34f), Offset(w * 0.60f, h * 0.16f), 4.dp.toPx(), StrokeCap.Round)
                        drawLine(accent, Offset(w * 0.50f, h * 0.54f), Offset(w * 0.44f, h * 0.74f), 4.5.dp.toPx(), StrokeCap.Round)
                        drawLine(accent, Offset(w * 0.50f, h * 0.54f), Offset(w * 0.56f, h * 0.74f), 4.5.dp.toPx(), StrokeCap.Round)
                        drawMotionArrow(Offset(w * 0.68f, h * 0.70f), Offset(w * 0.68f, h * 0.24f), motionColor)
                    }

                    ExerciseDiagramType.CARDIO_RUN -> {
                        // Running stride posture
                        drawCircle(bodyColor, 7.dp.toPx(), Offset(w * 0.54f, h * 0.22f))
                        drawLine(bodyColor, Offset(w * 0.52f, h * 0.30f), Offset(w * 0.46f, h * 0.56f), 5.dp.toPx(), StrokeCap.Round)
                        // Striding legs
                        drawLine(accent, Offset(w * 0.46f, h * 0.56f), Offset(w * 0.60f, h * 0.66f), 4.5.dp.toPx(), StrokeCap.Round)
                        drawLine(accent, Offset(w * 0.60f, h * 0.66f), Offset(w * 0.56f, floorY), 4.dp.toPx(), StrokeCap.Round)
                        drawLine(bodyColor, Offset(w * 0.46f, h * 0.56f), Offset(w * 0.34f, h * 0.70f), 4.dp.toPx(), StrokeCap.Round)
                        drawLine(bodyColor, Offset(w * 0.34f, h * 0.70f), Offset(w * 0.26f, h * 0.66f), 4.dp.toPx(), StrokeCap.Round)
                        drawMotionArrow(Offset(w * 0.64f, h * 0.42f), Offset(w * 0.78f, h * 0.42f), motionColor)
                    }

                    ExerciseDiagramType.STRETCH_RECOVERY -> {
                        // Gentle seated stretch / restorative posture
                        drawCircle(bodyColor, 7.dp.toPx(), Offset(w * 0.44f, h * 0.44f))
                        drawLine(bodyColor, Offset(w * 0.42f, h * 0.52f), Offset(w * 0.38f, floorY - 4.dp.toPx()), 5.dp.toPx(), StrokeCap.Round)
                        drawLine(accent, Offset(w * 0.38f, floorY - 4.dp.toPx()), Offset(w * 0.72f, floorY - 4.dp.toPx()), 4.5.dp.toPx(), StrokeCap.Round)
                        drawLine(motionColor, Offset(w * 0.44f, h * 0.54f), Offset(w * 0.66f, h * 0.70f), 4.dp.toPx(), StrokeCap.Round)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawMotionArrow(
    start: Offset,
    end: Offset,
    color: Color
) {
    val stroke = 2.5.dp.toPx()
    drawLine(color = color, start = start, end = end, strokeWidth = stroke, cap = StrokeCap.Round)
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
    val ux = dx / len
    val uy = dy / len
    val head = 7.dp.toPx()
    val wing1 = Offset(end.x - head * ux + head * 0.55f * uy, end.y - head * uy - head * 0.55f * ux)
    val wing2 = Offset(end.x - head * ux - head * 0.55f * uy, end.y - head * uy + head * 0.55f * ux)
    drawLine(color = color, start = end, end = wing1, strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(color = color, start = end, end = wing2, strokeWidth = stroke, cap = StrokeCap.Round)
}
