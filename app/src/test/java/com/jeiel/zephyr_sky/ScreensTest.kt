package com.jeiel.zephyr_sky

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.hasScrollAction
import com.github.takahirom.roborazzi.captureRoboImage
import com.jeiel.zephyr_sky.Samples.at
import com.jeiel.zephyr_sky.Samples.json
import com.jeiel.zephyr_sky.data.Place
import com.jeiel.zephyr_sky.data.Settings
import com.jeiel.zephyr_sky.ui.Dial
import com.jeiel.zephyr_sky.ui.HomeActions
import com.jeiel.zephyr_sky.ui.HomeScreen
import com.jeiel.zephyr_sky.ui.PlacesPage
import com.jeiel.zephyr_sky.ui.SettingsActions
import com.jeiel.zephyr_sky.ui.SettingsPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** 풍경은 그림 한 장으로 갈음하고 그 위의 글씨와 손짓을 본다. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class ScreensTest {
    @get:Rule val rule = createComposeRule()
    private val now = at(0, 9, 12)
    private val forecast = Samples.forecast(json(temp = { 14 + 6 * kotlin.math.sin((it - 9) / 24.0 * 2 * Math.PI) - it / 40.0 }, rain = mapOf(16 to 1.2, 17 to 4.0, 18 to 2.0, 19 to 0.4), cloud = { if (it in 10..22) 90 else 30 }), Samples.air(42.0, 21.0), now)
    private val jeju = Place("제주시", "제주특별자치도", 33.499, 126.531, "coast")
    private val sky = Sky(Settings(places = listOf(Place.SEOUL, jeju)), mapOf(Place.SEOUL.id to forecast, jeju.id to forecast))

    private fun show(content: @Composable () -> Unit) = rule.setContent {
        MaterialTheme(darkColorScheme()) {
            Box(Modifier.fillMaxSize().background(Color(0xFF27405E))) {
                Image(BitmapFactory.decodeStream(ScreensTest::class.java.getResourceAsStream("/scene.jpg")).asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                content()
            }
        }
    }

    private fun shoot(name: String) = rule.onRoot().captureRoboImage(File("build/screens/$name.png").path)

    @Test fun home() {
        show { HomeScreen(sky, Dial(now), HomeActions()) }
        rule.onNodeWithText("오후 4시쯤부터 비가 와요").assertIsDisplayed(); rule.onNodeWithText("지금").assertIsDisplayed()
        shoot("home")
    }

    @Test fun `밀면 시간이 돌고 단추로 돌아온다`() {
        val dial = Dial(now)
        show { HomeScreen(sky, dial, HomeActions()) }
        rule.onNodeWithContentDescription("시간").performTouchInput { swipeLeft(durationMillis = 400) }
        rule.waitForIdle()
        assertTrue("${dial.shift}", dial.shift > 3 * 3_600_000L)
        assertTrue("손을 떼고 멎었으면 돌리는 중이 아니다", !dial.turning)
        shoot("turned")
        rule.onNodeWithText("지금으로").performClick(); rule.waitForIdle()
        assertEquals(0L, dial.shift)
    }

    @Test fun `끝을 넘어 밀리지 않는다`() {
        val dial = Dial(now); dial.range = forecast.from..forecast.to
        dial.move(9_999 * 3_600_000L); assertEquals(forecast.to, dial.at)
        dial.move(-99_999 * 3_600_000L); assertEquals(forecast.from, dial.at)
    }

    @Test fun details() {
        show { HomeScreen(sky, Dial(now), HomeActions()) }
        val list = rule.onNode(hasScrollAction())
        list.performScrollToNode(hasText("앞으로 10일")); rule.waitForIdle(); shoot("details1")
        list.performScrollToNode(hasText("새로 받기")); rule.waitForIdle(); shoot("details2")
        rule.onNodeWithText("새로 받기").assertIsDisplayed()
    }

    @Test fun places() {
        var word = ""
        show { PlacesPage(sky, now, null, { word = it }, {}, {}, {}, {}, { _, _ -> }, {}) }
        shoot("places")
        rule.onNodeWithContentDescription("제주시 더 보기").performClick(); rule.onNodeWithText("바닷가").assertIsDisplayed(); shoot("places_open")
        rule.onNodeWithContentDescription("시·군·구나 동네 이름").performTextInput("수원"); assertEquals("수원", word)
    }

    @Test fun settings() {
        show { SettingsPage(Settings(morning = true), "3.0.0", true, SettingsActions(onWidget = {})) }
        rule.onNodeWithText("아침 날씨 시각").assertIsDisplayed(); shoot("settings")
    }

    @Test fun `예보가 없으면 까닭과 다시 받기를 보인다`() {
        var asked = 0
        show { HomeScreen(Sky(problem = "예보를 받지 못했어요. 인터넷 연결을 확인해 주세요."), Dial(now), HomeActions(onRefresh = { asked++ })) }
        rule.onNodeWithText("다시 받기").performClick(); assertEquals(1, asked); shoot("offline")
    }

    @Test @Config(qualifiers = "w360dp-h640dp-320dpi", fontScale = 1.5f) fun `작은 화면에 큰 글씨`() {
        show { HomeScreen(sky, Dial(now), HomeActions()) }
        rule.onNode(hasStateDescription("오전 9시, 구름 조금, 14°")).assertIsDisplayed(); rule.onNode(hasContentDescription("하루 돌려 보기")).assertIsDisplayed(); shoot("small")
    }

    @Test @Config(qualifiers = "w960dp-h600dp-land-240dpi") fun `눕힌 화면`() {
        show { HomeScreen(sky, Dial(now), HomeActions()) }
        rule.onNodeWithContentDescription("시간").assertIsDisplayed(); shoot("wide")
    }
}
