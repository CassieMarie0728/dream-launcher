package com.example.core.weather

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

data class WeatherCityResult(
    val displayName: String,
    val latitude: Double,
    val longitude: Double
)

data class WeatherSnapshot(
    val cityLabel: String,
    val latitude: Double,
    val longitude: Double,
    val temperature: Int,
    val feelsLike: Int,
    val high: Int,
    val low: Int,
    val humidityPercent: Int,
    val windSpeed: Int,
    val weatherCode: Int,
    val isFahrenheit: Boolean,
    val fetchedAtMillis: Long = System.currentTimeMillis()
) {
    val conditionLabel: String get() = WeatherClient.describeWmoCode(weatherCode)
    val unitSymbol: String get() = if (isFahrenheit) "°F" else "°C"
    val windUnitLabel: String get() = if (isFahrenheit) "mph" else "km/h"
}

/**
 * Privacy-first Weather client powered by Open-Meteo (free, no API key, no GPS permission required).
 */
object WeatherClient {

    private const val TIMEOUT_MS = 8000

    fun describeWmoCode(code: Int): String = when (code) {
        0 -> "Clear"
        1 -> "Mostly Clear"
        2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Drizzle"
        56, 57 -> "Freezing Drizzle"
        61, 63, 65 -> "Rain"
        66, 67 -> "Freezing Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Showers"
        85, 86 -> "Snow Showers"
        95 -> "Thunderstorm"
        96, 99 -> "Severe Storm"
        else -> "Unknown"
    }

    fun parseGeocodingResponse(json: String): List<WeatherCityResult> {
        if (json.isBlank()) return emptyList()
        val root = JSONObject(json)
        val arr = root.optJSONArray("results") ?: return emptyList()
        val out = mutableListOf<WeatherCityResult>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val name = obj.optString("name").trim()
            if (name.isBlank()) continue
            val admin = obj.optString("admin1").trim()
            val country = obj.optString("country_code").trim()
            val display = listOfNotNull(
                name,
                admin.takeIf { it.isNotBlank() && !it.equals(name, ignoreCase = true) },
                country.takeIf { it.isNotBlank() }
            ).joinToString(", ")
            val lat = obj.optDouble("latitude", Double.NaN)
            val lon = obj.optDouble("longitude", Double.NaN)
            if (lat.isNaN() || lon.isNaN()) continue
            out.add(WeatherCityResult(displayName = display, latitude = lat, longitude = lon))
        }
        return out
    }

    fun parseForecastResponse(
        json: String,
        cityLabel: String,
        latitude: Double,
        longitude: Double,
        isFahrenheit: Boolean
    ): WeatherSnapshot? {
        if (json.isBlank()) return null
        val root = JSONObject(json)
        val current = root.optJSONObject("current") ?: return null
        val daily = root.optJSONObject("daily")
        val highs = daily?.optJSONArray("temperature_2m_max")
        val lows = daily?.optJSONArray("temperature_2m_min")

        val temp = current.optDouble("temperature_2m", 0.0).roundToInt()
        val feels = current.optDouble("apparent_temperature", temp.toDouble()).roundToInt()
        val humidity = current.optDouble("relative_humidity_2m", 0.0).roundToInt()
        val wind = current.optDouble("wind_speed_10m", 0.0).roundToInt()
        val code = current.optInt("weather_code", -1)
        val high = if (highs != null && highs.length() > 0) highs.optDouble(0, temp.toDouble()).roundToInt() else temp
        val low = if (lows != null && lows.length() > 0) lows.optDouble(0, temp.toDouble()).roundToInt() else temp

        return WeatherSnapshot(
            cityLabel = cityLabel,
            latitude = latitude,
            longitude = longitude,
            temperature = temp,
            feelsLike = feels,
            high = high,
            low = low,
            humidityPercent = humidity,
            windSpeed = wind,
            weatherCode = code,
            isFahrenheit = isFahrenheit
        )
    }

    suspend fun searchCity(query: String): Result<List<WeatherCityResult>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext Result.success(emptyList())
        runCatching {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=5&language=en&format=json"
            val body = httpGet(url)
            parseGeocodingResponse(body)
        }
    }

    suspend fun fetchWeather(
        cityLabel: String,
        latitude: Double,
        longitude: Double,
        isFahrenheit: Boolean
    ): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val tempUnit = if (isFahrenheit) "fahrenheit" else "celsius"
            val windUnit = if (isFahrenheit) "mph" else "kmh"
            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$latitude&longitude=$longitude" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m" +
                "&daily=temperature_2m_max,temperature_2m_min" +
                "&temperature_unit=$tempUnit&wind_speed_unit=$windUnit&forecast_days=1&timezone=auto"
            val body = httpGet(url)
            parseForecastResponse(body, cityLabel, latitude, longitude, isFahrenheit)
                ?: throw IllegalStateException("Weather feed returned no data")
        }
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
