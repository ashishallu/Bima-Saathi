package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.ui.theme.ForestSecondary
import com.example.ui.theme.GlassDarkBorder
import com.example.ui.theme.GlassDarkSurface
import com.example.ui.theme.GlassLightBorder
import com.example.ui.theme.GlassLightSurface
import com.example.ui.theme.MarigoldTertiary
import com.example.ui.theme.RoyalBluePrimary

@Composable
fun GlassAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val gradientColors = if (isDark) {
        listOf(
            Color(0xFF0A1424),
            Color(0xFF10223A),
            Color(0xFF0D2829)
        )
    } else {
        listOf(
            Color(0xFFE7F0FE),
            Color(0xFFF3F8FF),
            Color(0xFFE8F5EF)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.linearGradient(colors = gradientColors))
    ) {
        // Subtle ambient orbs to give frosted glass cards real visual depth
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        RoyalBluePrimary.copy(alpha = if (isDark) 0.22f else 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.12f),
                    radius = size.width * 0.55f
                ),
                center = Offset(size.width * 0.15f, size.height * 0.12f),
                radius = size.width * 0.55f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ForestSecondary.copy(alpha = if (isDark) 0.20f else 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.42f),
                    radius = size.width * 0.50f
                ),
                center = Offset(size.width * 0.88f, size.height * 0.42f),
                radius = size.width * 0.50f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MarigoldTertiary.copy(alpha = if (isDark) 0.14f else 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.25f, size.height * 0.85f),
                    radius = size.width * 0.48f
                ),
                center = Offset(size.width * 0.25f, size.height * 0.85f),
                radius = size.width * 0.48f
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val container = if (isDark) {
        GlassDarkSurface.copy(alpha = if (elevated) 0.84f else 0.74f)
    } else {
        GlassLightSurface.copy(alpha = if (elevated) 0.92f else 0.80f)
    }
    val border = if (isDark) {
        GlassDarkBorder.copy(alpha = 0.70f)
    } else {
        GlassLightBorder.copy(alpha = 0.90f)
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(cornerRadius),
            color = container,
            border = BorderStroke(1.2.dp, border),
            shadowElevation = if (elevated) 6.dp else 2.dp,
            modifier = modifier
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = container,
            border = BorderStroke(1.2.dp, border),
            shadowElevation = if (elevated) 6.dp else 2.dp,
            modifier = modifier
        ) {
            Column(content = content)
        }
    }
}

/**
 * Vector-style landmark silhouette for each regional language card, modeled cleanly after the
 * reference language selection screen.
 */
