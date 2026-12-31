package com.jeiel.zephyr_sky

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.jeiel.zephyr_sky.data.Place
import com.jeiel.zephyr_sky.data.Whereabouts
import com.jeiel.zephyr_sky.widget.SkyWidget
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class WhereaboutsTest {
    private val app get() = ApplicationProvider.getApplicationContext<ZephyrApp>()
    private val manager get() = shadowOf(app.getSystemService(Context.LOCATION_SERVICE) as LocationManager)

    private fun stand(lat: Double, lon: Double) {
        manager.setLocationEnabled(true); manager.setProviderEnabled(LocationManager.NETWORK_PROVIDER, true)
        manager.setLastKnownLocation(LocationManager.NETWORK_PROVIDER, Location(LocationManager.NETWORK_PROVIDER).apply { latitude = lat; longitude = lon; time = System.currentTimeMillis() })
    }

    @Test fun `권한이 없으면 위치를 묻지 않는다`() = runBlocking { stand(35.1, 129.0); assertNull(Whereabouts(app).find()) }

    @Test fun `권한이 있으면 방금 자리를 쓴다`() = runBlocking {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION); stand(35.163, 129.164)
        val at = Whereabouts(app).find(); assertNotNull(at); assertEquals(35.163, at!!.latitude, 1e-6)
        val place = app.places.here(at.latitude, at.longitude)
        assertTrue(place.here); assertTrue(place.name, place.name.isNotBlank()); assertEquals("coast", place.scene)
    }

    @Test fun `기기의 위치가 꺼져 있으면 없다고 한다`() = runBlocking {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION); stand(35.1, 129.0); manager.setLocationEnabled(false)
        assertNull(Whereabouts(app).find())
    }

    @Test fun `바다 한가운데서는 이름을 지어내지 않는다`() = runBlocking { app.places.here(20.0, 160.0).let { assertEquals("지금 있는 곳", it.name); assertEquals("valley", it.scene) } }

    @Test fun `보는 곳을 바꾸면 위젯도 바뀐다`() {
        val widgets = shadowOf(AppWidgetManager.getInstance(app))
        val id = widgets.createWidget(SkyWidget::class.java, R.layout.sky_widget)
        assertEquals(1, AppWidgetManager.getInstance(app).getAppWidgetIds(ComponentName(app, SkyWidget::class.java)).size)
        fun name() = widgets.getViewFor(id).findViewById<TextView>(R.id.place).text.toString()
        fun wait(word: String) { val end = System.currentTimeMillis() + 5_000; while (name() != word && System.currentTimeMillis() < end) { Thread.sleep(20); shadowOf(android.os.Looper.getMainLooper()).idle() } }
        val jeju = Place("제주시", "제주특별자치도", 33.499, 126.531, "coast")
        wait("서울"); assertEquals("서울", name())
        app.store.change { it.copy(places = it.places + jeju, current = jeju.id) }
        wait("제주시"); assertEquals("제주시", name())
    }
}
