package com.jeiel.zephyr_sky

import android.content.Context
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.jeiel.zephyr_sky.data.api.AirQualityApi
import com.jeiel.zephyr_sky.data.api.FineDustInfo
import com.jeiel.zephyr_sky.data.api.ForecastApi
import com.jeiel.zephyr_sky.data.api.GeocodingApi
import com.jeiel.zephyr_sky.data.api.GeocodingResponse
import com.jeiel.zephyr_sky.data.api.GeocodingResult
import com.jeiel.zephyr_sky.data.api.OpenMeteoAirQualityCurrent
import com.jeiel.zephyr_sky.data.api.OpenMeteoAirQualityResponse
import com.jeiel.zephyr_sky.data.api.OpenMeteoCurrent
import com.jeiel.zephyr_sky.data.api.OpenMeteoForecastResponse
import com.jeiel.zephyr_sky.data.api.OpenMeteoHourly
import com.jeiel.zephyr_sky.data.repository.CityNotFoundException
import com.jeiel.zephyr_sky.data.repository.WeatherRepository
import com.jeiel.zephyr_sky.data.repository.fineDustFrom
import com.jeiel.zephyr_sky.ui.weather.DarkThemeSetting
import com.jeiel.zephyr_sky.ui.weather.LocationUnavailableException
import com.jeiel.zephyr_sky.ui.weather.WeatherSettings
import com.jeiel.zephyr_sky.ui.weather.WeatherSettingsStore
import com.jeiel.zephyr_sky.ui.weather.WeatherUiState
import com.jeiel.zephyr_sky.ui.weather.WeatherViewModel
import com.jeiel.zephyr_sky.ui.weather.formatInTimeZone
import com.jeiel.zephyr_sky.ui.weather.userFacingErrorMessage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.UnknownHostException
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WeatherViewModelTest {

    private lateinit var dispatcher: TestDispatcher

    @Before
    fun setUp() {
        dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** 위도로 도시를 구분하는 가짜 Open-Meteo. 서울(37.5) 예보는 [seoulGate]가 열릴 때까지 멈춘다. */
    private inner class FakeOpenMeteo(
        val seoulGate: CompletableDeferred<Unit> = CompletableDeferred(Unit),
        val airQualityFailure: Exception? = null,
        var forecastFailure: Exception? = null
    ) {
        /** 지오코딩에 들어온 검색어와 예보를 요청받은 위도. 어떤 조회가 실제로 나갔는지 확인하는 데 쓴다. */
        val geocodingQueries = mutableListOf<String>()
        val requestedLatitudes = mutableListOf<Double>()

        val geocoding = object : GeocodingApi {
            override suspend fun search(name: String, count: Int, language: String, format: String): GeocodingResponse {
                geocodingQueries += name
                val lat = when (name) {
                    "Seoul" -> SEOUL_LAT
                    "Tokyo" -> TOKYO_LAT
                    else -> return GeocodingResponse(results = null)
                }
                return GeocodingResponse(listOf(GeocodingResult(name, lat, 130.0, null, null, null, null)))
            }
        }

        val forecast = object : ForecastApi {
            override suspend fun forecast(
                latitude: Double,
                longitude: Double,
                current: String,
                hourly: String,
                daily: String,
                timezone: String,
                forecastDays: Int,
                windSpeedUnit: String
            ): OpenMeteoForecastResponse {
                requestedLatitudes += latitude
                forecastFailure?.let { throw it }
                if (latitude == SEOUL_LAT) seoulGate.await()
                val temp = if (latitude == SEOUL_LAT) 11.0 else 22.0
                return OpenMeteoForecastResponse(
                    latitude = latitude,
                    longitude = longitude,
                    timezone = "UTC",
                    current = OpenMeteoCurrent(
                        time = "2026-05-23T09:00",
                        temperature2m = temp,
                        apparentTemperature = temp,
                        relativeHumidity2m = 50.0,
                        weatherCode = 0,
                        windSpeed10m = 1.0,
                        windDirection10m = 90.0,
                        surfacePressure = 1010.0,
                        cloudCover = 0,
                        isDay = 1
                    ),
                    hourly = OpenMeteoHourly(emptyList(), emptyList(), emptyList(), emptyList(), null, null),
                    daily = null
                )
            }
        }

        val airQuality = object : AirQualityApi {
            override suspend fun current(
                latitude: Double,
                longitude: Double,
                current: String,
                timezone: String
            ): OpenMeteoAirQualityResponse {
                airQualityFailure?.let { throw it }
                return OpenMeteoAirQualityResponse(OpenMeteoAirQualityCurrent("2026-05-23T09:00", 30.0, 12.0, 25.0))
            }
        }

        fun repository() = WeatherRepository(geocoding, forecast, airQuality, ioDispatcher = dispatcher)
    }

    @Test
    fun slowerEarlierRequestDoesNotOverwriteNewerCitySelection() = runTest(dispatcher) {
        val api = FakeOpenMeteo(seoulGate = CompletableDeferred())
        // init이 기본 도시 "서울"을 요청한다 — 서울 응답은 늦게 온다.
        val viewModel = WeatherViewModel(api.repository())
        advanceUntilIdle()

        viewModel.fetchWeather("Tokyo")
        advanceUntilIdle()
        assertEquals("Tokyo", (viewModel.uiState.value as WeatherUiState.Success).currentWeather.name)

        // 이제서야 서울 응답이 도착해도 도쿄 화면을 덮어쓰거나 오류로 바꾸면 안 된다.
        api.seoulGate.complete(Unit)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue("상태: $state", state is WeatherUiState.Success)
        assertEquals("Tokyo", (state as WeatherUiState.Success).currentWeather.name)
        assertEquals(22.0, state.currentWeather.main.temp, 0.0)
    }

    @Test
    fun airQualityOutageStillShowsWeatherWithUnavailableFineDust() = runTest(dispatcher) {
        val api = FakeOpenMeteo(airQualityFailure = IOException("air-quality-api down"))
        val viewModel = WeatherViewModel(api.repository())
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue("상태: $state", state is WeatherUiState.Success)
        assertFalse((state as WeatherUiState.Success).fineDust.isAvailable)
        assertEquals(11.0, state.currentWeather.main.temp, 0.0)
    }

    @Test
    fun weatherApiFailureIsStillReportedAsError() = runTest(dispatcher) {
        val api = FakeOpenMeteo()
        val viewModel = WeatherViewModel(api.repository())
        advanceUntilIdle()

        viewModel.fetchWeather("없는도시이름")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is WeatherUiState.Error)
    }

    @Test
    fun everyFineDustGradeColorIsParseableByAndroid() {
        // 예전 값("0xFF34A853")은 Color.parseColor가 거부해, 등급과 무관하게 기본 파란색만 나왔다.
        val samples = listOf(10.0, 30.0, 50.0, 90.0).map { aqi ->
            fineDustFrom(OpenMeteoAirQualityCurrent("t", 1.0, 1.0, aqi))
        } + FineDustInfo.unavailable()

        val colors = samples.map { Color.parseColor(it.statusColorHex) }
        assertEquals(listOf("좋음", "보통", "나쁨", "매우나쁨", FineDustInfo.UNAVAILABLE_GRADE), samples.map { it.grade })
        assertEquals(samples.size, colors.toSet().size)
    }

    private fun settingsStore() =
        WeatherSettingsStore(ApplicationProvider.getApplicationContext<Context>())

    @Test
    fun failedCitySearchIsNotSavedAsLastCity() = runTest(dispatcher) {
        val api = FakeOpenMeteo()
        val store = settingsStore()
        val viewModel = WeatherViewModel(api.repository(), store)
        advanceUntilIdle()

        // 예전에는 조회 전에 저장해서, 오타 한 번이면 다음 실행이 오류 화면으로 시작했다.
        viewModel.setQuery("없는도시이름")
        viewModel.searchCity()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is WeatherUiState.Error)
        assertEquals(WeatherSettings().lastCity, store.load().lastCity)
    }

    @Test
    fun cityIsSavedWhenRetryAfterFailedSearchSucceeds() = runTest(dispatcher) {
        val api = FakeOpenMeteo()
        val store = settingsStore()
        val viewModel = WeatherViewModel(api.repository(), store)
        advanceUntilIdle()

        api.forecastFailure = IOException("offline")
        viewModel.setQuery("Tokyo")
        viewModel.searchCity()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is WeatherUiState.Error)
        assertEquals(WeatherSettings().lastCity, store.load().lastCity)

        api.forecastFailure = null
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals("Tokyo", (viewModel.uiState.value as WeatherUiState.Success).currentWeather.name)
        assertEquals("Tokyo", store.load().lastCity)
    }

    @Test
    fun successfulCitySearchIsSavedAndReplacesSavedCoordinates() = runTest(dispatcher) {
        val api = FakeOpenMeteo()
        val store = settingsStore()
        store.saveLocation("우리 동네", 36.0, 127.0)
        val viewModel = WeatherViewModel(api.repository(), store)
        advanceUntilIdle()

        viewModel.setQuery(" Tokyo ")
        viewModel.searchCity()
        advanceUntilIdle()

        assertEquals("Tokyo", (viewModel.uiState.value as WeatherUiState.Success).currentWeather.name)
        val saved = store.load()
        assertEquals("Tokyo", saved.lastCity)
        assertNull(saved.lastLatitude)
        assertNull(saved.lastLongitude)
    }

    @Test
    fun savedCityAndSettingsAreAppliedAtStartWithoutFetchingDefaultCityFirst() = runTest(dispatcher) {
        val api = FakeOpenMeteo()
        val store = settingsStore()
        store.saveCity("Tokyo")
        store.saveFahrenheit(true)
        store.saveDarkTheme(DarkThemeSetting.DARK)

        val viewModel = WeatherViewModel(api.repository(), store)
        // 설정은 날씨 응답을 기다리지 않고 바로 적용돼야 한다(첫 화면이 기본 테마로 깜빡이지 않게).
        assertEquals(DarkThemeSetting.DARK, viewModel.darkThemeSetting.value)
        assertTrue(viewModel.isFahrenheit.value)
        advanceUntilIdle()

        assertEquals("Tokyo", (viewModel.uiState.value as WeatherUiState.Success).currentWeather.name)
        // 예전에는 기본 도시 "서울"을 먼저 조회한 뒤 저장된 도시로 다시 조회했다.
        assertEquals(listOf(TOKYO_LAT), api.requestedLatitudes.distinct())
    }

    @Test
    fun savedCoordinatesAreUsedAtStartWithoutGeocoding() = runTest(dispatcher) {
        val api = FakeOpenMeteo()
        val store = settingsStore()
        store.saveLocation("우리 동네", 36.0, 127.0)

        val viewModel = WeatherViewModel(api.repository(), store)
        advanceUntilIdle()

        assertEquals("우리 동네", (viewModel.uiState.value as WeatherUiState.Success).currentWeather.name)
        assertEquals(listOf(36.0), api.requestedLatitudes.distinct())
        assertTrue("지오코딩 호출: ${api.geocodingQueries}", api.geocodingQueries.isEmpty())
    }

    @Test
    fun settingsStoreFallsBackToDefaultsForMissingOrBrokenValues() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(WeatherSettings(), WeatherSettingsStore(context).load())

        context.getSharedPreferences("zephyr_sky_prefs", Context.MODE_PRIVATE).edit()
            .putString("pref_key_dark_theme", "NOT_A_THEME")
            .putString("pref_key_last_city", " ")
            .putString("pref_key_last_latitude", "not-a-number")
            .commit()

        assertEquals(WeatherSettings(), WeatherSettingsStore(context).load())
    }

    @Test
    fun currentTempNotificationIsOffUntilTheUserTurnsItOn() = runTest(dispatcher) {
        val store = settingsStore()
        val viewModel = WeatherViewModel(FakeOpenMeteo().repository(), store)
        advanceUntilIdle()

        // 예전 기본값은 켜짐이었고, 그래서 앱을 열자마자 알림 권한을 요청했다.
        assertFalse(viewModel.tempNotificationEnabled.value)
        assertFalse(store.load().tempNotificationEnabled)

        viewModel.setTempNotificationEnabled(true)
        assertTrue(viewModel.tempNotificationEnabled.value)
        assertTrue(store.load().tempNotificationEnabled)
    }

    @Test
    fun networkFailureShowsKoreanGuidanceInsteadOfRawExceptionText() = runTest(dispatcher) {
        val rawMessage = "Unable to resolve host \"api.open-meteo.com\": No address associated with hostname"
        val api = FakeOpenMeteo(forecastFailure = UnknownHostException(rawMessage))
        val viewModel = WeatherViewModel(api.repository())
        advanceUntilIdle()

        val message = (viewModel.uiState.value as WeatherUiState.Error).message
        assertFalse("화면 문구: $message", message.contains("Unable to resolve"))
        assertTrue("화면 문구: $message", message.contains("인터넷 연결"))
    }

    @Test
    fun unknownCityErrorNamesTheSearchedCity() = runTest(dispatcher) {
        val viewModel = WeatherViewModel(FakeOpenMeteo().repository())
        advanceUntilIdle()

        viewModel.fetchWeather("없는도시이름")
        advanceUntilIdle()

        val message = (viewModel.uiState.value as WeatherUiState.Error).message
        assertTrue("화면 문구: $message", message.contains("없는도시이름"))
        assertTrue("화면 문구: $message", message.contains("찾지 못했습니다"))
    }

    @Test
    fun errorMessagesAreChosenByExceptionType() {
        val fallback = "기본 안내"

        assertEquals(CityNotFoundException("Xyz").message, userFacingErrorMessage(CityNotFoundException("Xyz"), fallback))
        assertEquals("위치 안내", userFacingErrorMessage(LocationUnavailableException("위치 안내"), fallback))

        val http = HttpException(Response.error<Any>(503, "upstream down".toResponseBody(null)))
        val httpMessage = userFacingErrorMessage(http, fallback)
        assertTrue(httpMessage, httpMessage.contains("503"))
        assertFalse(httpMessage, httpMessage.contains("upstream down"))

        // 앱이 쓴 문구가 아닌 예외 메시지는 화면에 그대로 내보내지 않는다.
        assertEquals(fallback, userFacingErrorMessage(IllegalStateException("Open-Meteo 응답에 'current'가 없습니다"), fallback))
    }

    @Test
    fun timesAreFormattedInThePlaceTimeZoneNotTheDeviceTimeZone() {
        // 2026-05-23T09:00 Asia/Seoul = 2026-05-22T20:00 America/New_York(EDT)
        val epoch = 1779494400L

        assertEquals("09:00", formatInTimeZone(epoch, "HH:mm", TimeZone.getTimeZone("Asia/Seoul")))
        assertEquals("20:00", formatInTimeZone(epoch, "HH:mm", TimeZone.getTimeZone("America/New_York")))
    }

    private companion object {
        const val SEOUL_LAT = 37.5
        const val TOKYO_LAT = 35.6
    }
}
