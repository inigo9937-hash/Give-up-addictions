package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.cloud.TreeStage
import com.example.ui.theme.DawnAmber
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.ForestPrimary
import com.example.ui.theme.SageGlow
import com.example.ui.theme.SageSoft
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HybridLayerBadge(isLocal: Boolean, label: String, modifier: Modifier = Modifier) {
    val bg = if (isLocal) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
    val fg = if (isLocal) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = if (isLocal) Icons.Filled.Lock else Icons.Filled.CloudDone,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
        )
    }
}

@Composable
fun TreeOfLifeCanvas(cleanDays: Int, modifier: Modifier = Modifier) {
    val stage = TreeStage.forCleanDays(cleanDays)
    val transition = rememberInfiniteTransition(label = "tree_breeze")
    val sway by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sway",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val groundY = h * 0.86f

        // Warm morning sun glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(DawnAmber.copy(alpha = 0.28f * pulse), Color.Transparent),
                center = Offset(cx, h * 0.42f),
                radius = w * 0.45f,
            ),
            radius = w * 0.45f,
            center = Offset(cx, h * 0.42f),
        )

        // Soil mound
        drawOval(
            color = Color(0xFF3E2F23),
            topLeft = Offset(cx - w * 0.28f, groundY - h * 0.04f),
            size = Size(w * 0.56f, h * 0.10f),
        )

        val trunkColor = Color(0xFF5D4037)
        when (stage) {
            TreeStage.SEMILLA -> {
                // Seed pod + tiny glowing sprout
                drawOval(
                    color = DawnAmber,
                    topLeft = Offset(cx - w * 0.06f, groundY - h * 0.08f),
                    size = Size(w * 0.12f, h * 0.09f),
                )
                val stem = Path().apply {
                    moveTo(cx, groundY - h * 0.06f)
                    quadraticTo(cx + sway * 6f, groundY - h * 0.16f, cx + sway * 10f, groundY - h * 0.22f)
                }
                drawPath(stem, color = SageGlow, style = Stroke(width = 7f, cap = StrokeCap.Round))
                drawCircle(SageSoft, radius = w * 0.05f, center = Offset(cx + sway * 10f - 8f, groundY - h * 0.23f))
            }

            TreeStage.BROTE -> {
                val stem = Path().apply {
                    moveTo(cx, groundY)
                    quadraticTo(cx + sway * 8f, groundY - h * 0.22f, cx + sway * 12f, groundY - h * 0.40f)
                }
                drawPath(stem, color = ForestPrimary, style = Stroke(width = 11f, cap = StrokeCap.Round))
                drawOval(
                    color = SageGlow,
                    topLeft = Offset(cx - w * 0.14f + sway * 10f, groundY - h * 0.36f),
                    size = Size(w * 0.15f, h * 0.08f),
                )
                drawOval(
                    color = SageSoft,
                    topLeft = Offset(cx + sway * 12f, groundY - h * 0.44f),
                    size = Size(w * 0.16f, h * 0.09f),
                )
            }

            TreeStage.ARBOL_JOVEN -> {
                drawLine(
                    color = trunkColor,
                    start = Offset(cx, groundY),
                    end = Offset(cx + sway * 5f, groundY - h * 0.42f),
                    strokeWidth = 18f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = trunkColor,
                    start = Offset(cx + sway * 2f, groundY - h * 0.26f),
                    end = Offset(cx - w * 0.14f + sway * 8f, groundY - h * 0.40f),
                    strokeWidth = 9f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = trunkColor,
                    start = Offset(cx + sway * 3f, groundY - h * 0.30f),
                    end = Offset(cx + w * 0.14f + sway * 8f, groundY - h * 0.42f),
                    strokeWidth = 9f,
                    cap = StrokeCap.Round,
                )
                val canopyCenters = listOf(
                    Offset(cx + sway * 7f, groundY - h * 0.50f) to w * 0.17f,
                    Offset(cx - w * 0.15f + sway * 8f, groundY - h * 0.42f) to w * 0.12f,
                    Offset(cx + w * 0.15f + sway * 8f, groundY - h * 0.43f) to w * 0.12f,
                )
                canopyCenters.forEachIndexed { idx, (pt, rad) ->
                    drawCircle(if (idx == 0) SageGlow else ForestPrimary, radius = rad, center = pt)
                }
            }

            TreeStage.ARBOL_MADURO -> {
                // Full luminous canopy + golden fruit/lights
                drawLine(
                    color = trunkColor,
                    start = Offset(cx, groundY),
                    end = Offset(cx + sway * 4f, groundY - h * 0.46f),
                    strokeWidth = 26f,
                    cap = StrokeCap.Round,
                )
                drawLine(trunkColor, Offset(cx, groundY - h * 0.28f), Offset(cx - w * 0.18f, groundY - h * 0.46f), 12f, StrokeCap.Round)
                drawLine(trunkColor, Offset(cx, groundY - h * 0.30f), Offset(cx + w * 0.18f, groundY - h * 0.46f), 12f, StrokeCap.Round)

                val clusters = listOf(
                    Offset(cx + sway * 6f, groundY - h * 0.56f) to w * 0.22f,
                    Offset(cx - w * 0.19f + sway * 7f, groundY - h * 0.47f) to w * 0.15f,
                    Offset(cx + w * 0.19f + sway * 7f, groundY - h * 0.47f) to w * 0.15f,
                    Offset(cx - w * 0.10f + sway * 5f, groundY - h * 0.62f) to w * 0.13f,
                    Offset(cx + w * 0.10f + sway * 5f, groundY - h * 0.62f) to w * 0.13f,
                )
                clusters.forEachIndexed { idx, (pt, r) ->
                    drawCircle(if (idx % 2 == 0) SageGlow else ForestPrimary, radius = r, center = pt)
                }
                // Golden milestone lights
                for (i in 0 until 6) {
                    val angle = i * 1.05f + sway * 0.12f
                    val ox = cx + cos(angle) * w * 0.18f
                    val oy = groundY - h * 0.52f + sin(angle) * h * 0.10f
                    drawCircle(DawnAmber, radius = 6.5f * pulse, center = Offset(ox, oy))
                }
            }
        }
    }
}

