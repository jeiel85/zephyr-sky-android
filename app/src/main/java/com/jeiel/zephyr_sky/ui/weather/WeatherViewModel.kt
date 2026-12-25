package com.jeiel.zephyr_sky.ui.weather

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jeiel.zephyr_sky.data.api.CurrentWeatherResponse
import com.jeiel.zephyr_sky.data.api.ForecastResponse
import com.jeiel.zephyr_sky.data.api.FineDustInfo
import com.jeiel.zephyr_sky.data.repository.CityNotFoundException
import com.jeiel.zephyr_sky.data.repository.WeatherRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import kotlin.math.roundToInt

sealed interface WeatherUiState {
    object Loading : WeatherUiState
    data class Success(
        val currentWeather: CurrentWeatherResponse,
        val forecast: ForecastResponse,
        val fineDust: FineDustInfo,
        val isApiKeyConfigured: Boolean
    ) : WeatherUiState
    data class Error(val message: String) : WeatherUiState
}

enum class DarkThemeSetting {
    SYSTEM, LIGHT, DARK
}

/**
 * @param settingsStore 설정을 읽고 쓰는 저장소. null이면 기본 설정으로 시작하고 아무것도 저장하지 않는다(테스트용).
 */
class WeatherViewModel(
    private val repository: WeatherRepository = WeatherRepository(),
    private val settingsStore: WeatherSettingsStore? = null
) : ViewModel() {

    // 저장된 설정은 ViewModel이 만들어질 때 한 번만 읽는다. 화면 회전으로 Activity가 다시
    // 만들어져도 ViewModel은 그대로이므로, 설정을 다시 읽거나 날씨를 다시 조회하지 않는다.
    private val initialSettings: WeatherSettings = settingsStore?.load() ?: WeatherSettings()

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isFahrenheit = MutableStateFlow(initialSettings.isFahrenheit)
    val isFahrenheit: StateFlow<Boolean> = _isFahrenheit.asStateFlow()

    private val _currentCity = MutableStateFlow(initialSettings.lastCity)
    val currentCity: StateFlow<String> = _currentCity.asStateFlow()

    private var currentCoordinates: SelectedCoordinates? = null

    /**
     * 진행 중인 날씨 요청. 새 요청이 시작되면 이전 요청을 취소한다. 그러지 않으면 늦게 끝난
     * 이전 요청이 새로 고른 도시의 결과를 덮어써, 화면의 도시 이름과 실제 날씨가 서로 다른
     * 곳을 가리키게 된다.
     */
    private var weatherJob: Job? = null

    private val _tempNotificationEnabled = MutableStateFlow(initialSettings.tempNotificationEnabled)
    val tempNotificationEnabled: StateFlow<Boolean> = _tempNotificationEnabled.asStateFlow()

    private val _darkThemeSetting = MutableStateFlow(initialSettings.darkTheme)
    val darkThemeSetting: StateFlow<DarkThemeSetting> = _darkThemeSetting.asStateFlow()

    init {
        val latitude = initialSettings.lastLatitude
        val longitude = initialSettings.lastLongitude
        if (latitude != null && longitude != null) {
            currentCoordinates = SelectedCoordinates(latitude, longitude)
            fetchWeather(latitude, longitude, initialSettings.lastCity)
        } else {
            fetchWeather(initialSettings.lastCity)
        }
    }

    fun selectDarkThemeSetting(setting: DarkThemeSetting) {
        _darkThemeSetting.value = setting
        settingsStore?.saveDarkTheme(setting)
    }

    fun setQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleTempUnit() {
        _isFahrenheit.value = !_isFahrenheit.value
        settingsStore?.saveFahrenheit(_isFahrenheit.value)
    }

    fun searchCity() {
        val city = _searchQuery.value.trim()
        if (city.isEmpty()) return
        currentCoordinates = null
        _currentCity.value = city
        // 조회에 성공한 도시만 저장한다. 먼저 저장하면 오타 한 번으로 다음 실행이 오류 화면에서 시작한다.
        fetchWeather(city, onSuccess = { settingsStore?.saveCity(city) })
    }

    fun selectCurrentLocation(context: Context) {
        val appContext = context.applicationContext
        weatherJob?.cancel()
        weatherJob = viewModelScope.launch {
            _uiState.value = WeatherUiState.Loading
            try {
                val selection = DeviceLocationResolver.resolve(appContext)
                currentCoordinates = SelectedCoordinates(selection.latitude, selection.longitude)
                _currentCity.value = selection.displayName
                _searchQuery.value = ""
                settingsStore?.saveLocation(
                    displayName = selection.displayName,
                    latitude = selection.latitude,
                    longitude = selection.longitude
                )
                loadWeather(
                    fetchCurrent = { repository.getCurrentWeather(selection.latitude, selection.longitude, selection.displayName) },
                    fetchForecast = { repository.getForecast(selection.latitude, selection.longitude, selection.displayName) },
                    fetchFineDust = { repository.getFineDust(selection.latitude, selection.longitude) },
                    fallbackMessage = LOCATION_WEATHER_ERROR
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "현재 위치를 확인하지 못했습니다.", e)
                _uiState.value = WeatherUiState.Error(
                    userFacingErrorMessage(e, "현재 위치를 확인할 수 없습니다. 잠시 후 다시 시도해 주세요.")
                )
            }
        }
    }

    fun refresh() {
        val coordinates = currentCoordinates
        if (coordinates != null) {
            fetchWeather(coordinates.latitude, coordinates.longitude, _currentCity.value)
        } else {
            // 검색이 일시적인 오류로 실패한 뒤 새로고침으로 성공한 경우에도 그 도시를 저장한다.
            val city = _currentCity.value
            fetchWeather(city, onSuccess = { settingsStore?.saveCity(city) })
        }
    }

    /** 설정값만 바꾼다. 알림을 실제로 띄우거나 지우는 일은 권한 상태를 아는 화면이 맡는다. */
    fun setTempNotificationEnabled(enabled: Boolean) {
        _tempNotificationEnabled.value = enabled
        settingsStore?.saveTempNotificationEnabled(enabled)
    }

    fun updateCurrentTempNotification(context: Context, state: WeatherUiState.Success) {
        if (!_tempNotificationEnabled.value) return
        val temp = state.currentWeather.main.temp
        val formattedText = if (_isFahrenheit.value) {
            "${(temp * 9 / 5 + 32).roundToInt()}°F"
        } else {
            "${temp.roundToInt()}°C"
        }

        WeatherNotificationHelper.showCurrentTempNotification(
            context = context,
            cityName = state.currentWeather.name,
            tempText = formattedText,
            conditionText = state.currentWeather.weather.firstOrNull()?.description.orEmpty(),
            observedAtMillis = state.currentWeather.dt * 1000
        )
    }

    fun fetchWeather(city: String, onSuccess: () -> Unit = {}) {
        launchWeatherLoad(
            fetchCurrent = { repository.getCurrentWeather(city) },
            fetchForecast = { repository.getForecast(city) },
            fetchFineDust = { repository.getFineDust(city) },
            fallbackMessage = "날씨 정보를 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.",
            onSuccess = onSuccess
        )
    }

    private fun fetchWeather(latitude: Double, longitude: Double, displayName: String) {
        launchWeatherLoad(
            fetchCurrent = { repository.getCurrentWeather(latitude, longitude, displayName) },
            fetchForecast = { repository.getForecast(latitude, longitude, displayName) },
            fetchFineDust = { repository.getFineDust(latitude, longitude) },
            fallbackMessage = LOCATION_WEATHER_ERROR
        )
    }

    private fun launchWeatherLoad(
        fetchCurrent: suspend () -> CurrentWeatherResponse,
        fetchForecast: suspend () -> ForecastResponse,
        fetchFineDust: suspend () -> FineDustInfo,
        fallbackMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        weatherJob?.cancel()
        weatherJob = viewModelScope.launch {
            loadWeather(fetchCurrent, fetchForecast, fetchFineDust, fallbackMessage, onSuccess)
        }
    }

    private suspend fun loadWeather(
        fetchCurrent: suspend () -> CurrentWeatherResponse,
        fetchForecast: suspend () -> ForecastResponse,
        fetchFineDust: suspend () -> FineDustInfo,
        fallbackMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        _uiState.value = WeatherUiState.Loading
        try {
            val currentWeather = fetchCurrent()
            val forecast = fetchForecast()
            // 대기질은 별도 서버(air-quality-api)에서 온다. 그 서버만 실패했을 때 날씨 화면
            // 전체를 오류로 만들지 않고, 대기질 칸에 "정보 없음"을 표시한다.
            val fineDust = try {
                fetchFineDust()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "대기질 정보를 불러오지 못했습니다.", e)
                FineDustInfo.unavailable()
            }

            _uiState.value = WeatherUiState.Success(
                currentWeather = currentWeather,
                forecast = forecast,
                fineDust = fineDust,
                isApiKeyConfigured = repository.isApiKeyConfigured()
            )
            onSuccess()
        } catch (e: CancellationException) {
            // 더 새로운 요청으로 대체됐거나 ViewModel이 정리됨 — 상태를 오류로 덮어쓰지 않는다.
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "날씨 정보를 불러오지 못했습니다.", e)
            _uiState.value = WeatherUiState.Error(userFacingErrorMessage(e, fallbackMessage))
        }
    }

    companion object {
        private const val TAG = "WeatherViewModel"
        private const val LOCATION_WEATHER_ERROR = "현재 위치의 날씨 정보를 불러오지 못했습니다. 잠시 후 다시 시도해 주세요."

        /** 저장된 설정을 읽어 시작하는 ViewModel을 만든다. */
        fun factory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return viewModelFactory {
                initializer { WeatherViewModel(settingsStore = WeatherSettingsStore(appContext)) }
            }
        }
    }
}

/**
 * 예외를 화면에 보여 줄 한글 안내로 바꾼다. 라이브러리가 만든 원문(예: "Unable to resolve host …")은
 * 사용자에게 그대로 보여 주지 않는다. 앱이 직접 쓴 안내 문구가 담긴 예외만 메시지를 그대로 쓴다.
 */
internal fun userFacingErrorMessage(error: Exception, fallbackMessage: String): String = when (error) {
    is CityNotFoundException, is LocationUnavailableException -> error.message ?: fallbackMessage
    is HttpException ->
        "날씨 서버가 요청을 처리하지 못했습니다(HTTP ${error.code()}). 잠시 후 다시 시도해 주세요."
    is IOException ->
        "날씨 서버에 연결하지 못했습니다. 인터넷 연결을 확인한 뒤 다시 시도해 주세요."
    else -> fallbackMessage
}

private data class SelectedCoordinates(
    val latitude: Double,
    val longitude: Double
)
