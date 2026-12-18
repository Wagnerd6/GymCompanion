package dev.gym.log

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.lerp

/** Draw the plates back to front so the entire illustration follows the selected theme. */
@Composable
fun DumbbellArt(modifier: Modifier) {
    val tint = accent
    Canvas(modifier) {
        val scale = minOf(size.width / 350f, size.height / 268f)
        translate(center.x, center.y) {
            scale(scale, pivot = Offset.Zero) {
                val glow = Brush.radialGradient(listOf(tint.copy(.15f), tint.copy(0f)), Offset.Zero, 172f)
                drawCircle(glow, 172f, Offset.Zero)
                for (radius in listOf(92f, 115f, 138f)) {
                    drawCircle(tint.copy(.13f), radius, Offset.Zero, style = Stroke(1f))
                }
                rotate(-28f, pivot = Offset.Zero) {
                    fun streak(x: Float, y: Float, len: Float, alpha: Float) {
                        drawLine(tint.copy(alpha), Offset(x, y), Offset(x + len, y), 2f)
                    }
                    streak(-157f, -72f, 67f, .8f)
                    streak(-130f, -82f, 20f, .55f)
                    streak(36f, 80f, 56f, .85f)
                    streak(104f, 80f, 17f, .38f)
                    streak(24f, 87f, 38f, .37f)
                    streak(-92f, 82f, 42f, .5f)
                    streak(115f, -69f, 33f, .52f)
                    for (i in 0..5) for (j in 0..2) {
                        drawCircle(tint.copy(.36f), 1.2f, Offset(-24f + i * 9, -94f + j * 9))
                        drawCircle(tint.copy(.36f), 1.2f, Offset(90f + i * 9, 41f + j * 9))
                    }
                    plate(136f, 10f, 21f, tint)
                    plate(126f, 24f, 53f, tint)
                    plate(100f, 11f, 59f, tint, true)
                    plate(88f, 30f, 68f, tint)
                    plate(57f, 10f, 30f, tint)
                    val chrome = Brush.verticalGradient(
                        0f to Color(0xFF849094), .14f to Color.White,
                        .33f to Color(0xFF90999F), .68f to Color(0xFF24272B),
                        .95f to Color(0xFF9DA5AE), startY = -13f, endY = 13f)
                    drawRect(chrome, Offset(-68f, -13f), Size(120f, 26f))
                    for (x in -43..29 step 4) {
                        drawLine(Ink.copy(.5f), Offset(x.toFloat(), -12f), Offset(x + 10f, 12f), 1.35f)
                        drawLine(Ink.copy(.5f), Offset(x + 10f, -12f), Offset(x.toFloat(), 12f), 1.35f)
                    }
                    plate(-45f, 12f, 34f, tint)
                    plate(-58f, 32f, 75f, tint)
                    plate(-91f, 12f, 67f, tint, true)
                    plate(-104f, 25f, 61f, tint)
                    plate(-130f, 10f, 26f, tint)
                    plate(-141f, 7f, 16f, tint, true)
                }
            }
        }
    }
}

private fun DrawScope.plate(x: Float, depth: Float, r: Float, tint: Color, band: Boolean = false) {
    val width = r * .47f
    val left = x - depth
    val base = if (band) tint else Color(0xFF474D54)
    val shine = lerp(base, Color.White, if (band) .7f else .43f)
    val side = Brush.verticalGradient(
        0f to shine, .1f to base, .24f to lerp(base, Color.White, .2f),
        .42f to base, .74f to lerp(base, Color.Black, .68f),
        .96f to base, 1f to shine, startY = -r, endY = r)
    val face = Brush.linearGradient(listOf(
        if (band) tint else Color(0xFF535A62),
        if (band) lerp(tint, Ink, .5f) else Color(0xFF13161C)),
        Offset(left - width, -r), Offset(left + width, r * .72f))
    val oval = Size(width * 2, r * 2)
    drawOval(side, Offset(x - width, -r), oval)
    drawRect(side, Offset(left, -r), Size(depth, 2 * r))
    drawOval(face, Offset(left - width, -r), oval)
    drawOval(shine, Offset(left - width, -r), oval, style = Stroke(1.35f))
    if (r > 20f) {
        drawOval(Ink, Offset(left - width * .81f, -r * .81f), oval * .81f, style = Stroke(3f))
        drawOval(base, Offset(left - width * .77f, -r * .77f), oval * .77f, style = Stroke(1.35f))
        drawArc(tint, 113f, 130f, false, Offset(left - width * .91f, -r * .91f),
            oval * .91f, style = Stroke(2.2f))
    } else {
        drawOval(Ink, Offset(left - width * .67f, -r * .67f), oval * .67f)
    }
}
