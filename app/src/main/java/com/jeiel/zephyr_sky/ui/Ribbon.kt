package com.jeiel.zephyr_sky.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeiel.zephyr_sky.weather.Forecast
import kotlin.math.sqrt
import com.jeiel.zephyr_sky.weather.Say as Words

/** 화면 너비에 드는 시간(시). 손가락이 간 만큼 이 비율로 시각이 움직인다. */
const val SPAN = 13f

/** 손끝을 따라 흐르는 시간의 띠. 가운데 바늘이 보고 있는 시각이다. */
@Composable
fun Ribbon(f: Forecast, dial: Dial, fahrenheit: Boolean, modifier: Modifier = Modifier) {
    val pen = rememberTextMeasurer(64)
    val small = remember { TextStyle(Look.Soft, 12.sp, fontFamily = Look.Sans, shadow = Look.Lift) }
    val strong = remember { TextStyle(Look.Ink, 12.sp, FontWeight.Bold, fontFamily = Look.Sans, shadow = Look.Lift) }
    val at = dial.at
    val m = f.at(at)
    Canvas(
        modifier.fillMaxWidth().height(148.dp).semantics {
            contentDescription = "시간"
            stateDescription = "${Words.time(at, dial.now, f)}, ${m.kind.word}, ${Words.degree(m.temp, fahrenheit)}"
            progressBarRangeInfo = ProgressBarRangeInfo((at - f.from).toFloat() / Forecast.HOUR, 0f..(f.hours.size - 1).toFloat(), 0)
            setProgress { dial.place(f.from + (it * Forecast.HOUR).toLong()); true }
        },
    ) {
        val per = size.width / SPAN
        val mid = size.width / 2
        fun x(t: Long) = mid + (t - at).toFloat() / Forecast.HOUR * per
        val first = ((at - f.from) / Forecast.HOUR - SPAN / 2 - 2).toInt().coerceAtLeast(0)
        val last = (first + SPAN.toInt() + 5).coerceAtMost(f.hours.lastIndex)
        if (last <= first) return@Canvas
        // 보이는 데와 그 둘레의 높낮이에 맞춰 곡선을 앉힌다. 넓게 봐야 밀 때 출렁이지 않는다.
        val wide = f.hours.subList((first - 24).coerceAtLeast(0), (last + 24).coerceAtMost(f.hours.lastIndex) + 1)
        val low = wide.minOf { it.temp }; val high = maxOf(wide.maxOf { it.temp }, low + 4f)
        val top = 46.dp.toPx(); val bottom = 92.dp.toPx(); val floor = 118.dp.toPx()
        fun y(t: Float) = bottom - (t - low) / (high - low) * (bottom - top)
        fun fade(px: Float) = (minOf(px, size.width - px) / (size.width * 0.16f)).coerceIn(0f, 1f)

        val curve = Path()
        for (i in first..last) {
            val h = f.hours[i]; val px = x(h.at); val py = y(h.temp)
            if (i == first) curve.moveTo(px, py) else { val b = f.hours[i - 1]; val bx = x(b.at); curve.cubicTo(bx + per / 2, y(b.temp), px - per / 2, py, px, py) }
        }
        val under = Path().apply { addPath(curve); lineTo(x(f.hours[last].at), floor); lineTo(x(f.hours[first].at), floor); close() }
        val sides = arrayOf(0f to 0f, 0.16f to 1f, 0.84f to 1f, 1f to 0f)
        drawPath(under, Brush.horizontalGradient(*sides.map { (s, a) -> s to Color.White.copy(alpha = 0.10f * a) }.toTypedArray()))

        for (i in first..last) {
            val h = f.hours[i]; val fall = h.rain + h.snow
            if (fall < 0.05f || h.at + Forecast.HOUR <= f.from) continue
            val tall = (5 + 30 * sqrt(fall / 10f).coerceAtMost(1f)).dp.toPx(); val px = x(h.at) + per * 0.2f
            drawRoundRect((if (h.kind.white) Color.White else Look.Rain).copy(alpha = 0.85f * fade(px)), Offset(px, floor - tall), Size(per * 0.6f, tall), CornerRadius(3.dp.toPx()))
        }
        drawPath(curve, Brush.horizontalGradient(*sides.map { (s, a) -> s to Color.White.copy(alpha = 0.95f * a) }.toTypedArray()), style = pen(2.2f))

        for (i in first..last) {
            val h = f.hours[i]; val hour = f.hour(h.at); val px = x(h.at); val see = fade(px)
            if (see <= 0) continue
            if (hour == 0) {
                val word = Words.day(f.date(h.at), f.date(dial.now)).let { if (it.length > 3) it.substringAfter(' ').removeSuffix("요일") else it }
                drawLine(Color.White.copy(alpha = 0.35f * see), Offset(px, 30.dp.toPx()), Offset(px, floor), 1.dp.toPx())
                pen.measure(word, strong).let { drawText(it, topLeft = Offset(px - it.size.width / 2, floor + 7.dp.toPx()), alpha = see) }
            } else if (hour % 3 == 0) pen.measure("${if (hour % 12 == 0) 12 else hour % 12}시", small).let { drawText(it, topLeft = Offset(px - it.size.width / 2, floor + 7.dp.toPx()), alpha = see) }
            if (hour % 3 == 0) {
                val s = 22.dp.toPx(); val d = f.day(h.at)
                // 바늘 옆에서는 기온 점과 겹치지 않게 물러난다.
                glyph(h.kind, h.at !in d.rise..d.set, Rect(Offset(px - s / 2, y(h.temp) - s - 9.dp.toPx()), Size(s, s)), see * (0.25f + 0.75f * (kotlin.math.abs(px - mid) / (per * 1.1f)).coerceAtMost(1f)))
            }
        }
        val dot = Offset(mid, y(m.temp))
        drawLine(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = 0.9f)), 0f, dot.y), Offset(mid, 4.dp.toPx()), dot, 1.5.dp.toPx(), StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.45f), dot, Offset(mid, floor), 1.dp.toPx())
        drawCircle(Color(0x59122033), 9.dp.toPx(), dot); drawCircle(Color.White, 5.5.dp.toPx(), dot)
    }
}
