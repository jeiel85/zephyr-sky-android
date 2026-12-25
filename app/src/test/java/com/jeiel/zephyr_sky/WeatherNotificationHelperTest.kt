package com.jeiel.zephyr_sky

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.jeiel.zephyr_sky.ui.weather.WeatherNotificationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WeatherNotificationHelperTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val notificationManager =
        app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun show(tempText: String = "21°C") = WeatherNotificationHelper.showCurrentTempNotification(
        context = app,
        cityName = "서울",
        tempText = tempText,
        conditionText = "맑음",
        observedAtMillis = 1779494400000L
    )

    @Test
    fun nothingIsPostedWithoutNotificationPermission() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertFalse(WeatherNotificationHelper.canPostNotifications(app))

        show()

        assertTrue(shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun currentTempNotificationSaysWhenItWasMeasuredAndReusesOneId() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertTrue(WeatherNotificationHelper.canPostNotifications(app))

        show("21°C")
        show("23°C")

        val notifications = shadowOf(notificationManager).allNotifications
        // 같은 알림을 갱신해야 한다 — 알림이 쌓이면 안 된다.
        assertEquals(1, notifications.size)
        val extras = notifications.single().extras
        assertEquals("서울 23°C · 맑음", extras.getCharSequence(Notification.EXTRA_TITLE).toString())
        val text = extras.getCharSequence(Notification.EXTRA_TEXT).toString()
        // 앱이 닫혀 있으면 갱신되지 않으므로, 언제 기준인지와 갱신 방법을 알림에 적는다.
        assertTrue(text, text.contains("기준"))
        assertTrue(text, text.contains("앱을 열면 갱신"))
        assertEquals(R.drawable.ic_stat_weather, notifications.single().smallIcon.resId)

        WeatherNotificationHelper.clearCurrentTempNotification(app)
        assertTrue(shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun titleOmitsConditionWhenItIsUnknown() {
        assertEquals("서울 21°C", WeatherNotificationHelper.currentTempTitle("서울", "21°C", ""))
    }

    @Test
    fun unusedWeatherAlertChannelFromOlderVersionsIsRemoved() {
        // 2.0.7까지는 실제 경보 기능 없이 "날씨 및 미세먼지 알림" 채널만 만들어 두었다.
        notificationManager.createNotificationChannel(
            NotificationChannel("weather_alerts", "날씨 및 미세먼지 알림", NotificationManager.IMPORTANCE_DEFAULT)
        )

        WeatherNotificationHelper.createNotificationChannels(app)

        assertNull(notificationManager.getNotificationChannel("weather_alerts"))
        assertNotNull(notificationManager.getNotificationChannel("current_temp"))
    }
}
