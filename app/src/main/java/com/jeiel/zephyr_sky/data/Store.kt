package com.jeiel.zephyr_sky.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray

data class Settings(
    val places: List<Place> = listOf(Place.SEOUL), val current: String = Place.SEOUL.id, val fahrenheit: Boolean = false,
    /** 집을 나서는 때와 돌아오는 때(분). */
    val go: Int = 8 * 60, val back: Int = 18 * 60 + 30,
    val morning: Boolean = false, val morningAt: Int = 7 * 60, val rain: Boolean = false, val change: Boolean = false,
    val parallax: Boolean = true,
) {
    val place: Place get() = places.firstOrNull { it.id == current } ?: places.first()
}

/** 고른 곳과 설정. 2.x에서 쓰던 저장소를 그대로 이어받는다. */
class Store(context: Context, private val catalog: () -> List<Place>) {
    private val prefs: SharedPreferences = context.getSharedPreferences("zephyr_sky_prefs", Context.MODE_PRIVATE)
    private val old: SharedPreferences = context.getSharedPreferences("skyline_weather_prefs", Context.MODE_PRIVATE)
    /** 2.x에서 고른 도시인데 앱의 목록에 없는 이름. 자리를 찾아 줄 때까지 기억한다. */
    var wish: String? = null
        private set
    private val flow = MutableStateFlow(read())
    val settings: StateFlow<Settings> = flow

    private fun read(): Settings {
        val d = Settings()
        wish = prefs.getString("wish", null)
        val places = prefs.getString("places", null)?.let { text -> JSONArray(text).let { a -> (0 until a.length()).map { Place.of(a.getJSONObject(it)) } } }?.takeIf { it.isNotEmpty() } ?: inherit()
        return Settings(
            places, prefs.getString("current", null) ?: places.first().id, prefs.getBoolean(FAHRENHEIT, old.getBoolean(FAHRENHEIT, false)),
            prefs.getInt("go", d.go), prefs.getInt("back", d.back), prefs.getBoolean("morning", false), prefs.getInt("morningAt", d.morningAt),
            prefs.getBoolean("rain", false), prefs.getBoolean("change", false), prefs.getBoolean("parallax", true),
        )
    }

    /** 2.x가 기억하던 마지막 도시. 좌표가 있으면 현재 위치로 본 것이다. */
    private fun inherit(): List<Place> {
        val from = if (prefs.contains(CITY)) prefs else old
        val name = from.getString(CITY, null)?.takeIf { it.isNotBlank() } ?: return listOf(Place.SEOUL)
        val lat = from.getString("pref_key_last_latitude", null)?.toDoubleOrNull()
        val lon = from.getString("pref_key_last_longitude", null)?.toDoubleOrNull()
        val near = Places.search(catalog(), name).firstOrNull()
        if (lat == null || lon == null) { if (near == null) wish = name; return listOf(near ?: Place.SEOUL) }
        return listOf(Place(name, "", lat, lon, near?.scene ?: "valley", here = true))
    }

    /** 옛 도시의 자리를 찾았다(없는 이름이면 null). 그새 다른 곳을 고르지 않았으면 그곳을 보인다. */
    fun grant(found: Place?) {
        if (wish == null) return
        wish = null; prefs.edit { remove("wish") }
        if (found != null) change { s -> if (s.places == listOf(Place.SEOUL)) s.copy(places = listOf(found), current = found.id) else if (s.places.any { it.id == found.id }) s else s.copy(places = s.places + found) }
    }

    @Synchronized
    fun change(edit: (Settings) -> Settings) {
        val s = edit(flow.value)
        if (s == flow.value) return
        prefs.edit {
            wish?.let { putString("wish", it) }
            putString("places", JSONArray().apply { s.places.forEach { put(it.json()) } }.toString()); putString("current", s.current); putBoolean(FAHRENHEIT, s.fahrenheit)
            putInt("go", s.go); putInt("back", s.back); putBoolean("morning", s.morning); putInt("morningAt", s.morningAt)
            putBoolean("rain", s.rain); putBoolean("change", s.change); putBoolean("parallax", s.parallax)
        }
        flow.value = s
    }

    private companion object { const val FAHRENHEIT = "pref_key_fahrenheit"; const val CITY = "pref_key_last_city" }
}
