package com.jeiel.zephyr_sky

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jeiel.zephyr_sky.data.Place
import com.jeiel.zephyr_sky.data.Places
import com.jeiel.zephyr_sky.data.Settings
import com.jeiel.zephyr_sky.data.Weather
import com.jeiel.zephyr_sky.notify.Alerts
import com.jeiel.zephyr_sky.weather.Forecast
import com.jeiel.zephyr_sky.widget.SkyWidget
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

data class Found(val word: String = "", val near: List<Place> = emptyList(), val far: List<Place> = emptyList(), val looking: Boolean = false, val offline: Boolean = false, val wide: Boolean = false)

data class Sky(
    val settings: Settings = Settings(), val forecasts: Map<String, Forecast> = emptyMap(), val loading: Boolean = false,
    /** 새 예보를 못 받았을 때 보일 말. */
    val problem: String? = null, val found: Found = Found(),
) {
    val place get() = settings.place
    val forecast get() = forecasts[place.id]
}

class SkyViewModel(app: Application) : AndroidViewModel(app) {
    private val zephyr = app as ZephyrApp
    private val store = zephyr.store
    private val inner = MutableStateFlow(Sky())
    val sky: StateFlow<Sky> = combine(inner, store.settings) { s, settings -> s.copy(settings = settings) }.stateIn(viewModelScope, SharingStarted.Eagerly, Sky(store.settings.value))
    val canLocate get() = zephyr.whereabouts.allowed
    private var loading: Job? = null
    private var looking: Job? = null

    init {
        viewModelScope.launch { recall(); store.settings.value.places.forEach { p -> zephyr.weather.kept(p)?.let { f -> put(p, f) } }; refresh(false) }
    }

    /** 2.x에서 고른 해외 도시를 한 번 찾아 이어받는다. 연결이 없으면 다음에 다시 찾는다. */
    private suspend fun recall() {
        val name = store.wish ?: return
        try { store.grant(zephyr.places.far(name).firstOrNull()) } catch (e: IOException) { Log.i("Sky", "옛 도시를 아직 못 찾음: ${e.message}") }
    }

    private fun put(p: Place, f: Forecast) = inner.update { it.copy(forecasts = it.forecasts + (p.id to f)) }

    /** 지금 보는 곳을 새로 받는다. 20분 안에 받은 것이면 [force]일 때만 다시 받는다. */
    fun refresh(force: Boolean) {
        loading?.cancel()
        loading = viewModelScope.launch {
            var place = store.settings.value.place
            if (place.here) place = move() ?: place
            val kept = zephyr.weather.kept(place)
            if (kept != null) put(place, kept)
            if (!force && kept != null && System.currentTimeMillis() - kept.got < Weather.FRESH) { inner.update { it.copy(problem = null, loading = false) }; return@launch }
            inner.update { it.copy(loading = true) }
            try {
                put(place, zephyr.weather.fetch(place))
                inner.update { it.copy(problem = null) }
                SkyWidget.refresh(zephyr)
            } catch (e: IOException) {
                Log.i("Sky", "예보를 못 받음: ${e.message}")
                inner.update { it.copy(problem = if (it.forecasts[place.id] == null) "예보를 받지 못했어요. 인터넷 연결을 확인해 주세요." else "새 예보를 받지 못해 전에 받은 것을 보여 줘요") }
            } finally {
                inner.update { it.copy(loading = false) }
            }
        }
    }

    /** 지금 있는 곳을 다시 알아본다. 1km 넘게 옮겼을 때만 바꾼다. */
    private suspend fun move(): Place? {
        val at = zephyr.whereabouts.find() ?: return null
        val now = store.settings.value.places.firstOrNull { it.here }
        if (now != null && Places.distance(now, at.latitude, at.longitude) < 1) return now
        val place = zephyr.places.here(at.latitude, at.longitude).let { if (now != null) it.copy(scene = it.scene) else it }
        store.change { s -> s.copy(places = if (s.places.any { it.here }) s.places.map { if (it.here) place else it } else listOf(place) + s.places) }
        return place
    }

    /** 현재 위치로 본다. 얻지 못하면 그 까닭을 돌려준다. */
    fun here(done: (String?) -> Unit) = viewModelScope.launch {
        val place = move() ?: return@launch done("위치를 얻지 못했어요. 기기의 위치가 켜져 있는지 확인해 주세요.")
        store.change { it.copy(current = place.id) }
        done(null); refresh(false)
    }

    fun choose(p: Place) {
        store.change { s -> s.copy(places = if (s.places.any { it.id == p.id }) s.places else (s.places + p).takeLast(MOST), current = p.id) }
        look(""); refresh(false)
    }

    fun remove(p: Place) {
        if (store.settings.value.places.size < 2) return
        val seen = store.settings.value.place.id
        store.change { s -> s.places.filter { it.id != p.id }.let { rest -> s.copy(places = rest, current = if (s.current == p.id) rest.first().id else s.current) } }
        zephyr.weather.forget(p)
        if (p.id == seen) refresh(false)
    }

    fun scenery(p: Place, scene: String) = store.change { s -> s.copy(places = s.places.map { if (it.id == p.id) it.copy(scene = scene) else it }) }

    fun change(edit: (Settings) -> Settings) { store.change(edit); Alerts.sync(zephyr) }

    /** 장소 화면을 열 때 다른 곳의 예보도 채운다. */
    fun others() = viewModelScope.launch {
        store.settings.value.places.filter { it.id != store.settings.value.current }.forEach { p ->
            val kept = zephyr.weather.kept(p)
            if (kept == null || System.currentTimeMillis() - kept.got > 3 * Weather.FRESH) try { put(p, zephyr.weather.fetch(p)) } catch (_: IOException) { /* 기온 없이 이름만 보인다 */ }
        }
    }

    /** 앱에 든 목록에서 먼저 찾는다. 거기 없거나 [wide]로 부탁받았을 때만 이름을 밖으로 보낸다. */
    fun look(word: String, wide: Boolean = false) {
        looking?.cancel()
        val near = zephyr.places.near(word)
        val ask = Places.whole(word) && (wide || near.isEmpty())
        inner.update { it.copy(found = Found(word, near, looking = ask, wide = ask)) }
        if (!ask) return
        looking = viewModelScope.launch {
            delay(450)
            try {
                val far = zephyr.places.far(word.trim())
                inner.update { s -> s.copy(found = s.found.copy(far = far.filter { f -> s.found.near.none { Places.distance(it, f.lat, f.lon) < 2 } }, looking = false)) }
            } catch (e: IOException) {
                inner.update { it.copy(found = it.found.copy(looking = false, offline = true)) }
            }
        }
    }

    private companion object { const val MOST = 20 }
}
