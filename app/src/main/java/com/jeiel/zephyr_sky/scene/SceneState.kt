package com.jeiel.zephyr_sky.scene

import com.jeiel.zephyr_sky.weather.Forecast
import com.jeiel.zephyr_sky.weather.Heaven
import com.jeiel.zephyr_sky.weather.Kind
import java.time.LocalDate
import kotlin.math.sqrt

/** 셰이더에 넘기는 한 장면. 모든 값이 이어지게 변하므로 두 장면 사이를 그대로 섞을 수 있다. */
data class SceneState(
    val sun: Float = 0.42f, val alt: Float = 55f, val moon: Float = 2f, val phase: Float = 0.5f,
    val cloud: Float = 0.3f, val storm: Float = 0f, val rain: Float = 0f, val snow: Float = 0f, val fog: Float = 0f, val dust: Float = 0f,
    val wind: Float = 0.2f, val white: Float = 0f, val bow: Float = 0f, val leaf: Float = 0f,
) {
    companion object {
        /** 예보를 받는 동안 보일 장면. 그곳의 철과 지금 시각에 맞춘 갠 하늘이다. */
        fun waiting(at: Long, latitude: Double, longitude: Double): SceneState {
            val sky = Heaven.guess(at, latitude, longitude)
            val date = java.time.Instant.ofEpochMilli(at + (longitude * 240_000).toLong()).atZone(java.time.ZoneOffset.UTC).toLocalDate()
            return SceneState(sun = sky.sun, alt = sky.alt, moon = sky.moon, phase = sky.phase, leaf = leaf(date, latitude))
        }

        fun of(f: Forecast, at: Long, latitude: Double): SceneState {
            val m = f.at(at)
            val sky = Heaven.of(at, f)
            val i = f.slot(at)
            val before = f.hours.subList(maxOf(0, i - 3), i)
            val rain = if (m.rain < 0.05f) 0f else (0.16f + 0.84f * sqrt(m.rain / 9f)).coerceAtMost(1f)
            val snow = if (m.snow < 0.05f) 0f else (0.28f + 0.72f * sqrt(m.snow / 3f)).coerceAtMost(1f)
            val thunder = if (m.kind == Kind.THUNDER) 0.85f else 0f
            val falling = maxOf(rain, snow)
            // 방금 비가 그치고 낮은 해가 나면 무지개가 선다.
            val cleared = rain < 0.2f && before.any { it.rain >= 0.3f } && m.cloud < 0.8f && sky.alt in 4f..42f
            val fine = m.pm25?.let { ((it - 35) / 80f).coerceIn(0f, 1f) } ?: 0f
            val coarse = m.pm10?.let { ((it - 80) / 220f).coerceIn(0f, 1f) } ?: 0f
            return SceneState(
                sun = sky.sun, alt = sky.alt, moon = sky.moon, phase = sky.phase,
                cloud = maxOf(m.cloud, if (falling > 0) 0.82f + 0.18f * falling else 0f), storm = maxOf(thunder, ((m.rain - 6f) / 12f).coerceIn(0f, 0.7f)),
                rain = rain, snow = snow,
                fog = if (m.kind == Kind.FOG) 0.80f else if (m.humidity > 96 && m.wind < 1.5f) 0.22f else 0f,
                dust = maxOf(fine, coarse), wind = (m.wind / 14f).coerceIn(0.05f, 1f), white = lying(f, i, (at - f.hours[i].at).toFloat() / Forecast.HOUR),
                bow = if (cleared) 1f else 0f, leaf = leaf(f.date(at), latitude),
            )
        }

        /** 지금까지 내린 눈에서 녹은 만큼을 빼 쌓인 정도를 어림한다. */
        private fun lying(f: Forecast, until: Int, part: Float): Float {
            var lie = 0f
            for (k in 0..until) {
                val h = f.hours[k]
                // 지금 시각이 든 칸은 지나간 만큼만 센다.
                val share = if (k == until) part.coerceIn(0f, 1f) else 1f
                lie = (lie + (h.snow * 0.34f - maxOf(0f, h.temp) * 0.018f - h.rain * 0.10f) * share).coerceIn(0f, 1.2f)
            }
            return lie.coerceAtMost(1f)
        }

        /** 0 여름잎, 1 단풍, 2 마른 가지, 3 새잎. 남반구는 반년을 민다. 늘 더운 곳은 바뀌지 않는다. */
        fun leaf(date: LocalDate, latitude: Double): Float {
            if (kotlin.math.abs(latitude) < 24) return 0f
            val d = ((if (latitude < 0) date.plusDays(182) else date).dayOfYear).toFloat()
            fun go(a: Float, b: Float) = ((d - a) / (b - a)).coerceIn(0f, 1f)
            return when {
                d < 85 -> 2f
                d < 115 -> 2f + go(85f, 115f)
                d < 285 -> 0f
                d < 325 -> go(285f, 312f)
                else -> 1f + go(325f, 345f)
            }
        }
    }
}
