package com.jeiel.zephyr_sky

import android.Manifest
import android.app.TimePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.jeiel.zephyr_sky.scene.SceneState
import com.jeiel.zephyr_sky.scene.SceneSurface
import com.jeiel.zephyr_sky.ui.Dial
import com.jeiel.zephyr_sky.ui.HomeActions
import com.jeiel.zephyr_sky.ui.HomeScreen
import com.jeiel.zephyr_sky.ui.LicensePage
import com.jeiel.zephyr_sky.ui.PlacesPage
import com.jeiel.zephyr_sky.ui.SettingsActions
import com.jeiel.zephyr_sky.ui.SettingsPage
import com.jeiel.zephyr_sky.weather.Forecast
import com.jeiel.zephyr_sky.weather.Heaven
import com.jeiel.zephyr_sky.widget.SkyWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Page { HOME, PLACES, SETTINGS, LICENSE }

class MainActivity : ComponentActivity() {
    private val model: SkyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        setContent { MaterialTheme(darkColorScheme()) { Main(model, ::share) } }
    }

    private fun share(f: Forecast, at: Long) = lifecycleScope.launch {
        val send = withContext(Dispatchers.Default) { Share.intent(this@MainActivity, f, model.sky.value.settings, at, System.currentTimeMillis()) }
        if (send == null) Toast.makeText(this@MainActivity, "그림을 만들지 못했어요", Toast.LENGTH_SHORT).show() else startActivity(send)
    }.let { }
}

@Composable
private fun Main(model: SkyViewModel, onShare: (Forecast, Long) -> Unit) {
    val sky by model.sky.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    val dial = remember { Dial(System.currentTimeMillis()) }
    var veil by remember { mutableFloatStateOf(0f) }
    var note by remember { mutableStateOf<String?>(null) }
    LifecycleResumeEffect(Unit) { model.refresh(false); onPauseOrDispose { } }
    LaunchedEffect(Unit) { while (true) { dial.now = System.currentTimeMillis(); delay(20_000) } }

    val locate = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) model.here { problem -> note = problem; if (problem == null) page = Page.HOME } else note = "위치 권한이 없으면 지금 있는 곳을 알 수 없어요. 이름으로 찾아 주세요."
    }
    var waiting by remember { mutableStateOf<(() -> Unit)?>(null) }
    val allow = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { waiting?.invoke(); waiting = null }
    fun time(minute: Int, set: (Int) -> Unit) = TimePickerDialog(context, android.R.style.Theme_DeviceDefault_Dialog_Alert, { _, h, m -> set(h * 60 + m) }, minute / 60, minute % 60, false).show()

    Box(Modifier.fillMaxSize().background(Color(0xFF16263C))) {
        val cover by animateFloatAsState(if (page == Page.HOME) veil else 1f, tween(320), label = "물러남")
        Scenery(sky, dial, cover)
        HomeScreen(
            sky, dial,
            HomeActions(
                { note = null; model.others(); page = Page.PLACES }, { page = Page.SETTINGS }, { model.refresh(true) }, { sky.forecast?.let { onShare(it, dial.at) } }, { veil = it },
                { time(sky.settings.go) { t -> model.change { it.copy(go = t) } } }, { time(sky.settings.back) { t -> model.change { it.copy(back = t) } } },
            ),
            hidden = page != Page.HOME,
        )
        BackHandler(page != Page.HOME) { page = if (page == Page.LICENSE) Page.SETTINGS else Page.HOME }
        AnimatedVisibility(page == Page.PLACES, enter = fadeIn(), exit = fadeOut()) {
            PlacesPage(
                sky, dial.now, note, { model.look(it) }, { model.look(it, wide = true) }, { model.choose(it); page = Page.HOME },
                { if (model.canLocate) model.here { problem -> note = problem; if (problem == null) page = Page.HOME } else locate.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                model::remove, model::scenery, { model.look(""); page = Page.HOME },
            )
        }
        AnimatedVisibility(page == Page.SETTINGS, enter = fadeIn(), exit = fadeOut()) {
            val manager = AppWidgetManager.getInstance(context)
            val pin = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported
            val s = sky.settings
            SettingsPage(
                s, BuildConfig.VERSION_NAME, (s.morning || s.rain || s.change) && !NotificationManagerCompat.from(context).areNotificationsEnabled(),
                SettingsActions(
                    model::change,
                    { on, edit ->
                        // 알림을 켤 때만 권한을 묻는다. 거절해도 설정은 켜 두고 꺼져 있다고 알린다.
                        if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationManagerCompat.from(context).areNotificationsEnabled()) { waiting = { model.change(edit) }; allow.launch(Manifest.permission.POST_NOTIFICATIONS) } else model.change(edit)
                    },
                    ::time, if (pin) ({ if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) manager.requestPinAppWidget(ComponentName(context, SkyWidget::class.java), null, null) }) else null,
                    { open(context, "https://jeiel85.github.io/zephyr-sky-android/privacy-policy.html") }, { page = Page.LICENSE }, { page = Page.HOME },
                ),
            )
        }
        AnimatedVisibility(page == Page.LICENSE, enter = fadeIn(), exit = fadeOut()) { LicensePage(remember { context.assets.open("licenses/Pretendard-OFL.txt").bufferedReader().use { it.readText() } }) { page = Page.SETTINGS } }
    }
}

