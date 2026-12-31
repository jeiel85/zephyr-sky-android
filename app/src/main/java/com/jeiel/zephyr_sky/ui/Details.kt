package com.jeiel.zephyr_sky.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeiel.zephyr_sky.Sky
import com.jeiel.zephyr_sky.weather.Day
import com.jeiel.zephyr_sky.weather.Forecast
import com.jeiel.zephyr_sky.weather.Heaven
import com.jeiel.zephyr_sky.weather.Kind
import java.time.Instant
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import com.jeiel.zephyr_sky.weather.Say as Words

private val Page = Modifier.widthIn(max = 620.dp).fillMaxWidth().padding(horizontal = 24.dp)

/** 풍경이 물러난 자리에 얇은 줄로만 나눠 놓는 자세한 날씨. */
fun LazyListScope.details(sky: Sky, f: Forecast, dial: Dial, act: HomeActions, bottom: Dp, onTime: (Long) -> Unit) {
    val far = sky.settings.fahrenheit
    val today = f.date(dial.now)
    item("out") {
        Column(Page.padding(top = 72.dp)) {
            Title("나갈 때와 들어올 때")
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(20.dp)) {
                Trip("나갈 때", sky.settings.go, f, dial.now, far, act.onGo, Modifier.weight(1f))
                Trip("들어올 때", sky.settings.back, f, dial.now, far, act.onBack, Modifier.weight(1f))
            }
        }
    }
    val days = f.days.filter { it.date >= today }.take(10)
    item("days") {
        Column(Page.padding(top = 44.dp)) {
            Title("앞으로 ${days.size}일")
            val low = days.minOf { it.low }; val high = days.maxOf { it.high }
            days.forEachIndexed { i, d ->
                if (i > 0) HorizontalDivider(color = Look.Line, thickness = 0.5.dp)
                DayRow(d, if (d.date == today) "오늘" else if (d.date == today.plusDays(1)) "내일" else "${Words.week(d.date)} ${d.date.dayOfMonth}", low, high, far) { onTime(if (d.date == today) dial.now else f.zoneTime(d, 13)) }
            }
        }
    }
    item("air") {
        val m = f.at(dial.at)
        if (m.pm10 != null || m.pm25 != null) Column(Page.padding(top = 44.dp)) {
            Title("미세먼지")
            m.pm25?.let { Dust("초미세", it, Words.dust25(it), floatArrayOf(15f, 35f, 75f, 120f)) }
            m.pm10?.let { Dust("미세", it, Words.dust10(it), floatArrayOf(30f, 80f, 150f, 240f)) }
        }
    }
    item("body") {
        val m = f.at(dial.at)
        Column(Page.padding(top = 44.dp)) {
            Title("몸으로 느끼는 날씨")
            Row(Modifier.fillMaxWidth()) {
                Fact("바람", "${m.wind.roundToInt()}m/s", Words.wind(m.wind), Modifier.weight(1f))
                Fact("습도", "${m.humidity.roundToInt()}%", when { m.humidity < 35 -> "건조해요"; m.humidity < 65 -> "알맞아요"; else -> "눅눅해요" }, Modifier.weight(1f))
                Fact("자외선", "${f.day(dial.at).uv.roundToInt()}", Words.uv(f.day(dial.at).uv), Modifier.weight(1f))
            }
        }
    }
    item("sun") {
        val d = f.day(dial.at)
        Column(Page.padding(top = 44.dp)) {
            Title("해와 달")
            Arc(d, dial.at, f)
            Row(Modifier.fillMaxWidth().padding(top = 18.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                val phase = Heaven.phase(dial.at)
                MoonFace(phase)
                Column { Say(Heaven.moonWord(phase), size = 16.sp, bold = true); Say("밝은 면 ${((1 - cos(phase * 2 * PI)) * 50).roundToInt()}%", size = 14.sp, color = Look.Soft) }
            }
        }
    }
    item("from") {
        Column(Page.padding(top = 48.dp, bottom = bottom + 40.dp), Arrangement.spacedBy(12.dp)) {
            HorizontalDivider(color = Look.Line, thickness = 0.5.dp)
            val got = Instant.ofEpochMilli(f.got).atZone(java.time.ZoneId.systemDefault())
            Say(sky.problem ?: "${Words.clock(got.hour * 60 + got.minute)}에 받은 예보예요", size = 14.sp, color = Look.Soft)
            Pill(if (sky.loading) "받는 중" else "새로 받기", act.onRefresh)
            Say("날씨 자료 Open-Meteo.com (CC BY 4.0). 미세먼지는 CAMS 예측값이라 측정소의 값과 다를 수 있어요.", size = 12.sp, color = Look.Faint)
        }
    }
}

