package com.jeiel.zephyr_sky.notify

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.jeiel.zephyr_sky.MainActivity
import com.jeiel.zephyr_sky.R
import com.jeiel.zephyr_sky.ZephyrApp
import com.jeiel.zephyr_sky.data.Settings
import com.jeiel.zephyr_sky.data.Weather
import com.jeiel.zephyr_sky.weather.Forecast
import com.jeiel.zephyr_sky.weather.Say
import com.jeiel.zephyr_sky.widget.SkyWidget
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class Note(val title: String, val body: String)

/** 알림의 글과 때. 글은 울리는 순간 예보를 다시 보고 짓는다. */
object Alerts {
    const val MORNING = 1
    const val EVENING = 2
    const val RAIN = 3
    private const val EVENING_AT = 20 * 60
    private const val CHANNEL = "weather"
    private const val WORK = "sky"
    private const val WINDOW = 10 * 60_000L
    private const val IDLE = 100

    fun prepare(app: ZephyrApp) {
        val manager = app.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "날씨 알림", NotificationManager.IMPORTANCE_DEFAULT).apply { description = "아침 날씨, 비나 눈이 오기 전, 내일 크게 달라질 때" })
            // 2.x에서 늘 떠 있던 현재 기온 알림을 치운다.
            manager.deleteNotificationChannel("current_temp")
        }
        manager.cancel(2001)
        sync(app)
    }

    /** 다음에 울릴 때(종류 → 시각). */
    fun plan(s: Settings, now: Long, zone: ZoneId = ZoneId.systemDefault()): Map<Int, Long> = buildMap {
        fun next(minute: Int): Long {
            val here = Instant.ofEpochMilli(now).atZone(zone)
            val t = here.toLocalDate().atTime(minute / 60, minute % 60).atZone(zone)
            return (if (t.toInstant().toEpochMilli() > now) t else t.plusDays(1)).toInstant().toEpochMilli()
        }
        if (s.morning) put(MORNING, next(s.morningAt))
        if (s.change) put(EVENING, next(EVENING_AT))
    }

    @Synchronized
    fun sync(app: ZephyrApp, now: Long = System.currentTimeMillis()) {
        val s = app.store.settings.value
        val plan = plan(s, now)
        val book = app.getSharedPreferences("alerts", Context.MODE_PRIVATE)
        for (code in listOf(MORNING, EVENING)) {
            val at = plan[code]
            val before = book.getLong("at$code", 0)
            // 막 지난 알람은 늦게 올 수 있으므로 한 시간은 그대로 둔다. 재부팅이나 강제 종료로 걸어 둔 것이 사라졌으면 새로 건다.
            if (at != null && before in (now - Forecast.HOUR)..now && waiting(app, code)) continue
            if (at == null) cancel(app, code) else schedule(app, code, at)
            book.edit { if (at == null) remove("at$code") else putLong("at$code", at) }
        }
        val work = WorkManager.getInstance(app)
        if (s.rain || SkyWidget.any(app)) work.enqueueUniquePeriodicWork(
            WORK, ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<SkyWork>(1, TimeUnit.HOURS, 20, TimeUnit.MINUTES).setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED)).build(),
        ) else work.cancelUniqueWork(WORK)
    }

    /** 알람 하나에 두 번 울린다. 먼저 온 것만 true. */
    @Synchronized
    fun take(context: Context, code: Int, now: Long): Boolean {
        val book = context.getSharedPreferences("alerts", Context.MODE_PRIVATE)
        val at = book.getLong("at$code", 0)
        if (at == 0L || at > now) return false
        book.edit { remove("at$code") }
        cancel(context, code)
        return true
    }

    private fun pending(context: Context, code: Int, idle: Boolean) = PendingIntent.getBroadcast(
        context, if (idle) code + IDLE else code, Intent(context, AlarmReceiver::class.java).putExtra("code", code), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun waiting(context: Context, code: Int) = PendingIntent.getBroadcast(context, code, Intent(context, AlarmReceiver::class.java), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE) != null

    private fun schedule(context: Context, code: Int, at: Long) {
        val manager = context.getSystemService(AlarmManager::class.java)
        // 정확한 알람 권한 없이 쓸 수 있는 가장 좁은 폭이 10분이다. 깊이 잠든 동안에는 이것이 미뤄지므로 잠든 동안 울리는 것을 하나 더 건다.
        manager.setWindow(AlarmManager.RTC_WAKEUP, at, WINDOW, pending(context, code, false))
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(context, code, true))
    }

    private fun cancel(context: Context, code: Int) = listOf(false, true).forEach { idle -> pending(context, code, idle).let { context.getSystemService(AlarmManager::class.java).cancel(it); it.cancel() } }

    fun morning(f: Forecast, s: Settings, now: Long): Note {
        val d = f.day(now)
        val go = f.date(now).atTime(s.go / 60, s.go % 60).atZone(f.zone).toInstant().toEpochMilli().coerceAtLeast(now)
        val fall = Say.fall(f, now)
        return Note("${s.place.name} ${Say.degree(d.low, s.fahrenheit)}에서 ${Say.degree(d.high, s.fahrenheit)}까지, ${d.kind.word}", listOfNotNull(fall, "나갈 때 ${Say.degree(f.at(go).temp, s.fahrenheit)}, ${Say.wear(f.at(go))}").joinToString("\n"))
    }

    /** 두 시간 안에 내리기 시작하면 그 글과 시작하는 때. */
    fun rain(f: Forecast, s: Settings, now: Long): Pair<Note, Long>? {
        val i = f.slot(now)
        if (f.hours[i].kind.falling) return null
        val h = f.hours.subList(i + 1, minOf(i + 3, f.hours.size)).firstOrNull { it.kind.falling && (it.chance >= 50 || it.rain + it.snow >= 0.5f) } ?: return null
        val thing = if (h.kind.white) "눈" else "비"
        return Note("${Say.time(h.at, now, f)}쯤 ${thing}${if (thing == "눈") "이" else "가"} 와요", "${s.place.name}, 확률 ${(h.chance / 10).toInt() * 10}%") to h.at
    }

    fun change(f: Forecast, s: Settings, now: Long): Note? {
        val today = f.day(now); val next = f.days.firstOrNull { it.date == today.date.plusDays(1) } ?: return null
        val cold = next.low - today.low; val warm = next.high - today.high
        val snow = f.hours.filter { f.date(it.at) == next.date }.sumOf { it.snow.toDouble() }
        val title = when {
            snow >= 3 -> "내일 눈이 ${snow.toInt()}cm쯤 와요"
            next.rain >= 30 -> "내일 비가 많이 와요"
            abs(cold) >= 6 -> "내일 아침은 오늘보다 ${Say.gap(cold, s.fahrenheit)}° ${if (cold < 0) "추워요" else "포근해요"}"
            abs(warm) >= 7 -> "내일 낮은 오늘보다 ${Say.gap(warm, s.fahrenheit)}° ${if (warm < 0) "낮아요" else "높아요"}"
            else -> return null
        }
        return Note(title, "${s.place.name} ${Say.degree(next.low, s.fahrenheit)}에서 ${Say.degree(next.high, s.fahrenheit)}까지, ${next.kind.word}")
    }

    @SuppressLint("MissingPermission")
    fun show(context: Context, code: Int, note: Note) {
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val built = NotificationCompat.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_stat_weather).setContentTitle(note.title).setContentText(note.body.substringBefore('\n'))
            .setStyle(NotificationCompat.BigTextStyle().bigText(note.body)).setContentIntent(open).setAutoCancel(true).build()
        val manager = NotificationManagerCompat.from(context)
        if (manager.areNotificationsEnabled()) manager.notify(code, built) else Log.i("Alerts", "알림이 꺼져 있어 $code 를 보이지 않음")
    }

    /** 되도록 새 예보로, 못 받으면 받아 둔 것으로. */
    suspend fun forecast(app: ZephyrApp): Forecast? {
        val place = app.store.settings.value.place
        val kept = app.weather.kept(place)
        if (kept != null && System.currentTimeMillis() - kept.got < Weather.FRESH) return kept
        return try { app.weather.fetch(place) } catch (e: IOException) { Log.i("Alerts", "새 예보 없이 알림을 지음: ${e.message}"); kept }
    }

    /** 비 알림을 한 번만 보낸다. 같은 비로 여섯 시간 안에 또 울리지 않는다. */
    fun checkRain(app: ZephyrApp, f: Forecast, now: Long) {
        val s = app.store.settings.value
        val hour = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).hour
        if (!s.rain || hour >= 23 || hour < 6) return
        val (note, at) = rain(f, s, now) ?: return
        val book = app.getSharedPreferences("alerts", Context.MODE_PRIVATE)
        if (now < book.getLong("rain", 0) + 6 * Forecast.HOUR) return
        book.edit { putLong("rain", at) }
        show(app, RAIN, note)
    }
}

