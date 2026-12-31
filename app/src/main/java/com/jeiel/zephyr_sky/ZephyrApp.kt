package com.jeiel.zephyr_sky

import android.app.Application
import androidx.work.Configuration
import com.jeiel.zephyr_sky.data.Places
import com.jeiel.zephyr_sky.data.Store
import com.jeiel.zephyr_sky.data.Weather
import com.jeiel.zephyr_sky.data.Whereabouts
import com.jeiel.zephyr_sky.notify.Alerts
import com.jeiel.zephyr_sky.widget.SkyWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File

/** 앱 어디서나 함께 쓰는 것들. */
class ZephyrApp : Application(), Configuration.Provider {
    // 뒤에서 도는 일은 쓸 때 준비한다. 앱을 여는 길을 막지 않는다.
    override val workManagerConfiguration get() = Configuration.Builder().build()

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val places by lazy { Places(this) }
    val store by lazy { Store(this) { places.all } }
    val weather by lazy { Weather(File(filesDir, "forecast")) }
    val whereabouts by lazy { Whereabouts(this) }

    override fun onCreate() {
        super.onCreate()
        scope.launch { Alerts.prepare(this@ZephyrApp) }
        // 보는 곳이나 풍경, 단위를 바꾸면 위젯도 따라간다.
        scope.launch { store.settings.map { it.place to it.fahrenheit }.distinctUntilChanged().drop(1).collect { SkyWidget.refresh(this@ZephyrApp) } }
    }
}
