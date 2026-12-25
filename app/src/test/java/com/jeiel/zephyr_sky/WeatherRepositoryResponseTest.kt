package com.jeiel.zephyr_sky

import com.jeiel.zephyr_sky.data.api.AirQualityApi
import com.jeiel.zephyr_sky.data.api.FineDustInfo
import com.jeiel.zephyr_sky.data.api.ForecastApi
import com.jeiel.zephyr_sky.data.api.GeocodingApi
import com.jeiel.zephyr_sky.data.api.GeocodingResponse
import com.jeiel.zephyr_sky.data.api.OpenMeteoAirQualityCurrent
import com.jeiel.zephyr_sky.data.api.OpenMeteoAirQualityResponse
import com.jeiel.zephyr_sky.data.api.OpenMeteoForecastResponse
import com.jeiel.zephyr_sky.data.repository.WeatherRepository
import com.jeiel.zephyr_sky.data.repository.fineDustFrom
import com.squareup.moshi.Moshi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Open-Meteo 응답을 화면 모델로 바꾸는 로직 검증. 실제 API는 호출하지 않고,
 * 실제 응답 형태의 JSON을 Moshi(생성 어댑터)로 읽어 가짜 API가 돌려준다.
 */
class WeatherRepositoryResponseTest {

    // 2026-05-23T09:00 Asia/Seoul
    private val nowEpoch = 1779494400L
    private val seoul = TimeZone.getTimeZone("Asia/Seoul")

    private val moshi = Moshi.Builder().build()

    private fun parseForecast(json: String): OpenMeteoForecastResponse =
        moshi.adapter(OpenMeteoForecastResponse::class.java).fromJson(json)!!

    private fun repository(
        forecastJson: String,
        airQuality: OpenMeteoAirQualityResponse = OpenMeteoAirQualityResponse(null),
        dispatcher: TestDispatcher
    ) = WeatherRepository(
        geocodingApi = object : GeocodingApi {
            override suspend fun search(name: String, count: Int, language: String, format: String) =
                GeocodingResponse(results = null)
        },
        forecastApi = object : ForecastApi {
            override suspend fun forecast(
                latitude: Double,
                longitude: Double,
                current: String,
                hourly: String,
                daily: String,
                timezone: String,
                forecastDays: Int,
                windSpeedUnit: String
            ) = parseForecast(forecastJson)
        },
        airQualityApi = object : AirQualityApi {
            override suspend fun current(latitude: Double, longitude: Double, current: String, timezone: String) =
                airQuality
        },
        ioDispatcher = dispatcher,
        clock = { nowEpoch }
    )

    private fun forecastJson(
        hourlyTimes: List<String>,
        hourlyTemps: List<Double?>,
        hourlyCodes: List<Int?>,
        dailyMaxMin: Pair<Double?, Double?>? = 24.0 to 13.0,
        includeSunTimes: Boolean = true
    ): String {
        fun list(values: List<Any?>) = values.joinToString(",", "[", "]") { v ->
            when (v) {
                null -> "null"
                is String -> "\"$v\""
                else -> v.toString()
            }
        }
        val daily = buildString {
            append("""{"time":["2026-05-23"]""")
            if (includeSunTimes) {
                append(""","sunrise":["2026-05-23T05:15"],"sunset":["2026-05-23T19:40"]""")
            }
            if (dailyMaxMin != null) {
                append(""","temperature_2m_max":${list(listOf(dailyMaxMin.first))}""")
                append(""","temperature_2m_min":${list(listOf(dailyMaxMin.second))}""")
            }
            append("}")
        }
        return """
            {
              "latitude": 37.56, "longitude": 126.97, "timezone": "Asia/Seoul",
              "current": {
                "time": "2026-05-23T09:00", "temperature_2m": 18.0, "apparent_temperature": 17.5,
                "relative_humidity_2m": 55.0, "weather_code": 1, "wind_speed_10m": 2.5,
                "wind_direction_10m": 200.0, "surface_pressure": 1008.0, "cloud_cover": 20, "is_day": 1
              },
              "hourly": {
                "time": ${list(hourlyTimes)},
                "temperature_2m": ${list(hourlyTemps)},
                "apparent_temperature": ${list(hourlyTemps)},
                "weather_code": ${list(hourlyCodes)},
                "relative_humidity_2m": null,
                "wind_speed_10m": null
              },
              "daily": $daily
            }
        """.trimIndent()
    }

    private val sixToMidnight = (6..23).map { "2026-05-23T%02d:00".format(it) }

    private fun hourOf(epochSec: Long): String =
        SimpleDateFormat("HH:mm", Locale.ROOT).apply { timeZone = seoul }.format(Date(epochSec * 1000))

    @Test
    fun currentHighLowComeFromDailyForecastNotFromCurrentTemperature() = runTest {
        val json = forecastJson(sixToMidnight, sixToMidnight.map { 18.0 }, sixToMidnight.map { 1 })
        val current = repository(json, dispatcher = StandardTestDispatcher(testScheduler))
            .getCurrentWeather(37.56, 126.97, "서울")

        // 예전에는 현재 기온 ±2℃(20/16)를 지어내 "최고/최저"로 보여 줬다.
        assertEquals(24.0, current.main.temp_max, 0.0)
        assertEquals(13.0, current.main.temp_min, 0.0)
    }

