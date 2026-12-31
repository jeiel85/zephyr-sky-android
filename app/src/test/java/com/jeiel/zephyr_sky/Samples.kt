package com.jeiel.zephyr_sky

import com.jeiel.zephyr_sky.weather.Forecast
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

/** 시험에 쓰는 예보. 서버가 보내는 글과 같은 모양으로 지어 읽는 데서부터 시험한다. */
object Samples {
    val SEOUL: ZoneId = ZoneId.of("Asia/Seoul")
    val TODAY: LocalDate = LocalDate.of(2026, 10, 7)

    fun at(day: Int, hour: Int, minute: Int = 0): Long = TODAY.plusDays(day.toLong()).atTime(hour, minute).atZone(SEOUL).toInstant().toEpochMilli()

    /** 어제부터 [days]일. [rain]·[snow]는 '그 시각부터 한 시간'의 양(오늘 0시가 0). */
    fun json(
        temp: (Int) -> Double = { 15.0 }, rain: Map<Int, Double> = emptyMap(), snow: Map<Int, Double> = emptyMap(), code: (Int) -> Int = { 0 }, cloud: (Int) -> Int = { 10 },
        wind: (Int) -> Double = { 2.0 }, days: Int = 11, start: LocalDate = TODAY, empty: Int = 0,
    ): String {
        val hours = (-24 until (days - 1) * 24).toList()
        fun time(h: Int) = start.atStartOfDay(SEOUL).toEpochSecond() + h * 3600L
        fun list(f: (Int) -> Any) = JSONArray().apply { hours.forEach { put(if (it >= hours.last() - empty + 1) JSONObject.NULL else f(it)) } }
        // 서버의 강수량은 앞 한 시간의 것이라 한 칸 늦춰 적는다.
        fun wet(h: Int) = (rain[h - 1] ?: 0.0) + (snow[h - 1] ?: 0.0) * 0.7 / 0.49
        fun kind(h: Int) = when { (snow[h - 1] ?: 0.0) > 0 -> 73; (rain[h - 1] ?: 0.0) > 0 -> 63; else -> code(h) }
        val hourly = JSONObject().put("time", JSONArray().apply { hours.forEach { put(time(it)) } }).put("temperature_2m", list(temp)).put("apparent_temperature", list { temp(it) - 1 }).put("relative_humidity_2m", list { 50 })
            .put("precipitation_probability", list { if (wet(it) > 0) 80 else 5 }).put("precipitation", list(::wet)).put("snowfall", list { snow[it - 1] ?: 0.0 }).put("weather_code", list(::kind))
            .put("cloud_cover", list(cloud)).put("wind_speed_10m", list(wind)).put("wind_gusts_10m", list { wind(it) * 1.6 }).put("uv_index", list { 3 })
        val dates = (-1 until days - 1).toList()
        fun day(f: (Int) -> Any) = JSONArray().apply { dates.forEach { put(f(it)) } }
        val daily = JSONObject().put("time", day { time(it * 24) }).put("weather_code", day { d -> (0..23).maxOf { kind(d * 24 + it + 1) } }).put("temperature_2m_max", day { d -> (0..23).maxOf { temp(d * 24 + it) } }).put("temperature_2m_min", day { d -> (0..23).minOf { temp(d * 24 + it) } })
            .put("sunrise", day { time(it * 24) + 6 * 3600 + 30 * 60 }).put("sunset", day { time(it * 24) + 18 * 3600 }).put("precipitation_sum", day { d -> (0..23).sumOf { wet(d * 24 + it + 1) } }).put("precipitation_probability_max", day { d -> if ((0..23).any { wet(d * 24 + it + 1) > 0 }) 80 else 5 }).put("uv_index_max", day { 5 })
        return JSONObject().put("timezone", "Asia/Seoul").put("hourly", hourly).put("daily", daily).toString()
    }

    fun air(pm10: Double, pm25: Double, days: Int = 5): String {
        val hours = -24 until (days - 1) * 24
        val h = JSONObject().put("time", JSONArray().apply { hours.forEach { put(TODAY.atStartOfDay(SEOUL).toEpochSecond() + it * 3600L) } }).put("pm10", JSONArray().apply { hours.forEach { _ -> put(pm10) } }).put("pm2_5", JSONArray().apply { hours.forEach { _ -> put(pm25) } })
        return JSONObject().put("hourly", h).toString()
    }

    fun forecast(text: String = json(), air: String? = null, got: Long = at(0, 9)) = Forecast.read(text, air, got)
}