private fun Forecast.zoneTime(d: Day, hour: Int) = d.date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

@Composable
private fun Title(text: String) = Say(text, Modifier.padding(bottom = 14.dp), size = 14.sp, color = Look.Soft, bold = true)

/** 다음에 올 그 시각의 날씨와 챙길 것. */
@Composable
private fun Trip(name: String, minute: Int, f: Forecast, now: Long, far: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val here = Instant.ofEpochMilli(now).atZone(f.zone)
    val time = here.toLocalDate().atTime(LocalTime.of(minute / 60, minute % 60)).atZone(f.zone).let { if (it.isBefore(here)) it.plusDays(1) else it }
    val m = f.at(time.toInstant().toEpochMilli()); val d = f.day(m.at)
    Column(modifier.clickable(role = Role.Button, onClickLabel = "$name 시각 바꾸기", onClick = onClick).padding(vertical = 4.dp)) {
        Say(name + if (time.toLocalDate() != here.toLocalDate()) " (내일)" else "", size = 14.sp, color = Look.Soft)
        Say(Words.clock(minute), size = 17.sp, bold = true)
        Row(Modifier.padding(vertical = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Glyph(m.kind, m.at !in d.rise..d.set, 34.dp); Say(Words.degree(m.temp, far), size = 24.sp, bold = true) }
        Say(Words.wear(m), size = 15.sp)
    }
}

@Composable
private fun DayRow(d: Day, name: String, low: Float, high: Float, far: Boolean, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "이날의 하늘 보기", onClick = onClick).height(54.dp)
        .clearAndSetSemantics { contentDescription = "$name ${d.kind.word}, 최저 ${Words.degree(d.low, far)}, 최고 ${Words.degree(d.high, far)}" + if (d.chance >= 20) ", 비 올 확률 ${d.chance.roundToInt()}%" else "" },
    verticalAlignment = Alignment.CenterVertically,
) {
    val red = name.startsWith("일"); val blue = name.startsWith("토")
    Say(name, Modifier.width(54.dp), size = 16.sp, bold = true, color = if (red) Color(0xFFFFB4A8) else if (blue) Color(0xFFB4D2FF) else Look.Ink)
    Glyph(d.kind, false, 30.dp)
    Say(if (d.chance >= 20) "${(d.chance / 10).roundToInt() * 10}%" else "", Modifier.width(48.dp), size = 13.sp, color = Look.Rain, align = TextAlign.Center)
    Say(Words.degree(d.low, far), Modifier.width(44.dp), size = 16.sp, color = Look.Soft, align = TextAlign.End)
    Canvas(Modifier.weight(1f).padding(horizontal = 12.dp).height(5.dp)) {
        val r = CornerRadius(size.height); val span = (high - low).coerceAtLeast(1f)
        drawRoundRect(Color(0x26FFFFFF), cornerRadius = r)
        val a = (d.low - low) / span * size.width; val b = ((d.high - low) / span * size.width).coerceAtLeast(a + size.height)
        // 색은 절대 기온을 따른다. 같은 색이면 어느 날이든 같은 추위다.
        drawRoundRect(Brush.horizontalGradient(listOf(warmth(d.low), warmth(d.high)), a, b), Offset(a, 0f), Size(b - a, size.height), r)
    }
    Say(Words.degree(d.high, far), Modifier.width(38.dp), size = 16.sp, bold = true)
}

/** 추위에서 더위까지의 색. */
private fun warmth(c: Float): Color {
    val at = floatArrayOf(-12f, 0f, 10f, 20f, 28f, 35f)
    val to = listOf(Color(0xFF8FB4FF), Color(0xFF9FD8FF), Color(0xFFA9E8D3), Color(0xFFFFE3A0), Color(0xFFFFB56B), Color(0xFFFF7D5C))
    val i = (0..4).lastOrNull { c >= at[it] } ?: 0
    return androidx.compose.ui.graphics.lerp(to[i], to[i + 1], ((c - at[i]) / (at[i + 1] - at[i])).coerceIn(0f, 1f))
}

