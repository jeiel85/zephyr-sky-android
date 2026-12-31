package com.jeiel.zephyr_sky.weather

import kotlin.math.PI
import kotlin.math.sin

/** 해와 달의 자리. 화면에 놓을 자리라서 천문 계산이 아니라 뜨고 지는 때를 잇는 곡선으로 셈한다. */
data class Heaven(
    /** 해돋이 0, 해넘이 1. 밤에는 1을 넘었다가 0 아래에서 돌아온다. */
    val sun: Float,
    /** 해의 높이(도). 지평선 아래는 음수. */
    val alt: Float,
    /** 달이 뜰 때 0, 질 때 1. 그 밖이면 보이지 않는다. */
    val moon: Float,
    /** 달의 모양. 0 그믐, 0.5 보름. */
    val phase: Float,
) {
    companion object {
        /** 달과 해가 벌어진 각을 한 바퀴로 나눈 값. 궤도가 찌그러진 몫 가운데 큰 것까지 셈해 한 시간 안팎으로 맞는다(Meeus 48장). */
        fun phase(at: Long): Float {
            val t = (at / 86_400_000.0 + 2440587.5 - 2451545.0) / 36525.0
            fun s(deg: Double) = sin(Math.toRadians(deg))
            val d = 297.8501921 + 445267.1114034 * t
            val m = 357.5291092 + 35999.0502909 * t
            val l = 134.9633964 + 477198.8675055 * t
            val x = (d + 6.289 * s(l) - 2.100 * s(m) + 1.274 * s(2 * d - l) + 0.658 * s(2 * d) + 0.214 * s(2 * l) + 0.110 * s(d)) / 360
            return (x - kotlin.math.floor(x)).toFloat()
        }

        fun of(at: Long, forecast: Forecast): Heaven {
            val day = forecast.day(at)
            val index = forecast.days.indexOf(day)
            return place(at, day.rise, day.set, forecast.days.getOrNull(index - 1)?.set ?: (day.set - DAY), forecast.days.getOrNull(index + 1)?.rise ?: (day.rise + DAY))
        }

        /** 예보가 아직 없을 때. 위도와 경도, 날짜만으로 뜨고 지는 때를 어림한다. */
        fun guess(at: Long, latitude: Double, longitude: Double): Heaven {
            val here = java.time.Instant.ofEpochMilli(at + (longitude / 360 * DAY).toLong()).atZone(java.time.ZoneOffset.UTC)
            val noon = at - (here.toLocalTime().toNanoOfDay() / 1_000_000 - DAY / 2)
            val lean = Math.toRadians(-23.44 * kotlin.math.cos(2 * PI * (here.dayOfYear + 10) / 365))
            // 백야와 극야에도 해가 뜨고 지는 틀은 남긴다.
            val half = kotlin.math.acos((-kotlin.math.tan(Math.toRadians(latitude.coerceIn(-89.0, 89.0))) * kotlin.math.tan(lean)).coerceIn(-0.98, 0.98)) / (2 * PI)
            val rise = noon - (half * DAY).toLong(); val set = noon + (half * DAY).toLong()
            return place(at, rise, set, set - DAY, rise + DAY)
        }

        private fun place(at: Long, dayRise: Long, daySet: Long, lastSet: Long, nextRise: Long): Heaven {
            val phase = phase(at)
            val sun: Float
            val alt: Float
            val clock: Float // 해돋이 0.25, 한낮 0.5, 해넘이 0.75
            if (at in dayRise..daySet) {
                sun = (at - dayRise).toFloat() / (daySet - dayRise)
                alt = sin(PI * sun).toFloat() * 58f
                clock = 0.25f + sun * 0.5f
            } else {
                val set = if (at < dayRise) lastSet else daySet
                val rise = if (at < dayRise) dayRise else nextRise
                val n = ((at - set).toFloat() / (rise - set)).coerceIn(0f, 1f)
                sun = if (n < 0.5f) 1f + n * 0.6f else -(1f - n) * 0.6f
                alt = -minOf(18f, minOf(at - set, rise - at).coerceAtLeast(0) / 60_000f * 0.2f)
                clock = 0.75f + n * 0.5f
            }
            val m = (clock - 0.25f - phase).let { it - kotlin.math.floor(it) } / 0.5f
            return Heaven(sun, alt, m, phase)
        }

        private const val DAY = 86_400_000L

        fun moonWord(phase: Float) = when {
            phase < 0.03f || phase > 0.97f -> "그믐"
            phase < 0.22f -> "초승달"
            phase < 0.28f -> "상현달"
            phase < 0.47f -> "차오르는 달"
            phase < 0.53f -> "보름달"
            phase < 0.72f -> "기우는 달"
            phase < 0.78f -> "하현달"
            else -> "그믐달"
        }
    }
}