    @Test
    fun missingDailyHighLowFallsBackToCurrentTemperatureInsteadOfInventedRange() = runTest {
        val json = forecastJson(
            sixToMidnight, sixToMidnight.map { 18.0 }, sixToMidnight.map { 1 },
            dailyMaxMin = null
        )
        val current = repository(json, dispatcher = StandardTestDispatcher(testScheduler))
            .getCurrentWeather(37.56, 126.97, "서울")

        assertEquals(18.0, current.main.temp_max, 0.0)
        assertEquals(18.0, current.main.temp_min, 0.0)
    }

    @Test
    fun sunriseSunsetAndTimeZoneComeFromTheResponse() = runTest {
        val json = forecastJson(sixToMidnight, sixToMidnight.map { 18.0 }, sixToMidnight.map { 1 })
        val current = repository(json, dispatcher = StandardTestDispatcher(testScheduler))
            .getCurrentWeather(37.56, 126.97, "서울")

        assertEquals("Asia/Seoul", current.timeZoneId)
        assertEquals("05:15", hourOf(current.sys.sunrise!!))
        assertEquals("19:40", hourOf(current.sys.sunset!!))
        assertEquals(20, current.clouds.all)
    }

    @Test
    fun missingSunriseSunsetStaysNullInsteadOfInventedSixAndEighteen() = runTest {
        val json = forecastJson(
            sixToMidnight, sixToMidnight.map { 18.0 }, sixToMidnight.map { 1 },
            includeSunTimes = false
        )
        val current = repository(json, dispatcher = StandardTestDispatcher(testScheduler))
            .getCurrentWeather(37.56, 126.97, "서울")

        // 예전에는 값이 없으면 06:00/18:00을 일출·일몰로 채웠다.
        assertNull(current.sys.sunrise)
        assertNull(current.sys.sunset)
    }

    @Test
    fun hourlyForecastSkipsSlotsWithNullValuesInsteadOfCrashingOrShowingZero() = runTest {
        // 06..23시. 지금은 09시 → 09, 12, 15, 18, 21시 슬롯 후보.
        val temps: MutableList<Double?> = sixToMidnight.indices.map { 10.0 + it }.toMutableList()
        val codes: MutableList<Int?> = sixToMidnight.map { 3 }.toMutableList()
        temps[sixToMidnight.indexOf("2026-05-23T12:00")] = null
        codes[sixToMidnight.indexOf("2026-05-23T15:00")] = null

        val forecast = repository(
            forecastJson(sixToMidnight, temps, codes),
            dispatcher = StandardTestDispatcher(testScheduler)
        ).getForecast(37.56, 126.97, "서울")

        assertEquals(listOf("09:00", "18:00", "21:00"), forecast.list.map { hourOf(it.dt) })
        assertEquals(listOf(13.0, 22.0, 25.0), forecast.list.map { it.main.temp })
        assertTrue(forecast.list.none { it.main.temp == 0.0 })
    }

    @Test
    fun hourlyForecastIsEmptyWhenEverySlotIsInThePast() = runTest {
        val past = (0..5).map { "2026-05-23T%02d:00".format(it) }
        val forecast = repository(
            forecastJson(past, past.map { 15.0 }, past.map { 0 }),
            dispatcher = StandardTestDispatcher(testScheduler)
        ).getForecast(37.56, 126.97, "서울")

        // 예전에는 인덱스 0(지난 시간)부터 "예보"로 보여 줬다.
        assertTrue(forecast.list.isEmpty())
    }

    @Test
    fun fineDustUsesEuropeanAqiForGrade() {
        val info = fineDustFrom(OpenMeteoAirQualityCurrent("2026-05-23T09:00", 80.4, 41.6, 72.0))

        assertEquals("매우나쁨", info.grade)
        assertEquals(72, info.aqi)
        assertEquals(80, info.pm10)
        assertEquals(42, info.pm25)
        assertTrue(info.isAvailable)
    }

    @Test
    fun fineDustWithoutDataIsReportedAsUnavailableNotAsGoodAir() {
        val missing = fineDustFrom(null)

        // 예전에는 PM 0, 등급 "좋음"으로 표시했다.
        assertFalse(missing.isAvailable)
        assertEquals(FineDustInfo.UNAVAILABLE_GRADE, missing.grade)
        assertNull(missing.pm10)
        assertNull(missing.pm25)
    }

    @Test
    fun fineDustWithoutAqiDoesNotTreatPm10ConcentrationAsAqi() {
        // PM10 15㎍/㎥를 AQI 15로 읽으면 "좋음"이 된다(단위가 다른 값).
        val info = fineDustFrom(OpenMeteoAirQualityCurrent("2026-05-23T09:00", 15.0, 9.0, null))

        assertFalse(info.isAvailable)
        assertNull(info.aqi)
        assertEquals(15, info.pm10)
        assertEquals(9, info.pm25)
    }

    @Test
    fun fineDustFromRepositoryReturnsUnavailableWhenCurrentBlockIsMissing() = runTest {
        val json = forecastJson(sixToMidnight, sixToMidnight.map { 18.0 }, sixToMidnight.map { 1 })
        val info = repository(json, dispatcher = StandardTestDispatcher(testScheduler))
            .getFineDust(37.56, 126.97)

        assertFalse(info.isAvailable)
    }
}