@Composable
private fun Dust(name: String, v: Float, grade: Int, ends: FloatArray) = Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
    Say(name, Modifier.width(64.dp), size = 16.sp)
    Canvas(Modifier.weight(1f).height(12.dp)) {
        val gap = 4.dp.toPx(); val w = (size.width - gap * 3) / 4; val h = 5.dp.toPx(); val y = (size.height - h) / 2
        val colors = listOf(Color(0xFF8CC8FF), Color(0xFF9BE3B4), Color(0xFFFFC56E), Color(0xFFFF8A75))
        repeat(4) { drawRoundRect(colors[it].copy(alpha = if (it == grade) 1f else 0.34f), Offset(it * (w + gap), y), Size(w, h), CornerRadius(h)) }
        val from = if (grade == 0) 0f else ends[grade - 1]
        val x = grade * (w + gap) + ((v - from) / (ends[grade] - from)).coerceIn(0f, 1f) * w
        drawCircle(Color(0x66122033), 7.5.dp.toPx(), Offset(x, size.height / 2)); drawCircle(Color.White, 5.5.dp.toPx(), Offset(x, size.height / 2))
    }
    Say(Words.DUST[grade], Modifier.padding(start = 14.dp).widthIn(min = 68.dp), size = 16.sp, bold = true)
    Say("${v.roundToInt()}", size = 14.sp, color = Look.Soft)
}

@Composable
private fun Fact(name: String, value: String, word: String, modifier: Modifier) = Column(modifier) {
    Say(name, size = 14.sp, color = Look.Soft); Say(value, size = 24.sp, bold = true); Say(word, size = 14.sp, color = Look.Soft)
}

@Composable
private fun Arc(d: Day, at: Long, f: Forecast) = Column(Modifier.fillMaxWidth()) {
    val part = (at - d.rise).toFloat() / (d.set - d.rise)
    Canvas(Modifier.fillMaxWidth().height(96.dp)) {
        fun p(t: Float) = Offset(size.width * (0.06f + 0.88f * t), size.height * (0.94f - 0.80f * sin(PI.toFloat() * t)))
        fun way(to: Float) = Path().apply { p(0f).let { moveTo(it.x, it.y) }; for (i in 1..48) p(to * i / 48).let { lineTo(it.x, it.y) } }
        drawPath(way(1f), Color(0x59FFFFFF), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 5.dp.toPx()))))
        drawLine(Look.Line, Offset(0f, size.height * 0.94f), Offset(size.width, size.height * 0.94f), 1.dp.toPx())
        if (part in 0f..1f) { drawPath(way(part), Look.Warm, style = pen(2.4f)); drawCircle(Look.Warm.copy(alpha = 0.3f), 13.dp.toPx(), p(part)); drawCircle(Look.Warm, 7.dp.toPx(), p(part)) }
    }
    fun clock(t: Long) = Instant.ofEpochMilli(t).atZone(f.zone).let { Words.clock(it.hour * 60 + it.minute) }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.SpaceBetween) {
        Column { Say("해 뜰 때", size = 13.sp, color = Look.Soft); Say(clock(d.rise), size = 16.sp, bold = true) }
        val long = (d.set - d.rise) / 60_000
        Column(horizontalAlignment = Alignment.CenterHorizontally) { Say("낮의 길이", size = 13.sp, color = Look.Soft); Say("${long / 60}시간 ${long % 60}분", size = 16.sp) }
        Column(horizontalAlignment = Alignment.End) { Say("해 질 때", size = 13.sp, color = Look.Soft); Say(clock(d.set), size = 16.sp, bold = true) }
    }
}

@Composable
private fun MoonFace(phase: Float) = Canvas(Modifier.size(46.dp)) {
    val r = size.minDimension / 2; val c = center
    drawCircle(Color(0x33FFFFFF), r, c)
    // 밝은 쪽 반원에, 가운데 경계를 이루는 타원을 더하거나 뺀다.
    val k = cos(phase * 2 * PI).toFloat(); val waxing = phase < 0.5f
    val path = Path()
    for (i in 0..40) { val a = -PI / 2 + PI * i / 40; val x = (cos(a) * r).toFloat() * (if (waxing) 1 else -1); path.let { p -> if (i == 0) p.moveTo(c.x + x, c.y + (sin(a) * r).toFloat()) else p.lineTo(c.x + x, c.y + (sin(a) * r).toFloat()) } }
    for (i in 40 downTo 0) { val a = -PI / 2 + PI * i / 40; path.lineTo(c.x + (cos(a) * r).toFloat() * k * (if (waxing) 1 else -1), c.y + (sin(a) * r).toFloat()) }
    drawPath(path, Color(0xFFFFF4D6))
}
