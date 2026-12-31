package com.jeiel.zephyr_sky.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.opengl.GLES30.*
import android.opengl.GLUtils
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import kotlin.math.roundToInt
import kotlin.random.Random

/** 그리는 품. 기기가 버거워하면 한 단계씩 내린다. */
enum class Quality(val scale: Float, val steps: Int, val every: Int) {
    FINE(1f, 26, 1), GOOD(0.85f, 22, 2), LIGHT(0.7f, 16, 2), LEAN(0.55f, 12, 3)
}

/**
 * 하늘·풍경·비를 그린다. OpenGL ES 3.0이 붙은 스레드라면 어디서나 쓸 수 있어 앱 화면과 위젯이 함께 쓴다.
 * 순서: 하늘과 구름(작게, 여러 장면에 나눠) → 풍경(화면 크기) → 흐림과 유리 빗방울.
 */
class SceneRenderer(private val assets: AssetManager, private val still: Boolean = false) {
    private class Program(val id: Int) {
        private val at = HashMap<String, Int>()
        fun loc(name: String) = at.getOrPut(name) { glGetUniformLocation(id, name) }
        fun set(name: String, v: Float) = glUniform1f(loc(name), v)
        fun set(name: String, v: Int) = glUniform1i(loc(name), v)
        fun set(name: String, a: Float, b: Float) = glUniform2f(loc(name), a, b)
        fun set4(name: String, v: FloatArray) = glUniform4fv(loc(name), v.size / 4, v, 0)
    }

    private class Target(val tex: Int, val fbo: Int, val w: Int, val h: Int)
    private class Decoded(val scene: String, val slot: String, val image: Bitmap)

    private val specs = SceneSpec.load(assets)
    private lateinit var sky: Program
    private lateinit var scene: Program
    private lateinit var final: Program
    private var quad = 0
    private var noise = 0
    private var empty = 0
    private var packed = false
    private var a: Target? = null
    private var b: Target? = null
    private var image: Target? = null
    private var width = 0
    private var height = 0
    private var frame = 0
    private var fresh = 0

    private val loader = if (still) null else Executors.newSingleThreadExecutor()
    private val arrived = ConcurrentLinkedQueue<Decoded>()
    private val art = HashMap<String, Int>()
    private var shownScene = ""
    private var asked = 0
    private var extra = emptySet<String>()
    private var show = 0f
    private var horizon = 0.4f

    var quality = Quality.FINE
        set(value) { if (field != value) { field = value; if (width > 0) resize(width, height) } }

    /** 풍경이 다 드러났는지. */
    val ready get() = show > 0.99f

    private var time = 0f
    private var drift = 0f
    private var flash = 0f
    private var nextFlash = 5f
    private var flashAt = -1f
    private var nextMeteor = 9f
    private var meteorAt = -1f
    private val meteor = FloatArray(4)

