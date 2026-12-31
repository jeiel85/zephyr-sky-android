package com.jeiel.zephyr_sky

import androidx.test.core.app.ApplicationProvider
import com.jeiel.zephyr_sky.Samples.at
import com.jeiel.zephyr_sky.Samples.forecast
import com.jeiel.zephyr_sky.Samples.json
import com.jeiel.zephyr_sky.scene.Framing
import com.jeiel.zephyr_sky.scene.Orbs
import com.jeiel.zephyr_sky.scene.SceneSpec
import com.jeiel.zephyr_sky.scene.SceneState
import com.jeiel.zephyr_sky.scene.toward
import com.jeiel.zephyr_sky.weather.Forecast
import com.jeiel.zephyr_sky.weather.Heaven
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
class SceneTest {
    private val assets get() = ApplicationProvider.getApplicationContext<ZephyrApp>().assets

    @Test fun `해는 뜨는 때와 지는 때 사이에서만 지평선 위에 있다`() {
        val f = forecast(); val d = f.day(at(0, 12))
        assertEquals(0f, Heaven.of(d.rise, f).alt, 0.01f)
        assertTrue(Heaven.of((d.rise + d.set) / 2, f).alt > 57f)
        assertTrue(Heaven.of(d.rise - 30 * 60_000, f).alt in -7f..-5f)
        assertEquals(-18f, Heaven.of(at(1, 0), f).alt, 0.01f)
    }

    @Test fun `어느 시각에도 셀 수 있는 값만 낸다`() {
        // 달이 진 뒤의 자리에서 NaN이 나와 화면이 통째로 검어진 적이 있다.
        val f = forecast(json(rain = mapOf(5 to 3.0), snow = mapOf(30 to 2.0)))
        val specs = SceneSpec.load(assets).values
        var t = f.from
        while (t <= f.to) {
            val s = SceneState.of(f, t, 37.5)
            for (spec in specs) {
                val o = Orbs(s, Framing(spec, 1080, 2400).horizon)
                listOf(o.sunX, o.sunY, o.moonX, o.moonY, o.moonUp, s.alt, s.cloud, s.rain, s.snow, s.white, s.leaf).forEach { assertTrue("${f.date(t)} ${f.hour(t)}시 $s", it.isFinite()) }
            }
            t += 7 * 60_000
        }
    }

    @Test fun `해와 하늘은 끊기지 않고 옮겨 간다`() {
        val f = forecast()
        var before = Heaven.of(f.from, f).alt
        for (m in 1..(48 * 60)) { val now = Heaven.of(f.from + m * 60_000L, f).alt; assertTrue("${m}분", abs(now - before) < 0.6f); before = now }
    }

    @Test fun `예보가 없을 때 어림한 해도 받은 뒤와 비슷하다`() {
        val f = Forecast.read(javaClass.getResource("/seoul.json")!!.readText(), null, 0)
        for (h in f.hours) assertEquals("${f.date(h.at)} ${f.hour(h.at)}시", Heaven.of(h.at, f).alt, Heaven.guess(h.at, 37.57, 126.98).alt, 5f)
        for (lat in listOf(-80.0, -34.0, 0.0, 65.0, 90.0)) for (h in f.hours) SceneState.waiting(h.at, lat, 151.0).let { assertTrue(it.alt.isFinite() && it.sun.isFinite() && it.moon.isFinite()) }
    }

    @Test fun `보름달과 그믐`() {
        fun phase(y: Int, m: Int, d: Int) = Heaven.phase(LocalDate.of(y, m, d).atTime(12, 0).toInstant(java.time.ZoneOffset.UTC).toEpochMilli())
        assertEquals(0.5f, phase(2025, 1, 13), 0.02f)
        assertEquals(0.25f, phase(2025, 1, 7), 0.02f)
        assertEquals(0.5f, phase(2026, 3, 3), 0.01f)
        assertEquals("보름달", Heaven.moonWord(phase(2025, 1, 13)))
        assertEquals("그믐", Heaven.moonWord(phase(2025, 1, 29)))
    }

    @Test fun `눈은 쌓였다가 따뜻하면 녹는다`() {
        val snow = (0..5).associateWith { 1.0 }
        val f = forecast(json(temp = { if (it < 24) -3.0 else 8.0 }, snow = snow))
        assertEquals(0f, SceneState.of(f, at(0, 0), 37.5).white, 0.01f)
        assertEquals(1f, SceneState.of(f, at(0, 10), 37.5).white, 0.01f)
        assertEquals(0f, SceneState.of(f, at(2, 0), 37.5).white, 0.01f)
    }

    @Test fun `무지개는 비가 그친 뒤 낮은 해에만 선다`() {
        val f = forecast(json(rain = mapOf(14 to 2.0, 15 to 2.0)))
        assertEquals(0f, SceneState.of(f, at(0, 15), 37.5).bow, 0f)
        assertEquals(1f, SceneState.of(f, at(0, 16, 30), 37.5).bow, 0f)
        assertEquals(0f, SceneState.of(f, at(0, 20), 37.5).bow, 0f)
    }

    @Test fun `철마다 잎이 바뀐다`() {
        fun leaf(m: Int, d: Int, lat: Double = 37.5) = SceneState.leaf(LocalDate.of(2026, m, d), lat)
        assertEquals(0f, leaf(7, 1), 0f); assertEquals(1f, leaf(11, 12), 0.05f); assertEquals(2f, leaf(1, 15), 0f); assertTrue(leaf(4, 10) in 2.2f..2.9f)
        assertEquals(2f, leaf(7, 20, -34.0), 0f); assertEquals(0f, leaf(1, 15, 1.3), 0f)
    }

    @Test fun `그림은 어떤 화면에서도 가로를 채우고 지평선은 화면 안에 있다`() {
        for ((w, h) in listOf(1080 to 2400, 720 to 1280, 1600 to 2560, 2560 to 1600, 1812 to 2176, 900 to 300)) for (spec in SceneSpec.load(assets).values) {
            val f = Framing(spec, w, h)
            assertTrue("${spec.name} $w×$h ${f.horizon}", f.horizon in 0.2f..0.56f)
            assertTrue(f.fit[0] <= 1f && f.fit[3] >= 0f)
        }
    }

    @Test fun `풍경마다 쓸 그림이 모두 들어 있다`() {
        val files = assets.list("scene")!!.toSet()
        for (spec in SceneSpec.load(assets).values) {
            listOf("", "_bare", "_snow", "_light", "_depth").forEach { assertTrue("${spec.name}$it", "${spec.name}$it.webp" in files) }
            spec.far?.let { assertTrue("$it.webp" in files) }
        }
    }

    @Test fun `두 장면 사이를 고르게 옮긴다`() {
        val a = SceneState(cloud = 0f, sun = 1.29f); val b = SceneState(cloud = 1f, sun = -0.29f)
        assertEquals(0.5f, a.toward(b, 0.5f).cloud, 0.001f)
        assertEquals(-0.29f, a.toward(b, 0.1f).sun, 0f)
    }

    @Test fun `예보가 짧아도 장면을 만든다`() { val f = forecast(json(days = 3)); SceneState.of(f, f.to + 50 * Forecast.HOUR, 37.5) }
}