/** 방송이 끝나기 전에 일을 마친다. */
internal fun BroadcastReceiver.withApp(context: Context, work: suspend (ZephyrApp) -> Unit) {
    val app = context.applicationContext as ZephyrApp
    val pending = goAsync()
    app.scope.launch {
        // 수신기에는 보여 줄 화면이 없다. 다음에 앱을 열면 다시 맞춘다.
        try { work(app) } catch (e: Exception) { Log.e("Alerts", "받은 일을 처리하지 못함", e) } finally { pending.finish() }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = withApp(context) { app ->
        val code = intent.getIntExtra("code", 0); val now = System.currentTimeMillis()
        if (Alerts.take(app, code, now)) {
            val s = app.store.settings.value
            // 방송은 짧게 끝내야 하므로 예보는 8초까지만 기다린다.
            val f = kotlinx.coroutines.withTimeoutOrNull(8_000) { Alerts.forecast(app) } ?: app.weather.kept(s.place)
            val note = f?.let { if (code == Alerts.MORNING && s.morning) Alerts.morning(it, s, now) else if (code == Alerts.EVENING && s.change) Alerts.change(it, s, now) else null }
            if (note != null) Alerts.show(app, code, note)
        }
        Alerts.sync(app)
    }
}

/** 재부팅·업데이트·시간대 변경으로 어긋난 알람을 다시 건다. */
class RestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED)) withApp(context) { Alerts.sync(it); SkyWidget.refresh(it) }
    }
}

/** 한 시간마다 예보를 새로 받아 위젯을 고치고 비 소식을 살핀다. */
class SkyWork(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as ZephyrApp
        val f = Alerts.forecast(app) ?: return Result.retry()
        Alerts.checkRain(app, f, System.currentTimeMillis())
        SkyWidget.draw(app)
        return Result.success()
    }
}
