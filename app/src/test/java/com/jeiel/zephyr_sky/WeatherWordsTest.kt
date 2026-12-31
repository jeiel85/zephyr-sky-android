package com.jeiel.zephyr_sky

import com.jeiel.zephyr_sky.Samples.at
import com.jeiel.zephyr_sky.Samples.forecast
import com.jeiel.zephyr_sky.Samples.json
import com.jeiel.zephyr_sky.weather.Forecast
import com.jeiel.zephyr_sky.weather.Kind
import com.jeiel.zephyr_sky.weather.Say
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WeatherWordsTest {
    private fun real() = javaClass.getResource("/seoul.json")!!.readText()

    @Test fun `서버가 실제로 보낸 글을 읽는다`() {
        val f = Forecast.read(real(), null, 0)
        assertEquals("Asia/Seoul", f.zone.id)
        assertEquals(12, f.days.size)
        assertTrue(f.hours.size >= 260)
        f.days.forEach { assertTrue("${it.date}", it.rise < it.set && it.low <= it.high) }
        f.hours.forEach { assertTrue(it.temp in -60f..60f && it.cloud in 0f..1f) }
        assertNull(f.hours.first().pm10)
    }

    @Test fun `끝이 빈 예보는 값이 있는 데까지만 쓴다`() {
        val f = forecast(json(empty = 30))
        assertEquals(11 * 24 - 30, f.hours.size)
    }

    @Test fun `시각 사이의 기온은 이웃 값으로 잇는다`() {
        val f = forecast(json(temp = { it.toDouble() }))
        assertEquals(9.5f, f.at(at(0, 9, 30)).temp, 0.01f)
        assertEquals(f.hours.last().temp, f.at(f.to + 99 * Forecast.HOUR).temp, 0.01f)
    }

    @Test fun `비는 내리기 시작하는 시각에 놓인다`() {
        val f = forecast(json(rain = mapOf(16 to 2.0, 17 to 1.0)))
        assertEquals(Kind.OVERCAST.wet, f.hours[f.slot(at(0, 15))].kind.wet)
        assertTrue(f.hours[f.slot(at(0, 16))].kind.wet)
        assertTrue(f.hours[f.slot(at(0, 17))].kind.wet)
        assertTrue(!f.hours[f.slot(at(0, 18))].kind.wet)
        assertEquals("오후 4시쯤부터 비가 와요", Say.headline(f, at(0, 9), false))
        assertEquals("곧 비가 와요", Say.headline(f, at(0, 15, 20), false))
        assertEquals("저녁 6시쯤 비가 그쳐요", Say.headline(f, at(0, 16, 10), false))
    }

    @Test fun `부호가 비여도 내리는 양이 없으면 비라고 하지 않는다`() = assertEquals(Kind.OVERCAST, Forecast.kind(61, 61, 0f, 0.95f))

    @Test fun `하루의 하늘은 낮 동안의 구름을 따른다`() {
        fun day(cloud: (Int) -> Int, code: Int, empty: Int = 0) = forecast(json(cloud = cloud, code = { code }, empty = empty)).days
        assertEquals(Kind.CLEAR, day({ 5 }, 0)[2].kind); assertEquals(Kind.OVERCAST, day({ 100 }, 3)[2].kind); assertEquals(Kind.CLOUDY, day({ 65 }, 2)[2].kind)
        assertEquals("아침 한때만 흐린 날", Kind.FEW, day({ if (it.mod(24) in 6..8) 100 else 10 }, 3)[2].kind)
        assertEquals("시간별 값이 비면 부호로", Kind.OVERCAST, day({ 0 }, 3, empty = 24).last().kind)
    }

    @Test fun `한 시간 멎는 것은 그친 것이 아니다`() {
        val f = forecast(json(rain = mapOf(10 to 1.0, 12 to 1.0, 13 to 1.0)))
        assertEquals("오후 2시쯤 비가 그쳐요", Say.headline(f, at(0, 10, 5), false))
    }

    @Test fun `눈과 밤 넘어 오는 비`() {
        assertEquals("내일 새벽 2시쯤부터 눈이 와요", Say.headline(forecast(json(snow = mapOf(26 to 1.0))), at(0, 21), false))
        val long = (0..60).associateWith { 1.0 }
        assertEquals("비가 하루 넘게 이어져요", Say.headline(forecast(json(rain = long)), at(0, 9), false))
    }

    @Test fun `어제 이맘때와 견준다`() {
        val f = forecast(json(temp = { if (it < 0) 18.0 else 10.0 }))
        assertEquals("어제 이맘때보다 8° 추워요", Say.headline(f, at(0, 9), false))
        assertEquals("어제 이맘때보다 14° 추워요", Say.headline(f, at(0, 9), true))
    }

    @Test fun `맑고 흐린 하루`() {
        assertEquals("해 질 때까지 맑아요", Say.headline(forecast(), at(0, 9), false))
        assertEquals("밤새 맑아요", Say.headline(forecast(), at(0, 20), false))
        assertEquals("종일 흐려요", Say.headline(forecast(json(cloud = { 100 }, code = { 3 })), at(0, 9), false))
    }

    @Test fun `미세먼지는 환경부 등급을 따른다`() {
        assertEquals("미세먼지가 나빠요", Say.headline(forecast(air = Samples.air(60.0, 40.0)), at(0, 9), false))
        assertEquals(listOf(0, 1, 2, 3), listOf(30f, 80f, 150f, 151f).map(Say::dust10))
        assertEquals(listOf(0, 1, 2, 3), listOf(15f, 35f, 75f, 76f).map(Say::dust25))
    }

    @Test fun `숫자와 시각의 말`() {
        assertEquals("0°", Say.degree(-0.3f, false)); assertEquals("-8°", Say.degree(-8.2f, false)); assertEquals("32°", Say.degree(0f, true))
        assertEquals(listOf("자정", "새벽 5시", "오전 9시", "낮 12시", "오후 4시", "저녁 7시", "밤 9시"), listOf(0, 5, 9, 12, 16, 19, 21).map(Say::hour))
        assertEquals("오전 12:05", Say.clock(5)); assertEquals("오후 12:30", Say.clock(12 * 60 + 30)); assertEquals("오후 6:30", Say.clock(18 * 60 + 30))
    }

    @Test fun `우산은 정말 젖을 만할 때만 챙긴다`() {
        val f = forecast(json(rain = mapOf(8 to 1.0, 9 to 0.1)))
        assertTrue("우산" in Say.wear(f.at(at(0, 8)))); assertTrue("우산" !in Say.wear(f.at(at(0, 12))))
    }

    @Test fun `모든 시각에 할 말이 있다`() {
        val f = Forecast.read(real(), null, 0)
        f.hours.forEach { assertNotNull(Say.headline(f, it.at, false)); assertTrue(Say.wear(it).isNotEmpty()) }
    }
}