private fun open(context: Context, address: String) = try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(address))) } catch (_: ActivityNotFoundException) { Toast.makeText(context, address, Toast.LENGTH_LONG).show() }

/** 뒤에 깔린 풍경. 그리지 못하는 기기에서는 시간대에 맞는 하늘색만 깐다. */
@Composable
private fun Scenery(sky: Sky, dial: Dial, veil: Float) {
    var broken by remember { mutableStateOf(false) }
    val f = sky.forecast
    val at = dial.at
    val state = if (f != null) SceneState.of(f, at, sky.place.lat) else SceneState.waiting(at, sky.place.lat, sky.place.lon)
    if (broken) {
        val alt = state.alt
        val (top, low) = when { alt > 8 -> Color(0xFF2F78C4) to Color(0xFFB9DDF0); alt > -4 -> Color(0xFF3A4A86) to Color(0xFFF0A070); else -> Color(0xFF0A1530) to Color(0xFF2B3D6B) }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(top, low)))); return
    }
    val context = LocalContext.current
    val surface = remember { SceneSurface(context, { broken = true }, {}) }
    val seen = remember { longArrayOf(at) }
    SideEffect {
        surface.turned += (at - seen[0]).toFloat() / Forecast.HOUR; seen[0] = at
        surface.target = state; surface.scene = sky.place.scene; surface.turning = dial.turning; surface.veil = veil
    }
    LifecycleResumeEffect(surface) {
        surface.calm = android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        surface.onResume(); onPauseOrDispose { surface.onPause() }
    }
    DisposableEffect(surface) { onDispose { surface.close() } }
    if (sky.settings.parallax) Tilt { surface.tilt = it } else SideEffect { surface.tilt = 0f }
    AndroidView({ surface }, Modifier.fillMaxSize())
}

/** 휴대폰을 좌우로 기울인 정도(-1~1). 손떨림은 천천히 따라가며 지운다. */
@Composable
private fun Tilt(onTilt: (Float) -> Unit) {
    val context = LocalContext.current
    LifecycleResumeEffect(Unit) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = manager.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var now = 0f
        val ear = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) { now += ((e.values[0] / 5f).coerceIn(-1f, 1f) - now) * 0.08f; onTilt(-now) }
            override fun onAccuracyChanged(s: Sensor, a: Int) {}
        }
        if (sensor != null) manager.registerListener(ear, sensor, SensorManager.SENSOR_DELAY_GAME)
        onPauseOrDispose { manager.unregisterListener(ear) }
    }
}
