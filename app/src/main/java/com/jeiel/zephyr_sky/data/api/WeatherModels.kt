package com.jeiel.zephyr_sky.data.api

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class WeatherDescription(
    val id: Int,
    val main: String,
    val description: String,
    val icon: String
)

@JsonClass(generateAdapter = true)
data class MainTemp(
    val temp: Double,
    val feels_like: Double,
    val temp_min: Double,
    val temp_max: Double,
    val humidity: Double,
    val pressure: Double
)

@JsonClass(generateAdapter = true)
data class Wind(
    val speed: Double,
    val deg: Double
)

@JsonClass(generateAdapter = true)
data class Clouds(
    val all: Int
)

@JsonClass(generateAdapter = true)
data class SysInfo(
    val country: String,
    /** 일출·일몰 시각(epoch 초). 응답에 없으면 null — 시각을 지어내지 않는다. */
    val sunrise: Long?,
    val sunset: Long?
)

@JsonClass(generateAdapter = true)
data class CurrentWeatherResponse(
    val name: String,
    val weather: List<WeatherDescription>,
    val main: MainTemp,
    val wind: Wind,
    val clouds: Clouds,
    val sys: SysInfo,
    val dt: Long,
    /** 조회한 지역의 시간대 ID(예: "Asia/Seoul"). 화면의 날짜·시각은 이 시간대로 표시한다. */
    val timeZoneId: String? = null
)

@JsonClass(generateAdapter = true)
data class ForecastItem(
    val dt: Long,
    val main: MainTemp,
    val weather: List<WeatherDescription>,
    val dt_txt: String,
    val wind: Wind
)

@JsonClass(generateAdapter = true)
data class CityInfo(
    val name: String,
    val country: String
)

@JsonClass(generateAdapter = true)
data class ForecastResponse(
    val list: List<ForecastItem>,
    val city: CityInfo
)

@JsonClass(generateAdapter = true)
data class FineDustInfo(
    /** null = 해당 값이 응답에 없음(측정값 없음). 0으로 채우지 않는다. */
    val pm10: Int?,
    val pm25: Int?,
    val grade: String,
    val gradeDesc: String,
    val statusColorHex: String, // e.g. Color Hex strings for custom themed indicators
    /** European AQI 값. 응답에 없으면 null. */
    val aqi: Int? = null
) {
    val isAvailable: Boolean get() = grade != UNAVAILABLE_GRADE

    companion object {
        const val UNAVAILABLE_GRADE = "정보 없음"

        fun unavailable(): FineDustInfo = FineDustInfo(
            pm10 = null,
            pm25 = null,
            grade = UNAVAILABLE_GRADE,
            gradeDesc = "대기질 정보를 불러오지 못했습니다. 잠시 후 새로고침해 주세요.",
            statusColorHex = "#9E9E9E"
        )
    }
}

