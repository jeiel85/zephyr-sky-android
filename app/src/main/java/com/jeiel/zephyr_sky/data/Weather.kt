package com.jeiel.zephyr_sky.data

import android.util.Log
import com.jeiel.zephyr_sky.weather.Forecast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.Locale

/** 예보를 받아 기기에 둔다. 연결이 없으면 마지막으로 받은 것을 쓴다. */
class Weather(private val folder: File, private val web: (String) -> String = Web::get, private val clock: () -> Long = System::currentTimeMillis) {
    private val memory = HashMap<String, Forecast>()

    /** 받아 둔 예보. 지금 시각이 그 안에 들지 않을 만큼 오래됐으면 없는 것으로 친다. */
    suspend fun kept(place: Place): Forecast? = withContext(Dispatchers.IO) {
        val f = synchronized(memory) { memory[place.id] } ?: read(place)?.also { synchronized(memory) { memory[place.id] = it } }
        f?.takeIf { clock() < it.to - 6 * Forecast.HOUR }
    }

    private fun read(place: Place): Forecast? {
        val file = file(place)
        if (!file.isFile) return null
        return try {
            val o = JSONObject(file.readText())
            // 지금 있는 곳은 자리가 바뀐다. 멀리 옮겼으면 옛 자리의 예보를 보이지 않는다.
            if (Places.distance(place, o.getDouble("lat"), o.getDouble("lon")) > 15) return null
            Forecast.read(o.getString("weather"), o.optString("air").ifEmpty { null }, o.getLong("got"))
        } catch (e: JSONException) {
            Log.w("Weather", "받아 둔 예보가 망가져 버림", e); file.delete(); null
        }
    }

    /** 새로 받는다. 못 받으면 IOException. 대기질만 못 받은 것은 넘어간다. */
    suspend fun fetch(place: Place): Forecast = coroutineScope {
        val lat = "%.2f".format(Locale.US, place.lat); val lon = "%.2f".format(Locale.US, place.lon)
        val air = async(Dispatchers.IO) {
            try { web("$AIR?latitude=$lat&longitude=$lon&hourly=pm10,pm2_5&timezone=auto&timeformat=unixtime&past_days=1&forecast_days=4") } catch (e: IOException) { Log.i("Weather", "대기질을 못 받음: ${e.message}"); null }
        }
        val text = withContext(Dispatchers.IO) { web("$WEATHER?latitude=$lat&longitude=$lon&$FIELDS") }
        val dust = air.await()
        val got = clock()
        val forecast = try { Forecast.read(text, dust, got) } catch (e: Exception) { throw IOException("예보를 읽지 못함", e) }
        withContext(Dispatchers.IO) {
            folder.mkdirs()
            val spare = File(folder, "new")
            spare.writeText(JSONObject().put("got", got).put("lat", place.lat).put("lon", place.lon).put("weather", text).put("air", dust.orEmpty()).toString())
            if (!spare.renameTo(file(place))) { file(place).delete(); spare.renameTo(file(place)) }
        }
        synchronized(memory) { memory[place.id] = forecast }
        forecast
    }

    fun forget(place: Place) { synchronized(memory) { memory.remove(place.id) }; file(place).delete() }

    private fun file(place: Place) = File(folder, place.id.replace(',', '_') + ".json")

    companion object {
        const val FRESH = 20 * 60_000L
        private const val WEATHER = "https://api.open-meteo.com/v1/forecast"
        private const val AIR = "https://air-quality-api.open-meteo.com/v1/air-quality"
        private const val FIELDS = "hourly=temperature_2m,apparent_temperature,relative_humidity_2m,precipitation_probability,precipitation,snowfall,weather_code,cloud_cover,wind_speed_10m,wind_gusts_10m,uv_index" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,precipitation_sum,precipitation_probability_max,uv_index_max" +
            "&timezone=auto&timeformat=unixtime&past_days=1&forecast_days=11&wind_speed_unit=ms"
    }
}
