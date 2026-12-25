package com.jeiel.zephyr_sky.ui.weather

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.jeiel.zephyr_sky.MainActivity
import com.jeiel.zephyr_sky.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 현재 기온 알림. 앱이 날씨를 받아 왔을 때의 기온을 알림창에 고정해 둔다.
 * 백그라운드 작업이 없으므로 앱이 닫혀 있는 동안에는 갱신되지 않는다 — 그래서 알림에
 * 기준 시각을 함께 적는다.
 */
object WeatherNotificationHelper {
    private const val TAG = "WeatherNotification"
    private const val CURRENT_TEMP_CHANNEL_ID = "current_temp"
    private const val CURRENT_TEMP_NOTIFICATION_ID = 2001

    /** 2.0.7까지 있던 "날씨 및 미세먼지 알림" 채널. 실제 경보 기능이 없어 채널도 지운다. */
    private const val LEGACY_WEATHER_ALERT_CHANNEL_ID = "weather_alerts"

    /** 알림 권한(Android 13 이상)이 있고 기기 설정에서 앱 알림이 꺼져 있지 않은지. */
    fun canPostNotifications(context: Context): Boolean {
        val permissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return permissionGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CURRENT_TEMP_CHANNEL_ID,
            "현재 기온",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "앱에서 마지막으로 확인한 현재 기온을 알림창에 고정해 둡니다."
            setShowBadge(false)
        }
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
        notificationManager.deleteNotificationChannel(LEGACY_WEATHER_ALERT_CHANNEL_ID)
    }

    fun showCurrentTempNotification(
        context: Context,
        cityName: String,
        tempText: String,
        conditionText: String,
        observedAtMillis: Long
    ) {
        if (!canPostNotifications(context)) return
        createNotificationChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CURRENT_TEMP_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_weather)
            .setContentTitle(currentTempTitle(cityName, tempText, conditionText))
            .setContentText(currentTempText(observedAtMillis))
            .setWhen(observedAtMillis)
            .setShowWhen(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setContentIntent(pendingIntent)

        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.notify(CURRENT_TEMP_NOTIFICATION_ID, builder.build())
        } catch (e: SecurityException) {
            Log.w(TAG, "현재 기온 알림을 표시하지 못했습니다.", e)
        }
    }

    fun clearCurrentTempNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(CURRENT_TEMP_NOTIFICATION_ID)
    }

    internal fun currentTempTitle(cityName: String, tempText: String, conditionText: String): String =
        listOf("$cityName $tempText", conditionText).filter { it.isNotBlank() }.joinToString(" · ")

    /** 기준 시각은 알림을 보는 사람의 시계(기기 시간대)로 적는다. */
    internal fun currentTempText(observedAtMillis: Long): String {
        val time = SimpleDateFormat("M월 d일 HH:mm", Locale.KOREA).format(Date(observedAtMillis))
        return "$time 기준 · 앱을 열면 갱신됩니다"
    }
}
