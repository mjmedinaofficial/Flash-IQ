package com.example.prelimproject.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.prelimproject.ui.theme.Ios
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val TWO_PI = (2 * PI).toFloat()

/** A soft glow that wanders on a closed Lissajous path, so the loop has no visible seam. */
private data class Glow(
    val color: Color,
    val radius: Float,
    val ax: Float, val ay: Float,
    val fx: Int, val fy: Int,
    val px: Float, val py: Float
)

/** A translucent flashcard drifting up the screen. */
private data class Floater(
    val x: Float,
    val width: Float,
    val speed: Int,
    val phase: Float,
    val tilt: Float,
    val sway: Float
)

/**
 * Living backdrop for the sign-in screen: large colored glows drift slowly while
 * frosted flashcards float upward. Every animated value is read inside the Canvas
 * draw lambda, so this only redraws each frame and never recomposes.
 */
@Composable
fun AnimatedLoginBackground(modifier: Modifier = Modifier) {
    val c = Ios.colors
    val glowAlpha = if (c.isDark) 0.42f else 0.34f
    val glows = remember(c) {
        listOf(
            Glow(c.blue.copy(alpha = glowAlpha), 0.62f, 0.32f, 0.22f, 1, 1, 0f, 0.6f),
            Glow(c.purple.copy(alpha = glowAlpha), 0.55f, 0.30f, 0.28f, 1, 2, 2.1f, 1.3f),
            Glow(c.teal.copy(alpha = glowAlpha * 0.85f), 0.5f, 0.26f, 0.30f, 2, 1, 4.0f, 2.4f),
            Glow(c.pink.copy(alpha = glowAlpha * 0.6f), 0.42f, 0.34f, 0.24f, 1, 1, 3.3f, 4.2f),
            Glow(c.indigo.copy(alpha = glowAlpha), 0.5f, 0.22f, 0.32f, 2, 2, 5.1f, 0.4f)
        )
    }
    val floaters = remember {
        listOf(
            Floater(0.12f, 0.17f, 1, 0.00f, -12f, 10f),
            Floater(0.82f, 0.21f, 1, 0.38f, 9f, 14f),
            Floater(0.30f, 0.13f, 2, 0.55f, 16f, 8f),
            Floater(0.66f, 0.15f, 2, 0.12f, -8f, 12f),
            Floater(0.50f, 0.11f, 3, 0.72f, 5f, 6f),
            Floater(0.92f, 0.12f, 2, 0.86f, -18f, 9f),
            Floater(0.05f, 0.14f, 3, 0.30f, 12f, 7f)
        )
    }
    val cardFill = if (c.isDark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.55f)
    val cardEdge = if (c.isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.9f)
    val lineColor = c.accent.copy(alpha = if (c.isDark) 0.22f else 0.18f)

    val transition = rememberInfiniteTransition(label = "loginBackground")
    // One slow master clock; integer frequencies keep every motion seamless when it wraps.
    val time = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(36_000, easing = LinearEasing), RepeatMode.Restart),
        label = "clock"
    )

    Canvas(modifier) {
        val t = time.value
        val w = size.width
        val h = size.height
        val base = min(w, h)

        drawRect(c.groupedBackground)

        glows.forEach { g ->
            val center = Offset(
                w * (0.5f + g.ax * sin(TWO_PI * t * g.fx + g.px)),
                h * (0.5f + g.ay * cos(TWO_PI * t * g.fy + g.py))
            )
            val radius = base * g.radius * (1f + 0.08f * sin(TWO_PI * t * 2 + g.px))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(g.color, g.color.copy(alpha = 0f)),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
        }

        floaters.forEach { f ->
            val cardW = w * f.width
            val cardH = cardW * 1.3f
            val travel = h + cardH * 2
            val progress = (t * f.speed + f.phase) % 1f
            val y = h + cardH - progress * travel
            val x = w * f.x + sin(TWO_PI * (t * f.speed + f.phase)) * f.sway * density
            val angle = f.tilt + sin(TWO_PI * (t * f.speed * 2 + f.phase)) * 6f
            val radius = CornerRadius(cardW * 0.16f)
            rotate(angle, pivot = Offset(x, y)) {
                val topLeft = Offset(x - cardW / 2, y - cardH / 2)
                drawRoundRect(cardFill, topLeft, Size(cardW, cardH), radius)
                drawRoundRect(cardEdge, topLeft, Size(cardW, cardH), radius, style = Stroke(width = 1f * density))
                // Two "text" lines so the shapes read as flashcards.
                val lineH = cardH * 0.07f
                drawRoundRect(
                    lineColor,
                    Offset(topLeft.x + cardW * 0.18f, topLeft.y + cardH * 0.36f),
                    Size(cardW * 0.64f, lineH),
                    CornerRadius(lineH / 2)
                )
                drawRoundRect(
                    lineColor,
                    Offset(topLeft.x + cardW * 0.18f, topLeft.y + cardH * 0.52f),
                    Size(cardW * 0.42f, lineH),
                    CornerRadius(lineH / 2)
                )
            }
        }
    }
}
