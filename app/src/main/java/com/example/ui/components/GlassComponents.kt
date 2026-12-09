package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.theme.GlassRimBottom
import com.example.ui.theme.GlassRimMid
import com.example.ui.theme.GlassRimTop
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianMid
import com.example.ui.theme.ObsidianOrbCenter
import com.example.ui.theme.ObsidianOrbMid
import com.example.ui.theme.PeriwinkleAccent

/**
 * Signature Industrial Dark Liquid-Glass Background:
 * Deep obsidian graphite canvas with a large luminous centered frosted ambient orb
 * and subtle specular atmospheric gradients matching the flagship glass aesthetic.
 */
@Composable
fun GlassAmbientBackground(
    modifier: Modifier = Modifier,
    orbCenterYFraction: Float = 0.48f,
    orbScale: Float = 1f,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ObsidianMid,
                        ObsidianBase,
                        ObsidianDeep
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val orbCenter = Offset(size.width * 0.50f, size.height * orbCenterYFraction)
            val orbRadius = (size.minDimension * 0.49f) * orbScale

            // Outer soft atmospheric bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        PeriwinkleAccent.copy(alpha = 0.11f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.50f, size.height * (orbCenterYFraction - 0.10f)),
                    radius = orbRadius * 1.45f
                ),
                center = Offset(size.width * 0.50f, size.height * (orbCenterYFraction - 0.10f)),
                radius = orbRadius * 1.45f
            )

            // Signature crisp frosted dark sphere/orb behind content
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        ObsidianOrbCenter.copy(alpha = 0.54f),
                        ObsidianOrbMid.copy(alpha = 0.62f),
                        Color(0xFF232734).copy(alpha = 0.55f)
                    ),
                    startY = orbCenter.y - orbRadius,
                    endY = orbCenter.y + orbRadius
                ),
                center = orbCenter,
                radius = orbRadius
            )

            // Subtle specular rim arc on the orb
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.05f)
                    ),
                    startY = orbCenter.y - orbRadius,
                    endY = orbCenter.y + orbRadius
                ),
                center = orbCenter,
                radius = orbRadius,
                style = Stroke(width = 1.4f)
            )
        }
        content()
    }
}

/**
 * Smoked Liquid-Glass Card with directional top-left specular bevel border
 * and subtle vertical frosted sheen.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val fillBrush = Brush.verticalGradient(
        colors = if (elevated) {
            listOf(
                Color(0x943C4254),
                Color(0xAD2A2F3D)
            )
        } else {
            listOf(
                Color(0x78343A4A),
                Color(0x96242834)
            )
        }
    )
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            if (elevated) Color(0x70FFFFFF) else GlassRimTop,
            GlassRimMid,
            GlassRimBottom
        )
    )

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, rimBrush),
            shadowElevation = if (elevated) 10.dp else 4.dp,
            modifier = modifier
        ) {
            Column(
                modifier = Modifier.background(fillBrush, shape),
                content = content
            )
        }
    } else {
        Surface(
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, rimBrush),
            shadowElevation = if (elevated) 10.dp else 4.dp,
            modifier = modifier
        ) {
            Column(
                modifier = Modifier.background(fillBrush, shape),
                content = content
            )
        }
    }
}

/**
 * Circular frosted-glass icon button (48dp touch target, crisp white specular rim)
 * matching the flagship circular top-bar glass controls.
 */
@Composable
fun GlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color(0x66FFFFFF),
            Color(0x1EFFFFFF),
            Color(0x38FFFFFF)
        )
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0x8A464C5E),
                        Color(0x942F3443)
                    )
                )
            )
            .border(1.dp, rimBrush, CircleShape)
            .clickable(onClick = onClick),
        content = content
    )
}

/**
 * Gleaming capsule frosted-glass CTA button (modeled after the flagship pill CTA).
 */
@Composable
fun GlassPillCta(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentTint: Color = Color.Transparent,
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(50)
    val baseTop = if (accentTint == Color.Transparent) Color(0xA65A6173) else accentTint.copy(alpha = 0.42f)
    val baseBottom = if (accentTint == Color.Transparent) Color(0xB8393E4D) else accentTint.copy(alpha = 0.24f)
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color(0x88FFFFFF),
            Color(0x28FFFFFF),
            Color(0x4DFFFFFF)
        )
    )
    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, rimBrush),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(baseTop, baseBottom)), shape)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * Vector-style landmark silhouette for each regional language card.
 */