    /** 문맥이 새로 생길 때마다 부른다. 셰이더가 안 되는 기기에서는 예외를 낸다. */
    fun start() {
        art.clear(); arrived.clear(); shownScene = ""; show = 0f; a = null; b = null; image = null; width = 0; frame = 0; fresh = 0
        val extensions = glGetString(GL_EXTENSIONS).orEmpty()
        val major = IntArray(1).also { glGetIntegerv(GL_MAJOR_VERSION, it, 0) }[0]
        val minor = IntArray(1).also { glGetIntegerv(GL_MINOR_VERSION, it, 0) }[0]
        packed = !(major > 3 || major == 3 && minor >= 2 || "EXT_color_buffer_half_float" in extensions || "EXT_color_buffer_float" in extensions)
        sky = program("sky.frag"); scene = program("scene.frag"); final = program("final.frag")
        val ids = IntArray(1)
        glGenBuffers(1, ids, 0); quad = ids[0]
        val corners = ByteBuffer.allocateDirect(24).order(ByteOrder.nativeOrder()).asFloatBuffer().put(floatArrayOf(-1f, -1f, 3f, -1f, -1f, 3f)).apply { position(0) }
        glBindBuffer(GL_ARRAY_BUFFER, quad); glBufferData(GL_ARRAY_BUFFER, 24, corners, GL_STATIC_DRAW)
        glDisable(GL_BLEND); glDisable(GL_DEPTH_TEST)
        noise = texture(assets.open("scene/noise.png").use { BitmapFactory.decodeStream(it, null, plain()) } ?: error("잡음 그림이 없음"), true)
        empty = texture(Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888), false)
    }

    fun resize(w: Int, h: Int) {
        width = w; height = h
        listOfNotNull(a, b, image).forEach { glDeleteTextures(1, intArrayOf(it.tex), 0); glDeleteFramebuffers(1, intArrayOf(it.fbo), 0) }
        // 넓은 화면이라도 이만큼이면 그림의 결이 다 산다.
        val fit = minOf(1f, 1440f / minOf(w, h)) * quality.scale
        val iw = (w * fit).roundToInt().coerceAtLeast(2); val ih = (h * fit).roundToInt().coerceAtLeast(2)
        val s = (if (still) 0.5f else 0.25f) * minOf(1f, 1200f / minOf(w, h)) * (if (quality == Quality.LEAN) 0.75f else 1f)
        val sw = (w * s).roundToInt().coerceAtLeast(2); val sh = (h * s).roundToInt().coerceAtLeast(2)
        a = target(sw, sh, !packed); b = target(sw, sh, !packed); image = target(iw, ih, false)
        fresh = 0
    }

    /**
     * 한 장면을 그린다. [rush]는 시간을 돌리는 빠르기로, 그만큼 구름이 빨리 흐른다.
     * [veil]은 자세히 보기를 올린 정도, [tilt]는 기울임(-1~1), [calm]이면 번쩍임과 별똥별을 뺀다.
     */
    fun draw(state: SceneState, name: String, dt: Float, rush: Float = 0f, veil: Float = 0f, tilt: Float = 0f, calm: Boolean = false, quiet: Float = 0.6f, output: Int = 0) {
        val step = dt.coerceIn(0f, 0.1f)
        time = (time + step) % 7200f
        drift += step * (0.25f + state.wind * 1.4f) + rush
        if (drift > 9000f) drift -= 9000f
        change(name, state, step)
        val spec = specs.getValue(shownScene.ifEmpty { name })
        val framing = Framing(spec, width, height)
        horizon = if (frame == 0) framing.horizon else horizon + (framing.horizon - horizon) * minOf(1f, step * 4)
        sparks(state, step, calm)
        glBindBuffer(GL_ARRAY_BUFFER, quad); glEnableVertexAttribArray(0); glVertexAttribPointer(0, 2, GL_FLOAT, false, 0, 0)

        val orbs = Orbs(state, horizon)

        fun common(p: Program, w: Int, h: Int) {
            glUseProgram(p.id)
            p.set("uRes", w.toFloat(), h.toFloat()); p.set("uTime", time); p.set("uDrift", drift); p.set("uHorizon", horizon)
            p.set("uSunAt", orbs.sunX, orbs.sunY); p.set("uMoonAt", orbs.moonX, orbs.moonY); p.set("uAlt", state.alt); p.set("uMoon", state.phase); p.set("uMoonUp", orbs.moonUp)
            p.set("uCloud", state.cloud); p.set("uStorm", state.storm); p.set("uRain", state.rain); p.set("uSnow", state.snow); p.set("uFog", state.fog)
            p.set("uDust", state.dust); p.set("uWind", state.wind); p.set("uFlash", flash); p.set("uWhite", if ("snow" in art) state.white else 0f); p.set("uLeaf", if (state.leaf > 1f && "bare" !in art) 1f else state.leaf)
        }

        if (frame % quality.every == 0 || fresh < 8) repeat(if (still) 24 else 1) {
            val to = b!!; val from = a!!
            common(sky, to.w, to.h)
            sky.set("uSteps", if (still) 32 else quality.steps); sky.set("uFrame", frame + fresh)
            // 처음에는 고르게 모으고, 시간을 돌릴 때는 앞 장면을 빨리 잊는다.
            sky.set("uBlend", minOf(fresh / (fresh + 1f), if (still) 1f else if (rush > 0.002f) 0.62f else 0.90f))
            bind(sky, "uNoise" to noise, "uPrev" to from.tex)
            glBindFramebuffer(GL_FRAMEBUFFER, to.fbo); glViewport(0, 0, to.w, to.h); glDrawArrays(GL_TRIANGLES, 0, 3)
            a = to; b = from; fresh++
        }
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, a!!.tex); glGenerateMipmap(GL_TEXTURE_2D)

        val canvas = image!!
        common(scene, canvas.w, canvas.h)
        scene.set4("uFit", framing.fit); scene.set4("uFarFit", framing.farFit); scene.set("uWater", spec.water); scene.set("uTilt", tilt)
        scene.set("uBow", state.bow); scene.set("uQuiet", quiet); scene.set("uShow", show); scene.set4("uPine", spec.pines); scene.set4("uMeteor", meteor)
        bind(
            scene, "uNoise" to noise, "uSky" to a!!.tex, "uPlate" to of("plate"), "uBarePlate" to of("bare"), "uSnowPlate" to of("snow"), "uLights" to of("light"),
            "uDepth" to of("depth"), "uFar" to of("far"),
        )
        glBindFramebuffer(GL_FRAMEBUFFER, canvas.fbo); glViewport(0, 0, canvas.w, canvas.h); glDrawArrays(GL_TRIANGLES, 0, 3)

        val wet = smooth(0.42f, 0.95f, state.rain) * 0.85f
        common(final, canvas.w, canvas.h)
        final.set("uVeil", veil); final.set("uWet", wet)
        bind(final, "uImage" to canvas.tex)
        if (wet > 0 || veil > 0) glGenerateMipmap(GL_TEXTURE_2D)
        glBindFramebuffer(GL_FRAMEBUFFER, output); glViewport(0, 0, width, height); glDrawArrays(GL_TRIANGLES, 0, 3)
        frame++
    }

    /** 풍경을 바꿀 때는 지금 것을 안개 속으로 보내고, 새 그림이 다 오면 드러낸다. */
    private fun change(name: String, state: SceneState, step: Float) {
        if (name != shownScene) {
            show = (show - step * 2.2f).coerceAtLeast(0f)
            if (show <= 0f) {
                art.values.toSet().minus(empty).let { if (it.isNotEmpty()) glDeleteTextures(it.size, it.toIntArray(), 0) }
                art.clear(); arrived.clear(); shownScene = name
                val spec = specs.getValue(name)
                // 철에 맞는 그림만 읽는다. 겨울 그림과 눈 그림은 쓸 때가 되면 따로 부른다.
                val files = listOf("plate" to name, "far" to spec.far, "depth" to "${name}_depth", "light" to "${name}_light").filter { it.second != null } + season(name, state)
                asked = files.size; extra = season(name, state).map { it.first }.toSet()
                // 위젯은 한 장만 그리므로 그 자리에서 읽는다.
                load(name, files)
            }
        } else season(name, state).filter { it.first !in extra }.let { if (it.isNotEmpty()) { extra = extra + it.map { s -> s.first }; load(name, it) } }
        // 한 장면에 한 장씩만 올려 움직임이 끊기지 않게 한다.
        do {
            val next = arrived.poll() ?: break
            if (next.scene == shownScene) art[next.slot] = texture(next.image, false)
            next.image.recycle()
        } while (still)
        val whole = art.size >= asked
        if (name == shownScene && whole) show = if (still) 1f else minOf(1f, show + step * 1.1f)
    }

    private fun season(name: String, s: SceneState) = buildList { if (s.leaf > 1f) add("bare" to "${name}_bare"); if (s.white > 0f) add("snow" to "${name}_snow") }

    private fun load(scene: String, files: List<Pair<String, String?>>) {
        val work = Runnable { files.forEach { (slot, file) -> arrived.add(Decoded(scene, slot, decode(file!!))) } }
        if (loader == null) work.run() else loader.execute(work)
    }

    private fun of(slot: String) = art[slot] ?: empty

    private fun sparks(state: SceneState, step: Float, calm: Boolean) {
        if (still || calm) { flash = 0f; meteor[3] = 0f; return }
        if (state.storm > 0.6f) {
            nextFlash -= step
            if (nextFlash <= 0) { flashAt = 0f; nextFlash = 5f + Random.nextFloat() * 11f }
        }
        if (flashAt >= 0) {
            flashAt += step
            // 한 번 번쩍하고 여리게 한 번 더. 눈이 아프지 않게 밝기를 낮춰 둔다.
            flash = 0.55f * kotlin.math.exp(-flashAt * 9f) + 0.35f * kotlin.math.exp(-(flashAt - 0.22f).coerceAtLeast(0f) * 6f) * smooth(0.18f, 0.24f, flashAt)
            if (flashAt > 1.4f) { flashAt = -1f; flash = 0f }
        }
        if (state.alt < -12 && state.cloud < 0.5f) {
            nextMeteor -= step
            if (nextMeteor <= 0) { meteorAt = 0f; nextMeteor = 14f + Random.nextFloat() * 26f; meteor[0] = 0.45f + Random.nextFloat() * 0.5f; meteor[1] = 0.74f + Random.nextFloat() * 0.2f }
        }
        if (meteorAt >= 0) {
            meteorAt += step * 1.7f
            meteor[2] = meteorAt; meteor[3] = smooth(0f, 0.15f, meteorAt) * smooth(1f, 0.6f, meteorAt)
            if (meteorAt >= 1) { meteorAt = -1f; meteor[3] = 0f }
        }
    }

    fun stop() { loader?.shutdownNow() }

    private fun bind(p: Program, vararg list: Pair<String, Int>) = list.forEachIndexed { i, (name, tex) ->
        glActiveTexture(GL_TEXTURE0 + i); glBindTexture(GL_TEXTURE_2D, tex); p.set(name, i)
    }

    private fun plain() = BitmapFactory.Options().apply { inScaled = false; inPreferredConfig = Bitmap.Config.ARGB_8888 }

    /** 그림은 아래가 0이 되게 뒤집어 올린다. */
    private fun decode(name: String): Bitmap {
        val image = assets.open("scene/$name.webp").use { BitmapFactory.decodeStream(it, null, plain()) } ?: error("$name 그림을 읽지 못함")
        val flipped = Bitmap.createBitmap(image, 0, 0, image.width, image.height, Matrix().apply { setScale(1f, -1f) }, false)
        if (flipped !== image) image.recycle()
        return flipped
    }

    private fun texture(image: Bitmap, tile: Boolean): Int {
        val id = IntArray(1).also { glGenTextures(1, it, 0) }[0]
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, id)
        GLUtils.texImage2D(GL_TEXTURE_2D, 0, image, 0); glGenerateMipmap(GL_TEXTURE_2D)
        shape(GL_LINEAR_MIPMAP_LINEAR, if (tile) GL_REPEAT else GL_CLAMP_TO_EDGE)
        return id
    }

    private fun shape(min: Int, wrap: Int) {
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, min); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wrap); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wrap)
    }

    private fun target(w: Int, h: Int, deep: Boolean): Target {
        val tex = IntArray(1).also { glGenTextures(1, it, 0) }[0]
        val fbo = IntArray(1).also { glGenFramebuffers(1, it, 0) }[0]
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, tex)
        val levels = 32 - Integer.numberOfLeadingZeros(maxOf(w, h))
        glTexStorage2D(GL_TEXTURE_2D, levels, if (deep) GL_RGBA16F else GL_RGBA8, w, h)
        shape(GL_LINEAR_MIPMAP_LINEAR, GL_CLAMP_TO_EDGE)
        glBindFramebuffer(GL_FRAMEBUFFER, fbo)
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, tex, 0)
        check(glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE) { "그릴 판을 만들지 못함" }
        glClearColor(0f, 0f, 0f, 1f); glClear(GL_COLOR_BUFFER_BIT)
        return Target(tex, fbo, w, h)
    }

    private fun program(frag: String): Program {
        fun read(name: String) = assets.open("scene/$name").bufferedReader().use { it.readText() }
        val head = "#version 300 es\nprecision highp float;precision highp int;precision highp sampler2D;\n" + (if (packed) "#define PACKED\n" else "") + read("common.glsl")
        fun shader(type: Int, name: String): Int {
            val id = glCreateShader(type)
            glShaderSource(id, head + read(name)); glCompileShader(id)
            val ok = IntArray(1).also { glGetShaderiv(id, GL_COMPILE_STATUS, it, 0) }[0]
            check(ok == GL_TRUE) { "$name: ${glGetShaderInfoLog(id)}" }
            return id
        }
        val id = glCreateProgram()
        glAttachShader(id, shader(GL_VERTEX_SHADER, "quad.vert")); glAttachShader(id, shader(GL_FRAGMENT_SHADER, frag))
        glLinkProgram(id)
        val ok = IntArray(1).also { glGetProgramiv(id, GL_LINK_STATUS, it, 0) }[0]
        check(ok == GL_TRUE) { "$frag: ${glGetProgramInfoLog(id)}" }
        return Program(id)
    }

    companion object {
        fun smooth(a: Float, b: Float, x: Float): Float = ((x - a) / (b - a)).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
    }
}

/** 두 장면 사이. */
fun SceneState.toward(o: SceneState, f: Float): SceneState {
    fun m(a: Float, b: Float) = a + (b - a) * f
    // 해가 한밤에 화면 끝에서 끝으로 건너갈 때와 달이 뜨고 질 때는 이어지지 않으므로 바로 옮긴다.
    fun jump(a: Float, b: Float, wide: Float) = if (kotlin.math.abs(a - b) > wide) b else m(a, b)
    return SceneState(
        jump(sun, o.sun, 0.9f), m(alt, o.alt), jump(moon, o.moon, 0.6f), o.phase, m(cloud, o.cloud), m(storm, o.storm), m(rain, o.rain), m(snow, o.snow),
        m(fog, o.fog), m(dust, o.dust), m(wind, o.wind), m(white, o.white), m(bow, o.bow), jump(leaf, o.leaf, 1.5f),
    )
}
