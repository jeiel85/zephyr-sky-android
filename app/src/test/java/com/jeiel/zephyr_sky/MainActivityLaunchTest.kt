package com.jeiel.zephyr_sky

import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 실제 [MainActivity]를 띄워 본다. 화면 단위 테스트는 `WeatherViewModel()`을 직접 만들기 때문에,
 * 저장된 설정을 읽는 ViewModel 팩토리 경로는 여기서만 지나간다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class MainActivityLaunchTest {

    @get:Rule val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun activityStartsAndShowsSearchUi() {
        composeRule.onNodeWithTag("app_brand_logo").assertExists()
        composeRule.onNodeWithTag("search_field").assertExists()
        composeRule.onNodeWithTag("current_location_button").assertExists()
    }

    @Test
    fun typedCityQuerySurvivesActivityRecreation() {
        composeRule.onNodeWithTag("search_field").performTextInput("Busan")

        // 화면 회전과 같은 구성 변경. ViewModel이 유지되므로 입력하던 검색어가 남아야 한다.
        composeRule.activityRule.scenario.recreate()

        composeRule.onNodeWithTag("search_field").assertTextContains("Busan")
    }
}