@Composable
fun MonumentSilhouette(
    language: AppLanguage,
    tint: Color = Color.White.copy(alpha = 0.24f),
    modifier: Modifier = Modifier.size(width = 96.dp, height = 56.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val baseColor = tint
        val cutoutColor = ObsidianMid.copy(alpha = 0.65f)

        when (language) {
            AppLanguage.HI -> {
                drawRect(baseColor, Offset(w * 0.14f, h * 0.86f), Size(w * 0.72f, h * 0.12f))
                drawRect(baseColor, Offset(w * 0.18f, h * 0.34f), Size(w * 0.06f, h * 0.52f))
                drawRect(baseColor, Offset(w * 0.76f, h * 0.34f), Size(w * 0.06f, h * 0.52f))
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
                drawRoundRect(
                    color = cutoutColor,
                    topLeft = Offset(w * 0.44f, h * 0.60f),
                    size = Size(w * 0.12f, h * 0.26f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
            }

            AppLanguage.TE -> {
                drawRect(baseColor, Offset(w * 0.22f, h * 0.86f), Size(w * 0.56f, h * 0.12f))
                drawRect(baseColor, Offset(w * 0.26f, h * 0.22f), Size(w * 0.08f, h * 0.64f))
                drawRect(baseColor, Offset(w * 0.66f, h * 0.22f), Size(w * 0.08f, h * 0.64f))
                drawRect(baseColor, Offset(w * 0.34f, h * 0.46f), Size(w * 0.32f, h * 0.40f))
                drawCircle(baseColor, radius = w * 0.045f, center = Offset(w * 0.30f, h * 0.20f))
                drawCircle(baseColor, radius = w * 0.045f, center = Offset(w * 0.70f, h * 0.20f))
                drawRoundRect(
                    color = cutoutColor,
                    topLeft = Offset(w * 0.43f, h * 0.58f),
                    size = Size(w * 0.14f, h * 0.28f),
                    cornerRadius = CornerRadius(16f, 16f)
                )
            }

            AppLanguage.TA -> {
                drawRect(baseColor, Offset(w * 0.22f, h * 0.84f), Size(w * 0.56f, h * 0.14f))
                drawRect(baseColor, Offset(w * 0.27f, h * 0.68f), Size(w * 0.46f, h * 0.16f))
                drawRect(baseColor, Offset(w * 0.32f, h * 0.52f), Size(w * 0.36f, h * 0.16f))
                drawRect(baseColor, Offset(w * 0.37f, h * 0.36f), Size(w * 0.26f, h * 0.16f))
                drawRect(baseColor, Offset(w * 0.42f, h * 0.20f), Size(w * 0.16f, h * 0.16f))
                drawCircle(baseColor, radius = w * 0.03f, center = Offset(w * 0.45f, h * 0.15f))
                drawCircle(baseColor, radius = w * 0.03f, center = Offset(w * 0.55f, h * 0.15f))
                drawRoundRect(
                    color = cutoutColor,
                    topLeft = Offset(w * 0.45f, h * 0.72f),
                    size = Size(w * 0.10f, h * 0.26f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }

            AppLanguage.EN -> {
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
                drawRect(baseColor, Offset(w * 0.16f, h * 0.42f), Size(w * 0.68f, h * 0.56f))
                drawRect(baseColor, Offset(w * 0.28f, h * 0.24f), Size(w * 0.44f, h * 0.20f))
                drawCircle(baseColor, radius = w * 0.055f, center = Offset(w * 0.22f, h * 0.34f))
                drawCircle(baseColor, radius = w * 0.055f, center = Offset(w * 0.78f, h * 0.34f))
                drawRoundRect(
                    color = cutoutColor,
                    topLeft = Offset(w * 0.41f, h * 0.54f),
                    size = Size(w * 0.18f, h * 0.44f),
                    cornerRadius = CornerRadius(20f, 20f)
                )
            }

            AppLanguage.KN -> {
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
                        color = cutoutColor,
                        topLeft = Offset(w * (0.20f + i * 0.14f), h * 0.64f),
                        size = Size(w * 0.05f, h * 0.28f)
                    )
                }
            }
        }
    }
}
