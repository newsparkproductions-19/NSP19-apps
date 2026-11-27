package com.nsp.linguaroots.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.material3.Slider
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nsp.linguaroots.R

private fun toHsv(argb: Int): FloatArray = FloatArray(3).also { android.graphics.Color.colorToHSV(argb, it) }
private fun fromHsv(h: Float, s: Float, v: Float): Int =
    android.graphics.Color.HSVToColor(floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f)))
fun hexOf(argb: Int): String = String.format("#%06X", 0xFFFFFF and argb)
private fun parseHex(text: String): Int? {
    val t = text.trim().removePrefix("#")
    if (!Regex("^[0-9A-Fa-f]{6}$").matches(t)) return null
    return (0xFF000000.toInt() or t.toInt(16))
}

/**
 * A small colour square: drag in the square for shade, drag the bar for hue, or type a hex code.
 * Reports every change through [onChange] as an ARGB int. [key] names the colour being edited;
 * the picker keeps its own position until the key changes, so hue is not lost at grey or black.
 */
@Composable
fun ColorSquarePicker(key: String, color: Int, onChange: (Int) -> Unit) {
    val start = remember(key) { toHsv(color) }
    var hue by remember(key) { mutableFloatStateOf(start[0]) }
    var sat by remember(key) { mutableFloatStateOf(start[1]) }
    var value by remember(key) { mutableFloatStateOf(start[2]) }
    var hex by remember(key) { mutableStateOf(hexOf(color)) }
    var hexError by remember(key) { mutableStateOf(false) }
    val report by rememberUpdatedState(onChange)

    fun emit() {
        val c = fromHsv(hue, sat, value)
        hex = hexOf(c)
        hexError = false
        report(c)
    }

    val squareLabel = stringResource(R.string.colour_square_label)
    val hueLabel = stringResource(R.string.colour_hue_label)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Saturation (left→right) and brightness (top→bottom) for the current hue.
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1.6f)
                .clip(RoundedCornerShape(12.dp))
                .semantics { contentDescription = squareLabel }
                .pointerInput(key) {
                    detectTapGestures { p ->
                        sat = (p.x / size.width).coerceIn(0f, 1f)
                        value = 1f - (p.y / size.height).coerceIn(0f, 1f)
                        emit()
                    }
                }
                .pointerInput(key) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        sat = (change.position.x / size.width).coerceIn(0f, 1f)
                        value = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                        emit()
                    }
                }
                .drawBehind {
                    drawRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(hue, 1f, 1f))))
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                    val c = Offset(sat * size.width, (1f - value) * size.height)
                    drawCircle(Color.White, radius = 11.dp.toPx(), center = c, style = Stroke(3.dp.toPx()))
                    drawCircle(Color.Black, radius = 13.dp.toPx(), center = c, style = Stroke(1.dp.toPx()))
                },
        )
        // Hue bar.
        Box(
            Modifier
                .fillMaxWidth()
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .semantics { contentDescription = hueLabel }
                .pointerInput(key) {
                    detectTapGestures { p -> hue = (p.x / size.width * 360f).coerceIn(0f, 360f); emit() }
                }
                .pointerInput(key) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        hue = (change.position.x / size.width * 360f).coerceIn(0f, 360f)
                        emit()
                    }
                }
                .drawBehind {
                    drawRect(Brush.horizontalGradient((0..6).map { Color.hsv(it * 60f % 360f, 1f, 1f) }))
                    val x = hue / 360f * size.width
                    drawCircle(Color.White, radius = 12.dp.toPx(), center = Offset(x, size.height / 2), style = Stroke(3.dp.toPx()))
                    drawCircle(Color.Black, radius = 14.dp.toPx(), center = Offset(x, size.height / 2), style = Stroke(1.dp.toPx()))
                },
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(Color(fromHsv(hue, sat, value)))
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
            )
            Spacer(Modifier.width(12.dp))
            OutlinedTextField(
                value = hex,
                onValueChange = { t ->
                    hex = t.take(7)
                    val parsed = parseHex(hex)
                    hexError = parsed == null && hex.length >= 7
                    if (parsed != null) {
                        val h = toHsv(parsed)
                        hue = h[0]; sat = h[1]; value = h[2]
                        report(parsed)
                    }
                },
                label = { Text(stringResource(R.string.hex_code)) },
                isError = hexError,
                supportingText = if (hexError) { { Text(stringResource(R.string.hex_error)) } } else null,
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Shows a solid colour or a gradient as a small rounded strip. */
@Composable
fun ColorStrip(brush: Brush, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(24.dp).clip(RoundedCornerShape(12.dp)).background(brush)
        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)))
}


/**
 * A colour wheel: drag round the ring to pick the hue, then set saturation and lightness with the sliders.
 * Drawn with one Canvas and two sliders, so it is cheap to show.
 */
@Composable
fun ColorWheel(argb: Int, onChange: (Int) -> Unit, saturationLabel: String, lightnessLabel: String) {
    val start = remember {
        val hsl = FloatArray(3)
        if (argb != 0) androidx.core.graphics.ColorUtils.colorToHSL(argb, hsl) else { hsl[0] = 20f; hsl[1] = 0.6f; hsl[2] = 0.5f }
        hsl
    }
    var hue by remember { mutableFloatStateOf(start[0].coerceIn(0f, 360f)) }
    var sat by remember { mutableFloatStateOf(start[1].coerceIn(0f, 1f)) }
    var light by remember { mutableFloatStateOf(start[2].coerceIn(0.1f, 0.9f)) }
    val latest by rememberUpdatedState(onChange)
    fun emit() = latest(Color.hsl(hue, sat, light).toArgb())
    val ring = remember {
        Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red))
    }
    fun pick(p: Offset, w: Float, h: Float) {
        val dx = p.x - w / 2f
        val dy = p.y - h / 2f
        if (dx == 0f && dy == 0f) return
        var deg = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat()
        if (deg < 0f) deg += 360f
        hue = deg.coerceIn(0f, 360f)
        emit()
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            Modifier
                .size(200.dp)
                .pointerInput(Unit) { detectTapGestures { pick(it, size.width.toFloat(), size.height.toFloat()) } }
                .pointerInput(Unit) { detectDragGestures { change, _ -> pick(change.position, size.width.toFloat(), size.height.toFloat()) } },
        ) {
            val r = size.minDimension / 2f
            drawCircle(ring, radius = r)
            // The chosen colour in the middle, with a ring of background around it.
            drawCircle(Color.White, radius = r * 0.62f)
            drawCircle(Color.hsl(hue, sat, light), radius = r * 0.56f)
            val a = Math.toRadians(hue.toDouble())
            val m = Offset(center.x + (kotlin.math.cos(a) * r * 0.81f).toFloat(), center.y + (kotlin.math.sin(a) * r * 0.81f).toFloat())
            drawCircle(Color.White, radius = 11.dp.toPx(), center = m, style = Stroke(width = 3.dp.toPx()))
            drawCircle(Color.Black.copy(alpha = 0.4f), radius = 13.dp.toPx(), center = m, style = Stroke(width = 1.dp.toPx()))
        }
        Text(saturationLabel, style = MaterialTheme.typography.labelLarge)
        Slider(value = sat, onValueChange = { sat = it; emit() }, valueRange = 0f..1f)
        Text(lightnessLabel, style = MaterialTheme.typography.labelLarge)
        Slider(value = light, onValueChange = { light = it; emit() }, valueRange = 0.1f..0.9f)
    }
}
