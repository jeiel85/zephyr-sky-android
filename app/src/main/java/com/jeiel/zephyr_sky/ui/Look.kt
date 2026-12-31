package com.jeiel.zephyr_sky.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeiel.zephyr_sky.R
import com.jeiel.zephyr_sky.weather.Kind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** 풍경 위에 얹는 글씨와 그림의 생김새. 바탕은 늘 풍경이므로 색은 흰빛과 두 가지 강조뿐이다. */
object Look {
    val Ink = Color(0xFFFDFEFF)
    val Soft = Color(0xD9F2F6FB)
    val Faint = Color(0x99EAF1F8)
    val Line = Color(0x33FFFFFF)
    val Rain = Color(0xFF9FD0FF)
    val Warm = Color(0xFFFFCB8C)
    val Glass = Color(0x2EFFFFFF)
    val Sans = FontFamily(Font(R.font.sans_regular, FontWeight.Normal), Font(R.font.sans_bold, FontWeight.Bold))
    val Digits = FontFamily(Font(R.font.digits_light, FontWeight.Light))
    /** 밝은 구름 위에서도 글씨가 서게 하는 그림자. */
    val Lift = Shadow(Color(0x80132238), Offset(0f, 2f), 18f)
}

@Composable
fun Say(text: String, modifier: Modifier = Modifier, size: TextUnit = 15.sp, color: Color = Look.Ink, bold: Boolean = false, align: TextAlign? = null, lift: Boolean = false, lines: Int = Int.MAX_VALUE) = Text(
    text, modifier, maxLines = lines, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
    style = TextStyle(color, size, if (bold) FontWeight.Bold else FontWeight.Normal, fontFamily = Look.Sans, textAlign = align ?: TextAlign.Start, lineHeight = size * 1.42f, shadow = if (lift) Look.Lift else null),
)

/** 선으로 그린 단추. 누르는 자리는 48dp. */
@Composable
fun Mark(name: String, onClick: () -> Unit, modifier: Modifier = Modifier, draw: DrawScope.() -> Unit) = Box(
    modifier.size(48.dp).clickable(remember { MutableInteractionSource() }, ripple(bounded = false, radius = 24.dp, color = Color.White), role = Role.Button, onClick = onClick).semantics { contentDescription = name },
    Alignment.Center,
) { Canvas(Modifier.size(22.dp)) { draw() } }

fun DrawScope.pen(width: Float = 1.7f) = Stroke(width.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

fun DrawScope.line(vararg p: Float, color: Color = Look.Ink, width: Float = 1.7f) {
    val path = Path().apply { moveTo(p[0] * size.width, p[1] * size.height); for (i in 2 until p.size step 2) lineTo(p[i] * size.width, p[i + 1] * size.height) }
    drawPath(path, color, style = pen(width))
}

/** 날씨 그림. 글씨처럼 작아도 알아보도록 면과 선 몇 개로만 그린다. */
@Composable
fun Glyph(kind: Kind, night: Boolean, size: Dp, modifier: Modifier = Modifier) = Canvas(modifier.size(size)) { glyph(kind, night, Rect(Offset.Zero, this.size)) }

fun DrawScope.glyph(kind: Kind, night: Boolean, at: Rect, alpha: Float = 1f) {
    val u = at.width
    fun p(x: Float, y: Float) = Offset(at.left + x * u, at.top + y * u)
    val sun = Look.Warm.copy(alpha = alpha); val cloud = Color(0xFFF4F8FC).copy(alpha = alpha); val drop = Look.Rain.copy(alpha = alpha)
    fun orb(x: Float, y: Float, r: Float) {
        if (night) {
            val c = p(x, y)
            val whole = Path().apply { addOval(Rect(c, r * u)) }
            val bite = Path().apply { addOval(Rect(c + Offset(r * u * 0.52f, -r * u * 0.34f), r * u * 0.86f)) }
            drawPath(Path.combine(androidx.compose.ui.graphics.PathOperation.Difference, whole, bite), Color(0xFFFFEFC2).copy(alpha = alpha))
        } else {
            drawCircle(sun, r * u, p(x, y))
            for (i in 0 until 8) {
                val a = (i * PI / 4).toFloat()
                drawLine(sun, p(x + cos(a) * r * 1.42f, y + sin(a) * r * 1.42f), p(x + cos(a) * r * 1.82f, y + sin(a) * r * 1.82f), u * 0.06f, StrokeCap.Round)
            }
        }
    }
    fun puff(dy: Float, color: Color = cloud) = drawPath(Path().apply {
        addOval(Rect(p(0.30f, 0.56f + dy), 0.16f * u)); addOval(Rect(p(0.49f, 0.44f + dy), 0.22f * u)); addOval(Rect(p(0.71f, 0.55f + dy), 0.17f * u))
        addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(p(0.14f, 0.55f + dy), p(0.88f, 0.72f + dy)), androidx.compose.ui.geometry.CornerRadius(0.085f * u)))
    }, color)
    fun fall(x: Float, y: Float, color: Color = drop) = drawLine(color, p(x, y), p(x - 0.045f, y + 0.13f), u * 0.055f, StrokeCap.Round)
    when (kind) {
        Kind.CLEAR -> orb(0.5f, 0.5f, if (night) 0.30f else 0.23f)
        Kind.FEW -> { orb(0.64f, 0.34f, if (night) 0.21f else 0.16f); puff(0.10f) }
        Kind.CLOUDY -> { orb(0.70f, 0.30f, 0.13f); puff(0.06f) }
        Kind.OVERCAST -> { puff(-0.08f, Color(0xFFB9C6D4).copy(alpha = alpha * 0.8f)); puff(0.08f) }
        Kind.FOG -> { puff(-0.12f); listOf(0.72f, 0.86f).forEachIndexed { i, y -> drawLine(cloud, p(0.18f + i * 0.08f, y), p(0.82f - i * 0.06f, y), u * 0.055f, StrokeCap.Round) } }
        Kind.DRIZZLE -> { puff(-0.10f); fall(0.38f, 0.74f); fall(0.64f, 0.74f) }
        Kind.RAIN, Kind.SHOWER -> { if (kind == Kind.SHOWER) orb(0.72f, 0.22f, 0.11f); puff(-0.10f); fall(0.32f, 0.72f); fall(0.52f, 0.78f); fall(0.72f, 0.72f) }
        Kind.SLEET -> { puff(-0.10f); fall(0.36f, 0.73f); drawCircle(cloud, 0.045f * u, p(0.54f, 0.84f)); fall(0.72f, 0.73f) }
        Kind.SNOW -> { puff(-0.10f); listOf(0.32f to 0.76f, 0.52f to 0.86f, 0.70f to 0.75f).forEach { (x, y) -> drawCircle(cloud, 0.05f * u, p(x, y)) } }
        Kind.THUNDER -> {
            puff(-0.12f)
            drawPath(Path().apply { p(0.54f, 0.62f).let { moveTo(it.x, it.y) }; listOf(0.40f to 0.80f, 0.51f to 0.80f, 0.44f to 0.97f, 0.64f to 0.74f, 0.53f to 0.74f, 0.60f to 0.62f).forEach { (x, y) -> p(x, y).let { lineTo(it.x, it.y) } }; close() }, sun)
        }
    }
}