@Composable
fun CrystalJarCanvas(savedEur: Double, cleanDays: Int, modifier: Modifier = Modifier) {
    val fillFraction = (cleanDays / 90f).coerceIn(0.08f, 0.92f)
    val transition = rememberInfiniteTransition(label = "jar_shimmer")
    val shimmer by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600), RepeatMode.Reverse),
        label = "shimmer",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val jarLeft = w * 0.26f
        val jarWidth = w * 0.48f
        val jarTop = h * 0.18f
        val jarHeight = h * 0.72f

        // Jar neck & cork
        drawRoundRect(
            color = DawnAmber.copy(alpha = 0.85f),
            topLeft = Offset(w * 0.36f, h * 0.08f),
            size = Size(w * 0.28f, h * 0.09f),
            cornerRadius = CornerRadius(12f, 12f),
        )

        // Liquid / golden coins fill
        val liquidHeight = jarHeight * fillFraction
        val liquidTop = jarTop + (jarHeight - liquidHeight)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    DawnAmber.copy(alpha = 0.75f + 0.15f * shimmer),
                    SageGlow.copy(alpha = 0.85f),
                )
            ),
            topLeft = Offset(jarLeft + 8f, liquidTop),
            size = Size(jarWidth - 16f, liquidHeight - 6f),
            cornerRadius = CornerRadius(24f, 24f),
        )

        // Floating golden coins inside jar
        val orbCount = (cleanDays.coerceAtLeast(1) / 3).coerceIn(3, 14)
        for (i in 0 until orbCount) {
            val col = i % 3
            val row = i / 3
            val ox = jarLeft + jarWidth * (0.25f + col * 0.25f)
            val oy = (jarTop + jarHeight - 24f) - row * 24f
            if (oy > liquidTop + 10f) {
                drawCircle(DawnAmber, radius = 9f, center = Offset(ox, oy))
            }
        }

        // Glass jar outline
        drawRoundRect(
            color = SageSoft,
            topLeft = Offset(jarLeft, jarTop),
            size = Size(jarWidth, jarHeight),
            cornerRadius = CornerRadius(32f, 32f),
            style = Stroke(width = 6f),
        )
        // Glass specular highlight
        drawLine(
            color = Color.White.copy(alpha = 0.45f),
            start = Offset(jarLeft + 18f, jarTop + 28f),
            end = Offset(jarLeft + 18f, jarTop + jarHeight - 28f),
            strokeWidth = 5f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun PhysiologicalAvatarCanvas(cleanDays: Int, modifier: Modifier = Modifier) {
    val healthFactor = (cleanDays / 90f).coerceIn(0f, 1f)
    val avatarAlpha = 0.5f + healthFactor * 0.5f
    val vitalGreen = Color.hsl(hue = 135f, saturation = 0.25f + healthFactor * 0.65f, lightness = 0.46f)

    val transition = rememberInfiniteTransition(label = "avatar_pulse")
    val auraScale by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "aura",
    )

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseR = size.minDimension * 0.34f

        // Outer physiological vitality aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(vitalGreen.copy(alpha = 0.38f * avatarAlpha), Color.Transparent),
                center = Offset(cx, cy),
                radius = baseR * 1.45f * auraScale,
            ),
            radius = baseR * 1.45f * auraScale,
            center = Offset(cx, cy),
        )

        // Orbital ring (circulatory / dopamine balance)
        drawCircle(
            color = DawnAmber.copy(alpha = 0.45f + healthFactor * 0.45f),
            radius = baseR * 1.05f,
            center = Offset(cx, cy),
            style = Stroke(width = 4f),
        )

        // 3D-shaded silhouette head & shoulders
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(SageSoft.copy(alpha = avatarAlpha), vitalGreen.copy(alpha = avatarAlpha), ForestDeep),
                center = Offset(cx - baseR * 0.15f, cy - baseR * 0.38f),
                radius = baseR * 0.55f,
            ),
            radius = baseR * 0.30f,
            center = Offset(cx, cy - baseR * 0.34f),
        )
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(vitalGreen.copy(alpha = avatarAlpha), ForestDeep),
            ),
            topLeft = Offset(cx - baseR * 0.52f, cy + baseR * 0.04f),
            size = Size(baseR * 1.04f, baseR * 0.68f),
        )

        // Luminous heart core pulsing inside chest
        drawCircle(
            color = DawnAmber.copy(alpha = 0.65f + 0.35f * healthFactor),
            radius = baseR * 0.11f * auraScale,
            center = Offset(cx, cy + baseR * 0.28f),
        )
    }
}
