package com.nsp.linguaroots.ui

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import kotlin.random.Random

/** False when the phone's "Remove animations" setting is on, so effects are skipped for people who asked for that. */
@Composable
fun systemAnimationsOn(): Boolean {
    val context = LocalContext.current
    return remember {
        try {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
        } catch (e: Exception) {
            true
        }
    }
}

private class Piece(val x: Float, val vx: Float, val vy: Float, val spin: Float, val w: Float, val h: Float, val color: Color)

private val PARTY = listOf(
    Color(0xFF2E7D32), Color(0xFF66BB6A), Color(0xFFFFC107), Color(0xFFFF7043),
    Color(0xFF42A5F5), Color(0xFFAB47BC), Color(0xFFEC407A),
)

/**
 * A short burst of confetti over a soft green glow, then nothing: about 2.5 seconds, 60 pieces,
 * one Canvas, and no work at all once it is over. Shown when [play] becomes true.
 * Touches pass through it, and it is skipped when [enabled] is false or animations are off on the phone.
 */
@Composable
fun Celebration(play: Boolean, enabled: Boolean = true, modifier: Modifier = Modifier) {
    if (!play || !enabled || !systemAnimationsOn()) return
    val pieces = remember {
        val r = Random(System.nanoTime())
        List(60) {
            Piece(
                x = r.nextFloat(),
                vx = (r.nextFloat() - 0.5f) * 0.35f,
                vy = 0.25f + r.nextFloat() * 0.45f,
                spin = (r.nextFloat() - 0.5f) * 720f,
                w = 6f + r.nextFloat() * 8f,
                h = 10f + r.nextFloat() * 10f,
                color = PARTY[r.nextInt(PARTY.size)],
            )
        }
    }
    val glow = remember { Animatable(0.35f) }
    var t by remember { mutableFloatStateOf(0f) }
    val duration = 2.5f
    LaunchedEffect(Unit) { glow.animateTo(0f, tween(1400)) }
    LaunchedEffect(Unit) {
        val start = withFrameNanosSafe()
        while (t < duration) {
            val now = withFrameNanosSafe()
            t = ((now - start) / 1_000_000_000f).coerceAtLeast(0f)
        }
    }
    if (t >= duration) return
    Canvas(modifier.fillMaxSize()) {
        if (glow.value > 0.01f) {
            drawRect(
                Brush.radialGradient(
                    listOf(Color(0xFF2E7D32).copy(alpha = glow.value), Color.Transparent),
                    center = Offset(size.width / 2f, size.height * 0.45f),
                    radius = size.maxDimension * 0.7f,
                ),
            )
        }
        val fade = if (t > duration - 0.6f) ((duration - t) / 0.6f).coerceIn(0f, 1f) else 1f
        pieces.forEach { p ->
            val x = (p.x + p.vx * t) * size.width
            val y = -30f + (p.vy * t + 0.18f * t * t) * size.height
            if (y < size.height + 30f) {
                rotate(degrees = p.spin * t, pivot = Offset(x, y)) {
                    drawRect(p.color.copy(alpha = fade), topLeft = Offset(x - p.w / 2, y - p.h / 2), size = Size(p.w, p.h))
                }
            }
        }
    }
}

private suspend fun withFrameNanosSafe(): Long = androidx.compose.runtime.withFrameNanos { it }
