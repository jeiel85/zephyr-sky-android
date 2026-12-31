package com.jeiel.zephyr_sky

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.jeiel.zephyr_sky.Samples.at
import com.jeiel.zephyr_sky.Samples.forecast
import com.jeiel.zephyr_sky.Samples.json
import com.jeiel.zephyr_sky.data.Settings
import com.jeiel.zephyr_sky.notify.Alerts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AlertsTest {
    private val app get() = ApplicationProvider.getApplicationContext<ZephyrApp>()
    private val s = Settings()

    @Test fun `처음에는 아무 알림도 걸지 않는다`() {
        assertEquals(emptyMap<Int, Long>(), Alerts.plan(s, at(0, 9), Samples.SEOUL))
        assertEquals(0, shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms.size)
    }

    @Test fun `지난 시각이면 내일로 건다`() {
        val on = s.copy(morning = true, change = true)
        assertEquals(mapOf(Alerts.MORNING to at(1, 7), Alerts.EVENING to at(0, 20)), Alerts.plan(on, at(0, 9), Samples.SEOUL))
        assertEquals(at(0, 7), Alerts.plan(on, at(0, 6, 59), Samples.SEOUL)[Alerts.MORNING])
    }

    @Test fun `켜면 두 겹으로 걸고 한 번만 울린다`() {
        val now = System.currentTimeMillis()
        app.store.change { it.copy(morning = true) }; Alerts.sync(app, now)
        val manager = shadowOf(app.getSystemService(AlarmManager::class.java))
        assertEquals(2, manager.scheduledAlarms.size)
        val at = app.getSharedPreferences("alerts", Context.MODE_PRIVATE).getLong("at1", 0)
        assertTrue(!Alerts.take(app, Alerts.MORNING, at - 1))
        assertTrue(Alerts.take(app, Alerts.MORNING, at)); assertTrue(!Alerts.take(app, Alerts.MORNING, at + 60_000))
        app.store.change { it.copy(morning = false) }; Alerts.sync(app, now)
        assertEquals(0, manager.scheduledAlarms.size)
    }

    @Test fun `꺼 둔 사이 지난 알람 때문에 다음 알람을 놓치지 않는다`() {
        val alarms = app.getSystemService(AlarmManager::class.java); val now = System.currentTimeMillis()
        app.store.change { it.copy(morning = true) }; Alerts.sync(app, now)
        val at = app.getSharedPreferences("alerts", Context.MODE_PRIVATE).getLong("at1", 0); val late = at + 30 * 60_000
        Alerts.sync(app, late); assertEquals("늦게 올 수 있으면 기다린다", at, shadowOf(alarms).scheduledAlarms.minOf { it.triggerAtMs })
        // 재부팅하면 걸어 둔 알람도, 그 표도 사라진다.
        shadowOf(alarms).scheduledAlarms.toList().forEach { a -> val p = shadowOf(a.operation).let { a.operation!! }; alarms.cancel(p); p.cancel() }
        Alerts.sync(app, late)
        assertEquals(2, shadowOf(alarms).scheduledAlarms.size); assertTrue(shadowOf(alarms).scheduledAlarms.all { it.triggerAtMs > late })
    }

    @Test fun `아침 글에는 비와 옷차림이 든다`() {
        val n = Alerts.morning(forecast(json(temp = { 8.0 + (it.mod(24)) / 4.0 }, rain = mapOf(16 to 2.0))), s, at(0, 7))
        assertEquals("서울 8°에서 14°까지, 비", n.title)
        assertEquals("오후 4시쯤부터 비가 와요\n나갈 때 10°, 코트", n.body)
    }

    @Test fun `비 소식은 두 시간 안일 때만`() {
        val f = forecast(json(rain = mapOf(16 to 2.0, 17 to 1.0)))
        assertNull(Alerts.rain(f, s, at(0, 13, 30)))
        assertEquals("오후 4시쯤 비가 와요", Alerts.rain(f, s, at(0, 14, 30))!!.first.title)
        assertNull("이미 오는 중", Alerts.rain(f, s, at(0, 16, 30)))
        assertEquals("오후 4시쯤 눈이 와요", Alerts.rain(forecast(json(snow = mapOf(16 to 2.0))), s, at(0, 15))!!.first.title)
    }

    @Test fun `내일이 오늘과 비슷하면 조용하다`() {
        assertNull(Alerts.change(forecast(), s, at(0, 20)))
        assertEquals("내일 아침은 오늘보다 9° 추워요", Alerts.change(forecast(json(temp = { if (it >= 24) 6.0 else 15.0 })), s, at(0, 20))!!.title)
        assertEquals("내일 비가 많이 와요", Alerts.change(forecast(json(rain = (24..40).associateWith { 3.0 })), s, at(0, 20))!!.title)
        assertNotNull(Alerts.change(forecast(json(snow = (24..30).associateWith { 1.0 })), s, at(0, 20)))
    }

    @Test fun `2점대에서 늘 떠 있던 기온 알림을 치운다`() {
        val manager = app.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(android.app.NotificationChannel("current_temp", "옛것", NotificationManager.IMPORTANCE_LOW))
        Alerts.prepare(app)
        assertNull(manager.getNotificationChannel("current_temp"))
        assertEquals(0, shadowOf(manager).size())
    }
}
