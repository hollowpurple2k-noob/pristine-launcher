package com.conreo.couchytv.data

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL

data class WeatherNow(val city: String, val temperatureC: Int, val description: String)

object WeatherRepository {
    /** Open-Meteo is keyless. Requests are made only after the user enables weather and enters a city. */
    fun fetch(city: String): WeatherNow? = runCatching {
        val encoded = URLEncoder.encode(city.trim(), "UTF-8")
        val geo = getJson("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json")
        val place = geo.optJSONArray("results")?.optJSONObject(0) ?: return null
        val lat = place.getDouble("latitude")
        val lon = place.getDouble("longitude")
        val display = place.optString("name", city)
        val forecast = getJson("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&timezone=auto")
        val current = forecast.getJSONObject("current")
        WeatherNow(display, current.getDouble("temperature_2m").toInt(), describe(current.getInt("weather_code")))
    }.getOrNull()

    private fun getJson(address: String): JSONObject {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 4500
            readTimeout = 4500
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
        }
        return try {
            JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    private fun describe(code: Int): String = when (code) {
        0 -> "Clear"
        1, 2 -> "Partly cloudy"
        3 -> "Cloudy"
        45, 48 -> "Fog"
        51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67 -> "Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Showers"
        85, 86 -> "Snow showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Weather"
    }
}
