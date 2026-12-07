package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.model.WeatherState
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

class WeatherRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchLiveWeather(): WeatherState {
        if (!hasLocationPermission()) {
            return WeatherState(
                hasLocationPermission = false,
                conditionText = "Enable Location for live GPS weather"
            )
        }

        return try {
            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
            val cts = CancellationTokenSource()
            val location = fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token).await()
                ?: fusedClient.lastLocation.await()

            if (location == null) {
                return WeatherState(
                    hasLocationPermission = true,
                    conditionText = "GPS signal unavailable on device",
                    errorMessage = "Location unavailable"
                )
            }

            val cityName = resolveCityName(location.latitude, location.longitude)
            val url = "https://api.open-meteo.com/v1/forecast?latitude=${location.latitude}&longitude=${location.longitude}&current=temperature_2m,weather_code,wind_speed_10m,is_day"
            val jsonStr = withContext(Dispatchers.IO) {
                val req = Request.Builder().url(url).build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Weather HTTP ${resp.code}")
                    resp.body?.string() ?: throw IllegalStateException("Empty weather body")
                }
            }
            val current = JSONObject(jsonStr).getJSONObject("current")
            val temp = current.getDouble("temperature_2m")
            val code = current.getInt("weather_code")
            val wind = current.getDouble("wind_speed_10m")
            val isDay = current.optInt("is_day", 1) == 1

            WeatherState(
                isLoading = false,
                hasLocationPermission = true,
                temperatureC = temp,
                conditionText = mapWmoCode(code),
                locationLabel = cityName,
                windKmh = wind,
                isDay = isDay
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("WeatherRepo", "Live weather fetch failed", e)
            WeatherState(
                isLoading = false,
                hasLocationPermission = true,
                conditionText = "Unable to refresh weather",
                errorMessage = e.localizedMessage
            )
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun resolveCityName(lat: Double, lon: Double): String = withContext(Dispatchers.IO) {
        try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val list = geocoder.getFromLocation(lat, lon, 1)
            val addr = list?.firstOrNull()
            addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea ?: "%.2f, %.2f".format(lat, lon)
        } catch (_: Exception) {
            "%.2f, %.2f".format(lat, lon)
        }
    }

    private fun mapWmoCode(code: Int): String = when (code) {
        0 -> "Clear sky"
        1, 2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Light drizzle"
        61, 63, 65 -> "Rain"
        71, 73, 75 -> "Snow"
        80, 81, 82 -> "Rain showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Live GPS Weather"
    }
}
