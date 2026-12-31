package com.jeiel.zephyr_sky.ui

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.MutatorMutex
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jeiel.zephyr_sky.weather.Forecast
import kotlin.math.abs

/** 보고 있는 시각. 손가락으로 밀면 앞뒤로 돌아가고, 놓으면 미끄러지다 멎는다. */
@Stable
class Dial(now: Long) {
    var now by mutableLongStateOf(now)
    /** 지금에서 옮긴 만큼(ms). */
    var shift by mutableLongStateOf(0L); private set
    var turning by mutableStateOf(false); private set
    var playing by mutableStateOf(false); private set
    var range: LongRange = now..now
    private val mutex = MutatorMutex()

    val at: Long get() = (now + shift).coerceIn(range.first, range.last)
    val live: Boolean get() = shift == 0L

    fun move(by: Long) { shift = (now + shift + by).coerceIn(range.first, range.last) - now }

    fun place(to: Long) { shift = to.coerceIn(range.first, range.last) - now }

    suspend fun hold(block: suspend () -> Unit) = mutex.mutate(MutatePriority.UserInput) { turning = true; try { block() } finally { turning = false } }

    /** [speed]는 초당 옮기는 시간(ms). */
    suspend fun fling(speed: Float) = mutex.mutate {
        turning = true
        try {
            var last = 0f
            AnimationState(0f, speed / SCALE).animateDecay(exponentialDecay(1.6f)) { move(((value - last) * SCALE).toLong()); last = value }
            // 거의 지금이면 지금으로 붙인다.
            if (abs(shift) < 20 * 60_000L) shift = 0
        } finally { turning = false }
    }

    suspend fun go(to: Long, millis: Int = 900) = mutex.mutate {
        turning = true
        try { val from = shift; val goal = to.coerceIn(range.first, range.last) - now; animate(0f, 1f, animationSpec = tween(millis, easing = FastOutSlowInEasing)) { f, _ -> shift = from + ((goal - from) * f.toDouble()).toLong() } } finally { turning = false }
    }

    suspend fun home() = go(now).also { shift = 0 }

    /** 지금부터 하루를 짧게 돌려 보고 제자리로 온다. */
    suspend fun play() {
        mutex.mutate {
            turning = true; playing = true
            try { val from = shift; animate(0f, 1f, animationSpec = tween(16_000, easing = LinearEasing)) { f, _ -> shift = (now + from + (24 * Forecast.HOUR * f.toDouble()).toLong()).coerceAtMost(range.last) - now } } finally { turning = false; playing = false }
        }
        home()
    }

    private companion object { const val SCALE = 60_000f }
}
