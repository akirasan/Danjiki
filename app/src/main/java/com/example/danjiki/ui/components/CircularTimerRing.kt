package com.example.danjiki.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.danjiki.model.AppSettings
import com.example.danjiki.model.DefaultMetabolicPhases
import com.example.danjiki.model.FastingRingColorMode
import com.example.danjiki.model.FastingRingStyle
import com.example.danjiki.model.MetabolicPhase
import com.example.danjiki.model.SessionMode
import com.example.danjiki.model.ThemeMode
import com.example.danjiki.ui.theme.DanjikiTheme
import com.example.danjiki.util.TimeFormatters
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CircularTimerRing(
    mode: SessionMode,
    elapsedMillis: Long,
    goalHours: Int,
    progressFraction: Float,
    currentPhase: MetabolicPhase?,
    phases: List<MetabolicPhase>,
    modifier: Modifier = Modifier,
    ringColorMode: FastingRingColorMode = FastingRingColorMode.PHASE,
    customRingColorHex: Long = AppSettings.DEFAULT_CUSTOM_RING_COLOR_HEX,
    ringStyle: FastingRingStyle = FastingRingStyle.ZEN_FADE
) {
    val isFasting = mode == SessionMode.FASTING
    val targetProgress = if (isFasting) {
        progressFraction.coerceIn(0f, 1f)
    } else {
        val eatingGoalHours = (24 - goalHours).coerceAtLeast(1)
        val eatingGoalMillis = eatingGoalHours * 3_600_000L
        (elapsedMillis.toDouble() / eatingGoalMillis.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "timerRingProgress"
    )

    val targetRingColor = if (isFasting) {
        when (ringColorMode) {
            FastingRingColorMode.PHASE -> currentPhase?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.primary
            FastingRingColorMode.THEME -> MaterialTheme.colorScheme.primary
            FastingRingColorMode.CUSTOM -> Color(customRingColorHex)
        }
    } else {
        MaterialTheme.colorScheme.tertiary
    }
    val ringColor by animateColorAsState(
        targetValue = targetRingColor,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "timerRingColor"
    )

    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceLowColor = MaterialTheme.colorScheme.surfaceContainerLow
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val softRingColor = lerp(ringColor, surfaceColor, 0.56f)

    val goalMillis = goalHours * 3_600_000L
    val eatingGoalHours = (24 - goalHours).coerceAtLeast(1)
    val eatingGoalMillis = eatingGoalHours * 3_600_000L
    val goalReached = isFasting && elapsedMillis >= goalMillis
    val percentInt = if (isFasting) {
        ((elapsedMillis.toDouble() / goalMillis.coerceAtLeast(1L)) * 100).roundToInt()
    } else {
        ((elapsedMillis.toDouble() / eatingGoalMillis.coerceAtLeast(1L)) * 100).roundToInt()
    }
    val phaseFractions = if (isFasting && goalHours > 0) {
        phases
            .filter { it.startHour in 1 until goalHours }
            .map { phase ->
                (phase.startHour.toFloat() / goalHours.toFloat()) to (elapsedMillis >= phase.startHour * 3_600_000L)
            }
    } else {
        emptyList()
    }

    Box(
        modifier = modifier.size(304.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            when (ringStyle) {
                FastingRingStyle.ASCII_DOTS -> drawAsciiDotMatrixRing(
                    progress = animatedProgress,
                    accent = ringColor,
                    accentSoft = softRingColor,
                    surfaceColor = surfaceColor,
                    onSurface = onSurfaceColor,
                    onSurfaceVariant = onSurfaceVariantColor,
                    phaseFractions = phaseFractions
                )

                FastingRingStyle.STIPPLE_HALO -> drawStippleHaloRing(
                    progress = animatedProgress,
                    accent = ringColor,
                    accentSoft = softRingColor,
                    surfaceColor = surfaceColor,
                    onSurface = onSurfaceColor,
                    phaseFractions = phaseFractions
                )

                FastingRingStyle.ZEN_FADE -> drawZenFadeRing(
                    progress = animatedProgress,
                    accent = ringColor,
                    surfaceColor = surfaceColor,
                    surfaceLowColor = surfaceLowColor,
                    onSurface = onSurfaceColor,
                    phaseFractions = phaseFractions
                )

                FastingRingStyle.DUAL_FILAMENT -> drawDualFilamentRing(
                    progress = animatedProgress,
                    accent = ringColor,
                    accentSoft = softRingColor,
                    surfaceColor = surfaceColor,
                    onSurface = onSurfaceColor,
                    phaseFractions = phaseFractions
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 46.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ringColor.copy(alpha = 0.12f))
                    .padding(horizontal = 11.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(ringColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isFasting) "EN AYUNO" else "COMIENDO",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = ringColor
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = TimeFormatters.formatDurationHMS(elapsedMillis),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 33.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = onSurfaceColor
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "$percentInt%",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = ringColor
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.bodyMedium,
                    color = onSurfaceVariantColor.copy(alpha = 0.6f)
                )
                Text(
                    text = if (isFasting) {
                        "${TimeFormatters.formatDurationHoursMinutes(elapsedMillis)} / ${goalHours}h"
                    } else {
                        "${TimeFormatters.formatDurationHoursMinutes(elapsedMillis)} / ${eatingGoalHours}h"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = onSurfaceVariantColor
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (isFasting) {
                val statusSubtext = if (goalReached) {
                    val extra = elapsedMillis - goalMillis
                    "¡Meta cumplida! (+${TimeFormatters.formatDurationHoursMinutes(extra)})"
                } else {
                    val remaining = (goalMillis - elapsedMillis).coerceAtLeast(0L)
                    "Faltan ${TimeFormatters.formatDurationHoursMinutes(remaining)}"
                }
                Text(
                    text = statusSubtext,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (goalReached) ringColor else onSurfaceVariantColor.copy(alpha = 0.85f),
                    fontWeight = if (goalReached) FontWeight.SemiBold else FontWeight.Normal
                )
            } else {
                Text(
                    text = if (goalHours < 24) "Ventana sugerida: ${eatingGoalHours}h" else "Listo para tu próximo ayuno",
                    style = MaterialTheme.typography.labelMedium,
                    color = onSurfaceVariantColor.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
fun FastingRingStyleMiniPreview(
    style: FastingRingStyle,
    accentColor: Color,
    modifier: Modifier = Modifier,
    progress: Float = 0.78f
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val softAccent = lerp(accentColor, surfaceColor, 0.56f)

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerR = size.minDimension / 2f
        val sweep = progress.coerceIn(0f, 1f) * 360f

        when (style) {
            FastingRingStyle.ASCII_DOTS -> {
                val ringR = outerR - 5.dp.toPx()
                val columns = 36
                val rows = listOf(-3.dp.toPx(), 0f, 3.dp.toPx())
                for (col in 0 until columns) {
                    val frac = col.toFloat() / columns.toFloat()
                    val angleRad = (-90.0 + frac * 360.0) * PI / 180.0
                    val cosA = cos(angleRad).toFloat()
                    val sinA = sin(angleRad).toFloat()
                    rows.forEachIndexed { rowIdx, ro ->
                        val pt = Offset(center.x + (ringR + ro) * cosA, center.y + (ringR + ro) * sinA)
                        if (frac > progress) {
                            drawCircle(
                                color = onSurfaceVariant.copy(alpha = 0.20f),
                                radius = 0.75.dp.toPx(),
                                center = pt
                            )
                        } else {
                            val t = (frac / progress.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                            val dither = if ((col + rowIdx) % 2 == 0) 0.18f else 0.52f
                            val boost = if (t >= dither) 1f else 0.48f
                            drawCircle(
                                color = lerp(softAccent, accentColor, t).copy(alpha = 0.35f + 0.65f * t),
                                radius = (0.75f + 0.85f * t * boost).dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }
            }

            FastingRingStyle.STIPPLE_HALO -> {
                val stroke = 4.5.dp.toPx()
                val ringR = outerR - stroke / 2f - 1.dp.toPx()
                val arcTL = Offset(center.x - ringR, center.y - ringR)
                val arcSz = Size(ringR * 2f, ringR * 2f)
                val cols = 34
                val stippleOffsets = listOf(4.2.dp.toPx(), 7.dp.toPx())
                for (col in 0 until cols) {
                    val frac = col.toFloat() / cols.toFloat()
                    if (frac <= progress) {
                        val t = (frac / progress.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                        val angleRad = (-90.0 + frac * 360.0) * PI / 180.0
                        stippleOffsets.forEachIndexed { idx, inward ->
                            if (idx == 0 || col % 2 == 0) {
                                val r = ringR - inward
                                val pt = Offset(
                                    center.x + r * cos(angleRad).toFloat(),
                                    center.y + r * sin(angleRad).toFloat()
                                )
                                drawCircle(
                                    color = accentColor.copy(alpha = (if (idx == 0) 0.45f else 0.24f) * (0.4f + 0.6f * t)),
                                    radius = (if (idx == 0) 0.85f else 0.65f).dp.toPx(),
                                    center = pt
                                )
                            }
                        }
                    }
                }
                drawArc(
                    color = onSurface.copy(alpha = 0.10f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = arcTL,
                    size = arcSz,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                rotate(degrees = -90f, pivot = center) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colorStops = arrayOf(
                                0.00f to softAccent,
                                0.55f to lerp(softAccent, accentColor, 0.55f),
                                0.96f to accentColor,
                                1.00f to accentColor
                            ),
                            center = center
                        ),
                        startAngle = 0f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTL,
                        size = arcSz,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }

            FastingRingStyle.ZEN_FADE -> {
                val stroke = 6.dp.toPx()
                val ringR = outerR - stroke / 2f - 1.dp.toPx()
                val arcTL = Offset(center.x - ringR, center.y - ringR)
                val arcSz = Size(ringR * 2f, ringR * 2f)
                drawArc(
                    color = onSurface.copy(alpha = 0.08f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = arcTL,
                    size = arcSz,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                rotate(degrees = -90f, pivot = center) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colorStops = arrayOf(
                                0.00f to accentColor.copy(alpha = 0.16f),
                                0.50f to accentColor.copy(alpha = 0.58f),
                                0.96f to accentColor,
                                1.00f to accentColor
                            ),
                            center = center
                        ),
                        startAngle = 0f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTL,
                        size = arcSz,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }

            FastingRingStyle.DUAL_FILAMENT -> {
                val stroke = 3.8.dp.toPx()
                val ringR = outerR - stroke / 2f - 1.5.dp.toPx()
                val innerR = ringR - 5.2.dp.toPx()
                val arcTL = Offset(center.x - ringR, center.y - ringR)
                val arcSz = Size(ringR * 2f, ringR * 2f)
                drawCircle(
                    color = onSurface.copy(alpha = 0.10f),
                    radius = innerR,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawArc(
                    color = onSurface.copy(alpha = 0.09f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = arcTL,
                    size = arcSz,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                rotate(degrees = -90f, pivot = center) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colorStops = arrayOf(
                                0.00f to accentColor.copy(alpha = 0.12f),
                                0.95f to accentColor.copy(alpha = 0.45f),
                                1.00f to accentColor.copy(alpha = 0.45f)
                            ),
                            center = center
                        ),
                        startAngle = 0f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(center.x - innerR, center.y - innerR),
                        size = Size(innerR * 2f, innerR * 2f),
                        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            colorStops = arrayOf(
                                0.00f to softAccent,
                                0.55f to lerp(softAccent, accentColor, 0.55f),
                                0.96f to accentColor,
                                1.00f to accentColor
                            ),
                            center = center
                        ),
                        startAngle = 0f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTL,
                        size = arcSz,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawAsciiDotMatrixRing(
    progress: Float,
    accent: Color,
    accentSoft: Color,
    surfaceColor: Color,
    onSurface: Color,
    onSurfaceVariant: Color,
    phaseFractions: List<Pair<Float, Boolean>>
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val ringRadius = size.minDimension / 2f - 16.dp.toPx()
    val columns = 84
    val rowOffsets = listOf(-8.5.dp.toPx(), -2.8.dp.toPx(), 2.8.dp.toPx(), 8.5.dp.toPx())
    val hasProgress = progress > 0.002f

    // Very subtle recessed circular guide behind the dot matrix
    drawCircle(
        color = onSurface.copy(alpha = 0.035f),
        radius = ringRadius,
        center = center,
        style = Stroke(width = 24.dp.toPx())
    )

    for (col in 0 until columns) {
        val frac = col.toFloat() / columns.toFloat()
        val angleRad = (-90.0 + frac * 360.0) * PI / 180.0
        val cosA = cos(angleRad).toFloat()
        val sinA = sin(angleRad).toFloat()
        val isReached = hasProgress && frac <= progress

        rowOffsets.forEachIndexed { rowIdx, radialOffset ->
            val r = ringRadius + radialOffset
            val pt = Offset(center.x + r * cosA, center.y + r * sinA)

            if (!isReached) {
                drawCircle(
                    color = onSurfaceVariant.copy(alpha = 0.16f),
                    radius = 1.15.dp.toPx(),
                    center = pt
                )
            } else {
                val t = (frac / progress).coerceIn(0f, 1f)
                val edgeFactor = if (rowIdx == 1 || rowIdx == 2) 1.0f else 0.78f
                val ditherCell = when {
                    col % 2 == 0 && rowIdx % 2 == 0 -> 0.12f
                    col % 2 == 1 && rowIdx % 2 == 1 -> 0.34f
                    col % 2 == 1 && rowIdx % 2 == 0 -> 0.56f
                    else -> 0.76f
                }
                val densityBoost = if (t >= ditherCell) 1f else 0.42f
                val dotRadius = (1.15f + 1.55f * t * edgeFactor * densityBoost).dp.toPx()
                val dotColor = lerp(accentSoft, accent, t)
                val dotAlpha = (0.30f + 0.70f * t) * if (t >= ditherCell) 1f else 0.55f

                if (t > 0.35f) {
                    drawCircle(
                        color = accent.copy(alpha = 0.12f * t),
                        radius = dotRadius * 1.05f,
                        center = pt + Offset(0f, 1.4.dp.toPx())
                    )
                }
                drawCircle(
                    color = dotColor.copy(alpha = dotAlpha.coerceIn(0.18f, 1f)),
                    radius = dotRadius,
                    center = pt
                )
            }
        }
    }

    // Minimal inner hairline ring
    drawCircle(
        color = onSurface.copy(alpha = 0.06f),
        radius = ringRadius - 17.dp.toPx(),
        center = center,
        style = Stroke(width = 1.dp.toPx())
    )

    // Subtle phase ticks on the inner hairline
    phaseFractions.forEach { (frac, reached) ->
        val angleRad = (-90.0 + frac * 360.0) * PI / 180.0
        val inner = ringRadius - 21.dp.toPx()
        val outer = ringRadius - 14.dp.toPx()
        drawLine(
            color = if (reached) accent.copy(alpha = 0.65f) else onSurfaceVariant.copy(alpha = 0.28f),
            start = Offset(center.x + inner * cos(angleRad).toFloat(), center.y + inner * sin(angleRad).toFloat()),
            end = Offset(center.x + outer * cos(angleRad).toFloat(), center.y + outer * sin(angleRad).toFloat()),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    if (hasProgress) {
        val tipRad = (-90.0 + progress * 360.0) * PI / 180.0
        val tip = Offset(
            center.x + ringRadius * cos(tipRad).toFloat(),
            center.y + ringRadius * sin(tipRad).toFloat()
        )
        drawCircle(color = accent.copy(alpha = 0.18f), radius = 9.dp.toPx(), center = tip)
        drawCircle(color = surfaceColor, radius = 5.5.dp.toPx(), center = tip)
        drawCircle(color = accent, radius = 3.2.dp.toPx(), center = tip)
    }
}

private fun DrawScope.drawStippleHaloRing(
    progress: Float,
    accent: Color,
    accentSoft: Color,
    surfaceColor: Color,
    onSurface: Color,
    phaseFractions: List<Pair<Float, Boolean>>
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val strokeWidth = 13.dp.toPx()
    val radius = size.minDimension / 2f - strokeWidth / 2f - 4.dp.toPx()
    val arcTopLeft = Offset(center.x - radius, center.y - radius)
    val arcSize = Size(radius * 2f, radius * 2f)
    val hasProgress = progress > 0.002f
    val sweep = (progress * 360f).coerceAtLeast(if (hasProgress) 3f else 0f)

    // Subtle ASCII stipple dot shadow fading inward inside the active arc
    if (hasProgress) {
        val columns = 90
        val stippleRings = listOf(11.dp.toPx(), 16.5.dp.toPx(), 22.dp.toPx())
        for (col in 0 until columns) {
            val frac = col.toFloat() / columns.toFloat()
            if (frac <= progress) {
                val t = (frac / progress).coerceIn(0f, 1f)
                val angleRad = (-90.0 + frac * 360.0) * PI / 180.0
                val cosA = cos(angleRad).toFloat()
                val sinA = sin(angleRad).toFloat()

                stippleRings.forEachIndexed { ringIdx, inwardOffset ->
                    val showDot = when (ringIdx) {
                        0 -> true
                        1 -> (col % 2 == 0) || t > 0.65f
                        else -> (col % 3 == 0) && t > 0.25f
                    }
                    if (showDot) {
                        val r = radius - inwardOffset
                        val pt = Offset(center.x + r * cosA, center.y + r * sinA)
                        val ringFade = when (ringIdx) {
                            0 -> 0.42f
                            1 -> 0.24f
                            else -> 0.13f
                        }
                        val dotR = when (ringIdx) {
                            0 -> (1.0f + 0.7f * t).dp.toPx()
                            1 -> (0.9f + 0.45f * t).dp.toPx()
                            else -> 0.85.dp.toPx()
                        }
                        drawCircle(
                            color = accent.copy(alpha = ringFade * (0.35f + 0.65f * t)),
                            radius = dotR,
                            center = pt
                        )
                    }
                }
            }
        }
    }

    // Whisper-quiet track
    drawArc(
        color = onSurface.copy(alpha = 0.08f),
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )

    if (sweep > 0f) {
        rotate(degrees = -90f, pivot = center) {
            val subtleGradient = Brush.sweepGradient(
                colorStops = arrayOf(
                    0.00f to accentSoft,
                    0.55f to lerp(accentSoft, accent, 0.55f),
                    0.96f to accent,
                    1.00f to accent
                ),
                center = center
            )
            drawArc(
                brush = subtleGradient,
                startAngle = 0f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = arcTopLeft + Offset(0f, 3.dp.toPx()),
                size = arcSize,
                alpha = 0.16f,
                style = Stroke(width = strokeWidth + 3.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                brush = subtleGradient,
                startAngle = 0f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }

    // Subtle phase dots along track
    phaseFractions.forEach { (frac, reached) ->
        val angleRad = (-90.0 + frac * 360.0) * PI / 180.0
        val pt = Offset(
            center.x + radius * cos(angleRad).toFloat(),
            center.y + radius * sin(angleRad).toFloat()
        )
        drawCircle(color = surfaceColor, radius = 4.dp.toPx(), center = pt)
        drawCircle(
            color = if (reached) accent else onSurface.copy(alpha = 0.25f),
            radius = 2.2.dp.toPx(),
            center = pt
        )
    }

    if (sweep > 0f) {
        val tipRad = (-90.0 + sweep) * PI / 180.0
        val tip = Offset(
            center.x + radius * cos(tipRad).toFloat(),
            center.y + radius * sin(tipRad).toFloat()
        )
        drawCircle(color = surfaceColor, radius = 6.5.dp.toPx(), center = tip)
        drawCircle(color = accent, radius = 3.8.dp.toPx(), center = tip)
    }
}

private fun DrawScope.drawZenFadeRing(
    progress: Float,
    accent: Color,
    surfaceColor: Color,
    surfaceLowColor: Color,
    onSurface: Color,
    phaseFractions: List<Pair<Float, Boolean>>
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val strokeWidth = 18.dp.toPx()
    val radius = size.minDimension / 2f - strokeWidth / 2f - 4.dp.toPx()
    val arcTopLeft = Offset(center.x - radius, center.y - radius)
    val arcSize = Size(radius * 2f, radius * 2f)
    val hasProgress = progress > 0.002f
    val sweep = (progress * 360f).coerceAtLeast(if (hasProgress) 3f else 0f)

    // Subtle inner recessed track
    drawArc(
        color = onSurface.copy(alpha = 0.06f),
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )
    drawCircle(
        color = onSurface.copy(alpha = 0.04f),
        radius = radius + strokeWidth / 2f,
        center = center,
        style = Stroke(width = 1.dp.toPx())
    )

    if (sweep > 0f) {
        rotate(degrees = -90f, pivot = center) {
            val zenBrush = Brush.sweepGradient(
                colorStops = arrayOf(
                    0.00f to accent.copy(alpha = 0.18f),
                    0.48f to accent.copy(alpha = 0.56f),
                    0.96f to accent,
                    1.00f to accent
                ),
                center = center
            )
            drawArc(
                brush = zenBrush,
                startAngle = 0f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = arcTopLeft + Offset(0f, 4.dp.toPx()),
                size = arcSize,
                alpha = 0.18f,
                style = Stroke(width = strokeWidth + 2.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                brush = zenBrush,
                startAngle = 0f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }

    // Ultra-subtle inner elevated paper disc
    val innerR = radius - strokeWidth * 0.72f
    drawCircle(
        color = Color.Black.copy(alpha = 0.04f),
        radius = innerR + 1.dp.toPx(),
        center = center + Offset(0f, 2.dp.toPx())
    )
    drawCircle(
        brush = Brush.verticalGradient(
            colors = listOf(surfaceColor, surfaceLowColor),
            startY = center.y - innerR,
            endY = center.y + innerR
        ),
        radius = innerR,
        center = center
    )

    // Subtle phase dots
    phaseFractions.forEach { (frac, reached) ->
        val angleRad = (-90.0 + frac * 360.0) * PI / 180.0
        val pt = Offset(
            center.x + radius * cos(angleRad).toFloat(),
            center.y + radius * sin(angleRad).toFloat()
        )
        drawCircle(color = surfaceColor, radius = 4.5.dp.toPx(), center = pt)
        drawCircle(
            color = if (reached) accent else onSurface.copy(alpha = 0.25f),
            radius = 2.5.dp.toPx(),
            center = pt
        )
    }

    if (sweep > 0f) {
        val tipRad = (-90.0 + sweep) * PI / 180.0
        val tip = Offset(
            center.x + radius * cos(tipRad).toFloat(),
            center.y + radius * sin(tipRad).toFloat()
        )
        drawCircle(color = Color.Black.copy(alpha = 0.12f), radius = 7.5.dp.toPx(), center = tip + Offset(0f, 1.5.dp.toPx()))
        drawCircle(color = surfaceColor, radius = 7.dp.toPx(), center = tip)
        drawCircle(color = accent, radius = 4.dp.toPx(), center = tip)
    }
}

private fun DrawScope.drawDualFilamentRing(
    progress: Float,
    accent: Color,
    accentSoft: Color,
    surfaceColor: Color,
    onSurface: Color,
    phaseFractions: List<Pair<Float, Boolean>>
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val strokeWidth = 11.dp.toPx()
    val radius = size.minDimension / 2f - strokeWidth / 2f - 8.dp.toPx()
    val innerTrackR = radius - 14.dp.toPx()
    val arcTopLeft = Offset(center.x - radius, center.y - radius)
    val arcSize = Size(radius * 2f, radius * 2f)
    val hasProgress = progress > 0.002f
    val sweep = (progress * 360f).coerceAtLeast(if (hasProgress) 3f else 0f)

    // Subtle outer guide hairline
    drawCircle(
        color = onSurface.copy(alpha = 0.05f),
        radius = radius + 8.dp.toPx(),
        center = center,
        style = Stroke(width = 1.dp.toPx())
    )
    // Inner concentric companion hairline
    drawCircle(
        color = onSurface.copy(alpha = 0.07f),
        radius = innerTrackR,
        center = center,
        style = Stroke(width = 1.2.dp.toPx())
    )

    // Main slim track
    drawArc(
        color = onSurface.copy(alpha = 0.07f),
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )

    if (sweep > 0f) {
        rotate(degrees = -90f, pivot = center) {
            val echoBrush = Brush.sweepGradient(
                colorStops = arrayOf(
                    0.00f to accent.copy(alpha = 0.06f),
                    0.96f to accent.copy(alpha = 0.36f),
                    1.00f to accent.copy(alpha = 0.36f)
                ),
                center = center
            )
            drawArc(
                brush = echoBrush,
                startAngle = 0f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(center.x - innerTrackR, center.y - innerTrackR),
                size = Size(innerTrackR * 2f, innerTrackR * 2f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            val mainBrush = Brush.sweepGradient(
                colorStops = arrayOf(
                    0.00f to accentSoft,
                    0.55f to lerp(accentSoft, accent, 0.55f),
                    0.96f to accent,
                    1.00f to accent
                ),
                center = center
            )
            drawArc(
                brush = mainBrush,
                startAngle = 0f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = arcTopLeft + Offset(0f, 3.dp.toPx()),
                size = arcSize,
                alpha = 0.16f,
                style = Stroke(width = strokeWidth + 3.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                brush = mainBrush,
                startAngle = 0f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }

    // Minimal phase dots on inner hairline
    phaseFractions.forEach { (frac, reached) ->
        val angleRad = (-90.0 + frac * 360.0) * PI / 180.0
        val pt = Offset(
            center.x + innerTrackR * cos(angleRad).toFloat(),
            center.y + innerTrackR * sin(angleRad).toFloat()
        )
        drawCircle(color = surfaceColor, radius = 3.6.dp.toPx(), center = pt)
        drawCircle(
            color = if (reached) accent.copy(alpha = 0.72f) else onSurface.copy(alpha = 0.25f),
            radius = 2.2.dp.toPx(),
            center = pt
        )
    }

    if (sweep > 0f) {
        val tipRad = (-90.0 + sweep) * PI / 180.0
        val tip = Offset(
            center.x + radius * cos(tipRad).toFloat(),
            center.y + radius * sin(tipRad).toFloat()
        )
        drawCircle(color = accent.copy(alpha = 0.16f), radius = 10.dp.toPx(), center = tip)
        drawCircle(color = surfaceColor, radius = 6.dp.toPx(), center = tip)
        drawCircle(color = accent, radius = 3.5.dp.toPx(), center = tip)
    }
}

@Preview(showBackground = true)
@Composable
fun CircularTimerRingAsciiPreview() {
    DanjikiTheme(themeMode = ThemeMode.LIGHT) {
        Surface {
            CircularTimerRing(
                mode = SessionMode.FASTING,
                elapsedMillis = 14 * 3_600_000L + 23 * 60_000L + 42_000L,
                goalHours = 16,
                progressFraction = 0.89f,
                currentPhase = DefaultMetabolicPhases.phases[2],
                phases = DefaultMetabolicPhases.phases,
                ringColorMode = FastingRingColorMode.THEME,
                ringStyle = FastingRingStyle.ASCII_DOTS
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CircularTimerRingDarkAsciiPreview() {
    DanjikiTheme(themeMode = ThemeMode.DARK) {
        Surface {
            CircularTimerRing(
                mode = SessionMode.FASTING,
                elapsedMillis = 14 * 3_600_000L + 23 * 60_000L + 42_000L,
                goalHours = 16,
                progressFraction = 0.89f,
                currentPhase = DefaultMetabolicPhases.phases[2],
                phases = DefaultMetabolicPhases.phases,
                ringColorMode = FastingRingColorMode.THEME,
                ringStyle = FastingRingStyle.ASCII_DOTS
            )
        }
    }
}
