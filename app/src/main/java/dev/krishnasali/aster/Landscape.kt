package dev.krishnasali.aster

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.min
import kotlin.random.Random

enum class Sky(val title: String, val top: Color, val mid: Color, val glow: Color, val ink: Color) {
    DUSK("Ember", Color(0xFF181528), Color(0xFF894052), Color(0xFFFFB479), Color(0xFF240F20)),
    POLAR("Glacier", Color(0xFF101B35), Color(0xFF34549C), Color(0xFF9EDCFF), Color(0xFF0D1934)),
    FOREST("Moss", Color(0xFF0D2023), Color(0xFF26665D), Color(0xFFCEEC93), Color(0xFF0B201B)),
    LILAC("Iris", Color(0xFF19122C), Color(0xFF6E539C), Color(0xFFEFB6FF), Color(0xFF26183B))
}

@Composable
fun Landscape(sky: Sky) = Canvas(Modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height
    val center = Offset(w * .72f, h * .50f)
    val r = min(w * .157f, h * .12f)
    val base = Color(0xFF090A11)
    drawRect(Brush.verticalGradient(0f to sky.top, .3f to sky.top, .53f to sky.mid,
        .64f to sky.glow, .86f to sky.ink, 1f to base))
    drawRect(Brush.radialGradient(listOf(sky.glow.copy(.64f), Color.Transparent), center, r * 2.8f))
    val random = Random(37)
    repeat(96) {
        drawCircle(Color.White.copy(random.nextFloat() * .55f), .3.dp.toPx() + random.nextFloat(),
            Offset(w * random.nextFloat(), h * random.nextFloat() * .55f))
    }
    for (scale in listOf(1.26f, 1.35f, 1.9f)) {
        drawCircle(Color.White.copy(.21f), r * scale, center, style = Stroke(.6.dp.toPx()))
    }
    drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFF7D9), sky.glow),
        center.y - r, center.y + r), r, center)
    fun ridge(start: Float, a: Float, b: Float, end: Float, color: Color, bottom: Color) {
        val path = Path().apply {
            moveTo(0f, h * start)
            cubicTo(.35f * w, a * h, .64f * w, b * h, w, end * h)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path, Brush.verticalGradient(listOf(color, bottom), h * min(start, end), h * .82f))
        drawPath(path, Color.White.copy(.12f), style = Stroke(.65.dp.toPx()))
    }
    ridge(.60f, .62f, .46f, .56f, sky.mid.copy(.87f), sky.ink)
    ridge(.473f, .50f, .665f, .61f, sky.ink.copy(.74f), sky.mid)
    ridge(.66f, .65f, .62f, .50f, sky.ink, base)
    ridge(.565f, .545f, .74f, .70f, sky.top, base)
    ridge(.742f, .67f, .74f, .605f, sky.ink.copy(.6f), base)
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, base), h * .66f, h * .97f))
}

@Composable
fun Star(color: Color, modifier: Modifier) = Canvas(modifier) {
    val r = size.minDimension / 2
    val p = Path().apply {
        moveTo(r, 0f)
        quadraticBezierTo(r, r, 2*r, r)
        quadraticBezierTo(r, r, r, 2*r)
        quadraticBezierTo(r, r, 0f, r)
        quadraticBezierTo(r, r, r, 0f)
    }
    drawPath(p, color)
}
