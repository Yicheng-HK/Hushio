package org.hushio.app.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.hushio.app.prefs.HushioPrefs
import org.hushio.app.state.ComboTrack
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

data class WeatherSnapshot(
    val temperature: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val cityName: String,
    val updatedAt: Long,
    val langCode: String = "zh",
) {
    val tempInt: Int get() = temperature.roundToInt()
    val conditionLabel: String get() = WeatherCatalog.conditionLabel(weatherCode, isDay)
    val iconKey: String get() = WeatherCatalog.iconKey(weatherCode, isDay)
    val recommendedTracks: List<ComboTrack> get() = WeatherCatalog.recommendedTracks(weatherCode, isDay)
}

object WeatherCatalog {
    const val WEATHER_COMBO_ID = "weather_suggestion"

    fun conditionLabel(code: Int, isDay: Boolean): String = when (code) {
        0 -> if (isDay) "晴" else "晴夜"
        1 -> if (isDay) "晴间多云" else "少云"
        2 -> "多云"
        3 -> "阴"
        45, 48 -> "雾"
        51, 53, 55 -> "毛毛雨"
        56, 57 -> "冻毛毛雨"
        61 -> "小雨"
        63 -> "中雨"
        65 -> "大雨"
        66, 67 -> "冻雨"
        71 -> "小雪"
        73 -> "中雪"
        75 -> "大雪"
        77 -> "雪粒"
        80, 81, 82 -> "阵雨"
        85, 86 -> "阵雪"
        95 -> "雷暴"
        96, 99 -> "雷暴冰雹"
        else -> "未知"
    }

    fun iconKey(code: Int, isDay: Boolean): String = when (code) {
        0 -> if (isDay) "sun" else "moon_stars"
        1, 2, 3 -> "cloud"
        45, 48 -> "cloud_fog"
        51, 53, 55, 56, 57 -> "droplet_half"
        61, 63 -> "cloud_rain"
        65, 66, 67 -> "cloud_down"
        71, 73, 75, 77, 85, 86 -> "snowflake"
        80, 81, 82 -> "storm"
        95, 96, 99 -> "cloud_storm"
        else -> if (isDay) "sun" else "moon_stars"
    }

    // Anchored on instant built-in OGGs so tapping always plays immediately offline.
    fun recommendedTracks(code: Int, isDay: Boolean): List<ComboTrack> = when (code) {
        0 -> if (isDay) {
            listOf(ComboTrack("forest_birds", 0.50f), ComboTrack("wind", 0.42f))
        } else {
            listOf(ComboTrack("campfire", 0.56f), ComboTrack("remote_summer-night-insects", 0.42f))
        }
        1, 2 -> listOf(ComboTrack("morning_coffee", 0.46f), ComboTrack("forest_birds", 0.42f))
        3 -> listOf(ComboTrack("wind", 0.48f), ComboTrack("drifting", 0.48f))
        45, 48 -> listOf(ComboTrack("wind", 0.44f), ComboTrack("remote_wind-chimes", 0.40f))
        51, 53, 55, 56, 57 -> listOf(ComboTrack("umbrella_rain", 0.54f), ComboTrack("remote_drizzle", 0.48f))
        61, 63 -> listOf(ComboTrack("umbrella_rain", 0.62f), ComboTrack("wind", 0.36f))
        65, 66, 67, 80, 81, 82 -> listOf(ComboTrack("heavy_rain", 0.58f), ComboTrack("umbrella_rain", 0.44f))
        95, 96, 99 -> listOf(ComboTrack("heavy_rain", 0.58f), ComboTrack("thunder", 0.46f))
        71, 77 -> listOf(ComboTrack("snow_walking", 0.50f), ComboTrack("wind", 0.40f))
        73, 75, 85, 86 -> listOf(ComboTrack("snow_walking", 0.55f), ComboTrack("windmill", 0.42f))
        else -> listOf(ComboTrack("wind", 0.46f), ComboTrack("drifting", 0.44f))
    }
}

