package com.jeiel.zephyr_sky.scene

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLSurfaceView
import android.os.SystemClock
import android.util.Log
import android.view.Choreographer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/** 화면에 깔리는 살아 있는 풍경. 보일 때만 그리고, 가만히 볼 때는 초당 30장, 만질 때는 60장까지 그린다. */
@SuppressLint("ViewConstructor")
class SceneSurface(context: Context, private val onFail: () -> Unit, private val onReady: () -> Unit) : GLSurfaceView(context), GLSurfaceView.Renderer, Choreographer.FrameCallback {
    @Volatile var target = SceneState()
    @Volatile var scene = "valley"
    @Volatile var veil = 0f
    @Volatile var tilt = 0f
    @Volatile var calm = false
    /** 시간을 돌리는 중이면 앞 장면을 끌지 않고 바로 따라간다. */
    @Volatile var turning = false
    /** 이번에 돌린 시간(시). 그만큼 구름을 흘린다. */
    @Volatile var turned = 0f

    private val prefs = context.getSharedPreferences("scene", Context.MODE_PRIVATE)
    private val renderer = SceneRenderer(context.assets)
    private var now: SceneState? = null
    private var last = 0L
    private var broken = false
    private var told = false
    private var slow = 0f
    private var counted = 0
    private var running = false
    private var made = false
    private var tick = 0L

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 0, 0, 0)
        preserveEGLContextOnPause = true
        renderer.quality = Quality.entries[prefs.getInt("quality", 0).coerceIn(0, Quality.entries.lastIndex)]
        setRenderer(this)
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    override fun onResume() { super.onResume(); last = 0; running = true; beat() }
    override fun onPause() { running = false; Choreographer.getInstance().removeFrameCallback(this); super.onPause() }
    fun close() { renderer.stop() }

    /** 그릴 판이 생긴 뒤에만 화면 갱신을 따라간다. */
    private fun beat() {
        if (!running || !made) return
        Choreographer.getInstance().removeFrameCallback(this); Choreographer.getInstance().postFrameCallback(this)
    }

    override fun doFrame(nanos: Long) {
        if (!running) return
        Choreographer.getInstance().postFrameCallback(this)
        // 90·120Hz 화면에서도 정한 빠르기를 넘기지 않는다. 멈춘 화면으로 두라고 한 기기에서는 넷에 한 장만 그린다.
        val gap = if (turning || veil > 0f && veil < 1f) 15_000_000L else if (calm) 120_000_000L else 31_000_000L
        if (nanos - tick >= gap) { tick = nanos; requestRender() }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        try { renderer.start(); post { made = true; beat() } } catch (e: IllegalStateException) { fail(e) }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        if (!broken) try { renderer.resize(width, height) } catch (e: IllegalStateException) { fail(e) }
    }

    override fun onDrawFrame(gl: GL10?) {
        if (broken) return
        val at = SystemClock.elapsedRealtimeNanos()
        val dt = if (last == 0L) 0.016f else (at - last) / 1e9f
        last = at
        val goal = target
        val from = now
        // 장소를 바꾸거나 새 예보가 오면 1초쯤에 걸쳐 옮겨 간다.
        val next = if (from == null) goal else from.toward(goal, if (turning) minOf(1f, dt * 14) else minOf(1f, dt * 2.6f))
        now = next
        val moved = turned; turned = 0f
        renderer.draw(next, scene, dt, rush = moved * 0.55f, veil = veil, tilt = tilt, calm = calm)
        if (!told && renderer.ready) { told = true; post(onReady) }
        watch(dt)
    }

    /** 초당 30장을 채우지 못하는 때가 이어지면 품을 한 단계 줄이고, 다음에도 그대로 쓴다. */
    private fun watch(dt: Float) {
        if (dt > 0.25f || turning || calm || !told) return
        slow += dt; counted++
        if (counted < 60) return
        val mean = slow / counted
        slow = 0f; counted = 0
        if (mean > 0.043f && renderer.quality != Quality.LEAN) {
            renderer.quality = Quality.entries[renderer.quality.ordinal + 1]
            prefs.edit().putInt("quality", renderer.quality.ordinal).apply()
            Log.i("Scene", "한 장에 ${(mean * 1000).toInt()}ms라 ${renderer.quality}로 줄임")
        }
    }

    private fun fail(e: Exception) {
        broken = true
        Log.e("Scene", "이 기기에서 풍경을 그리지 못함", e)
        post(onFail)
    }
}
