package com.jeiel.zephyr_sky.weather

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

/** 숫자를 사람의 말로 바꾼다. */
object Say {
    fun degree(c: Float, fahrenheit: Boolean): String = (if (fahrenheit) c * 9 / 5 + 32 else c).roundToInt().let { if (it == 0) "0°" else "$it°" }

    /** 두 기온의 차. 화씨로 볼 때는 차도 화씨로 센다. */
    fun gap(c: Float, fahrenheit: Boolean): Int = abs((if (fahrenheit) c * 9 / 5 else c).roundToInt())

    fun hour(h: Int): String = when {
        h == 0 -> "자정"
        h == 12 -> "낮 12시"
        h < 6 -> "새벽 ${h}시"
        h < 12 -> "오전 ${h}시"
        h < 18 -> "오후 ${h - 12}시"
        h < 21 -> "저녁 ${h - 12}시"
        else -> "밤 ${h - 12}시"
    }

    fun clock(minute: Int): String = (minute / 60).let { h -> (if (h < 12) "오전 " else "오후 ") + "${if (h % 12 == 0) 12 else h % 12}:" + "%02d".format(minute % 60) }

    fun week(date: LocalDate) = "월화수목금토일"[date.dayOfWeek.value - 1].toString()

    fun day(date: LocalDate, today: LocalDate): String = when (ChronoUnit.DAYS.between(today, date)) {
        -1L -> "어제"; 0L -> "오늘"; 1L -> "내일"; 2L -> "모레"
        else -> "${date.monthValue}월 ${date.dayOfMonth}일 ${week(date)}요일"
    }

    fun time(at: Long, now: Long, f: Forecast): String {
        val d = f.date(at)
        val word = hour(f.hour(at))
        return if (d == f.date(now)) word else "${day(d, f.date(now))} $word"
    }

    /** 내리는 비나 눈이 언제 멎거나 시작하는지. 없으면 null. */
    fun fall(f: Forecast, at: Long): String? {
        val start = f.slot(at)
        val here = f.hours[start]
        val ahead = f.hours.subList(start, minOf(start + 25, f.hours.size))
        if (here.kind.falling) {
            // 한 시간쯤 멎는 것은 그친 것으로 치지 않는다.
            val stop = ahead.indices.firstOrNull { i -> !ahead[i].kind.falling && ahead.getOrNull(i + 1)?.kind?.falling != true }
            return if (stop == null) "${thing(here.kind)} 하루 넘게 이어져요" else "${time(ahead[stop].at, at, f)}쯤 ${if (here.kind.white) "눈이" else "비가"} 그쳐요"
        }
        val next = ahead.take(13).firstOrNull { it.kind.falling && (it.chance >= 40 || it.rain + it.snow >= 0.5f) } ?: return null
        val soon = next.at - at < Forecast.HOUR
        return if (soon) "곧 ${thing(next.kind)} 와요" else "${time(next.at, at, f)}쯤부터 ${thing(next.kind)} 와요"
    }

    private fun thing(kind: Kind) = when (kind) {
        Kind.SNOW -> "눈이"; Kind.SLEET -> "진눈깨비가"; Kind.SHOWER -> "소나기가"; Kind.THUNDER -> "천둥과 함께 비가"; Kind.DRIZZLE -> "약한 비가"
        else -> "비가"
    }

    /** 화면 맨 위의 한 문장. 나갈 때 달라지는 것부터 말한다. */
    fun headline(f: Forecast, at: Long, fahrenheit: Boolean): String {
        val m = f.at(at)
        val day = f.day(at)
        fall(f, at)?.let { return it }
        val past = f.at(at - 24 * Forecast.HOUR).takeIf { at - 24 * Forecast.HOUR >= f.from }
        val gap = past?.let { m.temp - it.temp } ?: 0f
        return when {
            m.kind == Kind.FOG -> "안개가 끼어 앞이 잘 안 보여요"
            m.wind >= 10 -> "바람이 아주 세게 불어요"
            (m.pm25 ?: 0f) > 75 || (m.pm10 ?: 0f) > 150 -> "미세먼지가 아주 짙어요"
            day.high >= 33 && f.hour(at) < 17 -> "한낮에 ${degree(day.high, fahrenheit)}까지 올라요"
            day.low <= -10 -> "아침 기온이 ${degree(day.low, fahrenheit)}까지 내려가요"
            abs(gap) >= 5 -> "어제 이맘때보다 ${gap(gap, fahrenheit)}° ${if (gap < 0) "추워요" else "포근해요".takeIf { m.temp < 22 } ?: "더워요"}"
            (m.pm25 ?: 0f) > 35 || (m.pm10 ?: 0f) > 80 -> "미세먼지가 나빠요"
            m.wind >= 7 -> "바람이 꽤 불어요"
            else -> calm(f, at)
        }
    }

    private fun calm(f: Forecast, at: Long): String {
        val rest = f.hours.subList(f.slot(at), minOf(f.slot(at) + 9, f.hours.size))
        val cloud = rest.map { it.cloud }.average()
        val now = rest.first().cloud
        return when {
            cloud < 0.25 && now < 0.4 -> if (f.hour(at) in 6..17) "해 질 때까지 맑아요" else "밤새 맑아요"
            now >= 0.6 && cloud < 0.45 -> "차츰 구름이 걷혀요"
            now < 0.4 && cloud > 0.6 -> "차츰 구름이 많아져요"
            cloud > 0.8 -> "종일 흐려요".takeIf { f.hour(at) < 15 } ?: "흐린 채로 밤이 와요".takeIf { f.hour(at) < 19 } ?: "밤새 흐려요"
            else -> "구름이 오가요"
        }
    }

    /** 환경부 등급. 0 좋음, 1 보통, 2 나쁨, 3 매우 나쁨. */
    fun dust10(v: Float) = when { v <= 30 -> 0; v <= 80 -> 1; v <= 150 -> 2; else -> 3 }
    fun dust25(v: Float) = when { v <= 15 -> 0; v <= 35 -> 1; v <= 75 -> 2; else -> 3 }
    val DUST = listOf("좋음", "보통", "나쁨", "매우 나쁨")

    fun uv(v: Float) = when { v < 3 -> "낮음"; v < 6 -> "보통"; v < 8 -> "높음"; v < 11 -> "매우 높음"; else -> "위험" }

    fun wind(v: Float) = when { v < 1.6f -> "거의 없음"; v < 4 -> "약한 바람"; v < 9 -> "조금 센 바람"; v < 14 -> "센 바람"; else -> "아주 센 바람" }

    /** 나갈 때 챙길 것 한 줄. */
    fun wear(m: Moment): String {
        val cloth = when {
            m.feels >= 28 -> "반소매"
            m.feels >= 23 -> "얇은 셔츠"
            m.feels >= 18 -> "긴소매"
            m.feels >= 12 -> "겉옷"
            m.feels >= 6 -> "코트"
            m.feels >= -2 -> "두꺼운 외투"
            else -> "두꺼운 외투와 장갑"
        }
        return if (m.kind.falling && m.rain + m.snow >= 0.2f) "$cloth, 우산" else cloth
    }
}