class WeatherManager private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = HushioPrefs(appContext)

    private val _snapshot = MutableStateFlow<WeatherSnapshot?>(loadCache())
    val snapshot: StateFlow<WeatherSnapshot?> = _snapshot.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    fun isCacheValid(langCode: String): Boolean {
        val current = _snapshot.value ?: return false
        return current.langCode == langCode && (System.currentTimeMillis() - current.updatedAt) < CACHE_TTL_MS
    }

    suspend fun refresh(force: Boolean = false, langCode: String = "zh"): Result<WeatherSnapshot> {
        if (!hasLocationPermission()) {
            return Result.failure(SecurityException("缺少定位权限"))
        }
        val cached = _snapshot.value
        if (!force && cached != null && isCacheValid(langCode)) {
            return Result.success(cached)
        }
        if (_loading.value) {
            return cached?.let { Result.success(it) } ?: Result.failure(IOException("正在刷新"))
        }
        _loading.value = true
        return try {
            withContext(Dispatchers.IO) {
                val location = obtainLocation() ?: return@withContext Result.failure(IOException("暂时无法获取位置"))
                val cityDeferred = async { resolveCityName(location.latitude, location.longitude, langCode) }
                val currentWeather = fetchOpenMeteo(location.latitude, location.longitude)
                val city = cityDeferred.await()
                val next = WeatherSnapshot(
                    temperature = currentWeather.first,
                    weatherCode = currentWeather.second,
                    isDay = currentWeather.third,
                    cityName = city,
                    updatedAt = System.currentTimeMillis(),
                    langCode = langCode,
                )
                saveCache(next)
                _snapshot.value = next
                Result.success(next)
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            _loading.value = false
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun obtainLocation(): Location? {
        val manager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val cached = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
            LocationManager.GPS_PROVIDER,
        ).firstNotNullOfOrNull { provider ->
            try {
                if (manager.isProviderEnabled(provider)) manager.getLastKnownLocation(provider) else null
            } catch (_: Exception) {
                null
            }
        }
        if (cached != null) return cached

        val activeProvider = when {
            safeProviderEnabled(manager, LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            safeProviderEnabled(manager, LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> return null
        }

        return withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
            suspendCancellableCoroutine { cont ->
                try {
                    manager.getCurrentLocation(
                        activeProvider,
                        null,
                        appContext.mainExecutor,
                    ) { location ->
                        if (cont.isActive) cont.resume(location)
                    }
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    private fun safeProviderEnabled(manager: LocationManager, provider: String): Boolean = try {
        manager.isProviderEnabled(provider)
    } catch (_: Exception) {
        false
    }

    private fun fetchOpenMeteo(lat: Double, lon: Double): Triple<Double, Int, Boolean> {
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,weather_code,is_day&timezone=auto"
        val body = httpGet(url, CONNECT_TIMEOUT_MS, READ_TIMEOUT_MS)
        val json = JSONObject(body)
        val current = json.getJSONObject("current")
        val temp = current.getDouble("temperature_2m")
        val code = current.getInt("weather_code")
        val isDay = current.optInt("is_day", 1) == 1
        return Triple(temp, code, isDay)
    }

    private suspend fun resolveCityName(lat: Double, lon: Double, langCode: String): String {
        val locale = Locale.forLanguageTag(langCode)
        val systemCity = withTimeoutOrNull(2_200L) {
            resolveCityViaGeocoder(lat, lon, locale)
        }.orEmpty()
        if (systemCity.isNotBlank()) return systemCity

        return try {
            val url = "https://api.bigdatacloud.net/data/reverse-geocode-client" +
                "?latitude=$lat&longitude=$lon&localityLanguage=$langCode"
            val body = httpGet(url, 3_500, 4_000)
            val json = JSONObject(body)
            json.optString("city", "")
                .ifBlank { json.optString("locality", "") }
                .ifBlank { json.optString("principalSubdivision", "") }
                .cleanCitySuffix()
        } catch (_: Exception) {
            ""
        }
    }

    private suspend fun resolveCityViaGeocoder(lat: Double, lon: Double, locale: Locale): String {
        if (!Geocoder.isPresent()) return ""
        return suspendCancellableCoroutine { cont ->
            try {
                val geocoder = Geocoder(appContext, locale)
                geocoder.getFromLocation(lat, lon, 1) { addresses ->
                    val addr = addresses.firstOrNull()
                    val name = addr?.locality?.takeIf { it.isNotBlank() }
                        ?: addr?.subAdminArea?.takeIf { it.isNotBlank() }
                        ?: addr?.adminArea?.takeIf { it.isNotBlank() }
                        ?: ""
                    if (cont.isActive) cont.resume(name.cleanCitySuffix())
                }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume("")
            }
        }
    }

    private fun String.cleanCitySuffix(): String = trim().removeSuffix("市")

    private fun httpGet(urlString: String, connectMs: Int, readMs: Int): String {
        var currentUrl = urlString
        repeat(4) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = connectMs
                readTimeout = readMs
                requestMethod = "GET"
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = conn.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val next = conn.getHeaderField("Location") ?: throw IOException("重定向缺少地址")
                    currentUrl = if (next.startsWith("http")) next else URL(URL(currentUrl), next).toString()
                } else {
                    if (code !in 200..299) throw IOException("HTTP $code")
                    return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                }
            } finally {
                conn.disconnect()
            }
        }
        throw IOException("重定向次数过多")
    }

    private fun loadCache(): WeatherSnapshot? {
        val raw = prefs.weatherCacheJson
        if (raw.isBlank()) return null
        return try {
            val obj = JSONObject(raw)
            WeatherSnapshot(
                temperature = obj.getDouble("temp"),
                weatherCode = obj.getInt("code"),
                isDay = obj.optBoolean("isDay", true),
                cityName = obj.optString("city", ""),
                updatedAt = obj.optLong("updatedAt", 0L),
                langCode = obj.optString("lang", "zh"),
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun saveCache(snapshot: WeatherSnapshot) {
        val obj = JSONObject().apply {
            put("temp", snapshot.temperature)
            put("code", snapshot.weatherCode)
            put("isDay", snapshot.isDay)
            put("city", snapshot.cityName)
            put("updatedAt", snapshot.updatedAt)
            put("lang", snapshot.langCode)
        }
        prefs.weatherCacheJson = obj.toString()
    }

    companion object {
        private const val CACHE_TTL_MS = 3L * 60L * 60L * 1000L
        private const val LOCATION_TIMEOUT_MS = 4_000L
        private const val CONNECT_TIMEOUT_MS = 6_000
        private const val READ_TIMEOUT_MS = 8_000

        @Volatile
        private var instance: WeatherManager? = null

        fun getInstance(context: Context): WeatherManager =
            instance ?: synchronized(this) {
                instance ?: WeatherManager(context).also { instance = it }
            }
    }
}
