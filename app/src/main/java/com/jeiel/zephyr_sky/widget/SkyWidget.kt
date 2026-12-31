package com.jeiel.zephyr_sky.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import com.jeiel.zephyr_sky.MainActivity
import com.jeiel.zephyr_sky.R
import com.jeiel.zephyr_sky.ZephyrApp
import com.jeiel.zephyr_sky.notify.Alerts
import com.jeiel.zephyr_sky.notify.withApp
import com.jeiel.zephyr_sky.scene.ScenePicture
import com.jeiel.zephyr_sky.scene.SceneState
import com.jeiel.zephyr_sky.weather.Say
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 홈 화면의 작은 하늘. 앱과 같은 풍경을 그 시각의 날씨로 한 장 그려 놓는다. */
class SkyWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = withApp(context) { Alerts.sync(it); if (it.weather.kept(it.store.settings.value.place) == null) Alerts.forecast(it); draw(it) }
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = withApp(context) { draw(it) }
    override fun onDisabled(context: Context) = Alerts.sync(context.applicationContext as ZephyrApp)

    companion object {
        private val turn = Mutex()

        private fun ids(context: Context): IntArray = AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, SkyWidget::class.java))
        fun any(context: Context) = ids(context).isNotEmpty()

        fun refresh(app: ZephyrApp) { if (any(app)) app.scope.launch { draw(app) } }

        suspend fun draw(app: ZephyrApp) = turn.withLock {
            val manager = AppWidgetManager.getInstance(app)
            val s = app.store.settings.value
            val now = System.currentTimeMillis()
            val f = app.weather.kept(s.place)
            for (id in ids(app)) {
                val o = manager.getAppWidgetOptions(id); val dp = app.resources.displayMetrics.density
                val wide = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250).coerceIn(110, 480); val tall = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 120).coerceIn(56, 420)
                val scale = minOf(dp, 900f / maxOf(wide, tall))
                val views = RemoteViews(app.packageName, R.layout.sky_widget)
                views.setTextViewText(R.id.place, s.place.name)
                if (f == null) { views.setTextViewText(R.id.temp, "–"); views.setTextViewText(R.id.word, "앱을 열면 날씨를 받아요") } else {
                    val m = f.at(now); val d = f.day(now)
                    views.setTextViewText(R.id.temp, Say.degree(m.temp, s.fahrenheit))
                    views.setTextViewText(R.id.word, if (wide < 200) m.kind.word else Say.headline(f, now, s.fahrenheit))
                    views.setTextViewText(R.id.range, "${Say.degree(d.low, s.fahrenheit)} / ${Say.degree(d.high, s.fahrenheit)}")
                    ScenePicture.draw(app, SceneState.of(f, now, s.place.lat), s.place.scene, (wide * scale).toInt(), (tall * scale).toInt())?.let { views.setImageViewBitmap(R.id.picture, round(it, 22 * scale)) }
                }
                // 하늘이 있는 위쪽에 글을 둔다. 낮은 위젯에서는 가운데에 두고 덜 중요한 것부터 뺀다.
                val roomy = tall >= 112
                views.setInt(R.id.words, "setGravity", if (roomy) Gravity.TOP else Gravity.CENTER_VERTICAL)
                views.setTextViewTextSize(R.id.temp, TypedValue.COMPLEX_UNIT_SP, if (tall >= 150 && wide >= 220) 56f else if (roomy) 44f else 34f)
                views.setViewVisibility(R.id.place, if (tall < 72) View.GONE else View.VISIBLE)
                views.setViewVisibility(R.id.range, if (f == null || !roomy) View.GONE else View.VISIBLE)
                views.setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(app, 1, Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                manager.updateAppWidget(id, views)
            }
        }

        private fun round(b: Bitmap, r: Float): Bitmap = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888).also { out ->
            Canvas(out).drawRoundRect(0f, 0f, b.width.toFloat(), b.height.toFloat(), r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) })
            b.recycle()
        }
    }
}
