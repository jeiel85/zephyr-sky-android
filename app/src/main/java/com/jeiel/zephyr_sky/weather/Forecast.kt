package com.jeiel.zephyr_sky.weather

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.floor

enum class Kind(val word: String) {
    CLEAR("맑음"), FEW("구름 조금"), CLOUDY("구름 많음"), OVERCAST("흐림"), FOG("안개"),
    DRIZZLE("이슬비"), RAIN("비"), SHOWER("소나기"), SLEET("진눈깨비"), SNOW("눈"), THUNDER("천둥번개");

    val wet get() = this == DRIZZLE || this == RAIN || this == SHOWER || this == SLEET || this == THUNDER
    val white get() = this == SNOW || this == SLEET
    val falling get() = wet || white
}

/** 한 시각의 날씨. 비와 눈은 그 시각부터 한 시간 동안 내리는 양이다. */
data class Moment(
    val at: Long, val kind: Kind, val temp: Float, val feels: Float, val humidity: Float, val chance: Float,
    val rain: Float, val snow: Float, val cloud: Float, val wind: Float, val gust: Float, val uv: Float,
    val pm10: Float? = null, val pm25: Float? = null,
)

data class Day(
    val date: LocalDate, val kind: Kind, val high: Float, val low: Float, val rise: Long, val set: Long,
    val rain: Float, val chance: Float, val uv: Float,
)

class Forecast(val got: Long, val zone: ZoneId, val hours: List<Moment>, val days: List<Day>) {
    val from get() = hours.first().at
    val to get() = hours.last().at

    fun date(at: Long): LocalDate = Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
    fun hour(at: Long): Int = Instant.ofEpochMilli(at).atZone(zone).hour
    fun day(at: Long): Day = date(at).let { d -> days.firstOrNull { it.date == d } ?: if (d < days.first().date) days.first() else days.last() }

    /** 그 시각이 든 칸. */
    fun slot(at: Long): Int = ((at - from) / HOUR).toInt().coerceIn(0, hours.lastIndex)

    /** 시각 사이는 이웃한 두 값으로 잇는다. 날씨의 종류는 그 시각이 든 칸을 따른다. */
    fun at(at: Long): Moment {
        val x = ((at - from).toDouble() / HOUR).coerceIn(0.0, hours.lastIndex.toDouble())
        val i = floor(x).toInt()
        val a = hours[i]
        val b = hours[minOf(i + 1, hours.lastIndex)]
        val f = (x - i).toFloat()
        fun mix(p: Float, q: Float) = p + (q - p) * f
        fun mixOrNull(p: Float?, q: Float?) = if (p != null && q != null) mix(p, q) else p ?: q
        return a.copy(
            at = at, temp = mix(a.temp, b.temp), feels = mix(a.feels, b.feels), humidity = mix(a.humidity, b.humidity), chance = mix(a.chance, b.chance),
            rain = mix(a.rain, b.rain), snow = mix(a.snow, b.snow), cloud = mix(a.cloud, b.cloud), wind = mix(a.wind, b.wind), gust = mix(a.gust, b.gust), uv = mix(a.uv, b.uv),
            pm10 = mixOrNull(a.pm10, b.pm10), pm25 = mixOrNull(a.pm25, b.pm25),
        )
    }

