package com.jeiel.zephyr_sky.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** 지금 있는 곳을 대략만 얻는다. 정밀 위치 권한은 받지 않는다. */
class Whereabouts(private val context: Context) {
    val allowed get() = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** 권한이 없거나 위치가 꺼져 있거나 얻지 못하면 null. */
    @SuppressLint("MissingPermission")
    suspend fun find(): Location? {
        if (!allowed) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if (!LocationManagerCompat.isLocationEnabled(manager)) return null
        val ways = manager.getProviders(true).filter { it != LocationManager.GPS_PROVIDER }
        val recent = ways.mapNotNull { manager.getLastKnownLocation(it) }.maxByOrNull { it.time }
        if (recent != null && System.currentTimeMillis() - recent.time < 30 * 60_000) return recent
        val way = ways.firstOrNull { it == "fused" } ?: ways.firstOrNull { it == LocationManager.NETWORK_PROVIDER } ?: return recent
        val fresh = withTimeoutOrNull(12_000) {
            suspendCancellableCoroutine<Location?> { c ->
                val stop = CancellationSignal()
                c.invokeOnCancellation { stop.cancel() }
                LocationManagerCompat.getCurrentLocation(manager, way, stop, ContextCompat.getMainExecutor(context)) { if (c.isActive) c.resume(it) }
            }
        }
        return fresh ?: recent
    }
}
