package com.jeiel.zephyr_sky

import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import com.jeiel.zephyr_sky.data.Place
import com.jeiel.zephyr_sky.data.Places
import com.jeiel.zephyr_sky.data.Store
import com.jeiel.zephyr_sky.data.Weather
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
class PlacesTest {
    @get:Rule val folder = TemporaryFolder()
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val all by lazy { Places.read(context.assets.open("places.tsv").bufferedReader().use { it.readText() }) }

    @Before fun clean() { listOf("zephyr_sky_prefs", "skyline_weather_prefs").forEach { context.getSharedPreferences(it, 0).edit(commit = true) { clear() } } }

    @Test fun `지명 서비스가 엉뚱하게 답하던 곳도 제자리로 찾는다`() {
        // 이름 → 있어야 할 자리. 예전에는 수원이 전북 고창, 강릉·천안이 북한으로 나왔다.
        mapOf("서울" to (37.57 to 126.98), "수원" to (37.26 to 127.03), "창원" to (35.23 to 128.68), "강릉" to (37.75 to 128.88), "천안" to (36.81 to 127.11), "부산" to (35.18 to 129.08), "청주" to (36.64 to 127.49), "서귀포" to (33.25 to 126.56), "분당" to (37.38 to 127.12), "판교" to (37.39 to 127.11), "여수" to (34.76 to 127.66), "세종" to (36.5 to 127.3)).forEach { (name, at) ->
            val p = Places.search(all, name).firstOrNull()
            assertNotNull(name, p)
            assertTrue("$name → $p", Places.distance(p!!, at.first, at.second) < 15)
        }
    }

    @Test fun `같은 이름은 시도와 함께 모두 보인다`() {
        assertEquals(2, Places.search(all, "고성").count { it.name == "고성군" })
        assertEquals("경상남도", Places.search(all, "경남 고성").firstOrNull()?.region ?: "경상남도")
        assertEquals("부산광역시", Places.search(all, "부산 중구").first().region)
        assertTrue(Places.search(all, "중구").map { it.region }.containsAll(listOf("서울특별시", "부산광역시", "대구광역시", "인천광역시", "대전광역시", "울산광역시")))
    }

    @Test fun `쓰다 만 글자는 밖에 묻지 않는다`() {
        listOf("파리", "괌", "Paris", " 오사카 ").forEach { assertTrue(it, Places.whole(it)) }
        listOf("", " ", "ㅍ", "파ㄹ", "P").forEach { assertTrue(it, !Places.whole(it)) }
    }

    @Test fun `목록에 자리가 겹치거나 빈 이름이 없다`() {
        assertTrue(all.size > 250)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertTrue(all.all { it.name.isNotBlank() && it.scene in com.jeiel.zephyr_sky.scene.SceneSpec.NAMES })
    }

    @Test fun `해외는 나라 이름을 붙이고 한반도 결과는 버린다`() {
        val text = """{"results":[{"name":"수원","latitude":35.4,"longitude":126.6,"country_code":"KR","country":"대한민국"},{"name":"파리","latitude":48.85,"longitude":2.35,"country_code":"FR","country":"프랑스","admin1":"일드프랑스","population":2138551}]}"""
        val found = Places.abroad(text)
        assertEquals(listOf("파리"), found.map { it.name }); assertEquals("프랑스 일드프랑스", found[0].region); assertEquals("city", found[0].scene)
        assertEquals(emptyList<Place>(), Places.abroad("{}"))
    }

    @Test fun `2점대에서 고른 도시와 화씨 설정을 이어받는다`() {
        context.getSharedPreferences("zephyr_sky_prefs", 0).edit(commit = true) { putString("pref_key_last_city", "제주"); putBoolean("pref_key_fahrenheit", true); putString("pref_key_dark_theme", "DARK") }
        val s = Store(context) { all }.settings.value
        assertEquals("제주시", s.place.name); assertTrue(s.fahrenheit); assertTrue(!s.morning && !s.rain && !s.change)
    }

    @Test fun `현재 위치로 보던 사람은 그 자리를 이어받는다`() {
        context.getSharedPreferences("skyline_weather_prefs", 0).edit(commit = true) { putString("pref_key_last_city", "내 위치"); putString("pref_key_last_latitude", "35.1"); putString("pref_key_last_longitude", "129.0") }
        val p = Store(context) { all }.settings.value.place
        assertTrue(p.here); assertEquals(35.1, p.lat, 0.001)
    }

    @Test fun `고른 곳은 다시 열어도 그대로다`() {
        val store = Store(context) { all }
        val busan = Places.search(all, "해운대").first()
        store.change { it.copy(places = it.places + busan, current = busan.id, go = 7 * 60 + 10) }
        val again = Store(context) { all }.settings.value
        assertEquals(busan, again.place); assertEquals(2, again.places.size); assertEquals(430, again.go)
    }