    companion object {
        const val HOUR = 3_600_000L

        /** 받은 글을 읽는다. 대기질은 없어도 된다. 쓸 수 없는 글이면 예외를 낸다. */
        fun read(weather: String, air: String?, got: Long): Forecast {
            val root = JSONObject(weather)
            val h = root.getJSONObject("hourly")
            val time = h.getJSONArray("time")
            fun of(name: String) = h.getJSONArray(name)
            val temp = of("temperature_2m"); val feels = of("apparent_temperature"); val humidity = of("relative_humidity_2m")
            val chance = of("precipitation_probability"); val all = of("precipitation"); val snow = of("snowfall"); val code = of("weather_code")
            val cloud = of("cloud_cover"); val wind = of("wind_speed_10m"); val gust = of("wind_gusts_10m"); val uv = of("uv_index")
            val dust = air?.let(::readAir).orEmpty()
            // 끝쪽 며칠은 값이 비어 올 수 있다. 기온이 있는 데까지만 쓴다.
            val last = (0 until time.length()).lastOrNull { !temp.isNull(it) } ?: error("기온이 없는 예보")
            val hours = (0..last).map { i ->
                val at = time.getLong(i) * 1000
                // 받는 값은 '앞 한 시간 동안'의 양이라 한 칸 당겨 '이제부터 한 시간'으로 바꾼다.
                val n = minOf(i + 1, last)
                val white = snow.number(n)
                val total = all.number(n)
                val rain = (total - white / 0.7f).coerceAtLeast(0f)
                val sky = cloud.number(i) / 100f
                Moment(
                    at, kind(code.whole(i), code.whole(n), total, sky), temp.number(i), feels.number(i, temp.number(i)), humidity.number(i), chance.number(n),
                    rain, white, sky, wind.number(i), gust.number(i), uv.number(i), dust[at]?.first, dust[at]?.second,
                )
            }
            val d = root.getJSONObject("daily")
            val zone = ZoneId.of(root.getString("timezone"))
            val date = d.getJSONArray("time")
            val days = (0 until date.length()).filter { !d.getJSONArray("temperature_2m_max").isNull(it) }.map { i ->
                fun n(name: String) = d.getJSONArray(name).number(i)
                val rise = d.getJSONArray("sunrise").getLong(i) * 1000; val set = d.getJSONArray("sunset").getLong(i) * 1000
                val sign = d.getJSONArray("weather_code").whole(i)
                // 하루의 부호는 그날 가장 궂은 한때를 말한다. 갠 날이 흐린 날이 되지 않게 구름은 낮 동안의 평균으로 본다.
                val light = hours.filter { it.at in rise..set }
                val sky = if (light.size >= 6) light.sumOf { it.cloud.toDouble() }.toFloat() / light.size else when (sign) { 0 -> 0f; 1 -> 0.3f; 2 -> 0.6f; else -> 0.95f }
                Day(
                    // 하루의 시작 시각을 그 시간대의 날짜로 읽는다.
                    Instant.ofEpochSecond(date.getLong(i)).atZone(zone).toLocalDate(), kind(sign, sign, n("precipitation_sum"), sky),
                    n("temperature_2m_max"), n("temperature_2m_min"), rise, set,
                    n("precipitation_sum"), n("precipitation_probability_max"), n("uv_index_max"),
                )
            }
            require(hours.size > 24 && days.size > 1) { "너무 짧은 예보" }
            return Forecast(got, zone, hours, days)
        }

        private fun readAir(text: String): Map<Long, Pair<Float?, Float?>> {
            val h = JSONObject(text).getJSONObject("hourly")
            val time = h.getJSONArray("time"); val a = h.getJSONArray("pm10"); val b = h.getJSONArray("pm2_5")
            return (0 until time.length()).associate { i ->
                time.getLong(i) * 1000 to ((if (a.isNull(i)) null else a.getDouble(i).toFloat()) to (if (b.isNull(i)) null else b.getDouble(i).toFloat()))
            }
        }

        private fun JSONArray.number(i: Int, other: Float = 0f) = if (isNull(i)) other else getDouble(i).toFloat()
        private fun JSONArray.whole(i: Int) = if (isNull(i)) 0 else getInt(i)

        /** [now]는 그 시각, [next]는 이제부터 한 시간을 말하는 부호. 실제로 내리는 양이 없으면 비라고 하지 않는다. */
        fun kind(now: Int, next: Int, amount: Float, cloud: Float): Kind = when {
            next >= 95 -> Kind.THUNDER
            next >= 51 && amount >= 0.1f -> when (next) {
                in 51..55 -> Kind.DRIZZLE
                56, 57, 66, 67 -> Kind.SLEET
                in 71..77, 85, 86 -> Kind.SNOW
                in 80..82 -> Kind.SHOWER
                else -> Kind.RAIN
            }
            now == 45 || now == 48 -> Kind.FOG
            cloud >= 0.85f || now == 3 && cloud >= 0.7f -> Kind.OVERCAST
            cloud >= 0.55f -> Kind.CLOUDY
            cloud >= 0.2f -> Kind.FEW
            else -> Kind.CLEAR
        }
    }
}
