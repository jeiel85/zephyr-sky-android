package com.jeiel.zephyr_sky.data

import android.content.Context
import android.location.Address
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sqrt

/** 날씨를 볼 곳. [here]면 지금 있는 곳이라 자리가 바뀐다. */
data class Place(val name: String, val region: String, val lat: Double, val lon: Double, val scene: String, val here: Boolean = false) {
    val id: String get() = if (here) "here" else "%.3f,%.3f".format(Locale.US, lat, lon)

    fun json(): JSONObject = JSONObject().put("name", name).put("region", region).put("lat", lat).put("lon", lon).put("scene", scene).put("here", here)

    companion object {
        val SEOUL = Place("서울", "", 37.5665, 126.9780, "city")
        fun of(o: JSONObject) = Place(o.getString("name"), o.optString("region"), o.getDouble("lat"), o.getDouble("lon"), o.optString("scene", "valley"), o.optBoolean("here"))
    }
}

/**
 * 이름으로 곳을 찾는다. 국내 시군구는 앱에 든 목록에서 바로 찾는다. 예보 회사의 지명 찾기는 한글 이름을
 * 엉뚱한 곳으로 답하는 일이 있어(수원 → 전북 고창) 국내에는 쓰지 않고, 해외는 나라 이름과 함께 보여 고르게 한다.
 */
class Places(private val context: Context) {
    val all: List<Place> by lazy { read(context.assets.open("places.tsv").bufferedReader().use { it.readText() }) }

    fun near(word: String): List<Place> = search(all, word)

    /** 앱 목록에 없는 동네와 해외. 연결이 안 되면 IOException. */
    suspend fun far(word: String): List<Place> = withContext(Dispatchers.IO) {
        val korean = if (word.any { it in '가'..'힣' }) address { @Suppress("DEPRECATION") it.getFromLocationName(word, 5) }.mapNotNull(::home) else emptyList()
        val text = Web.get("https://geocoding-api.open-meteo.com/v1/search?count=10&language=ko&format=json&name=" + java.net.URLEncoder.encode(word, "UTF-8"))
        (korean + abroad(text)).distinctBy { it.id }
    }

    private fun home(a: Address): Place? {
        if (a.countryCode != "KR" || !a.hasLatitude()) return null
        val name = a.subLocality?.takeIf { it.isNotBlank() } ?: a.thoroughfare ?: a.locality ?: a.featureName ?: return null
        val region = listOfNotNull(a.adminArea, a.locality).filter { it != name }.distinct().joinToString(" ")
        return Place(name, region, a.latitude, a.longitude, closest(a.latitude, a.longitude).scene)
    }

    /** 지금 자리의 이름. 주소를 못 얻으면 가장 가까운 시군구 이름을 쓴다. */
    suspend fun here(lat: Double, lon: Double): Place = withContext(Dispatchers.IO) {
        val a = address { @Suppress("DEPRECATION") it.getFromLocation(lat, lon, 1) }.firstOrNull()
        val near = closest(lat, lon)
        val inside = distance(near, lat, lon) < 40
        val name = a?.let { it.subLocality ?: it.thoroughfare ?: it.locality ?: it.adminArea } ?: if (inside) near.name else "지금 있는 곳"
        Place(name, "", lat, lon, if (inside) near.scene else "valley", here = true)
    }

    private fun address(ask: (Geocoder) -> List<Address>?): List<Address> =
        if (!Geocoder.isPresent()) emptyList() else try { ask(Geocoder(context, Locale.KOREA)).orEmpty() } catch (_: IOException) { emptyList() } // 주소를 못 얻어도 목록으로 이어 간다

    private fun closest(lat: Double, lon: Double) = all.minBy { distance(it, lat, lon) }

    companion object {
        fun read(text: String): List<Place> = text.lineSequence().filter { it.isNotBlank() }.map { line ->
            val p = line.split('\t')
            Place(p[1], p[0], p[2].toDouble(), p[3].toDouble(), p[4])
        }.toList()

        /** 밖에 물어볼 만한 말인가. 쓰다 만 글자(ㅅ, 서ㅇ)와 영문 한 글자는 묻지 않는다. */
        fun whole(word: String): Boolean { val w = word.trim(); return w.isNotEmpty() && w.none { it in 'ㄱ'..'ㅣ' } && (w.length > 1 || w[0] in '가'..'힣') }

        /** 이름이 그대로 맞는 곳, 앞이 맞는 곳, 시도까지 붙여 맞는 곳 차례로. */
        fun search(all: List<Place>, word: String): List<Place> {
            val w = word.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (w.isEmpty()) return emptyList()
            val short = { n: String -> if (n.length > 2) n.removeSuffix("시").removeSuffix("군").removeSuffix("구") else n }
            return all.mapNotNull { p ->
                val last = w.last()
                val whole = p.region + " " + p.name
                val rank = when {
                    !w.dropLast(1).all { it in whole } -> return@mapNotNull null
                    p.name == last || short(p.name) == last -> 0
                    p.name.startsWith(last) -> 1
                    last in p.name -> 2
                    p.region.startsWith(last) || last.length > 1 && last in p.region -> 3
                    else -> return@mapNotNull null
                }
                rank to p
            }.sortedBy { it.first }.map { it.second }.take(30)
        }

        fun abroad(text: String): List<Place> {
            val list = JSONObject(text).optJSONArray("results") ?: return emptyList()
            return (0 until list.length()).map { list.getJSONObject(it) }.filter { it.optString("country_code") !in setOf("KR", "KP") }.map { o ->
                val region = listOf(o.optString("country"), o.optString("admin1")).filter { it.isNotEmpty() && it != o.getString("name") }.joinToString(" ")
                Place(o.getString("name"), region, o.getDouble("latitude"), o.getDouble("longitude"), if (o.optInt("population") > 300_000) "city" else "valley")
            }
        }

        fun distance(p: Place, lat: Double, lon: Double): Double {
            val y = (p.lat - lat) * 111.0
            val x = (p.lon - lon) * 111.0 * cos(Math.toRadians(lat))
            return sqrt(x * x + y * y)
        }
    }
}
