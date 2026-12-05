package com.jeiel.zephyr_sky

import android.graphics.Color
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
import com.jeiel.zephyr_sky.data.repository.WeatherRepository
import com.jeiel.zephyr_sky.data.repository.fineDustFrom
import com.jeiel.zephyr_sky.ui.weather.WeatherUiState
import com.jeiel.zephyr_sky.ui.weather.WeatherViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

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
        val airQualityFailure: Exception? = null
    ) {
        val geocoding = object : GeocodingApi {
            override suspend fun search(name: String, count: Int, language: String, format: String): GeocodingResponse {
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

    private companion object {
        const val SEOUL_LAT = 37.5
        const val TOKYO_LAT = 35.6
    }
}
