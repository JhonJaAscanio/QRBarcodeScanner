package com.independentapps.qrscanner.feature.scanner

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.independentapps.qrscanner.ui.theme.BrandTealBright

@Composable
fun ScannerViewfinderOverlay(
    isPaused: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "scan_line")
    val scanProgress by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_line_progress"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        val frameSize = (size.minDimension * 0.68f).coerceAtMost(310.dp.toPx())
        val left = (size.width - frameSize) / 2f
        val top = (size.height - frameSize) / 2f - 24.dp.toPx()
        val rect = Rect(Offset(left, top), Size(frameSize, frameSize))
        val cornerRadius = 22.dp.toPx()

        // Dim surrounding region
        drawRect(color = Color.Black.copy(alpha = 0.56f))

        // Transparent cutout
        drawRoundRect(
            color = Color.Transparent,
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            blendMode = BlendMode.Clear
        )

        // Subtle inner border
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            style = Stroke(width = 1.dp.toPx())
        )

        // Precision corner brackets
        val bracketColor = if (isPaused) Color(0xFF94A3B8) else BrandTealBright
        val strokeWidth = 4.dp.toPx()
        val arm = 28.dp.toPx()

        // Top-left
        drawLine(bracketColor, Offset(rect.left, rect.top + arm), Offset(rect.left, rect.top + cornerRadius * 0.5f), strokeWidth, StrokeCap.Round)
        drawLine(bracketColor, Offset(rect.left + cornerRadius * 0.5f, rect.top), Offset(rect.left + arm, rect.top), strokeWidth, StrokeCap.Round)

        // Top-right
        drawLine(bracketColor, Offset(rect.right - arm, rect.top), Offset(rect.right - cornerRadius * 0.5f, rect.top), strokeWidth, StrokeCap.Round)
        drawLine(bracketColor, Offset(rect.right, rect.top + cornerRadius * 0.5f), Offset(rect.right, rect.top + arm), strokeWidth, StrokeCap.Round)

        // Bottom-left
        drawLine(bracketColor, Offset(rect.left, rect.bottom - arm), Offset(rect.left, rect.bottom - cornerRadius * 0.5f), strokeWidth, StrokeCap.Round)
        drawLine(bracketColor, Offset(rect.left + cornerRadius * 0.5f, rect.bottom), Offset(rect.left + arm, rect.bottom), strokeWidth, StrokeCap.Round)

        // Bottom-right
        drawLine(bracketColor, Offset(rect.right - arm, rect.bottom), Offset(rect.right - cornerRadius * 0.5f, rect.bottom), strokeWidth, StrokeCap.Round)
        drawLine(bracketColor, Offset(rect.right, rect.bottom - cornerRadius * 0.5f), Offset(rect.right, rect.bottom - arm), strokeWidth, StrokeCap.Round)

        // Animated scan beam when active
        if (!isPaused) {
            val beamY = rect.top + rect.height * scanProgress
            val inset = 14.dp.toPx()
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        BrandTealBright.copy(alpha = 0.9f),
                        Color.Transparent
                    ),
                    startX = rect.left + inset,
                    endX = rect.right - inset
                ),
                start = Offset(rect.left + inset, beamY),
                end = Offset(rect.right - inset, beamY),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
