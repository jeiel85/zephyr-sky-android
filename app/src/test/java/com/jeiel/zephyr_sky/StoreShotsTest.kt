package com.jeiel.zephyr_sky

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToNode
import com.github.takahirom.roborazzi.captureRoboImage
import com.jeiel.zephyr_sky.Samples.at
import com.jeiel.zephyr_sky.Samples.json
import com.jeiel.zephyr_sky.data.Place
import com.jeiel.zephyr_sky.data.Settings
import com.jeiel.zephyr_sky.ui.Dial
import com.jeiel.zephyr_sky.ui.HomeActions
import com.jeiel.zephyr_sky.ui.HomeScreen
import com.jeiel.zephyr_sky.ui.PlacesPage
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.math.sin

/** 스토어 화면 그림. tools/store/shots.py가 같은 셰이더로 그려 둔 풍경 위에 앱의 진짜 화면을 얹는다. 풍경이 없으면(평소) 건너뛴다. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h720dp-480dpi")
class StoreShotsTest {
    @get:Rule val rule = createComposeRule()
    private val folder = File("build/store")

    private fun shot(name: String, touch: () -> Unit = {}, content: @Composable () -> Unit) {
        val scene = File(folder, "$name.scene.png"); assumeTrue("풍경 없음: $scene", scene.exists())
        rule.setContent {
            MaterialTheme(darkColorScheme()) {
                Box(Modifier.fillMaxSize()) { Image(BitmapFactory.decodeFile(scene.path).asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop); content() }
            }
        }
        rule.waitForIdle(); touch(); rule.waitForIdle()
        rule.onRoot().captureRoboImage(File(folder, "$name.png").path)
    }

    private fun wave(mid: Double, swing: Double, fall: Double = 0.0): (Int) -> Double = { mid + swing * sin((it - 9) / 24.0 * 2 * Math.PI) - fall * it + 1.3 * sin(it / 17.0) }
    private fun sky(place: Place, text: String, now: Long, pm10: Double = 24.0, pm25: Double = 11.0) = Sky(Settings(places = listOf(place)), mapOf(place.id to Samples.forecast(text, Samples.air(pm10, pm25), now)))

    @Test fun sunset() { val now = at(0, 17, 24); val s = sky(Place("해운대", "부산광역시", 35.163, 129.164, "coast"), json(wave(19.0, 4.0), cloud = { 35 }), now); shot("1-sunset") { HomeScreen(s, Dial(now), HomeActions()) } }
    @Test fun rain() { val now = at(0, 16, 40); val s = sky(Place.SEOUL, json(wave(16.0, 3.0), rain = (13..19).associateWith { listOf(0.6, 1.8, 3.4, 5.0, 4.2, 2.2, 0.7)[it - 13] }, cloud = { if (it in 8..24) 100 else 40 }, wind = { 4.0 }), now); shot("2-rain") { HomeScreen(s, Dial(now), HomeActions()) } }
    @Test fun snow() { val now = at(0, 19, 10); val s = sky(Place("전주시", "전북특별자치도", 35.824, 127.148, "valley"), json(wave(-3.0, 2.5), snow = (10..25).associateWith { 1.4 }, cloud = { 95 }), now); shot("3-snow") { HomeScreen(s, Dial(now), HomeActions()) } }
    @Test fun morning() { val now = at(0, 7, 5); val s = sky(Place("춘천시", "강원특별자치도", 37.881, 127.730, "river"), json(wave(11.0, 6.0), cloud = { 25 }), now); shot("4-morning") { HomeScreen(s, Dial(now), HomeActions()) } }
    @Test fun night() { val now = at(0, 15); val s = sky(Place.SEOUL, json(wave(15.0, 5.0), cloud = { if (it > 17) 18 else 45 }), now); val dial = Dial(now).apply { range = at(-1, 0)..at(9, 0); move(at(0, 21, 30) - now) }; shot("5-night") { HomeScreen(s, dial, HomeActions()) } }
    @Test fun days() {
        val now = at(0, 9, 12); val s = sky(Place("제주시", "제주특별자치도", 33.499, 126.531, "coast"), json(wave(20.0, 3.5, 0.02), rain = mapOf(40 to 1.0, 41 to 3.0, 42 to 2.0, 112 to 1.5, 113 to 2.0), cloud = { listOf(20, 60, 95, 15, 30, 90, 40, 10, 25, 70, 45)[((it + 24) / 24).coerceIn(0, 10)] }), now, 42.0, 21.0)
        shot("6-days", { rule.onNode(hasScrollAction()).performScrollToNode(hasText("앞으로 10일")) }) { HomeScreen(s, Dial(now), HomeActions()) }
    }
    @Test fun places() {
        val now = at(0, 9, 12)
        val list = listOf(Place.SEOUL to json(wave(15.0, 5.0)), Place("해운대", "부산광역시", 35.163, 129.164, "coast") to json(wave(18.0, 3.0), cloud = { 100 }, code = { 3 }), Place("제주시", "제주특별자치도", 33.499, 126.531, "coast") to json(wave(20.0, 2.0), rain = mapOf(8 to 2.0, 9 to 2.0, 10 to 1.0)), Place("춘천시", "강원특별자치도", 37.881, 127.730, "river") to json(wave(9.0, 6.0), code = { 45 }, cloud = { 80 }), Place("파리", "프랑스 일드프랑스", 48.853, 2.349, "city") to json(wave(12.0, 4.0), cloud = { 60 }))
        val s = Sky(Settings(places = list.map { it.first }), list.associate { it.first.id to Samples.forecast(it.second, null, now) })
        shot("7-places") { PlacesPage(s, now, null, {}, {}, {}, {}, {}, { _, _ -> }, {}) }
    }
}
