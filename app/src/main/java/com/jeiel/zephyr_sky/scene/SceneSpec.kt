package com.jeiel.zephyr_sky.scene

import android.content.res.AssetManager
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/** 풍경 하나의 생김새. 숫자는 assets/scene/scenes.json에 있고 tools/scene의 미리보기도 같은 것을 읽는다. */
class SceneSpec(
    val name: String, val horizon: Float, val water: Float, val far: String?, val farZoom: Float, val farBase: Float,
    /** 늘 푸른 나무 셋까지의 자리(가운데 x·y, 반지름 x·y). */
    val pines: FloatArray,
) {
    companion object {
        val NAMES = listOf("valley", "coast", "city", "river")
        val WORDS = mapOf("valley" to "산마을", "coast" to "바닷가", "city" to "도시", "river" to "강가")

        fun load(assets: AssetManager): Map<String, SceneSpec> {
            val root = JSONObject(assets.open("scene/scenes.json").bufferedReader().use { it.readText() })
            return NAMES.associateWith { name ->
                val o = root.getJSONObject(name)
                val pines = FloatArray(12)
                o.optJSONArray("pines")?.let { list -> for (i in 0 until list.length()) for (k in 0..3) pines[i * 4 + k] = list.getJSONArray(i).getDouble(k).toFloat() }
                SceneSpec(name, o.getDouble("horizon").toFloat(), o.optDouble("water", 0.0).toFloat(), o.optString("far").ifEmpty { null }, o.optDouble("farZoom", 1.0).toFloat(), o.optDouble("farBase", 0.0).toFloat(), pines)
            }
        }
    }
}

/** 해와 달을 화면 어디에 놓을지. 왼쪽 아래가 0이다. 어떤 때에도 셀 수 없는 값(NaN)을 내면 화면 전체가 검어진다. */
class Orbs(state: SceneState, horizon: Float) {
    val sunX = 0.10f + 0.80f * state.sun
    val sunY = horizon + (0.86f - horizon) * (if (state.alt > 0) rise(state.sun) else state.alt / 40f)
    val moonX = 0.12f + 0.76f * state.moon.coerceIn(0f, 1f)
    val moonY = horizon + 0.05f + (0.80f - horizon) * rise(state.moon)
    val moonUp = if (state.moon in 0f..1f) SceneRenderer.smooth(0f, 0.08f, state.moon) * SceneRenderer.smooth(1f, 0.92f, state.moon) * SceneRenderer.smooth(1f, -7f, state.alt) else 0f

    // sin(π)는 아주 작은 음수가 되기도 해서, 거듭제곱하기 전에 0에서 자른다.
    private fun rise(part: Float) = sin(PI.toFloat() * part.coerceIn(0f, 1f)).coerceAtLeast(0f).pow(0.8f)
}

/** 그림(2:3)을 화면에 앉히는 셈. 셰이더의 uFit·uFarFit·uHorizon과 같은 뜻이다. */
class Framing(spec: SceneSpec, width: Int, height: Int) {
    val fit = FloatArray(4)
    val farFit = FloatArray(4)
    val horizon: Float

    init {
        val tall = 1.5f * width / height * ZOOM
        // 가로로 넓은 화면에서는 그림이 화면보다 커진다. 넓을수록 더 끌어내려 하늘이 남게 한다.
        val wide = ((width.toFloat() / height - 0.75f) / 0.75f).coerceIn(0f, 1f)
        val sink = maxOf(0f, spec.horizon * tall - (0.50f - 0.13f * wide))
        horizon = spec.horizon * tall - sink
        fit[0] = 1 / ZOOM; fit[1] = 1 / tall; fit[3] = sink / tall
        if (spec.far != null) {
            farFit[0] = 1 / spec.farZoom; farFit[1] = height.toFloat() / width * 1.5f / spec.farZoom; farFit[2] = 1 - spec.farBase + if (spec.water == 0f) 0.26f * wide else 0f
        }
    }

    private companion object { const val ZOOM = 1.04f }
}
