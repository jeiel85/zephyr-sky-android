package com.jeiel.zephyr_sky.scene

import android.content.Context
import android.graphics.Bitmap
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES30
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** 화면 없이 풍경 한 장을 그린다. 위젯과 공유 그림이 쓴다. 그리지 못하는 기기에서는 null. */
object ScenePicture {
    @Synchronized
    fun draw(context: Context, state: SceneState, scene: String, width: Int, height: Int): Bitmap? {
        val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val version = IntArray(2)
        if (display == EGL14.EGL_NO_DISPLAY || !EGL14.eglInitialize(display, version, 0, version, 1)) return null
        val configs = arrayOfNulls<EGLConfig>(1)
        val count = IntArray(1)
        val wish = intArrayOf(EGL14.EGL_RENDERABLE_TYPE, 0x40, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT, EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_NONE)
        if (!EGL14.eglChooseConfig(display, wish, 0, configs, 0, 1, count, 0) || count[0] == 0) return null
        val egl = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0)
        val surface = EGL14.eglCreatePbufferSurface(display, configs[0], intArrayOf(EGL14.EGL_WIDTH, width, EGL14.EGL_HEIGHT, height, EGL14.EGL_NONE), 0)
        return try {
            check(EGL14.eglMakeCurrent(display, surface, surface, egl)) { "문맥을 붙이지 못함" }
            val renderer = SceneRenderer(context.assets, still = true)
            renderer.start(); renderer.resize(width, height)
            renderer.draw(state, scene, 0.05f, calm = true, quiet = 0.9f)
            val pixels = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
            GLES30.glReadPixels(0, 0, width, height, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, pixels)
            val raw = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { copyPixelsFromBuffer(pixels) }
            Bitmap.createBitmap(raw, 0, 0, width, height, android.graphics.Matrix().apply { setScale(1f, -1f) }, false).also { if (it !== raw) raw.recycle() }
        } catch (e: IllegalStateException) {
            Log.e("Scene", "풍경 한 장을 그리지 못함", e); null
        } finally {
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(display, surface); EGL14.eglDestroyContext(display, egl)
        }
    }
}