    @Test fun `연결이 끊겨도 받아 둔 예보를 보인다`() = runBlocking {
        var online = true
        val now = Samples.at(0, 9)
        fun weather() = Weather(folder.root, { a -> if (!online) throw IOException("끊김") else if ("air" in a) Samples.air(20.0, 10.0) else Samples.json() }, { now })
        val got = weather().fetch(Place.SEOUL)
        assertEquals(10f, got.at(now).pm25!!, 0f)
        online = false
        val kept = weather().kept(Place.SEOUL)
        assertEquals(now, kept!!.got); assertEquals(10f, kept.at(now).pm25!!, 0f)
        assertTrue(runCatching { weather().fetch(Place.SEOUL) }.exceptionOrNull() is IOException)
    }

    @Test fun `대기질만 못 받으면 날씨는 보인다`() = runBlocking {
        val f = Weather(folder.root, { a -> if ("air" in a) throw IOException("쉬는 중") else Samples.json() }, { Samples.at(0, 9) }).fetch(Place.SEOUL)
        assertNull(f.at(Samples.at(0, 9)).pm10)
    }

    @Test fun `너무 오래됐거나 망가졌거나 멀리 옮긴 예보는 쓰지 않는다`() = runBlocking {
        var now = Samples.at(0, 9)
        fun weather() = Weather(folder.root, { if ("air" in it) throw IOException() else Samples.json() }, { now })
        val here = Place("집", "", 37.5, 127.0, "city", here = true)
        weather().fetch(here)
        assertNotNull(weather().kept(here.copy(lat = 37.52))); assertNull(weather().kept(here.copy(lat = 35.1)))
        now = Samples.at(12, 0); assertNull(weather().kept(here))
        now = Samples.at(0, 9); folder.root.listFiles()!!.first { it.name == "here.json" }.writeText("{깨진"); assertNull(weather().kept(here))
    }

    @Test fun `앱을 켠 채 멀리 옮겨도 옛 자리의 예보를 보이지 않는다`() = runBlocking {
        val w = Weather(folder.root, { if ("air" in it) throw IOException() else Samples.json() }, { Samples.at(0, 9) })
        val here = Place("집", "", 37.5, 127.0, "city", here = true); w.fetch(here)
        assertNotNull(w.kept(here)); assertNull(w.kept(here.copy(name = "부산", lat = 35.1, lon = 129.0)))
    }

    @Test fun `여러 곳을 한꺼번에 받아도 섞이지 않는다`() = runBlocking {
        val list = (0 until 12).map { Place("곳$it", "", 34.0 + it * 0.3, 127.0, "city") }
        val web = { a: String -> val lat = Regex("latitude=([0-9.]+)").find(a)!!.groupValues[1].toDouble(); if ("air" in a) throw IOException() else Samples.json(temp = { lat }) }
        val w = Weather(folder.root, web, { Samples.at(0, 9) })
        repeat(3) { list.map { p -> async(Dispatchers.IO) { w.fetch(p) } }.awaitAll() }
        val again = Weather(folder.root, { throw IOException() }, { Samples.at(0, 9) })
        list.forEach { p -> assertEquals(p.name, p.lat.toFloat(), again.kept(p)!!.at(Samples.at(0, 9)).temp, 0.02f) }
        assertEquals(list.size, folder.root.listFiles()!!.size)
    }

    @Test fun `목록에 없던 옛 도시를 잊지 않고 이어받는다`() {
        context.getSharedPreferences("zephyr_sky_prefs", 0).edit(commit = true) { putString("pref_key_last_city", "Paris") }
        val first = Store(context) { all }
        assertEquals("Paris", first.wish); assertEquals("서울", first.settings.value.place.name)
        first.change { it.copy(fahrenheit = true) }
        val second = Store(context) { all }; assertEquals("설정을 바꿔도 남는다", "Paris", second.wish)
        val paris = Place("파리", "프랑스", 48.853, 2.349, "city"); second.grant(paris)
        val third = Store(context) { all }; assertNull(third.wish); assertEquals(listOf(paris), third.settings.value.places); assertEquals(paris, third.settings.value.place); assertTrue(third.settings.value.fahrenheit)
    }

    @Test fun `그새 다른 곳을 골랐으면 옛 도시는 목록에만 더한다`() {
        context.getSharedPreferences("zephyr_sky_prefs", 0).edit(commit = true) { putString("pref_key_last_city", "Paris") }
        val s = Store(context) { all }; val busan = Places.search(all, "해운대").first()
        s.change { it.copy(places = it.places + busan, current = busan.id) }; s.grant(Place("파리", "프랑스", 48.853, 2.349, "city"))
        assertEquals(busan, s.settings.value.place); assertEquals(3, s.settings.value.places.size)
        s.grant(Place.SEOUL); assertEquals(3, s.settings.value.places.size)
    }

    @Test fun `서버에는 1km쯤으로 뭉갠 자리만 보낸다`() = runBlocking {
        val asked = java.util.Collections.synchronizedList(mutableListOf<String>())
        Weather(folder.root, { asked += it; if ("air" in it) Samples.air(1.0, 1.0) else Samples.json() }, { Samples.at(0, 9) }).fetch(Place("집", "", 37.512345, 127.098765, "city", here = true))
        assertEquals(2, asked.size); asked.forEach { assertTrue(it, "latitude=37.51&longitude=127.10&" in it && "37.512" !in it) }
    }
}
