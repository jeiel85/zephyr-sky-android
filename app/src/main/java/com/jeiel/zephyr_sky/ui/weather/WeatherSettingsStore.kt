package com.jeiel.zephyr_sky.ui.weather

import android.content.Context
import android.content.SharedPreferences

const val DEFAULT_CITY = "서울"

/** 기기에 저장해 두는 앱 설정. 저장된 값이 없을 때의 기본값도 여기서 정한다. */
data class WeatherSettings(
    val lastCity: String = DEFAULT_CITY,
    val lastLatitude: Double? = null,
    val lastLongitude: Double? = null,
    val darkTheme: DarkThemeSetting = DarkThemeSetting.SYSTEM,
    val isFahrenheit: Boolean = false,
    /** 현재 기온 알림은 사용자가 직접 켠 경우에만 쓴다(기본 꺼짐). */
    val tempNotificationEnabled: Boolean = false
)

private const val PREFS_NAME = "zephyr_sky_prefs"
private const val LEGACY_PREFS_NAME = "skyline_weather_prefs"
private const val PREF_KEY_LAST_CITY = "pref_key_last_city"
private const val PREF_KEY_LAST_LATITUDE = "pref_key_last_latitude"
private const val PREF_KEY_LAST_LONGITUDE = "pref_key_last_longitude"
private const val PREF_KEY_DARK_THEME = "pref_key_dark_theme"
private const val PREF_KEY_FAHRENHEIT = "pref_key_fahrenheit"
private const val PREF_KEY_TEMP_NOTIFICATION_ENABLED = "pref_key_temp_notification_enabled"

/** 마지막 도시·좌표와 화면 설정을 SharedPreferences에 읽고 쓴다. */
class WeatherSettingsStore(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.zephyrSkyPreferences()

    fun load(): WeatherSettings {
        val themeName = prefs.getString(PREF_KEY_DARK_THEME, null)
        return WeatherSettings(
            lastCity = prefs.getString(PREF_KEY_LAST_CITY, null)?.takeIf { it.isNotBlank() } ?: DEFAULT_CITY,
            lastLatitude = prefs.getString(PREF_KEY_LAST_LATITUDE, null)?.toDoubleOrNull(),
            lastLongitude = prefs.getString(PREF_KEY_LAST_LONGITUDE, null)?.toDoubleOrNull(),
            darkTheme = DarkThemeSetting.entries.firstOrNull { it.name == themeName } ?: DarkThemeSetting.SYSTEM,
            isFahrenheit = prefs.getBoolean(PREF_KEY_FAHRENHEIT, false),
            tempNotificationEnabled = prefs.getBoolean(PREF_KEY_TEMP_NOTIFICATION_ENABLED, false)
        )
    }

    /** 이름으로 고른 도시를 저장한다. 이전에 저장한 현재 위치 좌표는 지운다. */
    fun saveCity(city: String) {
        prefs.edit()
            .putString(PREF_KEY_LAST_CITY, city)
            .remove(PREF_KEY_LAST_LATITUDE)
            .remove(PREF_KEY_LAST_LONGITUDE)
            .apply()
    }

    fun saveLocation(displayName: String, latitude: Double, longitude: Double) {
        prefs.edit()
            .putString(PREF_KEY_LAST_CITY, displayName)
            .putString(PREF_KEY_LAST_LATITUDE, latitude.toString())
            .putString(PREF_KEY_LAST_LONGITUDE, longitude.toString())
            .apply()
    }

    fun saveDarkTheme(setting: DarkThemeSetting) {
        prefs.edit().putString(PREF_KEY_DARK_THEME, setting.name).apply()
    }

    fun saveFahrenheit(isFahrenheit: Boolean) {
        prefs.edit().putBoolean(PREF_KEY_FAHRENHEIT, isFahrenheit).apply()
    }

    fun saveTempNotificationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(PREF_KEY_TEMP_NOTIFICATION_ENABLED, enabled).apply()
    }
}

private fun Context.zephyrSkyPreferences(): SharedPreferences {
    val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val legacyPrefs = getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
    if (!prefs.contains(PREF_KEY_LAST_CITY) && legacyPrefs.all.isNotEmpty()) {
        val editor = prefs.edit()
        legacyPrefs.all.forEach { (key, value) ->
            when (value) {
                is Boolean -> editor.putBoolean(key, value)
                is Float -> editor.putFloat(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is String -> editor.putString(key, value)
                is Set<*> -> {
                    @Suppress("UNCHECKED_CAST")
                    editor.putStringSet(key, value as Set<String>)
                }
            }
        }
        editor.apply()
    }
    return prefs
}