@Composable
fun MonumentSilhouette(
    language: AppLanguage,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
    modifier: Modifier = Modifier.size(width = 96.dp, height = 56.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val baseColor = tint

        when (language) {
            AppLanguage.HI -> {
                // Taj Mahal dome & minarets
                drawRect(baseColor, Offset(w * 0.14f, h * 0.86f), Size(w * 0.72f, h * 0.12f))
                // Side minarets
                drawRect(baseColor, Offset(w * 0.18f, h * 0.34f), Size(w * 0.06f, h * 0.52f))
                drawRect(baseColor, Offset(w * 0.76f, h * 0.34f), Size(w * 0.06f, h * 0.52f))
                // Central structure & dome
                drawRect(baseColor, Offset(w * 0.30f, h * 0.50f), Size(w * 0.40f, h * 0.36f))
                drawArc(
                    color = baseColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.36f, h * 0.20f),
                    size = Size(w * 0.28f, h * 0.56f)
                )
                drawLine(baseColor, Offset(w * 0.50f, h * 0.10f), Offset(w * 0.50f, h * 0.22f), strokeWidth = 3f)
                // Central arch cutout
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.55f),
                    topLeft = Offset(w * 0.44f, h * 0.60f),
                    size = Size(w * 0.12f, h * 0.26f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
            }

            AppLanguage.TE -> {
                // Charminar 4-pillar & arches silhouette
                drawRect(baseColor, Offset(w * 0.22f, h * 0.86f), Size(w * 0.56f, h * 0.12f))
                drawRect(baseColor, Offset(w * 0.26f, h * 0.22f), Size(w * 0.08f, h * 0.64f))
                drawRect(baseColor, Offset(w * 0.66f, h * 0.22f), Size(w * 0.08f, h * 0.64f))
                drawRect(baseColor, Offset(w * 0.34f, h * 0.46f), Size(w * 0.32f, h * 0.40f))
                drawCircle(baseColor, radius = w * 0.045f, center = Offset(w * 0.30f, h * 0.20f))
                drawCircle(baseColor, radius = w * 0.045f, center = Offset(w * 0.70f, h * 0.20f))
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.55f),
                    topLeft = Offset(w * 0.43f, h * 0.58f),
                    size = Size(w * 0.14f, h * 0.28f),
                    cornerRadius = CornerRadius(16f, 16f)
                )
            }

            AppLanguage.TA -> {
                // Temple Gopuram stepped pyramid
                drawRect(baseColor, Offset(w * 0.22f, h * 0.84f), Size(w * 0.56f, h * 0.14f))
                drawRect(baseColor, Offset(w * 0.27f, h * 0.68f), Size(w * 0.46f, h * 0.16f))
                drawRect(baseColor, Offset(w * 0.32f, h * 0.52f), Size(w * 0.36f, h * 0.16f))
                drawRect(baseColor, Offset(w * 0.37f, h * 0.36f), Size(w * 0.26f, h * 0.16f))
                drawRect(baseColor, Offset(w * 0.42f, h * 0.20f), Size(w * 0.16f, h * 0.16f))
                drawCircle(baseColor, radius = w * 0.03f, center = Offset(w * 0.45f, h * 0.15f))
                drawCircle(baseColor, radius = w * 0.03f, center = Offset(w * 0.55f, h * 0.15f))
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.55f),
                    topLeft = Offset(w * 0.45f, h * 0.72f),
                    size = Size(w * 0.10f, h * 0.26f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }

            AppLanguage.EN -> {
                // Iconic twin-tower bridge silhouette
                drawRect(baseColor, Offset(w * 0.14f, h * 0.68f), Size(w * 0.72f, h * 0.08f))
                drawRect(baseColor, Offset(w * 0.28f, h * 0.20f), Size(w * 0.10f, h * 0.78f))
                drawRect(baseColor, Offset(w * 0.62f, h * 0.20f), Size(w * 0.10f, h * 0.78f))
                drawRect(baseColor, Offset(w * 0.28f, h * 0.30f), Size(w * 0.44f, h * 0.08f))
                val cable = Path().apply {
                    moveTo(w * 0.14f, h * 0.68f)
                    lineTo(w * 0.33f, h * 0.24f)
                    lineTo(w * 0.67f, h * 0.24f)
                    lineTo(w * 0.86f, h * 0.68f)
                }
                drawPath(cable, baseColor, style = Stroke(width = 3f))
            }

            AppLanguage.MR -> {
                // Gateway of India silhouette
                drawRect(baseColor, Offset(w * 0.16f, h * 0.42f), Size(w * 0.68f, h * 0.56f))
                drawRect(baseColor, Offset(w * 0.28f, h * 0.24f), Size(w * 0.44f, h * 0.20f))
                drawCircle(baseColor, radius = w * 0.055f, center = Offset(w * 0.22f, h * 0.34f))
                drawCircle(baseColor, radius = w * 0.055f, center = Offset(w * 0.78f, h * 0.34f))
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.55f),
                    topLeft = Offset(w * 0.41f, h * 0.54f),
                    size = Size(w * 0.18f, h * 0.44f),
                    cornerRadius = CornerRadius(20f, 20f)
                )
            }

            AppLanguage.KN -> {
                // Vidhana Soudha central dome & colonnade
                drawRect(baseColor, Offset(w * 0.12f, h * 0.56f), Size(w * 0.76f, h * 0.42f))
                drawRect(baseColor, Offset(w * 0.34f, h * 0.40f), Size(w * 0.32f, h * 0.18f))
                drawArc(
                    color = baseColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.38f, h * 0.18f),
                    size = Size(w * 0.24f, h * 0.40f)
                )
                for (i in 0..4) {
                    drawRect(
                        color = Color.White.copy(alpha = 0.45f),
                        topLeft = Offset(w * (0.20f + i * 0.14f), h * 0.64f),
                        size = Size(w * 0.05f, h * 0.28f)
                    )
                }
            }
        }
    }
}
