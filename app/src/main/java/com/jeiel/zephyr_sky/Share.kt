package com.jeiel.zephyr_sky

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.jeiel.zephyr_sky.data.Settings
import com.jeiel.zephyr_sky.scene.ScenePicture
import com.jeiel.zephyr_sky.scene.SceneState
import com.jeiel.zephyr_sky.ui.label
import com.jeiel.zephyr_sky.weather.Forecast
import com.jeiel.zephyr_sky.weather.Say
import java.io.File

/** 보고 있는 하늘을 그림 한 장으로 만들어 보낸다. */
object Share {
    fun intent(context: Context, f: Forecast, s: Settings, at: Long, now: Long): Intent? {
        val picture = ScenePicture.draw(context, SceneState.of(f, at, s.place.lat), s.place.scene, 1080, 1920) ?: return null
        val c = Canvas(picture)
        fun pen(size: Float, font: Int, alpha: Int = 255) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; this.alpha = alpha; textSize = size; typeface = ResourcesCompat.getFont(context, font); setShadowLayer(24f, 0f, 3f, 0x80132238.toInt()) }
        val m = f.at(at)
        c.drawText(s.place.name, 78f, 170f, pen(58f, R.font.sans_bold))
        c.drawText(Say.degree(m.temp, s.fahrenheit), 66f, 420f, pen(280f, R.font.digits_light))
        c.drawText(Say.headline(f, at, s.fahrenheit), 78f, 510f, pen(54f, R.font.sans_bold))
        c.drawText(label(at, now, f), 78f, 584f, pen(40f, R.font.sans_regular, 225))
        c.drawText("Zephyr Sky", 78f, 1850f, pen(34f, R.font.sans_bold, 215))
        val file = File(File(context.cacheDir, "share").apply { mkdirs() }, "sky.jpg")
        file.outputStream().use { picture.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        picture.recycle()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)
        val send = Intent(Intent.ACTION_SEND).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = android.content.ClipData.newRawUri("", uri)
        return Intent.createChooser(send, "이 하늘 보내기")
    }
}
